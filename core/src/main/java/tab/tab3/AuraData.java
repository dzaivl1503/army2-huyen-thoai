package tab.tab3;

/**
 * Bang tra cuu aura: (userId, charId) -> (tier, level).
 * Chi nhan du lieu qua put() va doc qua lookup(). Khong co code mang / DB trong class nay.
 *
 * Khoa duoc ma hoa thanh long: (userId << 4) | charId (charId 0-9).
 * put/lookup deu synchronized vi du lieu duoc ghi tu thread nhan goi tin.
 */
public final class AuraData {

    /** Gia tri aura tra ve. Bat bien, khong cap phat moi lan lookup. */
    public static final class Info {
        public final int tier;
        public final int level;

        Info(int tier, int level) {
            this.tier = tier;
            this.level = level;
        }
    }

    private static final int MAX_CHAR_ID = 10;

    private static long[] keys = new long[64];
    private static Info[] values = new Info[64];
    private static boolean[] used = new boolean[64];
    private static int size = 0;

    private AuraData() {
    }

    /**
     * Nhan du lieu aura. tier 0 = khong co aura (tuong duong xoa).
     * charId ngoai 0-9 bi bo qua; tier/level bi kep vao 0-7 / 0-16.
     */
    public static synchronized void put(int userId, int charId, int tier, int level) {
        if (charId < 0 || charId > MAX_CHAR_ID) {
            return;
        }
        if (tier < 0) {
            tier = 0;
        } else if (tier > 7) {
            tier = 7;
        }
        if (level < 0) {
            level = 0;
        } else if (level > 16) {
            level = 16;
        }

        long key = keyOf(userId, charId);
        int slot = findSlot(key);
        if (used[slot]) {
            values[slot] = new Info(tier, level);
            return;
        }

        if ((size + 1) * 10 >= keys.length * 7) {
            grow();
            slot = findSlot(key);
        }
        keys[slot] = key;
        values[slot] = new Info(tier, level);
        used[slot] = true;
        size++;
    }

    /** Tra ve (tier, level), hoac null neu khong co aura. */
    public static synchronized Info lookup(int userId, int charId) {
        if (charId < 0 || charId > MAX_CHAR_ID) {
            return null;
        }
        long key = keyOf(userId, charId);
        int mask = keys.length - 1;
        int slot = hash(key) & mask;
        while (used[slot]) {
            if (keys[slot] == key) {
                Info info = values[slot];
                return info != null && info.tier > 0 ? info : null;
            }
            slot = (slot + 1) & mask;
        }
        return null;
    }

    /** Xoa toan bo bang (dung cho test / dang xuat). */
    public static synchronized void clear() {
        for (int i = 0; i < keys.length; i++) {
            keys[i] = 0L;
            values[i] = null;
            used[i] = false;
        }
        size = 0;
    }

    public static synchronized int size() {
        return size;
    }

    private static long keyOf(int userId, int charId) {
        return ((long) userId << 4) | (charId & 0xF);
    }

    private static int hash(long key) {
        key ^= key >>> 33;
        key *= 0xFF51AFD7ED558CCDL;
        key ^= key >>> 33;
        return (int) key;
    }

    private static int findSlot(long key) {
        int mask = keys.length - 1;
        int slot = hash(key) & mask;
        while (used[slot] && keys[slot] != key) {
            slot = (slot + 1) & mask;
        }
        return slot;
    }

    private static void grow() {
        long[] oldKeys = keys;
        Info[] oldValues = values;
        boolean[] oldUsed = used;

        keys = new long[oldKeys.length << 1];
        values = new Info[keys.length];
        used = new boolean[keys.length];

        for (int i = 0; i < oldKeys.length; i++) {
            if (!oldUsed[i]) {
                continue;
            }
            int slot = findSlot(oldKeys[i]);
            keys[slot] = oldKeys[i];
            values[slot] = oldValues[i];
            used[slot] = true;
        }
    }
}
