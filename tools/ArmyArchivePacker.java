import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;

/**
 * Cong cu dong goi & kiem chung archive tai nguyen ma hoa cho Army (r_v1.dat / r.dat).
 * Chay tren Windows CLI:
 *   java ArmyArchivePacker pack <inputDir> <outputFile> [--verify]
 *   java ArmyArchivePacker verify <archiveFile> <originalDir>
 */
public final class ArmyArchivePacker {

    public static final int ARCHIVE_MAGIC = 0x41524D59; // "ARMY"
    public static final int ARCHIVE_VERSION = 1;
    public static final int HEADER_SIZE = 20;
    public static final int ENTRY_SIZE = 20;
    public static final int LCG_A = 1664525;
    public static final int LCG_C = 1013904223;
    public static final int LCG_B = 47;

    private static final class Entry {
        String normPath;
        long pathHash;
        byte[] plainBytes;
        int offset;
        int entrySeed;
    }

    public static int headerKeyByte(int pos) {
        return ((0xA5 ^ (pos * 0x29)) + (pos * pos * 7)) & 0xFF;
    }

    public static int avalanche32(int x) {
        x ^= (x >>> 16);
        x *= 0x85ebca6b;
        x ^= (x >>> 13);
        x *= 0xc2b2ae35;
        x ^= (x >>> 16);
        return x;
    }

    public static int fnv1a32(byte[] data, int off, int len) {
        int h = 0x811c9dc5;
        for (int i = off; i < off + len; i++) {
            h ^= (data[i] & 0xFF);
            h *= 0x01000193;
        }
        return h;
    }

    public static long fnv1a64(byte[] data) {
        long h = 0xcbf29ce484222325L;
        for (byte b : data) {
            h ^= (b & 0xFFL);
            h *= 0x100000001b3L;
        }
        return h;
    }

    public static String normalizePath(String raw) {
        if (raw == null || raw.isEmpty()) return null;
        String s = raw.replace('\\', '/').replaceAll("/+", "/").toLowerCase(Locale.ROOT);
        if (!s.startsWith("/")) s = "/" + s;
        if (s.contains("/../") || s.endsWith("/..") || s.equals("..") || s.indexOf('\0') >= 0) return null;
        return s;
    }

    public static int deriveIndexSeed(int magic, int ver, int count, int idxLen) {
        return avalanche32(magic ^ (ver * 0x9E3779B9) ^ (count * 0x85EBCA6B) ^ idxLen);
    }

    public static int deriveEntrySeed(long pathHash, int entrySeed, int ver, int seedMaterial) {
        int folded = (int) (pathHash ^ (pathHash >>> 32));
        return avalanche32(folded ^ entrySeed ^ (ver * 0x27D4EB2D) ^ seedMaterial);
    }

    public static void applyLcgXor(byte[] buf, int off, int len, int seed) {
        int state = seed;
        for (int i = 0; i < len; i++) {
            state = state * LCG_A + LCG_C;
            int keyByte = ((state >>> 16) ^ (state >>> 13) ^ (i * LCG_B)) & 0xFF;
            buf[off + i] = (byte) ((buf[off + i] & 0xFF) ^ keyByte);
        }
    }

    public static byte[] packMap(Map<String, byte[]> resources, int seedMaterial) throws IOException {
        List<Entry> entries = new ArrayList<>();
        Map<Long, String> hashSeen = new HashMap<>();
        int emptyCount = 0;
        long totalPlain = 0L;

        for (Map.Entry<String, byte[]> kv : resources.entrySet()) {
            String norm = normalizePath(kv.getKey());
            if (norm == null) {
                throw new IllegalArgumentException("Invalid resource path: " + kv.getKey());
            }
            long ph = fnv1a64(norm.getBytes(StandardCharsets.UTF_8));
            if (hashSeen.containsKey(ph)) {
                throw new IllegalArgumentException("Duplicate pathHash for '" + norm + "' and '" + hashSeen.get(ph) + "'");
            }
            hashSeen.put(ph, norm);

            byte[] data = kv.getValue() == null ? new byte[0] : kv.getValue();
            if (data.length == 0) emptyCount++;
            totalPlain += data.length;

            Entry e = new Entry();
            e.normPath = norm;
            e.pathHash = ph;
            e.plainBytes = data;
            e.entrySeed = avalanche32((int) (ph ^ (ph >>> 32)) ^ (data.length * 0x45d9f3b) ^ seedMaterial);
            entries.add(e);
        }

        // Sap xep tang dan theo signed long pathHash de binary search chinh xac
        entries.sort(Comparator.comparingLong(e -> e.pathHash));

        int count = entries.size();
        int idxLen = 4 + count * ENTRY_SIZE;
        int curOff = 0;
        for (Entry e : entries) {
            e.offset = curOff;
            curOff += e.plainBytes.length;
        }

        byte[] idxBuf = new byte[idxLen];
        writeIntBE(idxBuf, 0, seedMaterial);
        for (int i = 0; i < count; i++) {
            Entry e = entries.get(i);
            int p = 4 + i * ENTRY_SIZE;
            writeLongBE(idxBuf, p, e.pathHash);
            writeIntBE(idxBuf, p + 8, e.offset);
            writeIntBE(idxBuf, p + 12, e.plainBytes.length);
            writeIntBE(idxBuf, p + 16, e.entrySeed);
        }
        int idxSeed = deriveIndexSeed(ARCHIVE_MAGIC, ARCHIVE_VERSION, count, idxLen);
        applyLcgXor(idxBuf, 0, idxLen, idxSeed);

        byte[] body = new byte[idxLen + curOff];
        System.arraycopy(idxBuf, 0, body, 0, idxLen);
        for (Entry e : entries) {
            if (e.plainBytes.length > 0) {
                System.arraycopy(e.plainBytes, 0, body, idxLen + e.offset, e.plainBytes.length);
                int es = deriveEntrySeed(e.pathHash, e.entrySeed, ARCHIVE_VERSION, seedMaterial);
                applyLcgXor(body, idxLen + e.offset, e.plainBytes.length, es);
            }
        }

        int checksum = fnv1a32(body, 0, body.length);
        byte[] hdr = new byte[HEADER_SIZE];
        writeIntBE(hdr, 0, ARCHIVE_MAGIC);
        writeIntBE(hdr, 4, ARCHIVE_VERSION);
        writeIntBE(hdr, 8, count);
        writeIntBE(hdr, 12, idxLen);
        writeIntBE(hdr, 16, checksum);
        for (int i = 0; i < HEADER_SIZE; i++) {
            hdr[i] = (byte) ((hdr[i] & 0xFF) ^ headerKeyByte(i));
        }

        byte[] out = new byte[HEADER_SIZE + body.length];
        System.arraycopy(hdr, 0, out, 0, HEADER_SIZE);
        System.arraycopy(body, 0, out, HEADER_SIZE, body.length);

        System.out.println("[ArmyArchivePacker] Packed files=" + count
                + ", emptyFiles=" + emptyCount
                + ", plainBytes=" + totalPlain
                + ", archiveBytes=" + out.length
                + ", checksum=0x" + String.format("%08X", checksum));
        return out;
    }

    public static Map<String, byte[]> readDirResources(Path inputDir) throws IOException {
        Map<String, byte[]> map = new LinkedHashMap<>();
        List<Path> files = new ArrayList<>();
        try (var stream = Files.walk(inputDir)) {
            stream.filter(Files::isRegularFile).forEach(files::add);
        }
        files.sort(Comparator.comparing(Path::toString));
        for (Path p : files) {
            String rel = inputDir.relativize(p).toString().replace('\\', '/');
            if (rel.equalsIgnoreCase("r.dat") || rel.toLowerCase(Locale.ROOT).startsWith("meta-inf/")) {
                continue;
            }
            map.put("/" + rel, Files.readAllBytes(p));
        }
        return map;
    }

    public static boolean verifyArchive(byte[] archiveBytes, Map<String, byte[]> expected) throws Exception {
        if (archiveBytes.length < HEADER_SIZE + 4) throw new IllegalStateException("Archive too short");
        byte[] hdr = Arrays.copyOf(archiveBytes, HEADER_SIZE);
        for (int i = 0; i < HEADER_SIZE; i++) hdr[i] = (byte) ((hdr[i] & 0xFF) ^ headerKeyByte(i));
        int magic = readIntBE(hdr, 0);
        int ver = readIntBE(hdr, 4);
        int count = readIntBE(hdr, 8);
        int idxLen = readIntBE(hdr, 12);
        int csum = readIntBE(hdr, 16);
        if (magic != ARCHIVE_MAGIC || ver != ARCHIVE_VERSION) throw new IllegalStateException("Header mismatch");
        int actualCsum = fnv1a32(archiveBytes, HEADER_SIZE, archiveBytes.length - HEADER_SIZE);
        if (actualCsum != csum) throw new IllegalStateException("Checksum mismatch");

        byte[] idxBuf = Arrays.copyOfRange(archiveBytes, HEADER_SIZE, HEADER_SIZE + idxLen);
        applyLcgXor(idxBuf, 0, idxLen, deriveIndexSeed(magic, ver, count, idxLen));
        int seedMat = readIntBE(idxBuf, 0);
        int dataBase = HEADER_SIZE + idxLen;

        Map<Long, int[]> index = new HashMap<>();
        for (int i = 0; i < count; i++) {
            int p = 4 + i * ENTRY_SIZE;
            long ph = readLongBE(idxBuf, p);
            int off = readIntBE(idxBuf, p + 8);
            int len = readIntBE(idxBuf, p + 12);
            int es = readIntBE(idxBuf, p + 16);
            index.put(ph, new int[]{off, len, es});
        }

        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        int verified = 0;
        for (Map.Entry<String, byte[]> kv : expected.entrySet()) {
            String norm = normalizePath(kv.getKey());
            long ph = fnv1a64(norm.getBytes(StandardCharsets.UTF_8));
            int[] meta = index.get(ph);
            if (meta == null) throw new IllegalStateException("Missing in archive: " + norm);
            byte[] dec = Arrays.copyOfRange(archiveBytes, dataBase + meta[0], dataBase + meta[0] + meta[1]);
            applyLcgXor(dec, 0, dec.length, deriveEntrySeed(ph, meta[2], ver, seedMat));
            byte[] h1 = sha.digest(kv.getValue());
            byte[] h2 = sha.digest(dec);
            if (!MessageDigest.isEqual(h1, h2)) {
                throw new IllegalStateException("SHA-256 mismatch for " + norm);
            }
            verified++;
        }
        System.out.println("[ArmyArchivePacker] VERIFY OK: " + verified + "/" + expected.size() + " resources matched SHA-256.");
        return true;
    }

    private static void writeIntBE(byte[] b, int off, int v) {
        b[off] = (byte) (v >>> 24); b[off + 1] = (byte) (v >>> 16); b[off + 2] = (byte) (v >>> 8); b[off + 3] = (byte) v;
    }

    private static void writeLongBE(byte[] b, int off, long v) {
        writeIntBE(b, off, (int) (v >>> 32)); writeIntBE(b, off + 4, (int) v);
    }

    private static int readIntBE(byte[] b, int off) {
        return ((b[off] & 0xFF) << 24) | ((b[off + 1] & 0xFF) << 16) | ((b[off + 2] & 0xFF) << 8) | (b[off + 3] & 0xFF);
    }

    private static long readLongBE(byte[] b, int off) {
        return (((long) readIntBE(b, off)) << 32) | (readIntBE(b, off + 4) & 0xFFFFFFFFL);
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 3) {
            System.out.println("Usage:");
            System.out.println("  java ArmyArchivePacker pack <inputDir> <outputFile> [--verify] [--copy <extraOut>...]");
            System.out.println("  java ArmyArchivePacker verify <archiveFile> <originalDir>");
            System.exit(1);
        }
        String cmd = args[0];
        if ("pack".equalsIgnoreCase(cmd)) {
            Path inDir = Paths.get(args[1]);
            Path outFile = Paths.get(args[2]);
            Map<String, byte[]> res = readDirResources(inDir);
            int seedMat = new SecureRandom().nextInt();
            byte[] archive = packMap(res, seedMat);
            if (outFile.getParent() != null) Files.createDirectories(outFile.getParent());
            Files.write(outFile, archive);
            boolean doVerify = false;
            for (int i = 3; i < args.length; i++) {
                if ("--verify".equalsIgnoreCase(args[i])) {
                    doVerify = true;
                } else if ("--copy".equalsIgnoreCase(args[i]) && i + 1 < args.length) {
                    Path extra = Paths.get(args[++i]);
                    if (extra.getParent() != null) Files.createDirectories(extra.getParent());
                    Files.write(extra, archive);
                    System.out.println("[ArmyArchivePacker] Copied archive -> " + extra);
                }
            }
            if (doVerify) {
                verifyArchive(archive, res);
            }
        } else if ("verify".equalsIgnoreCase(cmd)) {
            byte[] archive = Files.readAllBytes(Paths.get(args[1]));
            Map<String, byte[]> res = readDirResources(Paths.get(args[2]));
            verifyArchive(archive, res);
        } else {
            throw new IllegalArgumentException("Unknown command: " + cmd);
        }
    }
}
