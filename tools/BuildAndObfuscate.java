package tools;

import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.SecureRandom;
import java.util.*;
import java.util.zip.*;
import javax.tools.*;

public class BuildAndObfuscate {
    private static final String CHARS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";
    private static final Set<String> CLASS_OUTPUT_TOP_DIRS = new HashSet<>(Arrays.asList("game"));

    public static void main(String[] args) {
        try {
            long start = System.currentTimeMillis();
            System.out.println("==================================================");
            System.out.println("     Building & Obfuscating Army2Promax (ModByNguyenVanBang)");
            System.out.println("==================================================");

            File rootDir = new File(".").getCanonicalFile();
            File srcDir = new File(rootDir, "src");
            File resourcesDir = new File(rootDir, "resources");
            File libDir = new File(rootDir, "lib");
            File buildDir = new File(rootDir, "build");
            // Thu muc trung gian (raw/obf/mapping) nam trong build/, san pham cuoi vao 1 folder duy nhat.
            File distDir = new File(buildDir, "j2me");
            File releaseDir = new File(rootDir, "Army2Promax_Release");
            File toolsDir = new File(rootDir, "tools");

            buildDir.mkdirs();
            distDir.mkdirs();
            toolsDir.mkdirs();

            // 1. Ensure strong homoglyph dictionaries for ProGuard
            ensureDictionaries(toolsDir);

            // 2. Scan source files
            System.out.println("\n[1/5] Scanning source files...");
            List<File> javaFiles = new ArrayList<>();
            Files.walkFileTree(srcDir.toPath(), new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (file.toString().endsWith(".java")) {
                        javaFiles.add(file.toFile());
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
            System.out.println("Found " + javaFiles.size() + " Java source files.");

            // 3. Compile sources
            System.out.println("\n[2/5] Compiling Java sources with J2ME CLDC/MIDP libraries...");
            String classPath = String.join(File.pathSeparator,
                new File(libDir, "cldc_1.1.jar").getAbsolutePath(),
                new File(libDir, "midp_2.1.jar").getAbsolutePath(),
                new File(libDir, "jsr082_1.1.jar").getAbsolutePath(),
                new File(libDir, "jsr205_2.0.jar").getAbsolutePath(),
                new File(libDir, "jsr280_1.0.jar").getAbsolutePath()
            );

            JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
            if (compiler == null) {
                throw new RuntimeException("JDK JavaCompiler not found. Please run with a JDK.");
            }

            StandardJavaFileManager fileManager = compiler.getStandardFileManager(null, null, java.nio.charset.StandardCharsets.UTF_8);
            Iterable<? extends JavaFileObject> compilationUnits = fileManager.getJavaFileObjectsFromFiles(javaFiles);
            List<String> options = Arrays.asList(
                "-encoding", "UTF-8",
                "-d", buildDir.getAbsolutePath(),
                "-cp", classPath,
                "-source", "1.8",
                "-target", "1.8",
                "-nowarn"
            );

            JavaCompiler.CompilationTask task = compiler.getTask(null, fileManager, null, options, null, compilationUnits);
            boolean success = task.call();
            fileManager.close();

            if (!success) {
                throw new RuntimeException("Compilation failed!");
            }
            System.out.println("Compilation successful!");

            // Synchronize compiled classes to out/production/Army2Promax
            File outProd = new File(rootDir, "out/production/Army2Promax");
            if (outProd.exists()) {
                copyDirectory(buildDir, outProd);
                System.out.println("Synchronized classes to " + outProd.getAbsolutePath());
            }

            // 4. Create raw un-obfuscated jar
            System.out.println("\n[3/5] Packaging raw JAR with resources...");
            File rawJar = new File(distDir, "Army2Promax_raw.jar");
            packageJar(buildDir, resourcesDir, rawJar);
            System.out.println("Created: " + rawJar.getAbsolutePath() + " (" + rawJar.length() + " bytes)");

            // 5. Run ProGuard
            System.out.println("\n[4/5] Running ProGuard Obfuscation...");
            File proguardPro = new File(toolsDir, "proguard.pro");
            File obfJar = new File(distDir, "Army2Promax_obf.jar");
            if (obfJar.exists()) obfJar.delete();

            // Run ProGuard via ProcessBuilder to prevent System.exit() from killing the build
            String javaExe = ProcessHandle.current().info().command().orElse("java");
            ProcessBuilder pb = new ProcessBuilder(
                javaExe,
                "-jar", new File(toolsDir, "proguard.jar").getAbsolutePath(),
                "@tools/proguard.pro"
            );
            pb.directory(rootDir);
            pb.inheritIO();
            Process p = pb.start();
            int exitCode = p.waitFor();
            if (exitCode != 0) {
                throw new RuntimeException("ProGuard exited with code " + exitCode);
            }

            if (!obfJar.exists()) {
                throw new RuntimeException("ProGuard output jar was not generated!");
            }
            System.out.println("ProGuard obfuscation finished: " + obfJar.length() + " bytes");

            // 6. Post-process anti-decompilation and manifest
            System.out.println("\n[5/5] Injecting anti-decompilation protection & updating metadata...");
            releaseDir.mkdirs();
            File finalJar = new File(releaseDir, "Army2Promax.jar");
            PostProcessor.process(obfJar, finalJar);

            long elapsed = System.currentTimeMillis() - start;
            System.out.println("\n==================================================");
            System.out.println("BUILD & OBFUSCATION COMPLETED SUCCESSFULLY in " + (elapsed / 1000.0) + "s!");
            System.out.println("  -> " + finalJar.getAbsolutePath() + " (" + finalJar.length() + " bytes)");
            System.out.println("  -> " + releaseDir.getAbsolutePath());
            System.out.println("==================================================");

        } catch (Exception e) {
            System.err.println("\n[ERROR] Build failed: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void ensureDictionaries(File toolsDir) throws IOException {
        File classDict = new File(toolsDir, "class_dict.txt");
        boolean regenClass = !classDict.exists() || classDict.length() == 0;
        if (!regenClass) {
            List<String> existing = Files.readAllLines(classDict.toPath());
            if (existing.size() < 1200 || existing.get(0).startsWith("ModByNguyenVanBang_")) {
                regenClass = true;
            }
        }
        if (regenClass) {
            System.out.println("Generating hardened case-safe homoglyph class dictionary...");
            SecureRandom rnd = new SecureRandom();
            String firstChars = "IlO";
            String bodyChars = "Il1O0_";
            Set<String> names = new LinkedHashSet<>();
            Set<String> lowerSeen = new HashSet<>();
            while (names.size() < 1800) {
                int len = 18 + rnd.nextInt(10);
                StringBuilder sb = new StringBuilder(len);
                sb.append(firstChars.charAt(rnd.nextInt(firstChars.length())));
                for (int i = 1; i < len; i++) {
                    sb.append(bodyChars.charAt(rnd.nextInt(bodyChars.length())));
                }
                String cand = sb.toString();
                String low = cand.toLowerCase(Locale.ROOT);
                if (lowerSeen.add(low)) {
                    names.add(cand);
                }
            }
            Files.write(classDict.toPath(), names);
        }

        File memberDict = new File(toolsDir, "member_dict.txt");
        boolean regenMember = !memberDict.exists() || memberDict.length() == 0;
        if (!regenMember) {
            List<String> existing = Files.readAllLines(memberDict.toPath());
            if (existing.size() < 1200) {
                regenMember = true;
            }
        }
        if (regenMember) {
            System.out.println("Generating hardened homoglyph member dictionary...");
            SecureRandom rnd = new SecureRandom();
            String mChars = "Il";
            Set<String> names = new LinkedHashSet<>();
            while (names.size() < 2000) {
                int len = 18 + rnd.nextInt(14);
                StringBuilder sb = new StringBuilder(len);
                for (int i = 0; i < len; i++) {
                    sb.append(mChars.charAt(rnd.nextInt(mChars.length())));
                }
                names.add(sb.toString());
            }
            Files.write(memberDict.toPath(), names);
        }
    }

    private static void packageJar(File classesDir, File resourcesDir, File outJar) throws IOException {
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(outJar))) {
            zos.setLevel(Deflater.BEST_COMPRESSION);
            // First add MANIFEST.MF
            File manifestFile = new File(resourcesDir, "META-INF/MANIFEST.MF");
            if (manifestFile.exists()) {
                ZipEntry me = new ZipEntry("META-INF/MANIFEST.MF");
                zos.putNextEntry(me);
                Files.copy(manifestFile.toPath(), zos);
                zos.closeEntry();
            }

            // Add resources (except META-INF/MANIFEST.MF)
            addDirectoryToZip(resourcesDir, resourcesDir, zos, true);

            // Add compiled classes
            addDirectoryToZip(classesDir, classesDir, zos, false);
        }
    }

    private static void addDirectoryToZip(File baseDir, File currentDir, ZipOutputStream zos, boolean isResource) throws IOException {
        File[] files = currentDir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isDirectory()) {
                if (isResource || !currentDir.equals(baseDir) || CLASS_OUTPUT_TOP_DIRS.contains(f.getName())) addDirectoryToZip(baseDir, f, zos, isResource);
            } else {
                if (!isResource && currentDir.equals(baseDir)) {
                    continue;
                }
                String relPath = baseDir.toPath().relativize(f.toPath()).toString().replace('\\', '/');
                if (isResource && (relPath.equals("META-INF/MANIFEST.MF")
                        || relPath.equals("agent.txt")
                        || relPath.equals("provider.txt"))) {
                    continue; // manifest da ghi dau tien; agent.txt & provider.txt da ma hoa trong r.dat
                }
                ZipEntry entry = new ZipEntry(relPath);
                zos.putNextEntry(entry);
                Files.copy(f.toPath(), zos);
                zos.closeEntry();
            }
        }
    }

    private static void copyDirectory(File src, File dest) throws IOException {
        if (!dest.exists()) {
            dest.mkdirs();
        }
        File[] files = src.listFiles();
        if (files == null) return;
        for (File f : files) {
            File target = new File(dest, f.getName());
            if (f.isDirectory()) {
                copyDirectory(f, target);
            } else {
                try {
                    Files.copy(f.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException ex) {
                    System.out.println("[Warning] Khong the ghi de " + target.getName() + " (dang bi khoa boi tien trinh khac)");
                }
            }
        }
    }
}
