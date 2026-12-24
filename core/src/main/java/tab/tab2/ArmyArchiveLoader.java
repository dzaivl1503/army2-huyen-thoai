package tab.tab2;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Hashtable;
import java.util.Vector;

/**
 * Bo nap archive tai nguyen ma hoa rieng cua Army (/r.dat).
 *
 * Dinh dang file (big-endian):
 *   Header 20 byte (XOR tung byte theo vi tri):
 *     [magic:4 = 0x41524D59 "ARMY"][archiveVersion:4][resourceCount:4][indexLength:4][bodyChecksum:4]
 *   Body (tu byte 20 den het file, kiem tra FNV-1a 32-bit khop bodyChecksum):
 *     [Encrypted Index: 4 + resourceCount * 20 bytes]
 *       Plaintext Index: [seedMaterial:4] + resourceCount * [pathHash:8][offset:4][length:4][entrySeed:4]
 *       (sap xep tang dan theo signed long pathHash de binary search)
 *     [Encrypted Resource Blobs: offset tinh tu ngay sau Index]
 *
 * Keystream LCG Army:
 *   state = state * 1664525 + 1013904223 (tran int32 co chu dich)
 *   keyByte = ((state >>> 16) ^ (state >>> 13) ^ (i * 47)) & 0xFF
 */
public final class ArmyArchiveLoader {

    public static final int ARCHIVE_MAGIC = 0x41524D59; // "ARMY"
    public static final int ARCHIVE_VERSION = 1;
    public static final int HEADER_SIZE = 20;
    public static final int ENTRY_SIZE = 20;
    public static final int MAX_RESOURCES = 4096;
    public static final int MAX_ARCHIVE_BYTES = 16 * 1024 * 1024;

    // Hang so LCG rieng cua Army
    public static final int LCG_A = 1664525;
    public static final int LCG_C = 1013904223;
    public static final int LCG_B = 47;

    private static final int MAX_CACHE_ENTRIES = 24;
    private static final int MAX_CACHE_BYTES = 256 * 1024;

    private static ArmyArchiveLoader defaultInstance;

    private final byte[] archiveBytes;
    private final int archiveVersion;
    private final int resourceCount;
    private final int indexLength;
    private final int bodyChecksum;
    private final int dataBaseOffset;
    private final int seedMaterial;
    private final long[] pathHashes;
    private final int[] offsets;
    private final int[] lengths;
    private final int[] entrySeeds;
    private final int[] keyTable16;
    private final boolean valid;
    private final String errorReason;

    private final Hashtable cache = new Hashtable();
    private final Vector cacheOrder = new Vector();
    private int cachedBytes = 0;

    public static int headerKeyByte(int pos) {
        return ((0xA5 ^ (pos * 0x29)) + (pos * pos * 7)) & 0xFF;
    }

    public static int deriveIndexSeed(int magic, int archiveVersion, int resourceCount, int indexLength) {
        return ArmyCryptoMath.avalanche32(
                magic ^ (archiveVersion * 0x9E3779B9) ^ (resourceCount * 0x85EBCA6B) ^ indexLength);
    }

    public static int deriveEntrySeed(long pathHash, int entrySeed, int archiveVersion, int seedMaterial) {
        int folded = (int) (pathHash ^ (pathHash >>> 32));
        return ArmyCryptoMath.avalanche32(
                folded ^ entrySeed ^ (archiveVersion * 0x27D4EB2D) ^ seedMaterial);
    }

    public static void applyLcgXor(byte[] buf, int off, int len, int seed) {
        int state = seed;
        for (int i = 0; i < len; ++i) {
            state = state * LCG_A + LCG_C;
            int keyByte = ((state >>> 16) ^ (state >>> 13) ^ (i * LCG_B)) & 0xFF;
            buf[off + i] = (byte) ((buf[off + i] & 0xFF) ^ keyByte);
        }
    }

    /**
     * Chuan hoa duong dan resource:
     * - Doi '\' thanh '/'
     * - Gom '//' thanh '/'
     * - Tu choi path traversal ("..")
     * - Bao dam bat dau bang '/'
     * - Ha chu thuong (khong phan biet hoa/thuong, nhat quan giua Windows/Android/iOS/J2ME)
     */
    public static String normalizePath(String raw) {
        if (raw == null || raw.length() == 0) {
            return null;
        }
        StringBuffer sb = new StringBuffer(raw.length() + 1);
        boolean prevSlash = false;
        for (int i = 0; i < raw.length(); ++i) {
            char c = raw.charAt(i);
            if (c == '\\') c = '/';
            if (c == '/') {
                if (!prevSlash) {
                    sb.append('/');
                    prevSlash = true;
                }
            } else {
                if (c >= 'A' && c <= 'Z') {
                    c = (char) (c + 32);
                }
                sb.append(c);
                prevSlash = false;
            }
        }
        String norm = sb.toString();
        if (norm.length() == 0) return null;
        if (norm.charAt(0) != '/') {
            norm = "/" + norm;
        }
        // Chan path traversal
        if (norm.indexOf("/../") >= 0 || norm.endsWith("/..") || norm.equals("..") || norm.indexOf('\0') >= 0) {
            return null;
        }
        return norm;
    }

    public static synchronized ArmyArchiveLoader getDefault() {
        if (defaultInstance != null) {
            return defaultInstance;
        }
        String resPath = ArmySecurityConfig.archiveResourcePath();
        byte[] raw = readClasspathBytes(resPath);
        if (raw == null) {
            defaultInstance = new ArmyArchiveLoader("missing_archive");
        } else {
            defaultInstance = fromBytes(raw);
        }
        return defaultInstance;
    }

    /** Cho phep LibGDX (PC/Android/iOS) nap r.dat 1 lan tu Gdx.files.internal roi chia se cho moi tab. */
    public static synchronized ArmyArchiveLoader initFromBytes(byte[] raw) {
        if (raw == null || raw.length == 0) {
            return getDefault();
        }
        ArmyArchiveLoader parsed = fromBytes(raw);
        if (parsed.isValid()) {
            defaultInstance = parsed;
        }
        return defaultInstance != null ? defaultInstance : parsed;
    }

    public static synchronized void resetDefaultForTest(ArmyArchiveLoader loader) {
        defaultInstance = loader;
    }

    private static byte[] readClasspathBytes(String path) {
        InputStream is = null;
        try {
            is = ArmyArchiveLoader.class.getResourceAsStream(path);
            if (is == null) return null;
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int total = 0;
            int n;
            while ((n = is.read(buf)) > 0) {
                total += n;
                if (total > MAX_ARCHIVE_BYTES) return null;
                baos.write(buf, 0, n);
            }
            return baos.toByteArray();
        } catch (Throwable t) {
            return null;
        } finally {
            if (is != null) {
                try { is.close(); } catch (Throwable ignored) {}
            }
        }
    }

    private ArmyArchiveLoader(String errorReason) {
        this.archiveBytes = null;
        this.archiveVersion = 0;
        this.resourceCount = 0;
        this.indexLength = 0;
        this.bodyChecksum = 0;
        this.dataBaseOffset = 0;
        this.seedMaterial = 0;
        this.pathHashes = new long[0];
        this.offsets = new int[0];
        this.lengths = new int[0];
        this.entrySeeds = new int[0];
        this.keyTable16 = ArmyCryptoMath.deriveKeyTable16(ARCHIVE_MAGIC, 0, 0, 0);
        this.valid = false;
        this.errorReason = errorReason;
    }

    private ArmyArchiveLoader(byte[] raw, int ver, int count, int idxLen, int checksum,
                              int dataBase, int seedMat, long[] hashes, int[] offs, int[] lens, int[] seeds) {
        this.archiveBytes = raw;
        this.archiveVersion = ver;
        this.resourceCount = count;
        this.indexLength = idxLen;
        this.bodyChecksum = checksum;
        this.dataBaseOffset = dataBase;
        this.seedMaterial = seedMat;
        this.pathHashes = hashes;
        this.offsets = offs;
        this.lengths = lens;
        this.entrySeeds = seeds;
        this.keyTable16 = ArmyCryptoMath.deriveKeyTable16(ARCHIVE_MAGIC, ver, count, checksum);
        this.valid = true;
        this.errorReason = "";
    }

    public static ArmyArchiveLoader fromBytes(byte[] raw) {
        if (raw == null || raw.length < HEADER_SIZE + 4 || raw.length > MAX_ARCHIVE_BYTES) {
            return new ArmyArchiveLoader("size_invalid");
        }
        byte[] hdr = new byte[HEADER_SIZE];
        for (int i = 0; i < HEADER_SIZE; ++i) {
            hdr[i] = (byte) ((raw[i] & 0xFF) ^ headerKeyByte(i));
        }
        int magic = ArmyCryptoMath.readIntBE(hdr, 0);
        int ver = ArmyCryptoMath.readIntBE(hdr, 4);
        int count = ArmyCryptoMath.readIntBE(hdr, 8);
        int idxLen = ArmyCryptoMath.readIntBE(hdr, 12);
        int expectedChecksum = ArmyCryptoMath.readIntBE(hdr, 16);
        ArmyCryptoMath.wipe(hdr);

        if (magic != ARCHIVE_MAGIC) {
            return new ArmyArchiveLoader("bad_magic");
        }
        if (ver != ARCHIVE_VERSION) {
            return new ArmyArchiveLoader("bad_version");
        }
        if (count < 0 || count > MAX_RESOURCES) {
            return new ArmyArchiveLoader("bad_count");
        }
        int expectedIdxLen = 4 + count * ENTRY_SIZE;
        if (idxLen != expectedIdxLen || HEADER_SIZE + idxLen > raw.length) {
            return new ArmyArchiveLoader("bad_index_length");
        }
        int actualChecksum = ArmyCryptoMath.fnv1a32(raw, HEADER_SIZE, raw.length - HEADER_SIZE);
        if (actualChecksum != expectedChecksum) {
            return new ArmyArchiveLoader("bad_checksum");
        }

        byte[] idxBuf = new byte[idxLen];
        System.arraycopy(raw, HEADER_SIZE, idxBuf, 0, idxLen);
        int idxSeed = deriveIndexSeed(magic, ver, count, idxLen);
        applyLcgXor(idxBuf, 0, idxLen, idxSeed);

        int seedMat = ArmyCryptoMath.readIntBE(idxBuf, 0);
        int dataBase = HEADER_SIZE + idxLen;
        int dataAreaLen = raw.length - dataBase;

        long[] hashes = new long[count];
        int[] offs = new int[count];
        int[] lens = new int[count];
        int[] seeds = new int[count];

        for (int i = 0; i < count; ++i) {
            int p = 4 + i * ENTRY_SIZE;
            long ph = ArmyCryptoMath.readLongBE(idxBuf, p);
            int off = ArmyCryptoMath.readIntBE(idxBuf, p + 8);
            int len = ArmyCryptoMath.readIntBE(idxBuf, p + 12);
            int es = ArmyCryptoMath.readIntBE(idxBuf, p + 16);
            if (i > 0 && ph <= hashes[i - 1]) {
                ArmyCryptoMath.wipe(idxBuf);
                return new ArmyArchiveLoader("index_unsorted_or_dup");
            }
            if (off < 0 || len < 0 || off > dataAreaLen || len > dataAreaLen - off) {
                ArmyCryptoMath.wipe(idxBuf);
                return new ArmyArchiveLoader("entry_out_of_bounds");
            }
            hashes[i] = ph;
            offs[i] = off;
            lens[i] = len;
            seeds[i] = es;
        }
        ArmyCryptoMath.wipe(idxBuf);
        return new ArmyArchiveLoader(raw, ver, count, idxLen, expectedChecksum, dataBase, seedMat, hashes, offs, lens, seeds);
    }

    public boolean isValid() { return valid; }
    public String getErrorReason() { return errorReason; }
    public int getArchiveVersion() { return archiveVersion; }
    public int getResourceCount() { return resourceCount; }
    public int getBodyChecksum() { return bodyChecksum; }
    public int getArchiveLength() { return archiveBytes != null ? archiveBytes.length : 0; }

    public int getDerivedKey(int slot) {
        return keyTable16[slot & 0x0F];
    }

    /** Doc chunk tho tu archive cho Integrity Probe (validate bien chat che). */
    public String hashArchiveChunk(int chunkOffset, int chunkLength) {
        if (!valid || archiveBytes == null) return "";
        if (chunkOffset < 0 || chunkLength <= 0 || chunkOffset > archiveBytes.length || chunkLength > archiveBytes.length - chunkOffset) {
            return "";
        }
        return ArmyCryptoMath.sha256HexUpper(archiveBytes, chunkOffset, chunkLength);
    }

    public boolean contains(String path) {
        return findEntryIndex(path) >= 0;
    }

    private int findEntryIndex(String path) {
        if (!valid) return -1;
        String norm = normalizePath(path);
        if (norm == null) return -1;
        long target = ArmyCryptoMath.fnv1a64Utf8(norm);
        int lo = 0;
        int hi = resourceCount - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            long v = pathHashes[mid];
            if (v == target) return mid;
            if (v < target) lo = mid + 1;
            else hi = mid - 1;
        }
        return -1;
    }

    public byte[] loadResourceBytes(String path) {
        if (!valid || archiveBytes == null) return null;
        String norm = normalizePath(path);
        if (norm == null) return null;

        synchronized (cache) {
            byte[] hit = (byte[]) cache.get(norm);
            if (hit != null) {
                byte[] copy = new byte[hit.length];
                System.arraycopy(hit, 0, copy, 0, hit.length);
                return copy;
            }
        }

        int idx = findEntryIndex(norm);
        if (idx < 0) return null;
        int off = offsets[idx];
        int len = lengths[idx];
        byte[] plain = new byte[len];
        if (len > 0) {
            System.arraycopy(archiveBytes, dataBaseOffset + off, plain, 0, len);
            int seed = deriveEntrySeed(pathHashes[idx], entrySeeds[idx], archiveVersion, seedMaterial);
            applyLcgXor(plain, 0, len, seed);
        }

        synchronized (cache) {
            if (len <= MAX_CACHE_BYTES / 2) {
                while ((cacheOrder.size() >= MAX_CACHE_ENTRIES || cachedBytes + len > MAX_CACHE_BYTES) && cacheOrder.size() > 0) {
                    String oldest = (String) cacheOrder.elementAt(0);
                    cacheOrder.removeElementAt(0);
                    byte[] removed = (byte[]) cache.remove(oldest);
                    if (removed != null) {
                        cachedBytes -= removed.length;
                        ArmyCryptoMath.wipe(removed);
                    }
                }
                byte[] stored = new byte[len];
                System.arraycopy(plain, 0, stored, 0, len);
                cache.put(norm, stored);
                cacheOrder.addElement(norm);
                cachedBytes += len;
            }
        }
        return plain;
    }

    public InputStream openResourceStream(String path) {
        byte[] b = loadResourceBytes(path);
        if (b == null) return null;
        return new ByteArrayInputStream(b);
    }

    public void clearCache() {
        synchronized (cache) {
            for (int i = 0; i < cacheOrder.size(); ++i) {
                String k = (String) cacheOrder.elementAt(i);
                byte[] b = (byte[]) cache.remove(k);
                ArmyCryptoMath.wipe(b);
            }
            cacheOrder.removeAllElements();
            cachedBytes = 0;
        }
    }
}
