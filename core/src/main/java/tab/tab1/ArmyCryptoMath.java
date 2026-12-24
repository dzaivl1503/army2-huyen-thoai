package tab.tab1;

/**
 * Thu vien ham bam va tron so nguyen thuan Java tuong thich CLDC-1.1 / J2ME / LibGDX / Android / iOS:
 * - SHA-256 (FIPS 180-4) xuat 64 ky tu hex viet hoa
 * - FNV-1a 32-bit va 64-bit
 * - Avalanche integer mixer 32-bit (sinh bang khoa 16 phan tu tu header archive)
 * - Constant-time compare va xoa bo dem nhay cam
 */
public final class ArmyCryptoMath {

    private static final int[] SHA256_K = new int[]{
        0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
        0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
        0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
        0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
        0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
        0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
        0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
        0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2
    };

    private static final char[] HEX_UPPER = new char[]{
        '0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'A', 'B', 'C', 'D', 'E', 'F'
    };

    private ArmyCryptoMath() {
    }

    public static byte[] utf8Bytes(String s) {
        if (s == null || s.length() == 0) {
            return new byte[0];
        }
        try {
            return s.getBytes("UTF-8");
        } catch (Exception e) {
            byte[] out = new byte[s.length()];
            for (int i = 0; i < s.length(); ++i) {
                out[i] = (byte) (s.charAt(i) & 0xFF);
            }
            return out;
        }
    }

    public static void wipe(byte[] buf) {
        if (buf == null) return;
        for (int i = 0; i < buf.length; ++i) {
            buf[i] = 0;
        }
    }

    public static void wipe(int[] buf) {
        if (buf == null) return;
        for (int i = 0; i < buf.length; ++i) {
            buf[i] = 0;
        }
    }

    public static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        int lenA = a.length();
        int lenB = b.length();
        int diff = lenA ^ lenB;
        int max = lenA < lenB ? lenA : lenB;
        for (int i = 0; i < max; ++i) {
            diff |= (a.charAt(i) ^ b.charAt(i));
        }
        return diff == 0;
    }

    public static int fnv1a32(byte[] data, int off, int len) {
        int h = 0x811c9dc5;
        int end = off + len;
        for (int i = off; i < end; ++i) {
            h ^= (data[i] & 0xFF);
            h *= 0x01000193;
        }
        return h;
    }

    public static long fnv1a64(byte[] data, int off, int len) {
        long h = 0xcbf29ce484222325L;
        int end = off + len;
        for (int i = off; i < end; ++i) {
            h ^= (data[i] & 0xFFL);
            h *= 0x100000001b3L;
        }
        return h;
    }

    public static long fnv1a64Utf8(String s) {
        byte[] b = utf8Bytes(s);
        return fnv1a64(b, 0, b.length);
    }

    /** Avalanche 32-bit mixer (Murmur3 finalizer). */
    public static int avalanche32(int x) {
        x ^= (x >>> 16);
        x *= 0x85ebca6b;
        x ^= (x >>> 13);
        x *= 0xc2b2ae35;
        x ^= (x >>> 16);
        return x;
    }

    /** Sinh bang khoa 16 phan tu tu thong so header archive de suy ra hang so mang/ky. */
    public static int[] deriveKeyTable16(int magic, int archiveVersion, int resourceCount, int bodyChecksum) {
        int[] table = new int[16];
        int seed = avalanche32(magic ^ (archiveVersion * 0x9e3779b9) ^ (resourceCount * 0x7f4a7c15) ^ bodyChecksum);
        for (int i = 0; i < 16; ++i) {
            seed = avalanche32(seed + 0x9e3779b9 + (i * 0x45d9f3b));
            table[i] = seed;
        }
        return table;
    }

    public static String toHexUpper(byte[] bytes) {
        if (bytes == null) return "";
        char[] out = new char[bytes.length << 1];
        for (int i = 0; i < bytes.length; ++i) {
            int v = bytes[i] & 0xFF;
            out[i << 1] = HEX_UPPER[v >>> 4];
            out[(i << 1) | 1] = HEX_UPPER[v & 0x0F];
        }
        return new String(out);
    }

    public static String sha256HexUpper(String utf8Text) {
        byte[] b = utf8Bytes(utf8Text);
        return sha256HexUpper(b, 0, b.length);
    }

    public static String sha256HexUpper(byte[] data, int off, int len) {
        byte[] digest = sha256(data, off, len);
        String hex = toHexUpper(digest);
        wipe(digest);
        return hex;
    }

    public static byte[] sha256(byte[] data, int off, int len) {
        if (data == null) {
            data = new byte[0];
            off = 0;
            len = 0;
        }
        int h0 = 0x6a09e667;
        int h1 = 0xbb67ae85;
        int h2 = 0x3c6ef372;
        int h3 = 0xa54ff53a;
        int h4 = 0x510e527f;
        int h5 = 0x9b05688c;
        int h6 = 0x1f83d9ab;
        int h7 = 0x5be0cd19;

        long bitLen = ((long) len) << 3;
        int totalLen = ((len + 9 + 63) / 64) * 64;
        byte[] padded = new byte[totalLen];
        if (len > 0) {
            System.arraycopy(data, off, padded, 0, len);
        }
        padded[len] = (byte) 0x80;
        for (int i = 0; i < 8; ++i) {
            padded[totalLen - 1 - i] = (byte) ((bitLen >>> (i * 8)) & 0xFFL);
        }

        int[] w = new int[64];
        for (int pos = 0; pos < totalLen; pos += 64) {
            for (int i = 0; i < 16; ++i) {
                int j = pos + (i << 2);
                w[i] = ((padded[j] & 0xFF) << 24)
                        | ((padded[j + 1] & 0xFF) << 16)
                        | ((padded[j + 2] & 0xFF) << 8)
                        | (padded[j + 3] & 0xFF);
            }
            for (int i = 16; i < 64; ++i) {
                int w15 = w[i - 15];
                int s0 = ((w15 >>> 7) | (w15 << 25)) ^ ((w15 >>> 18) | (w15 << 14)) ^ (w15 >>> 3);
                int w2 = w[i - 2];
                int s1 = ((w2 >>> 17) | (w2 << 15)) ^ ((w2 >>> 19) | (w2 << 13)) ^ (w2 >>> 10);
                w[i] = w[i - 16] + s0 + w[i - 7] + s1;
            }

            int a = h0, b = h1, c = h2, d = h3, e = h4, f = h5, g = h6, h = h7;
            for (int i = 0; i < 64; ++i) {
                int s1 = ((e >>> 6) | (e << 26)) ^ ((e >>> 11) | (e << 21)) ^ ((e >>> 25) | (e << 7));
                int ch = (e & f) ^ ((~e) & g);
                int temp1 = h + s1 + ch + SHA256_K[i] + w[i];
                int s0 = ((a >>> 2) | (a << 30)) ^ ((a >>> 13) | (a << 19)) ^ ((a >>> 22) | (a << 10));
                int maj = (a & b) ^ (a & c) ^ (b & c);
                int temp2 = s0 + maj;

                h = g;
                g = f;
                f = e;
                e = d + temp1;
                d = c;
                c = b;
                b = a;
                a = temp1 + temp2;
            }

            h0 += a;
            h1 += b;
            h2 += c;
            h3 += d;
            h4 += e;
            h5 += f;
            h6 += g;
            h7 += h;
        }

        wipe(w);
        wipe(padded);

        byte[] out = new byte[32];
        writeIntBE(out, 0, h0);
        writeIntBE(out, 4, h1);
        writeIntBE(out, 8, h2);
        writeIntBE(out, 12, h3);
        writeIntBE(out, 16, h4);
        writeIntBE(out, 20, h5);
        writeIntBE(out, 24, h6);
        writeIntBE(out, 28, h7);
        return out;
    }

    public static void writeIntBE(byte[] buf, int off, int val) {
        buf[off] = (byte) (val >>> 24);
        buf[off + 1] = (byte) (val >>> 16);
        buf[off + 2] = (byte) (val >>> 8);
        buf[off + 3] = (byte) val;
    }

    public static int readIntBE(byte[] buf, int off) {
        return ((buf[off] & 0xFF) << 24)
                | ((buf[off + 1] & 0xFF) << 16)
                | ((buf[off + 2] & 0xFF) << 8)
                | (buf[off + 3] & 0xFF);
    }

    public static long readLongBE(byte[] buf, int off) {
        return (((long) readIntBE(buf, off)) << 32)
                | (readIntBE(buf, off + 4) & 0xFFFFFFFFL);
    }
}
