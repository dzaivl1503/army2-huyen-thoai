package tab.tab2;

/**
 * Kho du lieu He Thong Pet phia client:
 * 1) Bang tra cuu ngoai hinh Pet cua moi userId (de ve trong Lobby, Phong cho, Tran dau).
 * 2) Catalog Pet, Catalog 3 loai Trang bi Pet, danh sach Pet & Trang bi cua ban than.
 */
public final class PetData {

    public static final int TYPE_DAME = 0;
    public static final int TYPE_HP = 1;
    public static final int TYPE_TEAM = 2;
    public static final int TYPE_DEF = 3;

    public static final int SLOT_WEAPON = 0;
    public static final int SLOT_ARMOR = 1;
    public static final int SLOT_CHARM = 2;
    public static final int EQUIP_SLOTS = 3;

    public static final int MAX_PET_LEVEL = 500;
    public static final int MAX_EVOLUTION_STAGE = 5;
    public static final int MAX_EQUIP_UPGRADE = 10;
    public static final int STAR_BONUS_ALL_STATS = 500;

    /** Thong tin ngoai hinh Pet cua mot nguoi choi (bat bien, tra cuu nhanh khi ve). */
    public static final class VisualInfo {
        public final int templateId;
        public final int petType;
        public final int level;
        public final int equipCount;
        public final int evoStage;

        public VisualInfo(int templateId, int petType, int level, int equipCount, int evoStage) {
            this.templateId = templateId;
            this.petType = petType;
            this.level = level;
            this.equipCount = equipCount;
            this.evoStage = evoStage;
        }
    }

    public static final class PetTemplate {
        public byte id;
        public String name = "";
        public byte type;
        public byte rarity;
        public String desc = "";
    }

    public static final class EquipTemplate {
        public byte id;
        public String name = "";
        public byte slot;
        public byte rarity;
        public short shardItemId;
        public int shardNeed;
        public int hpFlat;
        public int hpPct;
        public int dameFlat;
        public int damePct;
        public int defFlat;
        public int defPct;
        public int teamFlat;
        public int teamPct;
        public String desc = "";
    }

    public static final class OwnedPet {
        public int uid;
        public byte templateId;
        public int level = 1;
        public int[] equipUids = new int[]{-1, -1, -1};
        public int baseDame;
        public int baseHp;
        public int baseDef;
        public int baseLuck;
        public int baseTeam;
        public byte passiveId;
        public int upgradeStoneCost;
        public int evoStage;
        public int evoReqLevel;
        public int evoStoneCost;
    }

    public static final class OwnedEquip {
        public int uid;
        public byte templateId;
        public int upgradeLevel;
        public int equippedPetUid = -1;
        public int upgradeStoneCost;
    }

    public static final class StatSummary {
        public int hpFlat;
        public int hpPct;
        public int dameFlat;
        public int damePct;
        public int defFlat;
        public int defPct;
        public int luckFlat;
        public int luckPct;
        public int teamFlat;
        public int teamPct;
    }

    // Bang bam (userId -> VisualInfo) tuong tu AuraData
    private static int[] keys = new int[64];
    private static VisualInfo[] values = new VisualInfo[64];
    private static boolean[] used = new boolean[64];
    private static int size = 0;

    // Du lieu chi tiet cua ban than
    public static PetTemplate[] petCatalog = new PetTemplate[0];
    public static EquipTemplate[] equipCatalog = new EquipTemplate[0];
    public static OwnedPet[] ownedPets = new OwnedPet[0];
    public static OwnedEquip[] ownedEquips = new OwnedEquip[0];
    public static int activePetUid = -1;
    /** 3 o trang bi dung chung cho moi Pet: [0]=Vu khi, [1]=Giap, [2]=Phu hieu. */
    public static int[] sharedEquipUids = new int[]{-1, -1, -1};
    /** So luong nguyen lieu Pet trong Ruong Do (157 Manh Hop Pet, 158 Hop Thu Cung, 165..167 Manh TB, 168 Da NC, 169 Da TH). */
    public static int petBoxShardCount = 0;
    public static int petBoxShardNeed = 30;
    public static int petBoxCount = 0;
    public static int[] equipShardCounts = new int[3];
    public static int upgradeStoneCount = 0;
    public static int evolveStoneCount = 0;
    public static StatSummary activeBonus = new StatSummary();
    public static boolean hasLoaded = false;

    private PetData() {
    }

    public static synchronized void putVisual(int userId, int templateId, int petType, int level, int equipCount, int evoStage) {
        if (userId <= 0) {
            return;
        }
        int st = evoStage < 0 ? 0 : (evoStage > MAX_EVOLUTION_STAGE ? MAX_EVOLUTION_STAGE : evoStage);
        VisualInfo info = templateId >= 0 ? new VisualInfo(templateId, petType, level, equipCount, st) : null;
        int slot = findSlot(userId);
        if (used[slot]) {
            values[slot] = info;
            return;
        }
        if ((size + 1) * 10 >= keys.length * 7) {
            grow();
            slot = findSlot(userId);
        }
        keys[slot] = userId;
        values[slot] = info;
        used[slot] = true;
        size++;
    }

    public static synchronized VisualInfo lookup(int userId) {
        if (userId <= 0) {
            return null;
        }
        int mask = keys.length - 1;
        int slot = hash(userId) & mask;
        while (used[slot]) {
            if (keys[slot] == userId) {
                return values[slot];
            }
            slot = (slot + 1) & mask;
        }
        return null;
    }

    public static synchronized void clearAll() {
        for (int i = 0; i < keys.length; ++i) {
            keys[i] = 0;
            values[i] = null;
            used[i] = false;
        }
        size = 0;
        ownedPets = new OwnedPet[0];
        ownedEquips = new OwnedEquip[0];
        activePetUid = -1;
        sharedEquipUids = new int[]{-1, -1, -1};
        petBoxShardCount = 0;
        petBoxShardNeed = 30;
        petBoxCount = 0;
        equipShardCounts = new int[3];
        upgradeStoneCount = 0;
        evolveStoneCount = 0;
        activeBonus = new StatSummary();
        hasLoaded = false;
    }

    private static int hash(int key) {
        key ^= (key >>> 16);
        key *= 0x45D9F3B;
        key ^= (key >>> 16);
        return key;
    }

    private static int findSlot(int key) {
        int mask = keys.length - 1;
        int slot = hash(key) & mask;
        while (used[slot] && keys[slot] != key) {
            slot = (slot + 1) & mask;
        }
        return slot;
    }

    private static void grow() {
        int[] oldK = keys;
        VisualInfo[] oldV = values;
        boolean[] oldU = used;
        int newCap = oldK.length * 2;
        keys = new int[newCap];
        values = new VisualInfo[newCap];
        used = new boolean[newCap];
        size = 0;
        for (int i = 0; i < oldK.length; ++i) {
            if (oldU[i] && oldV[i] != null) {
                int slot = findSlot(oldK[i]);
                keys[slot] = oldK[i];
                values[slot] = oldV[i];
                used[slot] = true;
                size++;
            }
        }
    }

    public static PetTemplate findPetTemplate(int id) {
        PetTemplate[] arr = petCatalog;
        if (arr == null) return null;
        for (int i = 0; i < arr.length; ++i) {
            if (arr[i] != null && arr[i].id == id) {
                return arr[i];
            }
        }
        return null;
    }

    public static EquipTemplate findEquipTemplate(int id) {
        EquipTemplate[] arr = equipCatalog;
        if (arr == null) return null;
        for (int i = 0; i < arr.length; ++i) {
            if (arr[i] != null && arr[i].id == id) {
                return arr[i];
            }
        }
        return null;
    }

    public static OwnedPet findOwnedPet(int uid) {
        OwnedPet[] arr = ownedPets;
        if (arr == null || uid <= 0) return null;
        for (int i = 0; i < arr.length; ++i) {
            if (arr[i] != null && arr[i].uid == uid) {
                return arr[i];
            }
        }
        return null;
    }

    public static OwnedEquip findOwnedEquip(int uid) {
        OwnedEquip[] arr = ownedEquips;
        if (arr == null || uid <= 0) return null;
        for (int i = 0; i < arr.length; ++i) {
            if (arr[i] != null && arr[i].uid == uid) {
                return arr[i];
            }
        }
        return null;
    }

    public static StatSummary computePetStats(OwnedPet pet) {
        StatSummary s = new StatSummary();
        if (pet == null) return s;
        int st = pet.evoStage < 0 ? 0 : (pet.evoStage > MAX_EVOLUTION_STAGE ? MAX_EVOLUTION_STAGE : pet.evoStage);
        int starBonus = st * STAR_BONUS_ALL_STATS;
        s.dameFlat += pet.baseDame + starBonus;
        s.hpFlat += pet.baseHp + starBonus;
        s.defFlat += pet.baseDef + starBonus;
        s.luckFlat += pet.baseLuck + starBonus;
        s.teamFlat += pet.baseTeam + starBonus;

        int[] slots = sharedEquipUids;
        if (slots != null) {
            for (int i = 0; i < slots.length; ++i) {
                OwnedEquip eq = findOwnedEquip(slots[i]);
                if (eq == null) continue;
                EquipTemplate eqTpl = findEquipTemplate(eq.templateId);
                if (eqTpl == null) continue;
                int mult = 100 + Math.max(0, Math.min(MAX_EQUIP_UPGRADE, eq.upgradeLevel)) * 10;
                s.hpFlat += scale(eqTpl.hpFlat, mult);
                s.hpPct += scale(eqTpl.hpPct, mult);
                s.dameFlat += scale(eqTpl.dameFlat, mult);
                s.damePct += scale(eqTpl.damePct, mult);
                s.defFlat += scale(eqTpl.defFlat, mult);
                s.defPct += scale(eqTpl.defPct, mult);
                s.teamFlat += scale(eqTpl.teamFlat, mult);
                s.teamPct += scale(eqTpl.teamPct, mult);
            }
        }
        return s;
    }

    public static int getEquipShardOwned(int equipTemplateId) {
        if (equipShardCounts == null || equipTemplateId < 0 || equipTemplateId >= equipShardCounts.length) return 0;
        return equipShardCounts[equipTemplateId];
    }

    public static boolean hasOwnedEquipTemplate(int equipTemplateId) {
        OwnedEquip[] arr = ownedEquips;
        if (arr == null) return false;
        for (int i = 0; i < arr.length; ++i) {
            if (arr[i] != null && arr[i].templateId == equipTemplateId) return true;
        }
        return false;
    }

    public static int countSharedEquipped() {
        int c = 0;
        if (sharedEquipUids != null) {
            for (int i = 0; i < sharedEquipUids.length; ++i) {
                if (sharedEquipUids[i] > 0) c++;
            }
        }
        return c;
    }

    public static int scale(int base, int multPct) {
        if (base <= 0) return 0;
        return (base * multPct + 50) / 100;
    }

    public static String getTypeName(int type) {
        switch (type) {
            case TYPE_DAME: return "Dame";
            case TYPE_HP: return "M\u00e1u";
            case TYPE_TEAM: return "\u0110\u1ed3ng \u0111\u1ed9i";
            case TYPE_DEF: return "Th\u1ee7";
            default: return "Pet";
        }
    }

    public static String getTypeShortTag(int type) {
        switch (type) {
            case TYPE_DAME: return "Dame";
            case TYPE_HP: return "M\u00e1u";
            case TYPE_TEAM: return "\u0110.\u0110\u1ed9i";
            case TYPE_DEF: return "Th\u1ee7";
            default: return "Pet";
        }
    }

    public static int getTypeColor(int type) {
        switch (type) {
            case TYPE_DAME: return 0xFF5722;
            case TYPE_HP: return 0x4CAF50;
            case TYPE_TEAM: return 0x29B6F6;
            case TYPE_DEF: return 0xFFB300;
            default: return 0xCFD8DC;
        }
    }

    public static String getSlotName(int slot) {
        switch (slot) {
            case SLOT_WEAPON: return "V\u0169 kh\u00ed";
            case SLOT_ARMOR: return "Gi\u00e1p";
            case SLOT_CHARM: return "Ph\u00f9 hi\u1ec7u";
            default: return "Trang b\u1ecb";
        }
    }

    /** Anh xa so sao (0..5*) sang 4 hinh thai ngoai hinh sprite (0=Trung, 1=Be, 2=Chien thu, 3=Than thu). */
    public static int getEvoSpriteStage(int starStage) {
        if (starStage <= 0) return 0;
        if (starStage == 1) return 1;
        if (starStage <= 3) return 2;
        return 3;
    }

    public static String getEvoName(int stage) {
        switch (stage) {
            case 1: return "1* (\u1ea5u th\u00fa)";
            case 2: return "2* (Chi\u1ebfn th\u00fa)";
            case 3: return "3* (Linh th\u00fa)";
            case 4: return "4* (Th\u1ea7n th\u00fa)";
            case 5: return "5* (Ch\u00ed T\u00f4n)";
            default: return "0* (S\u01a1 sinh)";
        }
    }

    /** Ten hinh thai tien hoa rieng cho tung loai Pet theo so sao (0..5*). */
    private static final String[][] EVO_FORM_NAMES = new String[][]{
        {"Tr\u1ee9ng H\u1ecfa Long", "H\u1ecfa Long Con", "H\u1ecfa Long Huy\u1ebft Di\u1ec5m", "H\u1eafc H\u1ecfa Long Th\u1ea7n"},
        {"Tr\u1ee9ng Ph\u01b0\u1ee3ng Ho\u00e0ng", "Ph\u01b0\u1ee3ng Ho\u00e0ng L\u1eeda", "Chu T\u01b0\u1edbc Ho\u00e0ng Kim", "Th\u00e1i D\u01b0\u01a1ng Ph\u01b0\u1ee3ng Ho\u00e0ng"},
        {"Tr\u1ee9ng R\u00f9a Ng\u1ecdc", "R\u00f9a Ng\u1ecdc L\u1ee5c", "R\u00f9a B\u00edch Ng\u1ecdc Lam", "Huy\u1ec1n V\u0169 Ho\u00e0ng Kim"},
        {"Tr\u1ee9ng Linh L\u1ed9c", "Linh L\u1ed9c Sinh L\u1ef1c", "Linh L\u1ed9c Lam Ng\u1ecdc", "Th\u1ea7n L\u1ed9c Ng\u00e2n H\u00e0"},
        {"Tr\u1ee9ng Tinh Linh", "Tinh Linh \u00e1nh S\u00e1ng", "Tinh Linh Tinh T\u00fa", "Tinh Linh Ho\u00e0ng Kim"},
        {"Tr\u1ee9ng Thi\u00ean Th\u1ea7n", "Thi\u00ean Th\u1ea7n H\u1ed9 M\u1ec7nh", "Thi\u00ean S\u1ee9 Lam Kim", "T\u1ed5ng L\u00e3nh Seraphim"},
        {"Tr\u1ee9ng Golem \u0110\u00e1", "Golem \u0110\u00e1 Nh\u1ecf", "Golem Thi\u1ebft Th\u1ea1ch", "C\u1ef1 Th\u1ea7n Dung Nham"},
        {"Tr\u1ee9ng K\u1ef3 L\u00e2n", "K\u1ef3 L\u00e2n Thi\u1ebft Gi\u00e1p", "K\u1ef3 L\u00e2n B\u0103ng Ho\u00e0ng", "Th\u1ea7n L\u00e2n L\u00f4i \u0110\u1ebf"}
    };

    public static String getEvolvedPetName(int templateId, int starStage, String fallback) {
        if (templateId >= 0 && templateId < EVO_FORM_NAMES.length) {
            int st = getEvoSpriteStage(starStage);
            return EVO_FORM_NAMES[templateId][st];
        }
        return fallback != null ? fallback : "Pet";
    }

    public static int getEvoColor(int stage) {
        switch (stage) {
            case 1: return 0x81C784;
            case 2: return 0x4FC3F7;
            case 3: return 0xB388FF;
            case 4: return 0xFFB74D;
            case 5: return 0xFFD54F;
            default: return 0xCFD8DC;
        }
    }

    public static String getPassiveName(int id) {
        switch (id) {
            case 1: return "Tay s\u00fang k\u00ec kh\u00f4i";
            case 2: return "Kh\u00f4ng ng\u1ea1i gian kh\u00f3";
            case 3: return "Ki\u00ean c\u01b0\u1eddng";
            case 4: return "K\u1ebb c\u01a1 h\u1ed9i";
            case 5: return "L\u00f2 d\u0169ng c\u1ea3m";
            case 6: return "Tr\u00f9m \u0111\u1ed9c";
            case 7: return "T\u1eed th\u1ea7n khi\u1ebfp s\u1ee3";
            case 8: return "V\u1ea1n Hoa \u0110\u1ed3ng";
            case 9: return "Ch\u00faa t\u1ec3 KS";
            case 10: return "Vua s\u1ee9c m\u1ea1nh";
            default: return "Ch\u01b0a c\u00f3";
        }
    }

    public static String getPassiveDesc(int id) {
        switch (id) {
            case 1: return "T\u0103ng 5+Lv/2 s\u00e1t th\u01b0\u01a1ng m\u1ed7i l\u1ea7n b\u1eafn tr\u00fang \u0111\u1ecbch (t\u1ed1i \u0111a 1000).";
            case 2: return "C\u1ee9 3 ph\u00e1t b\u1eafn c\u00f3 1 ph\u00e1t +6% m\u00e1u t\u1ed1i \u0111a c\u1ee7a m\u1ee5c ti\u00eau.";
            case 3: return "M\u1ed7i l\u01b0\u1ee3t h\u1ed3i 3% m\u00e1u t\u1ed1i \u0111a.";
            case 4: return "K\u1ebb \u0111\u1ecbch d\u01b0\u1edbi 50% m\u00e1u th\u00ec +4*Lv s\u00e1t th\u01b0\u01a1ng (\u00edt nh\u1ea5t 28).";
            case 5: return "M\u1ed7i l\u01b0\u1ee3t +5+Lv/2 m\u00e1u t\u1ed1i \u0111a.";
            case 6: return "\u0110\u1ed1t \u0111\u1ecbch 3 l\u01b0\u1ee3t khi tr\u00fang \u0111\u1ea1n (t\u1ed1i \u0111a 500 HP, kh\u00f4ng h\u1ea1 d\u01b0\u1edbi 10 HP).";
            case 7: return "HP d\u01b0\u1edbi 30%: gi\u1ea3m dame may m\u1eafn \u0111\u1ecbch, b\u1eafn c\u1ef1c th\u1ea5m (+30% dame).";
            case 8: return "+5% s\u00e1t th\u01b0\u01a1ng, b\u1eafn tr\u00fang gi\u1ea3m 10% h\u1ed3i m\u00e1u \u0111\u1ecbch trong 1 l\u01b0\u1ee3t.";
            case 9: return "Ti\u00eau di\u1ec7t 1 k\u1ebb \u0111\u1ecbch h\u1ed3i l\u1ea1i 30% m\u00e1u t\u1ed1i \u0111a.";
            case 10: return "Khi tung POW: +50% s\u00e1t th\u01b0\u01a1ng v\u00e0 100% n\u1ed5 sao.";
            default: return "Kh\u00f4ng c\u00f3 n\u1ed9i t\u1ea1i.";
        }
    }

    public static String getRarityName(int rarity) {
        switch (rarity) {
            case 2: return "Huy\u1ec1n tho\u1ea1i";
            case 1: return "Hi\u1ebfm";
            default: return "Th\u01b0\u1eddng";
        }
    }

    public static int getRarityColor(int rarity) {
        switch (rarity) {
            case 2: return 0xFFD54F;
            case 1: return 0x64B5F6;
            default: return 0xB0BEC5;
        }
    }
}
