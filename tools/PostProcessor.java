package tools;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/**
 * Heavy multi-layer bytecode obfuscator for Army2Promax (J2ME & PC LWJGL3).
 *
 * Layers:
 *  1. Per-class runtime key table (int[8]) initialized via XorShift/LCG mixing in <clinit>
 *     so static decompilers (CFR/JADX/Fernflower/JD-GUI) cannot constant-fold derived values.
 *  2. Chained ARX/XorShift/CBC encrypted String Pool decoded once in <clinit> into String[],
 *     accessed at call sites via runtime-obfuscated indices (zero per-frame allocation).
 *  3. Heavy Integer & Long constant obfuscation using runtime key table arithmetic.
 *  4. Control-flow obfuscation: opaque predicates, bogus throw/jump traps, and synthetic
 *     try-catch flow confusion (verifier-clean for both Java 1.5 J2ME and Java 17 PC).
 *  5. Anti-decompile hardening: debug stripping, ACC_SYNTHETIC/ACC_BRIDGE flags, optional
 *     generic signature corruption (PC), and safe StackMapTable recomputation via classpath
 *     hierarchy resolution.
 */
public class PostProcessor {

    private static final String[] KEY_FIELD_CANDS = {
        "IlIlIlI", "lIlIlIl", "IIllIIl", "llIIllI", "I1l1I1l", "O0O0O0O", "_k0", "$k0"
    };
    private static final String[] POOL_FIELD_CANDS = {
        "lIIlIIl", "IllIllI", "llIlIlI", "IIlIlIl", "l1I1l1I", "o0O0o0O", "_s0", "$s0"
    };
    private static final String[] DEC_METHOD_CANDS = {
        "IlIlIIl", "lIlIllI", "IIlIIlI", "llIllIl", "I1lI1lI", "O0o0O0o", "_d0", "$d0"
    };
    private static final String[] KEY_METHOD_CANDS = {
        "lIIllII", "IllIIll", "IIllIlI", "llIIlIl", "l1Il1Il", "o0Oo0Oo", "_i0", "$i0"
    };

    private static final Set<String> PRESERVED_ENTRY_METHODS = new HashSet<>(Arrays.asList(
        "main", "startApp", "pauseApp", "destroyApp",
        "paint", "keyPressed", "keyReleased", "pointerPressed", "pointerReleased", "pointerDragged",
        "run", "commandAction", "create", "resize", "render", "pause", "resume", "dispose",
        "show", "hide", "a_", "b_",
        "toString", "hashCode", "equals", "clone", "finalize", "compareTo"
    ));

    public static class Options {
        public boolean encryptStrings = true;
        public boolean obfuscateNumbers = true;
        public boolean obfuscateFlow = true;
        public boolean markSynthetic = true;
        public boolean stripDebug = true;
        // Keep false by default for J2ME-Loader / Android dx compatibility; enable via --corrupt-sig for PC JVM
        public boolean corruptSignatures = false;
        // Downgrade J2ME classes to Java 1.5 (major 49, no StackMapTable) for full J2ME-Loader / dx compatibility
        public boolean downgradeToV15 = true;
        public boolean injectMidletManifest = true;
        public List<String> includePrefixes = Collections.emptyList();
        public List<File> classpathJars = new ArrayList<>();
    }

    private static class ProcessStats {
        int protectedClasses;
        int encryptedStrings;
        int encryptedStaticFields;
        int obfuscatedNumbers;
        int flowTrapsInjected;
        int fallbackClasses;
    }

    private static class StaticFieldInit {
        final String name;
        final String plain;

        StaticFieldInit(String name, String plain) {
            this.name = name;
            this.plain = plain;
        }
    }

    /**
     * Lightweight class hierarchy resolver for ClassWriter.COMPUTE_FRAMES.
     * Reads superName/interfaces directly from JARs without loading classes into the JVM.
     */
    private static class ClassHierarchy {
        private final Map<String, String> superMap = new HashMap<>();
        private final Map<String, Set<String>> ifaceMap = new HashMap<>();
        private final Set<String> isInterface = new HashSet<>();

        void indexJar(File jarFile) {
            if (jarFile == null || !jarFile.isFile()) return;
            try (ZipFile zf = new ZipFile(jarFile)) {
                Enumeration<? extends ZipEntry> en = zf.entries();
                while (en.hasMoreElements()) {
                    ZipEntry e = en.nextElement();
                    if (!e.isDirectory() && e.getName().endsWith(".class") && !e.getName().endsWith("module-info.class")) {
                        try (InputStream is = zf.getInputStream(e)) {
                            indexClassBytes(is.readAllBytes());
                        } catch (Throwable ignored) {
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        void indexClassBytes(byte[] bytes) {
            try {
                ClassReader cr = new ClassReader(bytes);
                String name = cr.getClassName();
                String sup = cr.getSuperName();
                String[] ifaces = cr.getInterfaces();
                if (sup != null) {
                    superMap.put(name, sup);
                }
                if ((cr.getAccess() & Opcodes.ACC_INTERFACE) != 0) {
                    isInterface.add(name);
                }
                if (ifaces != null && ifaces.length > 0) {
                    Set<String> set = new HashSet<>();
                    Collections.addAll(set, ifaces);
                    ifaceMap.put(name, set);
                }
            } catch (Throwable ignored) {
            }
        }

        private void ensureLoadedFromJdk(String internalName) {
            if (superMap.containsKey(internalName) || "java/lang/Object".equals(internalName)) {
                return;
            }
            try {
                Class<?> c = Class.forName(internalName.replace('/', '.'), false, ClassLoader.getSystemClassLoader());
                if (c.isInterface()) {
                    isInterface.add(internalName);
                }
                Class<?> sup = c.getSuperclass();
                if (sup != null) {
                    superMap.put(internalName, sup.getName().replace('.', '/'));
                }
                Class<?>[] ifaces = c.getInterfaces();
                if (ifaces.length > 0) {
                    Set<String> set = new HashSet<>();
                    for (Class<?> itf : ifaces) {
                        set.add(itf.getName().replace('.', '/'));
                    }
                    ifaceMap.put(internalName, set);
                }
            } catch (Throwable ignored) {
            }
        }

        boolean isAssignableFrom(String target, String candidate) {
            if (target.equals(candidate) || "java/lang/Object".equals(target)) {
                return true;
            }
            Deque<String> queue = new ArrayDeque<>();
            Set<String> visited = new HashSet<>();
            queue.add(candidate);
            while (!queue.isEmpty()) {
                String cur = queue.poll();
                if (!visited.add(cur)) continue;
                if (target.equals(cur)) return true;
                ensureLoadedFromJdk(cur);
                String sup = superMap.get(cur);
                if (sup != null) queue.add(sup);
                Set<String> ifaces = ifaceMap.get(cur);
                if (ifaces != null) queue.addAll(ifaces);
            }
            return false;
        }

        String getCommonSuperClass(String type1, String type2) {
            if (type1.equals(type2)) return type1;
            if ("java/lang/Object".equals(type1) || "java/lang/Object".equals(type2)) {
                return "java/lang/Object";
            }
            if (isAssignableFrom(type1, type2)) return type1;
            if (isAssignableFrom(type2, type1)) return type2;
            ensureLoadedFromJdk(type1);
            ensureLoadedFromJdk(type2);
            if (isInterface.contains(type1) || isInterface.contains(type2)) {
                return "java/lang/Object";
            }
            String cur = type1;
            Set<String> guard = new HashSet<>();
            while (cur != null && !"java/lang/Object".equals(cur) && guard.add(cur)) {
                if (isAssignableFrom(cur, type2)) {
                    return cur;
                }
                ensureLoadedFromJdk(cur);
                cur = superMap.get(cur);
            }
            return "java/lang/Object";
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            File inJar = new File(args.length > 0 ? args[0] : "dist/Army2D_obf.jar");
            File outJar = new File("dist/Army2D.jar");
            process(inJar, outJar, new Options());
            return;
        }
        File inJar = new File(args[0]);
        File outJar = new File(args[1]);
        Options opts = new Options();
        for (int i = 2; i < args.length; i++) {
            String arg = args[i];
            if (arg.startsWith("--prefixes=")) {
                String raw = arg.substring("--prefixes=".length()).trim();
                if (!raw.isEmpty()) {
                    List<String> list = new ArrayList<>();
                    for (String p : raw.split(",")) {
                        String trimmed = p.trim().replace('.', '/');
                        if (!trimmed.isEmpty()) {
                            list.add(trimmed);
                        }
                    }
                    opts.includePrefixes = list;
                }
            } else if (arg.startsWith("--cp=")) {
                String raw = arg.substring("--cp=".length()).trim();
                if (!raw.isEmpty()) {
                    for (String p : raw.split(File.pathSeparator.equals(";") ? ";" : ":")) {
                        String t = p.trim();
                        if (!t.isEmpty()) {
                            File f = new File(t);
                            if (f.isFile()) {
                                opts.classpathJars.add(f);
                            }
                        }
                    }
                }
            } else if (arg.equals("--no-manifest")) {
                opts.injectMidletManifest = false;
            } else if (arg.equals("--corrupt-sig")) {
                opts.corruptSignatures = true;
            } else if (arg.equals("--no-corrupt-sig")) {
                opts.corruptSignatures = false;
            } else if (arg.equals("--keep-version")) {
                opts.downgradeToV15 = false;
            } else if (arg.equals("--target-v15")) {
                opts.downgradeToV15 = true;
            } else if (arg.equals("--no-encrypt-strings")) {
                opts.encryptStrings = false;
            } else if (arg.equals("--no-obf-numbers")) {
                opts.obfuscateNumbers = false;
            } else if (arg.equals("--no-obf-flow")) {
                opts.obfuscateFlow = false;
            } else if (arg.equals("--no-synthetic")) {
                opts.markSynthetic = false;
            } else if (arg.equals("--keep-debug")) {
                opts.stripDebug = false;
            }
        }
        process(inJar, outJar, opts);
    }

    public static void process(File inJar, File outJar) throws Exception {
        process(inJar, outJar, new Options());
    }

    public static void process(File inJar, File outJar, Options opts) throws Exception {
        System.out.println("Post-processing jar (HEAVY MULTI-LAYER OBF): " + inJar.getPath() + " -> " + outJar.getPath());
        if (outJar.getParentFile() != null) {
            outJar.getParentFile().mkdirs();
        }
        File tempOut = new File(outJar.getParentFile(), outJar.getName() + ".tmp");
        SecureRandom rng = new SecureRandom();
        ProcessStats stats = new ProcessStats();

        ClassHierarchy hierarchy = new ClassHierarchy();
        if (!opts.downgradeToV15) {
            hierarchy.indexJar(inJar);
            for (File cpJar : opts.classpathJars) {
                hierarchy.indexJar(cpJar);
            }
        }

        try (ZipFile zipIn = new ZipFile(inJar);
             ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(tempOut))) {
            zos.setLevel(Deflater.BEST_COMPRESSION);

            Enumeration<? extends ZipEntry> entries = zipIn.entries();
            boolean hasManifest = false;
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String entryName = entry.getName();

                if (entry.isDirectory()) {
                    ZipEntry dirEntry = new ZipEntry(entryName);
                    zos.putNextEntry(dirEntry);
                    zos.closeEntry();
                    continue;
                }

                byte[] data;
                try (InputStream is = zipIn.getInputStream(entry)) {
                    data = is.readAllBytes();
                }

                if (entryName.endsWith(".class") && shouldProcessClass(entryName, opts)) {
                    data = protectClassSafe(data, opts, rng, stats, hierarchy);
                    stats.protectedClasses++;
                } else if (opts.injectMidletManifest && entryName.equals("META-INF/MANIFEST.MF")) {
                    hasManifest = true;
                    String manifest = new String(data, StandardCharsets.UTF_8);
                    manifest = manifest.replace("MIDlet-Vendor: Rikikono", "MIDlet-Vendor: NguyenMinhDuc")
                            .replace("MIDlet-Vendor: ModByNguyenVanBang", "MIDlet-Vendor: NguyenMinhDuc");
                    data = manifest.getBytes(StandardCharsets.UTF_8);
                }

                ZipEntry outEntry = new ZipEntry(entryName);
                zos.putNextEntry(outEntry);
                zos.write(data);
                zos.closeEntry();
            }

            if (opts.injectMidletManifest && !hasManifest) {
                File manifestFile = new File("resources/META-INF/MANIFEST.MF");
                if (manifestFile.exists()) {
                    ZipEntry me = new ZipEntry("META-INF/MANIFEST.MF");
                    zos.putNextEntry(me);
                    java.nio.file.Files.copy(manifestFile.toPath(), zos);
                    zos.closeEntry();
                    System.out.println("Injected META-INF/MANIFEST.MF into final jar.");
                }
            }

            System.out.println("Protected " + stats.protectedClasses + " classes"
                + " | Encrypted " + stats.encryptedStrings + " unique strings"
                + " (" + stats.encryptedStaticFields + " static fields)"
                + " | ObfNumbers=" + stats.obfuscatedNumbers
                + " | FlowTraps=" + stats.flowTrapsInjected
                + " | Fallbacks=" + stats.fallbackClasses
                + " | StripDebug=" + opts.stripDebug
                + " | TargetV15=" + opts.downgradeToV15
                + " | AntiDecompileSig=" + opts.corruptSignatures);
        }

        if (outJar.exists()) {
            outJar.delete();
        }
        if (!tempOut.renameTo(outJar)) {
            try (InputStream in = new FileInputStream(tempOut);
                 OutputStream out = new FileOutputStream(outJar)) {
                in.transferTo(out);
            }
            tempOut.delete();
        }
        System.out.println("Final obfuscated JAR ready: " + outJar.getAbsolutePath());
    }

    private static boolean shouldProcessClass(String entryName, Options opts) {
        if (entryName.endsWith("module-info.class") || entryName.endsWith("package-info.class")) {
            return false;
        }
        if (opts.includePrefixes == null || opts.includePrefixes.isEmpty()) {
            return true;
        }
        for (String prefix : opts.includePrefixes) {
            if (entryName.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static String pickUniqueName(String[] candidates, Set<String> used, String fallbackPrefix) {
        for (String c : candidates) {
            if (used.add(c)) return c;
        }
        int i = 0;
        while (true) {
            String cand = fallbackPrefix + (i++);
            if (used.add(cand)) return cand;
        }
    }

    /**
     * Deterministic XorShift32 + LCG mixing used to generate runtime key array K[0..7].
     * The exact same math is emitted in bytecode inside <initKeys>().
     */
    private static int[] computeKeyTable(int seed0, int mul0, int add0) {
        int[] k = new int[8];
        int v = seed0;
        for (int i = 0; i < 8; i++) {
            v ^= (v << 13);
            v ^= (v >>> 17);
            v ^= (v << 5);
            v = v * mul0 + add0;
            k[i] = v;
        }
        return k;
    }

    /**
     * Encodes a list of plaintext strings into an encrypted blob String using a chained
     * ARX + XorShift32 + ciphertext/plaintext feedback stream cipher.
     *
     * Wire format before encryption (bytes):
     *   For each string:
     *     len_hi (1 byte), len_lo (1 byte), then for each char: ch_hi (1 byte), ch_lo (1 byte)
     * Each encrypted byte b (0..255) is mapped to char (char)(charBase + ((b + pos*posSalt) & 0xFF))
     * where charBase is in [0x0100, 0x0600], guaranteeing:
     *   - ZERO null chars, ZERO UTF-16 surrogates, ZERO invalid Unicode
     *   - Every char encodes to exactly 2 bytes in Modified UTF-8 (well within JVM 65535-byte LDC limit)
     *   - Full 16-bit coverage for ASCII, Vietnamese, and arbitrary BMP characters.
     */
    private static List<String> encryptStringPool(
            List<String> strings,
            int[] k,
            int saltA,
            int saltB,
            int rotBits,
            int charBase,
            int posSalt) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        for (String s : strings) {
            int len = s.length();
            baos.write((len >>> 8) & 0xFF);
            baos.write(len & 0xFF);
            for (int i = 0; i < len; i++) {
                char c = s.charAt(i);
                baos.write((c >>> 8) & 0xFF);
                baos.write(c & 0xFF);
            }
        }
        byte[] plain = baos.toByteArray();
        int n = plain.length;
        char[] outChars = new char[n];

        int state = (k[0] ^ (k[1] * 0x9E3779B9)) + k[2];
        int invRot = 8 - rotBits;
        for (int i = 0; i < n; i++) {
            state ^= (state << 13);
            state ^= (state >>> 17);
            state ^= (state << 5);
            int mask = (state + i * saltA + saltB) & 0xFF;
            int p = plain[i] & 0xFF;
            int x = (p ^ mask) & 0xFF;
            int r = ((x << rotBits) | (x >>> invRot)) & 0xFF;
            int enc = (r + ((state >>> 8) & 0xFF)) & 0xFF;
            outChars[i] = (char) (charBase + ((enc + i * posSalt) & 0xFF));
            // Chained feedback: state depends on ciphertext byte, plaintext byte, and k[3]
            state = (state * 0x45D9F3B) ^ (enc << 16) ^ (p << 8) ^ k[3];
        }

        // Split into safe chunks <= 14000 chars (< 28000 Modified UTF-8 bytes)
        List<String> chunks = new ArrayList<>();
        int chunkSize = 14000;
        for (int off = 0; off < n; off += chunkSize) {
            int len = Math.min(chunkSize, n - off);
            chunks.add(new String(outChars, off, len));
        }
        return chunks;
    }

    private static byte[] protectClassSafe(
            byte[] data,
            Options opts,
            SecureRandom rng,
            ProcessStats stats,
            ClassHierarchy hierarchy) {
        try {
            return protectClass(data, opts, rng, stats, hierarchy, true, true);
        } catch (MethodTooLargeException ex) {
            stats.fallbackClasses++;
            try {
                // Retry without flow & number inflation, keeping string pool encryption
                return protectClass(data, opts, rng, stats, hierarchy, false, false);
            } catch (MethodTooLargeException ex2) {
                // Final fallback: strip debug & downgrade version only
                Options minimal = new Options();
                minimal.encryptStrings = false;
                minimal.obfuscateNumbers = false;
                minimal.obfuscateFlow = false;
                minimal.markSynthetic = opts.markSynthetic;
                minimal.stripDebug = opts.stripDebug;
                minimal.corruptSignatures = opts.corruptSignatures;
                minimal.downgradeToV15 = opts.downgradeToV15;
                minimal.injectMidletManifest = opts.injectMidletManifest;
                return protectClass(data, minimal, rng, stats, hierarchy, false, false);
            }
        }
    }

    private static byte[] protectClass(
            byte[] data,
            Options opts,
            SecureRandom rng,
            ProcessStats stats,
            ClassHierarchy hierarchy,
            boolean allowNumbers,
            boolean allowFlow) {

        ClassReader cr = new ClassReader(data);
        ClassNode cn = new ClassNode();
        int readFlags = 0;
        if (opts.stripDebug) {
            readFlags |= ClassReader.SKIP_DEBUG;
        }
        // Always skip frames when reading into Tree API; we recompute frames for V1_6+ or omit for V1_5
        readFlags |= ClassReader.SKIP_FRAMES;
        cr.accept(cn, readFlags);

        final int origMajor = cn.version & 0xFFFF;
        final int outVersion = (opts.downgradeToV15 && origMajor > Opcodes.V1_5) ? Opcodes.V1_5 : cn.version;
        cn.version = outVersion;
        final boolean needsFrames = (outVersion & 0xFFFF) >= Opcodes.V1_6;

        final boolean isInterfaceOrAnnotation =
            (cn.access & (Opcodes.ACC_INTERFACE | Opcodes.ACC_ANNOTATION | Opcodes.ACC_MODULE)) != 0;

        // Strip source & debug metadata
        if (opts.stripDebug) {
            cn.sourceFile = null;
            cn.sourceDebug = null;
        }
        if (opts.corruptSignatures) {
            cn.signature = "[[S";
        } else {
            cn.signature = null;
        }

        // Collect used field and method names to prevent collisions
        Set<String> usedFields = new HashSet<>();
        for (FieldNode fn : cn.fields) {
            usedFields.add(fn.name);
        }
        Set<String> usedMethods = new HashSet<>();
        for (MethodNode mn : cn.methods) {
            usedMethods.add(mn.name);
        }

        final boolean doStrings = opts.encryptStrings && !isInterfaceOrAnnotation;
        final boolean doNumbers = opts.obfuscateNumbers && allowNumbers && !isInterfaceOrAnnotation;
        final boolean doFlow = opts.obfuscateFlow && allowFlow && !isInterfaceOrAnnotation;

        // Per-class runtime key parameters
        final String keyFieldName = pickUniqueName(KEY_FIELD_CANDS, usedFields, "_k");
        final String poolFieldName = pickUniqueName(POOL_FIELD_CANDS, usedFields, "_s");
        final String keyInitMethodName = pickUniqueName(KEY_METHOD_CANDS, usedMethods, "_i");
        final String decMethodName = pickUniqueName(DEC_METHOD_CANDS, usedMethods, "_d");

        final int seed0 = rng.nextInt() | 1;
        final int mul0 = (rng.nextInt() | 1) | 0x10001;
        final int add0 = rng.nextInt() | 1;
        final int[] kVals = computeKeyTable(seed0, mul0, add0);

        final int saltA = rng.nextInt() | 1;
        final int saltB = rng.nextInt();
        final int rotBits = 1 + rng.nextInt(7); // 1..7
        final int charBase = 0x0100 + rng.nextInt(0x0500); // 0x0100..0x05FF (always 2-byte Modified UTF-8, no surrogates)
        final int posSalt = (rng.nextInt(250) | 1);

        // 1. Collect static final String fields (ConstantValue) & strip field signatures / add synthetic
        List<StaticFieldInit> staticStringFields = new ArrayList<>();
        Map<String, Integer> stringIndexMap = new LinkedHashMap<>();
        List<String> stringList = new ArrayList<>();

        for (FieldNode fn : cn.fields) {
            fn.signature = opts.corruptSignatures ? "[J" : null;
            if (doStrings
                    && (fn.access & Opcodes.ACC_STATIC) != 0
                    && "Ljava/lang/String;".equals(fn.desc)
                    && fn.value instanceof String) {
                String s = (String) fn.value;
                if (!s.isEmpty() && s.length() <= 16000) {
                    staticStringFields.add(new StaticFieldInit(fn.name, s));
                    if (!stringIndexMap.containsKey(s)) {
                        stringIndexMap.put(s, stringList.size());
                        stringList.add(s);
                    }
                    fn.value = null;
                }
            }
            if (opts.markSynthetic && !isInterfaceOrAnnotation) {
                fn.access |= Opcodes.ACC_SYNTHETIC;
            }
        }

        // 2. Scan and transform methods
        boolean needsKeyArray = false;
        boolean needsStringPool = !staticStringFields.isEmpty();

        for (MethodNode mn : cn.methods) {
            mn.signature = opts.corruptSignatures ? "[J" : null;
            if (opts.stripDebug) {
                mn.parameters = null;
                mn.localVariables = null;
            }

            boolean isInit = "<init>".equals(mn.name);
            boolean isClinit = "<clinit>".equals(mn.name);
            boolean isAbstractOrNative = (mn.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0;

            if (opts.markSynthetic && !isInterfaceOrAnnotation && !isInit && !isClinit
                    && !PRESERVED_ENTRY_METHODS.contains(mn.name)) {
                mn.access |= Opcodes.ACC_SYNTHETIC;
                if (!isAbstractOrNative && (mn.access & Opcodes.ACC_STATIC) == 0) {
                    mn.access |= Opcodes.ACC_BRIDGE;
                }
            }

            if (isAbstractOrNative || mn.instructions == null || mn.instructions.size() == 0) {
                continue;
            }

            int origInsnCount = mn.instructions.size();
            boolean fullNumbers = doNumbers && origInsnCount < 3500;
            boolean selectiveNumbers = doNumbers && origInsnCount >= 3500 && origInsnCount < 9000;
            boolean methodFlow = doFlow && !isInit && !isClinit && origInsnCount >= 6 && origInsnCount < 4500;

            // 2a. Transform LDC Strings & Number Constants
            AbstractInsnNode insn = mn.instructions.getFirst();
            int numberBudget = fullNumbers ? 600 : (selectiveNumbers ? 180 : 0);
            int numbersDone = 0;

            while (insn != null) {
                AbstractInsnNode next = insn.getNext();

                // String LDC -> GETSTATIC pool; <obfIndex>; AALOAD
                if (doStrings && insn instanceof LdcInsnNode) {
                    LdcInsnNode ldc = (LdcInsnNode) insn;
                    if (ldc.cst instanceof String) {
                        String plain = (String) ldc.cst;
                        if (!plain.isEmpty() && plain.length() <= 16000) {
                            Integer idx = stringIndexMap.get(plain);
                            if (idx == null) {
                                idx = stringList.size();
                                stringIndexMap.put(plain, idx);
                                stringList.add(plain);
                            }
                            InsnList rep = new InsnList();
                            rep.add(new FieldInsnNode(Opcodes.GETSTATIC, cn.name, poolFieldName, "[Ljava/lang/String;"));
                            emitObfuscatedInt(rep, cn.name, keyFieldName, kVals, idx, rng);
                            rep.add(new InsnNode(Opcodes.AALOAD));
                            mn.instructions.insertBefore(insn, rep);
                            mn.instructions.remove(insn);
                            needsStringPool = true;
                            needsKeyArray = true;
                            insn = next;
                            continue;
                        }
                    }
                }

                // Integer & Long constant obfuscation
                if (numbersDone < numberBudget) {
                    Integer intVal = extractObfuscatableInt(insn, fullNumbers);
                    if (intVal != null) {
                        InsnList rep = new InsnList();
                        emitObfuscatedInt(rep, cn.name, keyFieldName, kVals, intVal, rng);
                        mn.instructions.insertBefore(insn, rep);
                        mn.instructions.remove(insn);
                        needsKeyArray = true;
                        numbersDone++;
                        stats.obfuscatedNumbers++;
                        insn = next;
                        continue;
                    }
                    if (insn instanceof LdcInsnNode && ((LdcInsnNode) insn).cst instanceof Long) {
                        long lv = (Long) ((LdcInsnNode) insn).cst;
                        InsnList rep = new InsnList();
                        emitObfuscatedLong(rep, cn.name, keyFieldName, kVals, lv, rng);
                        mn.instructions.insertBefore(insn, rep);
                        mn.instructions.remove(insn);
                        needsKeyArray = true;
                        numbersDone++;
                        stats.obfuscatedNumbers++;
                        insn = next;
                        continue;
                    }
                }

                insn = next;
            }

            // 2b. Control-flow obfuscation (opaque predicates + bogus throws + synthetic try-catch)
            if (methodFlow) {
                int injected = injectControlFlow(mn, cn.name, keyFieldName, kVals, rng);
                if (injected > 0) {
                    needsKeyArray = true;
                    stats.flowTrapsInjected += injected;
                }
            }
        }

        if (needsStringPool) {
            needsKeyArray = true;
        }

        // 3. Emit key field, string pool field, decryptor, key initializer, and hook <clinit>
        if (needsKeyArray) {
            cn.fields.add(new FieldNode(
                Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC,
                keyFieldName,
                "[I",
                opts.corruptSignatures ? "[J" : null,
                null
            ));
            cn.methods.add(buildKeyInitMethod(
                cn.name, keyInitMethodName, keyFieldName, seed0, mul0, add0, opts.corruptSignatures
            ));
        }

        List<String> encryptedChunks = Collections.emptyList();
        if (needsStringPool && !stringList.isEmpty()) {
            stats.encryptedStrings += stringList.size();
            encryptedChunks = encryptStringPool(stringList, kVals, saltA, saltB, rotBits, charBase, posSalt);
            cn.fields.add(new FieldNode(
                Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC,
                poolFieldName,
                "[Ljava/lang/String;",
                opts.corruptSignatures ? "[J" : null,
                null
            ));
            cn.methods.add(buildPoolDecryptorMethod(
                cn.name, decMethodName, keyFieldName, saltA, saltB, rotBits, charBase, posSalt, opts.corruptSignatures
            ));
        }

        if (needsKeyArray || needsStringPool) {
            MethodNode clinit = null;
            for (MethodNode mn : cn.methods) {
                if ("<clinit>".equals(mn.name) && "()V".equals(mn.desc)) {
                    clinit = mn;
                    break;
                }
            }
            boolean createdClinit = false;
            if (clinit == null) {
                clinit = new MethodNode(
                    Opcodes.ACC_STATIC,
                    "<clinit>",
                    "()V",
                    opts.corruptSignatures ? "[J" : null,
                    null
                );
                clinit.instructions.add(new InsnNode(Opcodes.RETURN));
                cn.methods.add(clinit);
                createdClinit = true;
            }

            InsnList bootstrap = new InsnList();
            if (needsKeyArray) {
                bootstrap.add(new MethodInsnNode(Opcodes.INVOKESTATIC, cn.name, keyInitMethodName, "()V", false));
            }
            if (needsStringPool && !stringList.isEmpty()) {
                // Build String[] chunks and invoke decMethod(chunks, count) -> PUTSTATIC pool
                pushIntConst(bootstrap, encryptedChunks.size());
                bootstrap.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/String"));
                for (int i = 0; i < encryptedChunks.size(); i++) {
                    bootstrap.add(new InsnNode(Opcodes.DUP));
                    pushIntConst(bootstrap, i);
                    bootstrap.add(new LdcInsnNode(encryptedChunks.get(i)));
                    bootstrap.add(new InsnNode(Opcodes.AASTORE));
                }
                emitObfuscatedInt(bootstrap, cn.name, keyFieldName, kVals, stringList.size(), rng);
                bootstrap.add(new MethodInsnNode(
                    Opcodes.INVOKESTATIC, cn.name, decMethodName, "([Ljava/lang/String;I)[Ljava/lang/String;", false
                ));
                bootstrap.add(new FieldInsnNode(Opcodes.PUTSTATIC, cn.name, poolFieldName, "[Ljava/lang/String;"));

                for (StaticFieldInit sf : staticStringFields) {
                    int idx = stringIndexMap.get(sf.plain);
                    bootstrap.add(new FieldInsnNode(Opcodes.GETSTATIC, cn.name, poolFieldName, "[Ljava/lang/String;"));
                    emitObfuscatedInt(bootstrap, cn.name, keyFieldName, kVals, idx, rng);
                    bootstrap.add(new InsnNode(Opcodes.AALOAD));
                    bootstrap.add(new FieldInsnNode(Opcodes.PUTSTATIC, cn.name, sf.name, "Ljava/lang/String;"));
                    stats.encryptedStaticFields++;
                }
            }

            clinit.instructions.insert(bootstrap);
            if (createdClinit) {
                clinit.maxStack = 6;
                clinit.maxLocals = 0;
            }
        }

        // 4. Write class bytes with proper frame/max computation
        int cwFlags = needsFrames ? ClassWriter.COMPUTE_FRAMES : ClassWriter.COMPUTE_MAXS;
        ClassWriter cw = new ClassWriter(cwFlags) {
            @Override
            protected String getCommonSuperClass(String type1, String type2) {
                return hierarchy.getCommonSuperClass(type1, type2);
            }
        };
        cn.accept(cw);
        return cw.toByteArray();
    }

    private static Integer extractObfuscatableInt(AbstractInsnNode insn, boolean full) {
        int op = insn.getOpcode();
        if (insn instanceof IntInsnNode) {
            if (op == Opcodes.BIPUSH || op == Opcodes.SIPUSH) {
                return ((IntInsnNode) insn).operand;
            }
        } else if (insn instanceof LdcInsnNode) {
            Object cst = ((LdcInsnNode) insn).cst;
            if (cst instanceof Integer) {
                return (Integer) cst;
            }
        } else if (full) {
            switch (op) {
                case Opcodes.ICONST_M1: return -1;
                case Opcodes.ICONST_2:  return 2;
                case Opcodes.ICONST_3:  return 3;
                case Opcodes.ICONST_4:  return 4;
                case Opcodes.ICONST_5:  return 5;
                default: return null;
            }
        }
        return null;
    }

    /**
     * Emits a non-constant-foldable runtime expression that evaluates to `target` using K[0..7].
     */
    private static void emitObfuscatedInt(
            InsnList out, String owner, String keyField, int[] kVals, int target, SecureRandom rng) {
        int pattern = rng.nextInt(3);
        int a = rng.nextInt(8);
        int b = (a + 1 + rng.nextInt(7)) & 7;
        int ka = kVals[a];
        int kb = kVals[b];

        if (pattern == 0) {
            // (K[a] ^ c1) ^ (K[b] + c2) == target
            int c2 = rng.nextInt();
            int right = kb + c2;
            int c1 = (target ^ right) ^ ka;

            loadKeyElement(out, owner, keyField, a);
            out.add(new LdcInsnNode(c1));
            out.add(new InsnNode(Opcodes.IXOR));
            loadKeyElement(out, owner, keyField, b);
            out.add(new LdcInsnNode(c2));
            out.add(new InsnNode(Opcodes.IADD));
            out.add(new InsnNode(Opcodes.IXOR));
        } else if (pattern == 1) {
            // ((K[a] + c1) ^ c2) - K[b] == target
            int c1 = rng.nextInt();
            int c2 = (target + kb) ^ (ka + c1);

            loadKeyElement(out, owner, keyField, a);
            out.add(new LdcInsnNode(c1));
            out.add(new InsnNode(Opcodes.IADD));
            out.add(new LdcInsnNode(c2));
            out.add(new InsnNode(Opcodes.IXOR));
            loadKeyElement(out, owner, keyField, b);
            out.add(new InsnNode(Opcodes.ISUB));
        } else {
            // (K[a] ^ c1) + (K[b] ^ c2) == target
            int c2 = rng.nextInt();
            int right = kb ^ c2;
            int c1 = (target - right) ^ ka;

            loadKeyElement(out, owner, keyField, a);
            out.add(new LdcInsnNode(c1));
            out.add(new InsnNode(Opcodes.IXOR));
            loadKeyElement(out, owner, keyField, b);
            out.add(new LdcInsnNode(c2));
            out.add(new InsnNode(Opcodes.IXOR));
            out.add(new InsnNode(Opcodes.IADD));
        }
    }

    /**
     * Emits a non-constant-foldable runtime long expression:
     * (((long)K[a] << 32) | ((long)K[b] & 0xFFFFFFFFL)) ^ cLong == target
     */
    private static void emitObfuscatedLong(
            InsnList out, String owner, String keyField, int[] kVals, long target, SecureRandom rng) {
        int a = rng.nextInt(8);
        int b = (a + 1 + rng.nextInt(7)) & 7;
        long keyLong = (((long) kVals[a]) << 32) | (((long) kVals[b]) & 0xFFFFFFFFL);
        long cLong = target ^ keyLong;

        loadKeyElement(out, owner, keyField, a);
        out.add(new InsnNode(Opcodes.I2L));
        out.add(new IntInsnNode(Opcodes.BIPUSH, 32));
        out.add(new InsnNode(Opcodes.LSHL));
        loadKeyElement(out, owner, keyField, b);
        out.add(new InsnNode(Opcodes.I2L));
        out.add(new LdcInsnNode(0xFFFFFFFFL));
        out.add(new InsnNode(Opcodes.LAND));
        out.add(new InsnNode(Opcodes.LOR));
        out.add(new LdcInsnNode(cLong));
        out.add(new InsnNode(Opcodes.LXOR));
    }

    private static void loadKeyElement(InsnList out, String owner, String keyField, int idx) {
        out.add(new FieldInsnNode(Opcodes.GETSTATIC, owner, keyField, "[I"));
        pushIntConst(out, idx);
        out.add(new InsnNode(Opcodes.IALOAD));
    }

    private static void pushIntConst(InsnList out, int v) {
        if (v >= -1 && v <= 5) {
            out.add(new InsnNode(Opcodes.ICONST_0 + v));
        } else if (v >= Byte.MIN_VALUE && v <= Byte.MAX_VALUE) {
            out.add(new IntInsnNode(Opcodes.BIPUSH, v));
        } else if (v >= Short.MIN_VALUE && v <= Short.MAX_VALUE) {
            out.add(new IntInsnNode(Opcodes.SIPUSH, v));
        } else {
            out.add(new LdcInsnNode(v));
        }
    }

    /**
     * Injects verifier-clean control-flow obfuscation into a method:
     *  1. Entry opaque-predicate guard + bogus throw block.
     *  2. Mid-method opaque-predicate indirection before GOTO / conditional jumps.
     *  3. Synthetic try-catch flow trap wrapping the method body with an opaque predicate rethrow.
     */
    private static int injectControlFlow(
            MethodNode mn, String owner, String keyField, int[] kVals, SecureRandom rng) {
        int injected = 0;

        // 1. Entry opaque predicate:
        //    if (((K[a] * (K[a] + 1)) & 1) != 0) { throw null; }
        //    Mathematically ALWAYS false for all 32-bit signed integers!
        LabelNode realEntry = new LabelNode();
        LabelNode bogusTrap = new LabelNode();
        int a = rng.nextInt(8);
        int b = (a + 1 + rng.nextInt(7)) & 7;

        InsnList entryGuard = new InsnList();
        if (rng.nextBoolean()) {
            // Pattern 1: ((K[a] * (K[a] + 1)) & 1) == 0 -> goto realEntry
            loadKeyElement(entryGuard, owner, keyField, a);
            entryGuard.add(new InsnNode(Opcodes.DUP));
            entryGuard.add(new InsnNode(Opcodes.ICONST_1));
            entryGuard.add(new InsnNode(Opcodes.IADD));
            entryGuard.add(new InsnNode(Opcodes.IMUL));
            entryGuard.add(new InsnNode(Opcodes.ICONST_1));
            entryGuard.add(new InsnNode(Opcodes.IAND));
            entryGuard.add(new JumpInsnNode(Opcodes.IFEQ, realEntry));
        } else {
            // Pattern 2: (K[a] ^ K[b]) == (kVals[a] ^ kVals[b]) -> goto realEntry
            loadKeyElement(entryGuard, owner, keyField, a);
            loadKeyElement(entryGuard, owner, keyField, b);
            entryGuard.add(new InsnNode(Opcodes.IXOR));
            entryGuard.add(new LdcInsnNode(kVals[a] ^ kVals[b]));
            entryGuard.add(new JumpInsnNode(Opcodes.IF_ICMPEQ, realEntry));
        }
        entryGuard.add(bogusTrap);
        entryGuard.add(new InsnNode(Opcodes.ACONST_NULL));
        entryGuard.add(new InsnNode(Opcodes.ATHROW));
        entryGuard.add(realEntry);

        mn.instructions.insert(entryGuard);
        injected++;

        // 2. Replace up to 4 GOTO instructions with opaque conditional jump + bogus throw
        List<JumpInsnNode> gotos = new ArrayList<>();
        for (AbstractInsnNode p = realEntry.getNext(); p != null; p = p.getNext()) {
            if (p.getOpcode() == Opcodes.GOTO && p instanceof JumpInsnNode) {
                gotos.add((JumpInsnNode) p);
            }
        }
        int maxGotos = Math.min(gotos.size(), 4);
        for (int i = 0; i < maxGotos; i++) {
            JumpInsnNode gj = gotos.get(i);
            int kaIdx = rng.nextInt(8);
            int kbIdx = (kaIdx + 1 + rng.nextInt(7)) & 7;
            InsnList rep = new InsnList();
            loadKeyElement(rep, owner, keyField, kaIdx);
            loadKeyElement(rep, owner, keyField, kbIdx);
            rep.add(new InsnNode(Opcodes.IXOR));
            rep.add(new LdcInsnNode(kVals[kaIdx] ^ kVals[kbIdx]));
            rep.add(new JumpInsnNode(Opcodes.IF_ICMPEQ, gj.label));
            rep.add(new InsnNode(Opcodes.ACONST_NULL));
            rep.add(new InsnNode(Opcodes.ATHROW));
            mn.instructions.insertBefore(gj, rep);
            mn.instructions.remove(gj);
            injected++;
        }

        // 3. Synthetic try-catch trap on methods that don't already have huge handler tables
        if (mn.tryCatchBlocks.size() < 4) {
            LabelNode tryStart = new LabelNode();
            LabelNode tryEnd = new LabelNode();
            LabelNode catchHandler = new LabelNode();
            LabelNode rethrowLbl = new LabelNode();

            mn.instructions.insert(realEntry, tryStart);
            mn.instructions.add(tryEnd);
            mn.instructions.add(catchHandler);
            // Inside handler (Throwable on stack): opaque predicate check then ATHROW
            int kc = rng.nextInt(8);
            loadKeyElement(mn.instructions, owner, keyField, kc);
            mn.instructions.add(new InsnNode(Opcodes.DUP));
            mn.instructions.add(new InsnNode(Opcodes.ICONST_1));
            mn.instructions.add(new InsnNode(Opcodes.IADD));
            mn.instructions.add(new InsnNode(Opcodes.IMUL));
            mn.instructions.add(new InsnNode(Opcodes.ICONST_1));
            mn.instructions.add(new InsnNode(Opcodes.IAND));
            mn.instructions.add(new JumpInsnNode(Opcodes.IFEQ, rethrowLbl));
            mn.instructions.add(new InsnNode(Opcodes.POP));
            mn.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
            mn.instructions.add(rethrowLbl);
            mn.instructions.add(new InsnNode(Opcodes.ATHROW));

            // Append at the end of tryCatchBlocks so existing catch handlers always take priority
            mn.tryCatchBlocks.add(new TryCatchBlockNode(tryStart, tryEnd, catchHandler, "java/lang/RuntimeException"));
            injected++;
        }

        return injected;
    }

    /**
     * Builds private static synthetic void <keyInitMethodName>():
     *   int[] k = new int[8];
     *   int v = seed0;
     *   for (int i = 0; i < 8; i++) {
     *       v ^= (v << 13);
     *       v ^= (v >>> 17);
     *       v ^= (v << 5);
     *       v = v * mul0 + add0;
     *       k[i] = v;
     *   }
     *   K = k;
     */
    private static MethodNode buildKeyInitMethod(
            String owner,
            String methodName,
            String keyFieldName,
            int seed0,
            int mul0,
            int add0,
            boolean corruptSig) {
        MethodNode mn = new MethodNode(
            Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC,
            methodName,
            "()V",
            corruptSig ? "[J" : null,
            null
        );
        InsnList il = mn.instructions;
        // local 0 = int[] k, local 1 = int v, local 2 = int i
        il.add(new IntInsnNode(Opcodes.BIPUSH, 8));
        il.add(new IntInsnNode(Opcodes.NEWARRAY, Opcodes.T_INT));
        il.add(new VarInsnNode(Opcodes.ASTORE, 0));

        il.add(new LdcInsnNode(seed0));
        il.add(new VarInsnNode(Opcodes.ISTORE, 1));

        il.add(new InsnNode(Opcodes.ICONST_0));
        il.add(new VarInsnNode(Opcodes.ISTORE, 2));

        LabelNode loopStart = new LabelNode();
        LabelNode loopEnd = new LabelNode();
        il.add(loopStart);
        il.add(new VarInsnNode(Opcodes.ILOAD, 2));
        il.add(new IntInsnNode(Opcodes.BIPUSH, 8));
        il.add(new JumpInsnNode(Opcodes.IF_ICMPGE, loopEnd));

        // v ^= (v << 13)
        il.add(new VarInsnNode(Opcodes.ILOAD, 1));
        il.add(new VarInsnNode(Opcodes.ILOAD, 1));
        il.add(new IntInsnNode(Opcodes.BIPUSH, 13));
        il.add(new InsnNode(Opcodes.ISHL));
        il.add(new InsnNode(Opcodes.IXOR));
        il.add(new VarInsnNode(Opcodes.ISTORE, 1));

        // v ^= (v >>> 17)
        il.add(new VarInsnNode(Opcodes.ILOAD, 1));
        il.add(new VarInsnNode(Opcodes.ILOAD, 1));
        il.add(new IntInsnNode(Opcodes.BIPUSH, 17));
        il.add(new InsnNode(Opcodes.IUSHR));
        il.add(new InsnNode(Opcodes.IXOR));
        il.add(new VarInsnNode(Opcodes.ISTORE, 1));

        // v ^= (v << 5)
        il.add(new VarInsnNode(Opcodes.ILOAD, 1));
        il.add(new VarInsnNode(Opcodes.ILOAD, 1));
        il.add(new InsnNode(Opcodes.ICONST_5));
        il.add(new InsnNode(Opcodes.ISHL));
        il.add(new InsnNode(Opcodes.IXOR));
        il.add(new VarInsnNode(Opcodes.ISTORE, 1));

        // v = v * mul0 + add0
        il.add(new VarInsnNode(Opcodes.ILOAD, 1));
        il.add(new LdcInsnNode(mul0));
        il.add(new InsnNode(Opcodes.IMUL));
        il.add(new LdcInsnNode(add0));
        il.add(new InsnNode(Opcodes.IADD));
        il.add(new VarInsnNode(Opcodes.ISTORE, 1));

        // k[i] = v
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new VarInsnNode(Opcodes.ILOAD, 2));
        il.add(new VarInsnNode(Opcodes.ILOAD, 1));
        il.add(new InsnNode(Opcodes.IASTORE));

        il.add(new IincInsnNode(2, 1));
        il.add(new JumpInsnNode(Opcodes.GOTO, loopStart));

        il.add(loopEnd);
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new FieldInsnNode(Opcodes.PUTSTATIC, owner, keyFieldName, "[I"));
        il.add(new InsnNode(Opcodes.RETURN));
        return mn;
    }

    /**
     * Builds private static synthetic String[] <decMethodName>(String[] chunks, int count):
     * Decrypts the chained ARX/XorShift/CBC byte stream from chunks into String[count].
     * 100% CLDC 1.1 & Java 17 compatible (only uses String.length, String.charAt, new String(char[])).
     */
    private static MethodNode buildPoolDecryptorMethod(
            String owner,
            String methodName,
            String keyFieldName,
            int saltA,
            int saltB,
            int rotBits,
            int charBase,
            int posSalt,
            boolean corruptSig) {
        MethodNode mn = new MethodNode(
            Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC,
            methodName,
            "([Ljava/lang/String;I)[Ljava/lang/String;",
            corruptSig ? "[J" : null,
            null
        );
        InsnList il = mn.instructions;

        // Locals:
        //  0: String[] chunks
        //  1: int count
        //  2: int totalLen
        //  3: int ci (chunk index)
        //  4: byte[] plain
        //  5: int state
        //  6: int pos (global byte index)
        //  7: String curChunk
        //  8: int j (char index in curChunk)
        //  9: int enc
        // 10: int r
        // 11: int p (decrypted byte)
        // 12: String[] out
        // 13: int sLen / char[] buf (reused as needed: 13=outIdx, 14=byteOff, 15=sLen, 16=char[] buf, 17=kIdx)

        // totalLen = 0; for (ci = 0; ci < chunks.length; ci++) totalLen += chunks[ci].length();
        il.add(new InsnNode(Opcodes.ICONST_0));
        il.add(new VarInsnNode(Opcodes.ISTORE, 2));
        il.add(new InsnNode(Opcodes.ICONST_0));
        il.add(new VarInsnNode(Opcodes.ISTORE, 3));

        LabelNode lenLoop = new LabelNode();
        LabelNode lenDone = new LabelNode();
        il.add(lenLoop);
        il.add(new VarInsnNode(Opcodes.ILOAD, 3));
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new InsnNode(Opcodes.ARRAYLENGTH));
        il.add(new JumpInsnNode(Opcodes.IF_ICMPGE, lenDone));
        il.add(new VarInsnNode(Opcodes.ILOAD, 2));
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new VarInsnNode(Opcodes.ILOAD, 3));
        il.add(new InsnNode(Opcodes.AALOAD));
        il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/String", "length", "()I", false));
        il.add(new InsnNode(Opcodes.IADD));
        il.add(new VarInsnNode(Opcodes.ISTORE, 2));
        il.add(new IincInsnNode(3, 1));
        il.add(new JumpInsnNode(Opcodes.GOTO, lenLoop));

        il.add(lenDone);
        // byte[] plain = new byte[totalLen];
        il.add(new VarInsnNode(Opcodes.ILOAD, 2));
        il.add(new IntInsnNode(Opcodes.NEWARRAY, Opcodes.T_BYTE));
        il.add(new VarInsnNode(Opcodes.ASTORE, 4));

        // int state = (K[0] ^ (K[1] * 0x9E3779B9)) + K[2];
        loadKeyElement(il, owner, keyFieldName, 0);
        loadKeyElement(il, owner, keyFieldName, 1);
        il.add(new LdcInsnNode(0x9E3779B9));
        il.add(new InsnNode(Opcodes.IMUL));
        il.add(new InsnNode(Opcodes.IXOR));
        loadKeyElement(il, owner, keyFieldName, 2);
        il.add(new InsnNode(Opcodes.IADD));
        il.add(new VarInsnNode(Opcodes.ISTORE, 5));

        // int pos = 0;
        il.add(new InsnNode(Opcodes.ICONST_0));
        il.add(new VarInsnNode(Opcodes.ISTORE, 6));
        // for (ci = 0; ci < chunks.length; ci++)
        il.add(new InsnNode(Opcodes.ICONST_0));
        il.add(new VarInsnNode(Opcodes.ISTORE, 3));

        LabelNode outerLoop = new LabelNode();
        LabelNode outerDone = new LabelNode();
        il.add(outerLoop);
        il.add(new VarInsnNode(Opcodes.ILOAD, 3));
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new InsnNode(Opcodes.ARRAYLENGTH));
        il.add(new JumpInsnNode(Opcodes.IF_ICMPGE, outerDone));

        // curChunk = chunks[ci]; j = 0;
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new VarInsnNode(Opcodes.ILOAD, 3));
        il.add(new InsnNode(Opcodes.AALOAD));
        il.add(new VarInsnNode(Opcodes.ASTORE, 7));
        il.add(new InsnNode(Opcodes.ICONST_0));
        il.add(new VarInsnNode(Opcodes.ISTORE, 8));

        LabelNode innerLoop = new LabelNode();
        LabelNode innerDone = new LabelNode();
        il.add(innerLoop);
        il.add(new VarInsnNode(Opcodes.ILOAD, 8));
        il.add(new VarInsnNode(Opcodes.ALOAD, 7));
        il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/String", "length", "()I", false));
        il.add(new JumpInsnNode(Opcodes.IF_ICMPGE, innerDone));

        // state ^= (state << 13); state ^= (state >>> 17); state ^= (state << 5);
        il.add(new VarInsnNode(Opcodes.ILOAD, 5));
        il.add(new VarInsnNode(Opcodes.ILOAD, 5));
        il.add(new IntInsnNode(Opcodes.BIPUSH, 13));
        il.add(new InsnNode(Opcodes.ISHL));
        il.add(new InsnNode(Opcodes.IXOR));
        il.add(new VarInsnNode(Opcodes.ISTORE, 5));

        il.add(new VarInsnNode(Opcodes.ILOAD, 5));
        il.add(new VarInsnNode(Opcodes.ILOAD, 5));
        il.add(new IntInsnNode(Opcodes.BIPUSH, 17));
        il.add(new InsnNode(Opcodes.IUSHR));
        il.add(new InsnNode(Opcodes.IXOR));
        il.add(new VarInsnNode(Opcodes.ISTORE, 5));

        il.add(new VarInsnNode(Opcodes.ILOAD, 5));
        il.add(new VarInsnNode(Opcodes.ILOAD, 5));
        il.add(new InsnNode(Opcodes.ICONST_5));
        il.add(new InsnNode(Opcodes.ISHL));
        il.add(new InsnNode(Opcodes.IXOR));
        il.add(new VarInsnNode(Opcodes.ISTORE, 5));

        // enc = ((curChunk.charAt(j) - charBase) - pos * posSalt) & 0xFF
        il.add(new VarInsnNode(Opcodes.ALOAD, 7));
        il.add(new VarInsnNode(Opcodes.ILOAD, 8));
        il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/String", "charAt", "(I)C", false));
        pushIntConst(il, charBase);
        il.add(new InsnNode(Opcodes.ISUB));
        il.add(new VarInsnNode(Opcodes.ILOAD, 6));
        pushIntConst(il, posSalt);
        il.add(new InsnNode(Opcodes.IMUL));
        il.add(new InsnNode(Opcodes.ISUB));
        il.add(new IntInsnNode(Opcodes.SIPUSH, 0xFF));
        il.add(new InsnNode(Opcodes.IAND));
        il.add(new VarInsnNode(Opcodes.ISTORE, 9));

        // r = (enc - ((state >>> 8) & 0xFF)) & 0xFF
        il.add(new VarInsnNode(Opcodes.ILOAD, 9));
        il.add(new VarInsnNode(Opcodes.ILOAD, 5));
        il.add(new IntInsnNode(Opcodes.BIPUSH, 8));
        il.add(new InsnNode(Opcodes.IUSHR));
        il.add(new IntInsnNode(Opcodes.SIPUSH, 0xFF));
        il.add(new InsnNode(Opcodes.IAND));
        il.add(new InsnNode(Opcodes.ISUB));
        il.add(new IntInsnNode(Opcodes.SIPUSH, 0xFF));
        il.add(new InsnNode(Opcodes.IAND));
        il.add(new VarInsnNode(Opcodes.ISTORE, 10));

        // x = ((r >>> rotBits) | (r << (8 - rotBits))) & 0xFF
        // p = (x ^ ((state + pos * saltA + saltB) & 0xFF)) & 0xFF
        il.add(new VarInsnNode(Opcodes.ILOAD, 10));
        pushIntConst(il, rotBits);
        il.add(new InsnNode(Opcodes.IUSHR));
        il.add(new VarInsnNode(Opcodes.ILOAD, 10));
        pushIntConst(il, 8 - rotBits);
        il.add(new InsnNode(Opcodes.ISHL));
        il.add(new InsnNode(Opcodes.IOR));
        il.add(new IntInsnNode(Opcodes.SIPUSH, 0xFF));
        il.add(new InsnNode(Opcodes.IAND));

        il.add(new VarInsnNode(Opcodes.ILOAD, 5));
        il.add(new VarInsnNode(Opcodes.ILOAD, 6));
        il.add(new LdcInsnNode(saltA));
        il.add(new InsnNode(Opcodes.IMUL));
        il.add(new InsnNode(Opcodes.IADD));
        il.add(new LdcInsnNode(saltB));
        il.add(new InsnNode(Opcodes.IADD));
        il.add(new IntInsnNode(Opcodes.SIPUSH, 0xFF));
        il.add(new InsnNode(Opcodes.IAND));
        il.add(new InsnNode(Opcodes.IXOR));
        il.add(new IntInsnNode(Opcodes.SIPUSH, 0xFF));
        il.add(new InsnNode(Opcodes.IAND));
        il.add(new VarInsnNode(Opcodes.ISTORE, 11));

        // plain[pos] = (byte) p;
        il.add(new VarInsnNode(Opcodes.ALOAD, 4));
        il.add(new VarInsnNode(Opcodes.ILOAD, 6));
        il.add(new VarInsnNode(Opcodes.ILOAD, 11));
        il.add(new InsnNode(Opcodes.I2B));
        il.add(new InsnNode(Opcodes.BASTORE));

        // state = (state * 0x45D9F3B) ^ (enc << 16) ^ (p << 8) ^ K[3];
        il.add(new VarInsnNode(Opcodes.ILOAD, 5));
        il.add(new LdcInsnNode(0x45D9F3B));
        il.add(new InsnNode(Opcodes.IMUL));
        il.add(new VarInsnNode(Opcodes.ILOAD, 9));
        il.add(new IntInsnNode(Opcodes.BIPUSH, 16));
        il.add(new InsnNode(Opcodes.ISHL));
        il.add(new InsnNode(Opcodes.IXOR));
        il.add(new VarInsnNode(Opcodes.ILOAD, 11));
        il.add(new IntInsnNode(Opcodes.BIPUSH, 8));
        il.add(new InsnNode(Opcodes.ISHL));
        il.add(new InsnNode(Opcodes.IXOR));
        loadKeyElement(il, owner, keyFieldName, 3);
        il.add(new InsnNode(Opcodes.IXOR));
        il.add(new VarInsnNode(Opcodes.ISTORE, 5));

        il.add(new IincInsnNode(6, 1)); // pos++
        il.add(new IincInsnNode(8, 1)); // j++
        il.add(new JumpInsnNode(Opcodes.GOTO, innerLoop));

        il.add(innerDone);
        il.add(new IincInsnNode(3, 1)); // ci++
        il.add(new JumpInsnNode(Opcodes.GOTO, outerLoop));

        il.add(outerDone);
        // Unpack byte[] plain into String[] out = new String[count]
        il.add(new VarInsnNode(Opcodes.ILOAD, 1));
        il.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/String"));
        il.add(new VarInsnNode(Opcodes.ASTORE, 12));

        il.add(new InsnNode(Opcodes.ICONST_0));
        il.add(new VarInsnNode(Opcodes.ISTORE, 13)); // outIdx = 0
        il.add(new InsnNode(Opcodes.ICONST_0));
        il.add(new VarInsnNode(Opcodes.ISTORE, 14)); // byteOff = 0

        LabelNode unpackLoop = new LabelNode();
        LabelNode unpackDone = new LabelNode();
        il.add(unpackLoop);
        il.add(new VarInsnNode(Opcodes.ILOAD, 13));
        il.add(new VarInsnNode(Opcodes.ILOAD, 1));
        il.add(new JumpInsnNode(Opcodes.IF_ICMPGE, unpackDone));

        // sLen = ((plain[byteOff] & 0xFF) << 8) | (plain[byteOff + 1] & 0xFF); byteOff += 2;
        il.add(new VarInsnNode(Opcodes.ALOAD, 4));
        il.add(new VarInsnNode(Opcodes.ILOAD, 14));
        il.add(new InsnNode(Opcodes.BALOAD));
        il.add(new IntInsnNode(Opcodes.SIPUSH, 0xFF));
        il.add(new InsnNode(Opcodes.IAND));
        il.add(new IntInsnNode(Opcodes.BIPUSH, 8));
        il.add(new InsnNode(Opcodes.ISHL));
        il.add(new VarInsnNode(Opcodes.ALOAD, 4));
        il.add(new VarInsnNode(Opcodes.ILOAD, 14));
        il.add(new InsnNode(Opcodes.ICONST_1));
        il.add(new InsnNode(Opcodes.IADD));
        il.add(new InsnNode(Opcodes.BALOAD));
        il.add(new IntInsnNode(Opcodes.SIPUSH, 0xFF));
        il.add(new InsnNode(Opcodes.IAND));
        il.add(new InsnNode(Opcodes.IOR));
        il.add(new VarInsnNode(Opcodes.ISTORE, 15));
        il.add(new IincInsnNode(14, 2));

        // char[] buf = new char[sLen];
        il.add(new VarInsnNode(Opcodes.ILOAD, 15));
        il.add(new IntInsnNode(Opcodes.NEWARRAY, Opcodes.T_CHAR));
        il.add(new VarInsnNode(Opcodes.ASTORE, 16));

        // for (kIdx = 0; kIdx < sLen; kIdx++)
        il.add(new InsnNode(Opcodes.ICONST_0));
        il.add(new VarInsnNode(Opcodes.ISTORE, 17));
        LabelNode charLoop = new LabelNode();
        LabelNode charDone = new LabelNode();
        il.add(charLoop);
        il.add(new VarInsnNode(Opcodes.ILOAD, 17));
        il.add(new VarInsnNode(Opcodes.ILOAD, 15));
        il.add(new JumpInsnNode(Opcodes.IF_ICMPGE, charDone));

        // buf[kIdx] = (char) (((plain[byteOff] & 0xFF) << 8) | (plain[byteOff + 1] & 0xFF));
        il.add(new VarInsnNode(Opcodes.ALOAD, 16));
        il.add(new VarInsnNode(Opcodes.ILOAD, 17));
        il.add(new VarInsnNode(Opcodes.ALOAD, 4));
        il.add(new VarInsnNode(Opcodes.ILOAD, 14));
        il.add(new InsnNode(Opcodes.BALOAD));
        il.add(new IntInsnNode(Opcodes.SIPUSH, 0xFF));
        il.add(new InsnNode(Opcodes.IAND));
        il.add(new IntInsnNode(Opcodes.BIPUSH, 8));
        il.add(new InsnNode(Opcodes.ISHL));
        il.add(new VarInsnNode(Opcodes.ALOAD, 4));
        il.add(new VarInsnNode(Opcodes.ILOAD, 14));
        il.add(new InsnNode(Opcodes.ICONST_1));
        il.add(new InsnNode(Opcodes.IADD));
        il.add(new InsnNode(Opcodes.BALOAD));
        il.add(new IntInsnNode(Opcodes.SIPUSH, 0xFF));
        il.add(new InsnNode(Opcodes.IAND));
        il.add(new InsnNode(Opcodes.IOR));
        il.add(new InsnNode(Opcodes.I2C));
        il.add(new InsnNode(Opcodes.CASTORE));
        il.add(new IincInsnNode(14, 2));
        il.add(new IincInsnNode(17, 1));
        il.add(new JumpInsnNode(Opcodes.GOTO, charLoop));

        il.add(charDone);
        // out[outIdx] = new String(buf);
        il.add(new VarInsnNode(Opcodes.ALOAD, 12));
        il.add(new VarInsnNode(Opcodes.ILOAD, 13));
        il.add(new TypeInsnNode(Opcodes.NEW, "java/lang/String"));
        il.add(new InsnNode(Opcodes.DUP));
        il.add(new VarInsnNode(Opcodes.ALOAD, 16));
        il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/String", "<init>", "([C)V", false));
        il.add(new InsnNode(Opcodes.AASTORE));

        il.add(new IincInsnNode(13, 1));
        il.add(new JumpInsnNode(Opcodes.GOTO, unpackLoop));

        il.add(unpackDone);
        il.add(new VarInsnNode(Opcodes.ALOAD, 12));
        il.add(new InsnNode(Opcodes.ARETURN));
        return mn;
    }
}
