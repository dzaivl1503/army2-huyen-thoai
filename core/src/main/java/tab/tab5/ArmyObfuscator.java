package tab.tab5;

/**
 * Giai ma chuoi nhay cam dong goi trong mang char Unicode.
 * Ho tro 2 bien the doc lap (XOR theo vi tri & tru theo vi tri) kem dao nguoc chuoi,
 * moi module dung cap (seed, step) rieng (khong dung 1 khoa toan cuc).
 */
public final class ArmyObfuscator {

    public static final int MODE_XOR = 0;
    public static final int MODE_SUB = 1;

    private ArmyObfuscator() {
    }

    public static char[] encode(String plain, int seed, int step, int mode, boolean reversed) {
        if (plain == null || plain.length() == 0) {
            return new char[0];
        }
        int n = plain.length();
        char[] work = new char[n];
        for (int i = 0; i < n; ++i) {
            work[i] = plain.charAt(reversed ? (n - 1 - i) : i);
        }
        char[] out = new char[n];
        for (int i = 0; i < n; ++i) {
            int k = (seed + i * step) & 0xFFFF;
            int c = work[i] & 0xFFFF;
            if (mode == MODE_SUB) {
                out[i] = (char) ((c + k) & 0xFFFF);
            } else {
                out[i] = (char) ((c ^ k) & 0xFFFF);
            }
        }
        return out;
    }

    public static String decode(char[] enc, int seed, int step, int mode, boolean reversed) {
        if (enc == null || enc.length == 0) {
            return "";
        }
        int n = enc.length;
        char[] work = new char[n];
        for (int i = 0; i < n; ++i) {
            int k = (seed + i * step) & 0xFFFF;
            int c = enc[i] & 0xFFFF;
            if (mode == MODE_SUB) {
                work[i] = (char) ((c - k) & 0xFFFF);
            } else {
                work[i] = (char) ((c ^ k) & 0xFFFF);
            }
        }
        if (reversed) {
            char[] rev = new char[n];
            for (int i = 0; i < n; ++i) {
                rev[i] = work[n - 1 - i];
            }
            return new String(rev);
        }
        return new String(work);
    }

    /** Giai ma truc tiep tu chuoi Unicode nhung trong constant pool. */
    public static String decodeStr(String encUnicode, int seed, int step, int mode, boolean reversed) {
        if (encUnicode == null || encUnicode.length() == 0) {
            return "";
        }
        return decode(encUnicode.toCharArray(), seed, step, mode, reversed);
    }
}
