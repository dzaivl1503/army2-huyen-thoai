package tab.tab5;

import java.util.Vector;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Man hinh Tho Ren (Dap do / Nang cap & Duc lo) theo bo cuc 2 tab kieu NSO
 * su dung khung border & bang mau chuan cua Mobi Army 2.
 *  - Tab 0: Nang cap (hoac Duc lo)
 *  - Tab 1: Hanh trang
 */
public final class BlacksmithScreen extends BaseScreen {
    private static BlacksmithScreen instance;

    public static final int MODE_UPGRADE = 0;
    public static final int MODE_PUNCH = 1;
    public static final int MODE_TRANSFER = 2;
    public static final int MODE_REFINE = 3;

    private static final int ITEM_TU_TINH_SO = 153;
    private static final int ITEM_TU_TINH_TRUNG = 154;
    private static final int ITEM_TU_TINH_CAO = 155;
    private static final int ITEM_CHUYEN_TINH_THACH = 156;
    private static final int MAX_REFINE_LEVEL = 9;

    private static final String[] REFINE_STAT_SHORT = new String[]{
        "HP", "Dame", "PT", "MM", "\u0110\u0110"
    };
    private static final String[] REFINE_STAT_FULL = new String[]{
        "HP", "S\u00e1t th\u01b0\u01a1ng", "Ph\u00f2ng th\u1ee7", "May m\u1eafn", "\u0110\u1ed3ng \u0111\u1ed9i"
    };

    private static final int TAB_MAIN = 0;
    private static final int TAB_BAG = 1;

    private static final int MAT_COLS = 6;
    private static final int MAT_ROWS = 3;
    private static final int MAT_SLOTS = MAT_COLS * MAT_ROWS; // 18 o (6x3)

    private static final int MAX_UPGRADE_LEVEL = 16;
    private static final int MAX_STONES_TOTAL = 20;
    private static final int MAX_STONE_TYPES = 4;

    private static final int FOCUS_CUR_EQUIP = -2;
    private static final int FOCUS_NEXT_EQUIP = -1;
    // >= 0: chi so o 0..17 trong luoi nguyen lieu 6x3

    // Bang mau chuan cua Mobi Army 2 (dong bo voi TradeScreen / EquipScreen / BaseScreen)
    private static final int COL_PANEL_DARK = 1521982;   // 0x17395E
    private static final int COL_PANEL_MID = 2378093;    // 0x24496D
    private static final int COL_PANEL_STEEL = 4156571;  // 0x3F6C9B
    private static final int COL_PANEL_BORDER = 6985149; // 0x6A95BD
    private static final int COL_SLOT_BG = 0x153152;
    private static final int COL_SLOT_LINE = 0x5584B0;
    private static final int COL_SLOT_STAR = 0x284D76;
    private static final int COL_SELECT = 16767817;      // 0xFFD889
    private static final int COL_IN_USE = 0x00E676;
    private static final int COL_INSURANCE = 0x4FC3F7;

    private static final int[] SPARK_COLORS = new int[]{
        0xFFFFFF, 16768329, 0xFF9900, 0xFF6600, 0xFF3300, 0xFF0000
    };
    private static final int[] SUCCESS_BURST_COLORS = new int[]{
        0xFFFFFF, 0xFFF59D, 0xFFD54F, 0x00E5FF, 0x69F0AE
    };
    private static final int[] FAIL_BURST_COLORS = new int[]{
        0xFF8A80, 0xFF5252, 0xD32F2F, 0x90A4AE, 0x546E7A
    };
    // 16 huong toa tron (scaled x100) cho hieu ung no hat
    private static final int[] DIR16_X = new int[]{
        100, 92, 71, 38, 0, -38, -71, -92, -100, -92, -71, -38, 0, 38, 71, 92
    };
    private static final int[] DIR16_Y = new int[]{
        0, 38, 71, 92, 100, 92, 71, 38, 0, -38, -71, -92, -100, -92, -71, -38
    };

    private static final int ANIM_PHASE_FLY = 0;
    private static final int ANIM_PHASE_FORGE = 1;
    private static final int ANIM_PHASE_BURST = 2;

    private static final class FlyingPiece {
        int slotIndex; // >= 0: o trong luoi 6x3, -1: trang bi, -2: nguyen lieu duc lo
        int startX, startY;
        int arcX, arcY;
        int delay;
        int duration;
        short itemId;
        boolean isInsurance;
        boolean isEquip;
        Image icon;
    }

    // Bang tinh toan nang cap khop 100% voi EquipmentUpgradeManager tren server
    private static final int[] STONE_POINTS = new int[]{
        1, 4, 16, 64, 256, 1024, 4096, 16384, 65536, 262144, 1048576, 4194304
    };
    private static final int[] REQ_POINTS_TYPE_0_5 = new int[]{
        18, 42, 132, 627, 864, 1360, 2816, 13824, 17792, 26880, 54016, 267264, 315392, 489472, 1032192, 4587520
    };
    private static final int[] REQ_POINTS_TYPE_1_2 = new int[]{
        4, 9, 33, 132, 177, 256, 656, 2880, 3968, 6016, 13440, 54144, 71680, 108544, 225280, 1032192
    };
    private static final int[] REQ_POINTS_TYPE_OTHER = new int[]{
        6, 14, 50, 256, 320, 512, 1024, 5120, 6016, 9088, 19904, 86016, 108544, 166912, 360448, 1589248
    };
    private static final int[] MAX_RATES = new int[]{
        80, 75, 70, 65, 60, 55, 50, 45, 40, 35, 30, 25, 20, 15, 10, 5
    };
    private static final long[] UPGRADE_PRICE = new long[]{
        15540L, 31260L, 53960L, 98810L, 155920L, 220800L, 304480L, 354720L,
        433760L, 506400L, 1120480L, 2017920L, 3461760L, 5684160L, 12026240L, 15039360L
    };
    private static final int[] INSURANCE_MAX_LEVEL = new int[]{8, 12, 15, 16};

    private static final String[] STAT_NAMES = new String[]{
        "HP", "T\u1ea5n c\u00f4ng", "Ph\u00f2ng th\u1ee7", "May m\u1eafn", "\u0110\u1ed3ng \u0111\u1ed9i"
    };

    private static final class MaterialSlot {
        short itemId;
        int qty;
        boolean isInsurance;

        MaterialSlot(short itemId, int qty, boolean isInsurance) {
            this.itemId = itemId;
            this.qty = qty;
            this.isInsurance = isInsurance;
        }
    }

    private int mode = MODE_UPGRADE;
    private int activeTab = TAB_MAIN;
    private BaseScreen prevScreen;

    // Trang bi dang dat vao (luu theo DB key de khong mat tham chieu khi server gui lai ruong)
    private int selectedEquipKey = -1;
    private ItemTemplate selectedEquip = null;

    // Nguyen lieu (da + bao hiem) trong luoi 6x3 cho che do Nang cap
    private final Vector materialSlots = new Vector(); // Vector<MaterialSlot>

    // Thong tin Duc lo nhan tu server (cmd 13 action 0)
    private boolean punchInfoLoaded = false;
    private int punchXuCost = 0;
    private int punchLuongCost = 0;
    private double punchRate = 0.0;
    private int punchMaxSlots = 10;
    private GameHelper43[] punchReqItems = null;

    // Thong tin Dich chuyen & Tinh luyen nhan tu server (cmd 13 action 2, 3, 4)
    private boolean refineInfoLoaded = false;
    private boolean refineValid = false;
    private byte refineLevel = -1;
    private byte refineBasePct = 0;
    private byte refineTotalPct = 0;
    private byte refineStatIndex = -1;
    private byte transferMaxPct = 0;
    private short transferItemId = ITEM_CHUYEN_TINH_THACH;
    private short transferNeedQty = 10;
    private short refineItemId = -1;
    private short refineNeedQty = 0;
    private int refineXuCost = 0;
    private int refineLuongCost = 0;
    private byte refineRate = 0;
    private byte refineNextStepBonus = 0;
    private final int[] totalRefineBuffs = new int[5];
    private byte pendingRefineLevel = -1;
    private byte pendingRefineBasePct = 0;
    private byte pendingRefineTotalPct = 0;

    // Hieu ung dang dap do / dang duc lo (3 pha: bay vao -> ren tu nang luong -> bung no ket qua)
    private boolean animating = false;
    private int animPhase = ANIM_PHASE_FLY;
    private int animTick = 0;
    private int animFlyDuration = 24;
    private int animTargetX = 0;
    private int animTargetY = 0;
    private int animTargetSize = 26;
    private int animHoleX = 0;
    private int animHoleY = 0;
    private int animHoleSize = 20;
    private int animHammerItemId = 145;
    private byte animOldLevel = 0;
    private int animOldHoles = 0;
    private int animImpactFlash = 0;
    private boolean animResultOk = false;
    private String animBannerText = "";
    private FlyingPiece[] flyingPieces = null;
    private Boolean pendingSuccess = null;
    private byte pendingNewLevel = 0;
    private String pendingResultMsg = null;

    // Dieu huong Tab 0
    private int mainFocus = FOCUS_CUR_EQUIP;
    private int detailScrollY = 0;
    private int detailMaxScroll = 0;
    private boolean detailDragging = false;
    private int detailDragStartY = 0;
    private int detailDragBaseScroll = 0;

    // Tab 1: Hanh trang
    private final Vector bagItems = new Vector(); // Vector<ItemTemplate>
    private int[] requestedIconIds = new int[64];
    private int requestedIconCount = 0;
    private int bagSel = 0;
    private int bagScrollY = 0;
    private int bagTargetScrollY = 0;
    private int bagDragStartY = 0;
    private int bagDragBaseScroll = 0;
    private boolean bagDragging = false;

    // Bo cuc (tinh dong theo kich thuoc man hinh)
    private int frameTiles;
    private int boxX, boxY, boxW, boxH;
    private int headerTabX, headerTabY, headerTabW, headerTabH;
    private int leftArrowX, leftArrowY, rightArrowX, rightArrowY, arrowSize;

    // Tab 0 layout
    private int innerX, innerY, innerW, innerH;
    private int leftColW;
    private int matCell;
    private int curSlotX, curSlotY, nextSlotX, nextSlotY, equipSlotSize;
    private int matGridX, matGridY, matGridW, matGridH;
    private int infoTextY;
    private int rightBoxX, rightBoxY, rightBoxW, rightBoxH;

    // Tab 1 layout
    private int bagGridX, bagGridY, bagGridW, bagGridH, bagCols, bagCell;

    private BlacksmithScreen() {
    }

    public static BlacksmithScreen getInstance() {
        if (instance == null) {
            instance = new BlacksmithScreen();
        }
        return instance;
    }

    public static boolean isOpen() {
        return instance != null && GameCanvas.var_game_BaseScreen_a == instance;
    }

    public static void resetSession() {
        if (instance != null) {
            instance.selectedEquipKey = -1;
            instance.selectedEquip = null;
            instance.materialSlots.removeAllElements();
            instance.bagItems.removeAllElements();
            instance.clearRequestedIcons();
            instance.animating = false;
            instance.animPhase = ANIM_PHASE_FLY;
            instance.flyingPieces = null;
            instance.pendingSuccess = null;
            instance.pendingResultMsg = null;
            instance.punchInfoLoaded = false;
            instance.punchReqItems = null;
            instance.refineInfoLoaded = false;
            instance.refineValid = false;
            instance.refineLevel = -1;
            instance.refineBasePct = 0;
            instance.refineTotalPct = 0;
            for (int i = 0; i < instance.totalRefineBuffs.length; ++i) {
                instance.totalRefineBuffs[i] = 0;
            }
            instance.prevScreen = null;
        }
    }

    public static void openUpgrade(BaseScreen parent) {
        getInstance().openMode(MODE_UPGRADE, parent);
    }

    public static void openPunch(BaseScreen parent) {
        getInstance().openMode(MODE_PUNCH, parent);
    }

    public static void openTransfer(BaseScreen parent) {
        getInstance().openMode(MODE_TRANSFER, parent);
    }

    public static void openRefine(BaseScreen parent) {
        getInstance().openMode(MODE_REFINE, parent);
    }

    private void openMode(int targetMode, BaseScreen parent) {
        this.mode = targetMode;
        this.activeTab = TAB_MAIN;
        this.selectedEquipKey = -1;
        this.selectedEquip = null;
        this.materialSlots.removeAllElements();
        this.punchInfoLoaded = false;
        this.punchXuCost = 0;
        this.punchLuongCost = 0;
        this.punchRate = 0.0;
        this.punchMaxSlots = 10;
        this.punchReqItems = null;
        this.refineInfoLoaded = false;
        this.refineValid = false;
        this.refineLevel = -1;
        this.refineBasePct = 0;
        this.refineTotalPct = 0;
        this.refineStatIndex = -1;
        this.transferMaxPct = 0;
        this.transferItemId = ITEM_CHUYEN_TINH_THACH;
        this.transferNeedQty = 10;
        this.refineItemId = -1;
        this.refineNeedQty = 0;
        this.refineXuCost = 0;
        this.refineLuongCost = 0;
        this.refineRate = 0;
        this.refineNextStepBonus = 0;
        this.animating = false;
        this.animPhase = ANIM_PHASE_FLY;
        this.animTick = 0;
        this.flyingPieces = null;
        this.pendingSuccess = null;
        this.pendingResultMsg = null;
        this.mainFocus = FOCUS_CUR_EQUIP;
        this.detailScrollY = 0;
        this.bagSel = 0;
        this.bagScrollY = 0;
        this.bagTargetScrollY = 0;

        BaseScreen cur = parent != null ? parent : GameCanvas.var_game_BaseScreen_a;
        if (cur != null && cur != this) {
            this.prevScreen = cur;
        } else if (this.prevScreen == null) {
            this.prevScreen = MenuScreen.var_game_MenuScreen_a;
        }
        if (this.prevScreen == MenuScreen.var_game_MenuScreen_a && MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.var_boolean_b = true;
        }
        this.clearRequestedIcons();
        this.refreshBagItems();
        if (this.mode == MODE_PUNCH) {
            this.requestSpecialIcon(145);
            this.requestSpecialIcon(146);
        } else if (this.isRefinementMode()) {
            this.requestSpecialIcon(ITEM_TU_TINH_SO);
            this.requestSpecialIcon(ITEM_TU_TINH_TRUNG);
            this.requestSpecialIcon(ITEM_TU_TINH_CAO);
            this.requestSpecialIcon(ITEM_CHUYEN_TINH_THACH);
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendRefineInfo(-1);
        }
        this.rebuildCommands();
        GameCanvas.d();
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeBlacksmithBusy(true);
        this.b_();
    }

    public void closeScreen() {
        if (this.animating) {
            return;
        }
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeBlacksmithBusy(false);
        GameCanvas.d();
        BaseScreen back = this.prevScreen != null ? this.prevScreen : MenuScreen.var_game_MenuScreen_a;
        if (back == MenuScreen.var_game_MenuScreen_a && MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.var_boolean_b = false;
        }
        if (back != null) {
            back.b_();
        }
    }

    // ------------------------------------------------------------------
    // Callbacks tu GameHelper01 khi nhan goi tin tu server
    // ------------------------------------------------------------------

    public static void onInventoryUpdated() {
        if (instance == null || !isOpen()) {
            return;
        }
        instance.syncWithInventory();
    }

    public static void onUpgradeResult(boolean success, byte newLevel, String message) {
        if (instance == null) {
            return;
        }
        instance.pendingSuccess = Boolean.valueOf(success);
        instance.pendingNewLevel = newLevel;
        instance.pendingResultMsg = (message != null && message.length() > 0)
                ? message
                : (success ? "N\u00e2ng c\u1ea5p th\u00e0nh c\u00f4ng!" : "N\u00e2ng c\u1ea5p th\u1ea5t b\u1ea1i!");
    }

    public static void onPunchInfo(int xuCost, int luongCost, double rate, int maxSlots, GameHelper43[] reqItems) {
        if (instance == null) {
            return;
        }
        instance.punchXuCost = xuCost;
        instance.punchLuongCost = luongCost;
        instance.punchRate = rate;
        instance.punchMaxSlots = maxSlots > 0 ? maxSlots : 10;
        instance.punchReqItems = reqItems;
        instance.punchInfoLoaded = true;
        if (reqItems != null) {
            for (int i = 0; i < reqItems.length; ++i) {
                if (reqItems[i] != null) {
                    instance.requestSpecialIcon(reqItems[i].int_a());
                }
            }
        }
        instance.rebuildCommands();
    }

    public static void onPunchResult(boolean success, String message) {
        if (instance == null) {
            return;
        }
        instance.pendingSuccess = Boolean.valueOf(success);
        instance.pendingResultMsg = (message != null && message.length() > 0)
                ? message
                : (success ? "\u0110\u1ee5c l\u1ed7 th\u00e0nh c\u00f4ng!" : "\u0110\u1ee5c l\u1ed7 th\u1ea5t b\u1ea1i!");
    }

    public static void onRefineInfo(boolean valid, byte refLv, byte refBase, byte refTotal, byte statIdx,
                                    byte maxPct, short trItemId, short trNeed, short rfItemId, short rfNeed,
                                    int rfXu, int rfLuong, byte rfRate, byte rfStep, int[] totals) {
        if (instance == null) {
            return;
        }
        instance.refineValid = valid;
        instance.refineLevel = refLv;
        instance.refineBasePct = refBase;
        instance.refineTotalPct = refTotal;
        instance.refineStatIndex = statIdx;
        instance.transferMaxPct = maxPct;
        instance.transferItemId = trItemId;
        instance.transferNeedQty = trNeed;
        instance.refineItemId = rfItemId;
        instance.refineNeedQty = rfNeed;
        instance.refineXuCost = rfXu;
        instance.refineLuongCost = rfLuong;
        instance.refineRate = rfRate;
        instance.refineNextStepBonus = rfStep;
        if (totals != null) {
            for (int i = 0; i < 5 && i < totals.length; ++i) {
                instance.totalRefineBuffs[i] = totals[i];
            }
        }
        if (instance.selectedEquipKey >= 0) {
            instance.refineInfoLoaded = true;
        }
        if (trItemId > 0) {
            instance.requestSpecialIcon(trItemId);
        }
        if (rfItemId > 0) {
            instance.requestSpecialIcon(rfItemId);
        }
        instance.rebuildCommands();
    }

    public static void onRefineActionResult(byte action, boolean success, byte refLv, byte refBase,
                                            byte refTotal, String message, int[] totals) {
        if (instance == null) {
            return;
        }
        instance.pendingSuccess = Boolean.valueOf(success);
        instance.pendingRefineLevel = refLv;
        instance.pendingRefineBasePct = refBase;
        instance.pendingRefineTotalPct = refTotal;
        if (totals != null) {
            for (int i = 0; i < 5 && i < totals.length; ++i) {
                instance.totalRefineBuffs[i] = totals[i];
            }
        }
        String fallback = (action == 3)
                ? (success ? "D\u1ecbch chuy\u1ec3n th\u00e0nh c\u00f4ng!" : "D\u1ecbch chuy\u1ec3n th\u1ea5t b\u1ea1i!")
                : (success ? "Tinh luy\u1ec7n th\u00e0nh c\u00f4ng!" : "Tinh luy\u1ec7n th\u1ea5t b\u1ea1i!");
        instance.pendingResultMsg = (message != null && message.length() > 0) ? message : fallback;
    }

    private boolean isRefinementMode() {
        return this.mode == MODE_TRANSFER || this.mode == MODE_REFINE;
    }

    private static boolean isRefineMaterialId(int id) {
        return id == ITEM_TU_TINH_SO || id == ITEM_TU_TINH_TRUNG
                || id == ITEM_TU_TINH_CAO || id == ITEM_CHUYEN_TINH_THACH;
    }

    private static String getRefineStoneShortName(int id) {
        if (id == ITEM_TU_TINH_SO) return "T\u1eed Tinh S\u01a1";
        if (id == ITEM_TU_TINH_TRUNG) return "T\u1eed Tinh Trung";
        if (id == ITEM_TU_TINH_CAO) return "T\u1eed Tinh Cao";
        if (id == ITEM_CHUYEN_TINH_THACH) return "Chuy\u1ec3n Tinh";
        return "Tinh Th\u1ea1ch";
    }

    // ------------------------------------------------------------------
    // Helpers phan loai & tinh toan nang cap / duc lo
    // ------------------------------------------------------------------

    public static boolean isStoneId(int id) {
        return (id >= 105 && id <= 116) || (id >= 135 && id <= 144);
    }

    public static int getStoneLevel(int id) {
        if (id >= 105 && id <= 116) {
            return id - 105 + 1;
        }
        if (id >= 135 && id <= 144) {
            return id - 135 + 1;
        }
        return 0;
    }

    public static boolean isInsuranceId(int id) {
        return (id >= 117 && id <= 120) || (id >= 131 && id <= 134);
    }

    public static int getInsuranceLevel(int id) {
        if (id >= 117 && id <= 120) {
            return id - 117 + 1;
        }
        if (id >= 131 && id <= 134) {
            return id - 131 + 1;
        }
        return 0;
    }

    public static boolean isInsuranceApplicable(int insuranceId, int curLevel) {
        int lvl = getInsuranceLevel(insuranceId);
        if (lvl < 1 || lvl > INSURANCE_MAX_LEVEL.length) {
            return false;
        }
        return curLevel <= INSURANCE_MAX_LEVEL[lvl - 1];
    }

    private static boolean isPunchMaterialId(int id) {
        return id == 145 || id == 146;
    }

    private static int getPointsForLevel(int level) {
        if (level >= 1 && level <= 4) return 3;
        if (level >= 5 && level <= 8) return 4;
        if (level >= 9 && level <= 12) return 5;
        if (level >= 13 && level <= 15) return 9;
        if (level == 16) return 17;
        return 0;
    }

    private static int getMilestonePercentBonus(int level, int statIdx) {
        if (statIdx != 0 && statIdx != 1) return 0;
        if (level == 4) return 1;
        if (level == 8) return 2;
        if (level == 12) return 3;
        if (level == 15) return 4;
        if (level == 16) return 7;
        return 0;
    }

    private ItemTemplate findEquipByKey(int key) {
        if (key < 0 || EquipScreen.var_java_util_Vector_a == null) {
            return null;
        }
        Vector all = EquipScreen.var_java_util_Vector_a;
        for (int i = 0; i < all.size(); ++i) {
            ItemTemplate it = (ItemTemplate) all.elementAt(i);
            if (it != null && !it.var_boolean_d && it.var_int_a == key) {
                return it;
            }
        }
        return null;
    }

    private ItemTemplate findSpecialById(int itemId) {
        if (EquipScreen.var_java_util_Vector_a == null) {
            return null;
        }
        Vector all = EquipScreen.var_java_util_Vector_a;
        for (int i = 0; i < all.size(); ++i) {
            ItemTemplate it = (ItemTemplate) all.elementAt(i);
            if (it != null && it.var_boolean_d && it.var_short_a == itemId) {
                return it;
            }
        }
        return null;
    }

    private int getSpecialQtyInBag(int itemId) {
        ItemTemplate it = findSpecialById(itemId);
        return (it != null && it.var_int_b > 0) ? it.var_int_b : 0;
    }

    private int getUsedSpecialQty(int itemId) {
        int total = 0;
        for (int i = 0; i < this.materialSlots.size(); ++i) {
            MaterialSlot ms = (MaterialSlot) this.materialSlots.elementAt(i);
            if (ms.itemId == itemId) {
                total += ms.qty;
            }
        }
        return total;
    }

    private int getTotalSelectedStones() {
        int total = 0;
        for (int i = 0; i < this.materialSlots.size(); ++i) {
            MaterialSlot ms = (MaterialSlot) this.materialSlots.elementAt(i);
            if (!ms.isInsurance) {
                total += ms.qty;
            }
        }
        return total;
    }

    private int getDistinctStoneTypeCount() {
        int[] seen = new int[MAT_SLOTS];
        int count = 0;
        for (int i = 0; i < this.materialSlots.size(); ++i) {
            MaterialSlot ms = (MaterialSlot) this.materialSlots.elementAt(i);
            if (ms.isInsurance) continue;
            boolean dup = false;
            for (int k = 0; k < count; ++k) {
                if (seen[k] == ms.itemId) {
                    dup = true;
                    break;
                }
            }
            if (!dup && count < seen.length) {
                seen[count++] = ms.itemId;
            }
        }
        return count;
    }

    private boolean hasStoneType(int itemId) {
        for (int i = 0; i < this.materialSlots.size(); ++i) {
            MaterialSlot ms = (MaterialSlot) this.materialSlots.elementAt(i);
            if (!ms.isInsurance && ms.itemId == itemId) {
                return true;
            }
        }
        return false;
    }

    private int getSelectedInsuranceId() {
        for (int i = 0; i < this.materialSlots.size(); ++i) {
            MaterialSlot ms = (MaterialSlot) this.materialSlots.elementAt(i);
            if (ms.isInsurance) {
                return ms.itemId;
            }
        }
        return -1;
    }

    private boolean isEquipMaxUpgrade() {
        return this.selectedEquip != null && this.selectedEquip.h >= MAX_UPGRADE_LEVEL;
    }

    private long getUpgradePrice() {
        if (this.selectedEquip == null) {
            return 0L;
        }
        int lv = this.selectedEquip.h;
        if (lv < 0) lv = 0;
        if (lv >= UPGRADE_PRICE.length) {
            return UPGRADE_PRICE[UPGRADE_PRICE.length - 1];
        }
        return UPGRADE_PRICE[lv];
    }

    private int getUpgradeSuccessRate() {
        if (this.selectedEquip == null || isEquipMaxUpgrade()) {
            return 0;
        }
        long totalPts = 0L;
        for (int i = 0; i < this.materialSlots.size(); ++i) {
            MaterialSlot ms = (MaterialSlot) this.materialSlots.elementAt(i);
            if (ms.isInsurance) continue;
            int stoneLv = getStoneLevel(ms.itemId);
            if (stoneLv >= 1 && stoneLv <= STONE_POINTS.length) {
                totalPts += (long) STONE_POINTS[stoneLv - 1] * (long) ms.qty;
            }
        }
        if (totalPts <= 0L) {
            return 0;
        }
        int lv = this.selectedEquip.h;
        if (lv < 0) lv = 0;
        int type = this.selectedEquip.var_byte_a;
        int req;
        if (type == 0 || type == 5) {
            req = lv < REQ_POINTS_TYPE_0_5.length ? REQ_POINTS_TYPE_0_5[lv] : REQ_POINTS_TYPE_0_5[REQ_POINTS_TYPE_0_5.length - 1];
        } else if (type == 1 || type == 2) {
            req = lv < REQ_POINTS_TYPE_1_2.length ? REQ_POINTS_TYPE_1_2[lv] : REQ_POINTS_TYPE_1_2[REQ_POINTS_TYPE_1_2.length - 1];
        } else {
            req = lv < REQ_POINTS_TYPE_OTHER.length ? REQ_POINTS_TYPE_OTHER[lv] : REQ_POINTS_TYPE_OTHER[REQ_POINTS_TYPE_OTHER.length - 1];
        }
        int raw = (int) (totalPts * 100L / (long) req);
        int cap = lv < MAX_RATES.length ? MAX_RATES[lv] : MAX_RATES[MAX_RATES.length - 1];
        return Math.min(raw, cap);
    }

    private int getCurrentHoles() {
        if (this.selectedEquip == null || this.selectedEquip.var_int_arr_c == null) {
            return 0;
        }
        return this.selectedEquip.var_int_arr_c.length;
    }

    private boolean isEquipMaxHoles() {
        return this.selectedEquip != null && this.punchInfoLoaded && getCurrentHoles() >= this.punchMaxSlots;
    }

    private void syncWithInventory() {
        if (this.selectedEquipKey >= 0) {
            this.selectedEquip = findEquipByKey(this.selectedEquipKey);
            if (this.selectedEquip == null) {
                this.selectedEquipKey = -1;
            }
        }
        // Dang chieu hieu ung dap do/duc lo thi khong cat materialSlots giua chung
        if (this.animating) {
            this.refreshBagItems();
            return;
        }
        // Cat bot nguyen lieu vuot qua so luong hien co trong ruong
        for (int i = this.materialSlots.size() - 1; i >= 0; --i) {
            MaterialSlot ms = (MaterialSlot) this.materialSlots.elementAt(i);
            int avail = getSpecialQtyInBag(ms.itemId);
            if (avail <= 0) {
                this.materialSlots.removeElementAt(i);
            }
        }
        // Dam bao tong so luong tung loai <= so luong trong ruong
        for (int i = this.materialSlots.size() - 1; i >= 0; --i) {
            MaterialSlot ms = (MaterialSlot) this.materialSlots.elementAt(i);
            int avail = getSpecialQtyInBag(ms.itemId);
            int used = getUsedSpecialQty(ms.itemId);
            if (used > avail) {
                int excess = used - avail;
                if (ms.qty <= excess) {
                    this.materialSlots.removeElementAt(i);
                } else {
                    ms.qty -= excess;
                }
            }
        }
        this.refreshBagItems();
        this.rebuildCommands();
    }

    private void clearRequestedIcons() {
        this.requestedIconCount = 0;
    }

    private void requestSpecialIcon(int itemId) {
        if (itemId < 0 || GameHelper37.boolean_a(itemId)) {
            return;
        }
        for (int i = 0; i < this.requestedIconCount; ++i) {
            if (this.requestedIconIds[i] == itemId) {
                return;
            }
        }
        if (this.requestedIconCount >= this.requestedIconIds.length) {
            int[] next = new int[this.requestedIconIds.length * 2];
            System.arraycopy(this.requestedIconIds, 0, next, 0, this.requestedIconIds.length);
            this.requestedIconIds = next;
        }
        this.requestedIconIds[this.requestedIconCount++] = itemId;
        ConnectionWatchdog.game_ConnectionWatchdog_a().a((byte) 0, (short) itemId, (byte) -1);
    }

    private void ensureSpecialIcon(ItemTemplate it) {
        if (it == null || !it.var_boolean_d || it.var_javax_microedition_lcdui_Image_a != null) {
            return;
        }
        if (GameHelper37.boolean_a(it.var_short_a)) {
            it.var_javax_microedition_lcdui_Image_a = GameHelper37.javax_microedition_lcdui_Image_a(it.var_short_a);
        } else {
            this.requestSpecialIcon(it.var_short_a);
        }
    }

    private void refreshBagItems() {
        this.bagItems.removeAllElements();
        Vector all = EquipScreen.var_java_util_Vector_a;
        if (all == null) {
            this.bagSel = 0;
            return;
        }
        Vector equips = new Vector();
        Vector insurances = new Vector();
        Vector stones = new Vector();
        Vector punchMats = new Vector();

        for (int i = 0; i < all.size(); ++i) {
            ItemTemplate it = (ItemTemplate) all.elementAt(i);
            if (it == null) continue;
            if (!it.var_boolean_d) {
                if (this.mode == MODE_UPGRADE) {
                    if (it.var_byte_d == 0) {
                        equips.addElement(it);
                    }
                } else if (this.isRefinementMode()) {
                    if (it.var_byte_d == 0 && it.var_byte_a >= 0 && it.var_byte_a <= 4) {
                        equips.addElement(it);
                    }
                } else {
                    equips.addElement(it);
                }
            } else if (it.var_int_b > 0) {
                if (this.mode == MODE_UPGRADE) {
                    if (isInsuranceId(it.var_short_a)) {
                        this.ensureSpecialIcon(it);
                        insurances.addElement(it);
                    } else if (isStoneId(it.var_short_a)) {
                        this.ensureSpecialIcon(it);
                        stones.addElement(it);
                    }
                } else if (this.isRefinementMode()) {
                    if (isRefineMaterialId(it.var_short_a)) {
                        this.ensureSpecialIcon(it);
                        punchMats.addElement(it);
                    }
                } else {
                    if (isPunchMaterialId(it.var_short_a)) {
                        this.ensureSpecialIcon(it);
                        punchMats.addElement(it);
                    }
                }
            }
        }

        for (int i = 0; i < equips.size(); ++i) this.bagItems.addElement(equips.elementAt(i));
        for (int i = 0; i < insurances.size(); ++i) this.bagItems.addElement(insurances.elementAt(i));
        for (int i = 0; i < stones.size(); ++i) this.bagItems.addElement(stones.elementAt(i));
        for (int i = 0; i < punchMats.size(); ++i) this.bagItems.addElement(punchMats.elementAt(i));

        if (this.bagSel >= this.bagItems.size()) {
            this.bagSel = Math.max(0, this.bagItems.size() - 1);
        }
    }

    private ItemTemplate getSelectedBagItem() {
        if (this.bagSel >= 0 && this.bagSel < this.bagItems.size()) {
            return (ItemTemplate) this.bagItems.elementAt(this.bagSel);
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Thao tac chon / bo trang bi & nguyen lieu
    // ------------------------------------------------------------------

    private void switchTab(int tab) {
        if (this.animating) {
            return;
        }
        this.activeTab = (tab == TAB_BAG) ? TAB_BAG : TAB_MAIN;
        this.detailScrollY = 0;
        if (this.activeTab == TAB_BAG) {
            this.refreshBagItems();
        }
        this.rebuildCommands();
    }

    private void selectEquipForForge(ItemTemplate eq) {
        if (eq == null || eq.var_boolean_d) {
            return;
        }
        if (this.mode == MODE_UPGRADE && eq.var_byte_d != 0) {
            GameCanvas.void_a("Kh\u00f4ng th\u1ec3 n\u00e2ng c\u1ea5p c\u1ea3i trang!");
            return;
        }
        if (this.isRefinementMode() && (eq.var_byte_d != 0 || eq.var_byte_a < 0 || eq.var_byte_a > 4)) {
            GameCanvas.void_a("Trang b\u1ecb n\u00e0y kh\u00f4ng th\u1ec3 d\u1ecbch chuy\u1ec3n / tinh luy\u1ec7n!");
            return;
        }
        if (this.selectedEquipKey == eq.var_int_a) {
            // Bam lai -> thao ra
            this.selectedEquipKey = -1;
            this.selectedEquip = null;
            this.punchInfoLoaded = false;
            this.punchReqItems = null;
            this.refineInfoLoaded = false;
            this.refineValid = false;
            this.refineLevel = -1;
            this.rebuildCommands();
            return;
        }
        this.selectedEquipKey = eq.var_int_a;
        this.selectedEquip = eq;
        this.mainFocus = FOCUS_CUR_EQUIP;
        this.detailScrollY = 0;

        if (this.mode == MODE_PUNCH) {
            this.punchInfoLoaded = false;
            this.punchXuCost = 0;
            this.punchLuongCost = 0;
            this.punchRate = 0.0;
            this.punchReqItems = null;
            ConnectionWatchdog.game_ConnectionWatchdog_a().h(eq.var_int_a);
        } else if (this.isRefinementMode()) {
            this.refineInfoLoaded = false;
            this.refineValid = false;
            this.refineLevel = -1;
            this.refineBasePct = 0;
            this.refineTotalPct = 0;
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendRefineInfo(eq.var_int_a);
        }
        // Chuyen ve tab chinh cho nguoi choi xem ngay
        this.activeTab = TAB_MAIN;
        this.rebuildCommands();
    }

    private void toggleBagSelection(final ItemTemplate it) {
        if (it == null || this.animating) {
            return;
        }
        if (!it.var_boolean_d) {
            selectEquipForForge(it);
            return;
        }
        if (this.mode == MODE_PUNCH || this.isRefinementMode()) {
            // Vat pham duc lo / tinh luyen tu dong tru khi thuc hien, chi xem thong tin
            String msg = (it.var_java_lang_String_a != null ? it.var_java_lang_String_a : "")
                    + "\nS\u1ed1 l\u01b0\u1ee3ng: " + it.var_int_b
                    + (it.var_java_lang_String_b != null && it.var_java_lang_String_b.length() > 0 ? ("\n" + it.var_java_lang_String_b) : "");
            GameCanvas.void_a(msg);
            return;
        }

        // Che do Nang cap: xu ly Bao hiem
        if (isInsuranceId(it.var_short_a)) {
            int curIns = getSelectedInsuranceId();
            if (curIns == it.var_short_a) {
                removeInsurance();
                this.rebuildCommands();
                return;
            }
            if (this.selectedEquip != null && !isInsuranceApplicable(it.var_short_a, this.selectedEquip.h)) {
                GameCanvas.void_a("Lo\u1ea1i b\u1ea3o hi\u1ec3m n\u00e0y kh\u00f4ng \u00e1p d\u1ee5ng cho c\u1ea5p +" + this.selectedEquip.h + "!");
                return;
            }
            removeInsurance();
            if (this.materialSlots.size() >= MAT_SLOTS) {
                GameCanvas.void_a("Khung nguy\u00ean li\u1ec7u \u0111\u00e3 \u0111\u1ea7y 18 \u00f4!");
                return;
            }
            // Dat bao hiem o dau luoi (giong anh NSO)
            this.materialSlots.insertElementAt(new MaterialSlot(it.var_short_a, 1, true), 0);
            this.rebuildCommands();
            return;
        }

        // Che do Nang cap: xu ly Da nang cap
        if (isStoneId(it.var_short_a)) {
            int avail = it.var_int_b - getUsedSpecialQty(it.var_short_a);
            if (avail <= 0) {
                // Neu da bo het loai da nay -> goi y thao loai da nay ra
                removeAllOfMaterial(it.var_short_a);
                this.rebuildCommands();
                return;
            }
            if (!hasStoneType(it.var_short_a) && getDistinctStoneTypeCount() >= MAX_STONE_TYPES) {
                GameCanvas.void_a("Ch\u1ec9 \u0111\u01b0\u1ee3c d\u00f9ng t\u1ed1i \u0111a " + MAX_STONE_TYPES + " lo\u1ea1i \u0111\u00e1 c\u00f9ng l\u00fac!");
                return;
            }
            int remainCap = MAX_STONES_TOTAL - getTotalSelectedStones();
            if (remainCap <= 0) {
                GameCanvas.void_a("T\u1ed1i \u0111a " + MAX_STONES_TOTAL + " vi\u00ean \u0111\u00e1 cho 1 l\u1ea7n n\u00e2ng c\u1ea5p!");
                return;
            }
            final int maxAdd = Math.min(avail, remainCap);
            if (maxAdd == 1) {
                addStonesToSlots(it.var_short_a, 1);
                this.rebuildCommands();
                return;
            }
            // Mo khung nhap so luong (mac dinh 1 de bam OK nhanh hoac go so bat ky)
            GameCanvas.var_game_InputScreen_a.a("Nh\u1eadp s\u1ed1 vi\u00ean (1-" + maxAdd + "):", new IActionListener() {
                public void a() {
                    int qty = 1;
                    try {
                        qty = Integer.parseInt(GameCanvas.var_game_InputScreen_a.a.java_lang_String_a().trim());
                    } catch (Exception ignored) {
                    }
                    GameCanvas.d();
                    if (qty <= 0) qty = 1;
                    if (qty > maxAdd) qty = maxAdd;
                    addStonesToSlots(it.var_short_a, qty);
                    rebuildCommands();
                }
            }, new IActionListener() {
                public void a() {
                    GameCanvas.d();
                }
            }, 1);
            GameCanvas.var_game_InputScreen_a.a.a("1");
            GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_InputScreen_a;
        }
    }

    private void addStonesToSlots(short itemId, int qty) {
        int remaining = qty;
        // Dien moi vien 1 o giong giao dien NSO neu con o trong
        while (remaining > 0 && this.materialSlots.size() < MAT_SLOTS) {
            this.materialSlots.addElement(new MaterialSlot(itemId, 1, false));
            --remaining;
        }
        // Neu da kin 18 o nhung van con trong han muc 20 vien -> cong don vao o cung loai cuoi cung
        if (remaining > 0) {
            for (int i = this.materialSlots.size() - 1; i >= 0; --i) {
                MaterialSlot ms = (MaterialSlot) this.materialSlots.elementAt(i);
                if (!ms.isInsurance && ms.itemId == itemId) {
                    ms.qty += remaining;
                    break;
                }
            }
        }
    }

    private void removeInsurance() {
        for (int i = this.materialSlots.size() - 1; i >= 0; --i) {
            MaterialSlot ms = (MaterialSlot) this.materialSlots.elementAt(i);
            if (ms.isInsurance) {
                this.materialSlots.removeElementAt(i);
            }
        }
    }

    private void removeAllOfMaterial(short itemId) {
        for (int i = this.materialSlots.size() - 1; i >= 0; --i) {
            MaterialSlot ms = (MaterialSlot) this.materialSlots.elementAt(i);
            if (ms.itemId == itemId) {
                this.materialSlots.removeElementAt(i);
            }
        }
    }

    private void handleMainSelectAction() {
        if (this.animating) {
            return;
        }
        if (this.mode == MODE_PUNCH || this.isRefinementMode()) {
            // Bam Chon -> sang Hanh trang de chon/doi trang bi
            switchTab(TAB_BAG);
            return;
        }
        if (this.mainFocus == FOCUS_CUR_EQUIP) {
            if (this.selectedEquip != null) {
                this.selectedEquipKey = -1;
                this.selectedEquip = null;
                this.detailScrollY = 0;
                this.rebuildCommands();
            } else {
                switchTab(TAB_BAG);
            }
        } else if (this.mainFocus == FOCUS_NEXT_EQUIP) {
            if (this.selectedEquip == null) {
                switchTab(TAB_BAG);
            }
        } else if (this.mainFocus >= 0 && this.mainFocus < this.materialSlots.size()) {
            this.materialSlots.removeElementAt(this.mainFocus);
            this.detailScrollY = 0;
            this.rebuildCommands();
        } else {
            // O trong -> chuyen sang Hanh trang de chon da/bao hiem
            switchTab(TAB_BAG);
        }
    }

    private void startForgeAction() {
        if (this.animating) {
            return;
        }
        if (this.mode == MODE_UPGRADE) {
            startUpgradeFlow();
        } else if (this.mode == MODE_PUNCH) {
            startPunchFlow();
        } else if (this.mode == MODE_TRANSFER) {
            startTransferFlow();
        } else if (this.mode == MODE_REFINE) {
            startRefineFlow();
        }
    }

    private void startTransferFlow() {
        if (this.selectedEquip == null) {
            GameCanvas.void_a("Vui l\u00f2ng sang H\u00e0nh trang ch\u1ecdn trang b\u1ecb c\u1ea7n d\u1ecbch chuy\u1ec3n!");
            return;
        }
        if (!this.refineInfoLoaded) {
            GameCanvas.void_a("\u0110ang t\u1ea3i th\u00f4ng tin trang b\u1ecb, vui l\u00f2ng ch\u1edd...");
            return;
        }
        if (!this.refineValid) {
            GameCanvas.void_a("Trang b\u1ecb n\u00e0y kh\u00f4ng th\u1ec3 d\u1ecbch chuy\u1ec3n!");
            return;
        }
        int have = getSpecialQtyInBag(this.transferItemId);
        if (have < this.transferNeedQty) {
            GameCanvas.void_a("C\u1ea7n \u0111\u1ee7 " + this.transferNeedQty + " Chuy\u1ec3n Tinh Th\u1ea1ch (\u0111ang c\u00f3 " + have + ")!");
            return;
        }
        String statName = (this.refineStatIndex >= 0 && this.refineStatIndex < REFINE_STAT_FULL.length)
                ? REFINE_STAT_FULL[this.refineStatIndex] : "ch\u1ec9 s\u1ed1";
        String msg = (this.refineLevel >= 0)
                ? ("D\u1ecbch chuy\u1ec3n l\u1ea1i " + this.selectedEquip.var_java_lang_String_a
                    + "?\nC\u1ea7n: " + this.transferNeedQty + " Chuy\u1ec3n Tinh Th\u1ea1ch"
                    + "\nRandom l\u1ea1i: 1-" + this.transferMaxPct + "% " + statName
                    + "\n(Gi\u1eef nguy\u00ean c\u1ea5p Tinh luy\u1ec7n " + this.refineLevel + ")")
                : ("D\u1ecbch chuy\u1ec3n " + this.selectedEquip.var_java_lang_String_a
                    + "?\nC\u1ea7n: " + this.transferNeedQty + " Chuy\u1ec3n Tinh Th\u1ea1ch"
                    + "\nNh\u1eadn: Tinh luy\u1ec7n 0 + Random 1-" + this.transferMaxPct + "% " + statName);
        GameCanvas.a(msg, new IActionListener() {
            public void a() {
                GameCanvas.d();
                sendTransferPacket();
            }
        }, new IActionListener() {
            public void a() {
                GameCanvas.d();
            }
        });
    }

    private void sendTransferPacket() {
        if (this.selectedEquip == null) {
            return;
        }
        this.computeLayout();
        this.prepareRefineAnimation(this.transferItemId);
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendTransferEquip(this.selectedEquip.var_int_a);
        this.rebuildCommands();
    }

    private void startRefineFlow() {
        if (this.selectedEquip == null) {
            GameCanvas.void_a("Vui l\u00f2ng sang H\u00e0nh trang ch\u1ecdn trang b\u1ecb c\u1ea7n tinh luy\u1ec7n!");
            return;
        }
        if (!this.refineInfoLoaded) {
            GameCanvas.void_a("\u0110ang t\u1ea3i th\u00f4ng tin tinh luy\u1ec7n, vui l\u00f2ng ch\u1edd...");
            return;
        }
        if (!this.refineValid) {
            GameCanvas.void_a("Trang b\u1ecb n\u00e0y kh\u00f4ng th\u1ec3 tinh luy\u1ec7n!");
            return;
        }
        if (this.refineLevel < 0) {
            GameCanvas.void_a("Trang b\u1ecb c\u1ea7n D\u1ecbch chuy\u1ec3n tr\u01b0\u1edbc khi tinh luy\u1ec7n!");
            return;
        }
        if (this.refineLevel >= MAX_REFINE_LEVEL) {
            GameCanvas.void_a("Trang b\u1ecb \u0111\u00e3 \u0111\u1ea1t Tinh luy\u1ec7n t\u1ed1i \u0111a (c\u1ea5p 9)!");
            return;
        }
        int have = getSpecialQtyInBag(this.refineItemId);
        if (have < this.refineNeedQty) {
            GameCanvas.void_a("Kh\u00f4ng \u0111\u1ee7 " + this.refineNeedQty + " " + getRefineStoneShortName(this.refineItemId) + " (\u0111ang c\u00f3 " + have + ")!");
            return;
        }
        if (this.refineXuCost > 0 && TerrainMidlet.myInfo != null && TerrainMidlet.myInfo.getTotalXu() < (long) this.refineXuCost) {
            GameCanvas.void_a("Kh\u00f4ng \u0111\u1ee7 xu \u0111\u1ec3 tinh luy\u1ec7n!");
            return;
        }
        if (this.refineLuongCost > 0 && TerrainMidlet.myInfo != null && TerrainMidlet.myInfo.getTotalLuong() < this.refineLuongCost) {
            GameCanvas.void_a("Kh\u00f4ng \u0111\u1ee7 l\u01b0\u1ee3ng \u0111\u1ec3 tinh luy\u1ec7n!");
            return;
        }
        String statName = (this.refineStatIndex >= 0 && this.refineStatIndex < REFINE_STAT_FULL.length)
                ? REFINE_STAT_FULL[this.refineStatIndex] : "ch\u1ec9 s\u1ed1";
        String msg = "Tinh luy\u1ec7n " + this.selectedEquip.var_java_lang_String_a + " l\u00ean c\u1ea5p " + (this.refineLevel + 1) + "?"
                + "\nNL: " + this.refineNeedQty + " " + getRefineStoneShortName(this.refineItemId)
                + "\nPh\u00ed: " + DataUtils.a(this.refineXuCost) + " xu + " + DataUtils.a(this.refineLuongCost) + " l\u01b0\u1ee3ng"
                + "\nT\u1ec9 l\u1ec7: " + this.refineRate + "% (Th\u1ea5t b\u1ea1i kh\u00f4ng t\u1ee5t c\u1ea5p)"
                + "\nTh\u00e0nh c\u00f4ng: +" + this.refineNextStepBonus + "% " + statName;
        GameCanvas.a(msg, new IActionListener() {
            public void a() {
                GameCanvas.d();
                sendRefinePacket();
            }
        }, new IActionListener() {
            public void a() {
                GameCanvas.d();
            }
        });
    }

    private void sendRefinePacket() {
        if (this.selectedEquip == null) {
            return;
        }
        this.computeLayout();
        this.prepareRefineAnimation(this.refineItemId);
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendRefineEquip(this.selectedEquip.var_int_a);
        this.rebuildCommands();
    }

    private void prepareRefineAnimation(short stoneId) {
        int s = this.equipSlotSize;
        int leftCenter = this.innerX + this.leftColW / 2;
        this.animating = true;
        this.animPhase = ANIM_PHASE_FLY;
        this.animTick = 0;
        this.animImpactFlash = 0;
        this.animOldLevel = this.selectedEquip != null ? this.selectedEquip.h : 0;
        this.animTargetX = leftCenter;
        this.animTargetY = this.curSlotY + s / 2;
        this.animTargetSize = s;
        this.pendingSuccess = null;
        this.pendingResultMsg = null;

        Image stoneIcon = null;
        ItemTemplate ref = findSpecialById(stoneId);
        if (ref != null && ref.var_javax_microedition_lcdui_Image_a != null) {
            stoneIcon = ref.var_javax_microedition_lcdui_Image_a;
        } else if (GameHelper37.boolean_a(stoneId)) {
            stoneIcon = GameHelper37.javax_microedition_lcdui_Image_a(stoneId);
        }

        int count = 4;
        FlyingPiece[] pieces = new FlyingPiece[count];
        int baseY = this.matGridY + this.matGridH / 2;
        int maxEnd = 18;
        for (int i = 0; i < count; ++i) {
            FlyingPiece fp = new FlyingPiece();
            fp.slotIndex = -2;
            fp.startX = leftCenter + (i - 1) * 22 - 10;
            fp.startY = baseY + (i % 2 == 0 ? 4 : 16);
            fp.arcX = (i < 2 ? -14 : 14);
            fp.arcY = -10;
            fp.delay = i * 3;
            fp.duration = 15;
            fp.itemId = stoneId;
            fp.isInsurance = (stoneId == ITEM_CHUYEN_TINH_THACH);
            fp.isEquip = false;
            fp.icon = stoneIcon;
            pieces[i] = fp;
            if (fp.delay + fp.duration > maxEnd) {
                maxEnd = fp.delay + fp.duration;
            }
        }
        this.flyingPieces = pieces;
        this.animFlyDuration = maxEnd + 2;
    }

    private void startUpgradeFlow() {
        if (this.selectedEquip == null) {
            GameCanvas.void_a("Vui l\u00f2ng sang H\u00e0nh trang ch\u1ecdn trang b\u1ecb c\u1ea7n n\u00e2ng c\u1ea5p!");
            return;
        }
        if (isEquipMaxUpgrade()) {
            GameCanvas.void_a("Trang b\u1ecb \u0111\u00e3 \u0111\u01b0\u1ee3c n\u00e2ng c\u1ea5p t\u1ed1i \u0111a!");
            return;
        }
        int totalStones = getTotalSelectedStones();
        if (totalStones <= 0) {
            GameCanvas.void_a("Vui l\u00f2ng sang H\u00e0nh trang ch\u1ecdn \u0111\u00e1 n\u00e2ng c\u1ea5p!");
            return;
        }
        int insId = getSelectedInsuranceId();
        if (insId > 0 && !isInsuranceApplicable(insId, this.selectedEquip.h)) {
            GameCanvas.void_a("Lo\u1ea1i b\u1ea3o hi\u1ec3m n\u00e0y kh\u00f4ng \u00e1p d\u1ee5ng cho c\u1ea5p +" + this.selectedEquip.h + "!");
            return;
        }
        long fee = getUpgradePrice();
        if (fee > 0L && TerrainMidlet.myInfo != null && TerrainMidlet.myInfo.getTotalXu() < fee) {
            GameCanvas.void_a("Kh\u00f4ng \u0111\u1ee7 xu! C\u1ea7n " + DataUtils.a(fee) + " xu.");
            return;
        }

        int rate = getUpgradeSuccessRate();
        String msg = "N\u00e2ng c\u1ea5p " + this.selectedEquip.var_java_lang_String_a + " l\u00ean +" + (this.selectedEquip.h + 1)
                + "?\nPh\u00ed: " + DataUtils.a(fee) + " xu"
                + "\nX\u00e1c su\u1ea5t th\u00e0nh c\u00f4ng: " + rate + "%"
                + (insId > 0 ? "\n(C\u00f3 d\u00f9ng B\u1ea3o hi\u1ec3m)" : "");
        GameCanvas.a(msg, new IActionListener() {
            public void a() {
                GameCanvas.d();
                sendUpgradePacket();
            }
        }, new IActionListener() {
            public void a() {
                GameCanvas.d();
            }
        });
    }

    private void sendUpgradePacket() {
        if (this.selectedEquip == null) {
            return;
        }
        // Gom nhom da theo stoneId de gui dung dinh dang Cmd 44
        int[] ids = new int[MAX_STONE_TYPES];
        int[] counts = new int[MAX_STONE_TYPES];
        int typeCount = 0;
        for (int i = 0; i < this.materialSlots.size(); ++i) {
            MaterialSlot ms = (MaterialSlot) this.materialSlots.elementAt(i);
            if (ms.isInsurance) continue;
            int found = -1;
            for (int k = 0; k < typeCount; ++k) {
                if (ids[k] == ms.itemId) {
                    found = k;
                    break;
                }
            }
            if (found >= 0) {
                counts[found] += ms.qty;
            } else if (typeCount < MAX_STONE_TYPES) {
                ids[typeCount] = ms.itemId;
                counts[typeCount] = ms.qty;
                ++typeCount;
            }
        }
        if (typeCount <= 0) {
            return;
        }
        int[] sendIds = new int[typeCount];
        int[] sendCounts = new int[typeCount];
        for (int i = 0; i < typeCount; ++i) {
            sendIds[i] = ids[i];
            sendCounts[i] = counts[i];
        }
        int insId = getSelectedInsuranceId();
        this.computeLayout();
        this.prepareUpgradeAnimation();
        ConnectionWatchdog.game_ConnectionWatchdog_a().a(this.selectedEquip.var_int_a, sendIds, sendCounts, insId);
        this.rebuildCommands();
    }

    private void prepareUpgradeAnimation() {
        int s = this.equipSlotSize;
        this.animating = true;
        this.animPhase = ANIM_PHASE_FLY;
        this.animTick = 0;
        this.animImpactFlash = 0;
        this.animOldLevel = this.selectedEquip != null ? this.selectedEquip.h : 0;
        this.animTargetX = this.nextSlotX + s / 2;
        this.animTargetY = this.nextSlotY + s / 2;
        this.animTargetSize = s;
        this.pendingSuccess = null;
        this.pendingResultMsg = null;

        int matCount = this.materialSlots.size();
        FlyingPiece[] pieces = new FlyingPiece[matCount + 1];

        // 0..matCount-1: Tat ca da & bao hiem trong luoi 6x3 bay vao o item dich
        int maxEnd = 20;
        for (int i = 0; i < matCount; ++i) {
            MaterialSlot ms = (MaterialSlot) this.materialSlots.elementAt(i);
            int row = i / MAT_COLS;
            int col = i % MAT_COLS;
            FlyingPiece fp = new FlyingPiece();
            fp.slotIndex = i;
            fp.startX = this.matGridX + col * this.matCell + this.matCell / 2;
            fp.startY = this.matGridY + row * this.matCell + this.matCell / 2;
            // Tao duong cong dep mat: cot trai vong nhe sang trai, cot phai vong sang phai
            fp.arcX = (col - 2) * 8 - 6;
            fp.arcY = -12 - row * 5;
            fp.delay = Math.min(i, 10);
            fp.duration = 16;
            fp.itemId = ms.itemId;
            fp.isInsurance = ms.isInsurance;
            fp.isEquip = false;
            ItemTemplate bagRef = findSpecialById(ms.itemId);
            fp.icon = (bagRef != null && bagRef.var_javax_microedition_lcdui_Image_a != null)
                    ? bagRef.var_javax_microedition_lcdui_Image_a
                    : (GameHelper37.boolean_a(ms.itemId) ? GameHelper37.javax_microedition_lcdui_Image_a(ms.itemId) : null);
            pieces[i] = fp;
            if (fp.delay + fp.duration > maxEnd) {
                maxEnd = fp.delay + fp.duration;
            }
        }

        // Trang bi hien tai cung bay tu o ben trai sang o item dich
        FlyingPiece eqPiece = new FlyingPiece();
        eqPiece.slotIndex = -1;
        eqPiece.startX = this.curSlotX + s / 2;
        eqPiece.startY = this.curSlotY + s / 2;
        eqPiece.arcX = 0;
        eqPiece.arcY = -14;
        eqPiece.delay = 2;
        eqPiece.duration = 18;
        eqPiece.isEquip = true;
        pieces[matCount] = eqPiece;

        this.flyingPieces = pieces;
        this.animFlyDuration = maxEnd + 2;
    }

    private void startPunchFlow() {
        if (this.selectedEquip == null) {
            GameCanvas.void_a("Vui l\u00f2ng sang H\u00e0nh trang ch\u1ecdn trang b\u1ecb c\u1ea7n \u0111\u1ee5c l\u1ed7!");
            return;
        }
        if (!this.punchInfoLoaded) {
            GameCanvas.void_a("\u0110ang t\u1ea3i th\u00f4ng tin \u0111\u1ee5c l\u1ed7, vui l\u00f2ng ch\u1edd...");
            return;
        }
        if (isEquipMaxHoles()) {
            GameCanvas.void_a("Trang b\u1ecb \u0111\u00e3 \u0111\u1ee5c \u0111\u1ee7 " + this.punchMaxSlots + " l\u1ed7 t\u1ed1i \u0111a!");
            return;
        }
        if (this.punchXuCost > 0 && TerrainMidlet.myInfo != null && TerrainMidlet.myInfo.getTotalXu() < (long) this.punchXuCost) {
            GameCanvas.void_a("Kh\u00f4ng \u0111\u1ee7 xu \u0111\u1ec3 \u0111\u1ee5c l\u1ed7!");
            return;
        }
        if (this.punchLuongCost > 0 && TerrainMidlet.myInfo != null && TerrainMidlet.myInfo.getTotalLuong() < this.punchLuongCost) {
            GameCanvas.void_a("Kh\u00f4ng \u0111\u1ee7 l\u01b0\u1ee3ng \u0111\u1ec3 \u0111\u1ee5c l\u1ed7!");
            return;
        }
        if (this.punchReqItems != null) {
            for (int i = 0; i < this.punchReqItems.length; ++i) {
                GameHelper43 req = this.punchReqItems[i];
                if (req == null) continue;
                int have = getSpecialQtyInBag(req.int_a());
                if (have < req.b()) {
                    GameCanvas.void_a("Kh\u00f4ng \u0111\u1ee7 " + req.java_lang_String_a() + "!");
                    return;
                }
            }
        }

        StringBuffer sb = new StringBuffer();
        sb.append("X\u00e1c nh\u1eadn \u0111\u1ee5c l\u1ed7 th\u1ee9 ").append(getCurrentHoles() + 1).append(" cho ")
          .append(this.selectedEquip.var_java_lang_String_a).append("?");
        if (this.punchXuCost > 0) {
            sb.append("\nC\u1ea7n: ").append(DataUtils.a(this.punchXuCost)).append(" xu");
        }
        if (this.punchLuongCost > 0) {
            sb.append("\nC\u1ea7n: ").append(DataUtils.a(this.punchLuongCost)).append(" l\u01b0\u1ee3ng");
        }
        sb.append("\nX\u00e1c su\u1ea5t: ").append(formatRate(this.punchRate)).append("%");
        GameCanvas.a(sb.toString(), new IActionListener() {
            public void a() {
                GameCanvas.d();
                sendPunchPacket();
            }
        }, new IActionListener() {
            public void a() {
                GameCanvas.d();
            }
        });
    }

    private void sendPunchPacket() {
        if (this.selectedEquip == null) {
            return;
        }
        this.computeLayout();
        this.preparePunchAnimation();
        ConnectionWatchdog.game_ConnectionWatchdog_a().i(this.selectedEquip.var_int_a);
        this.rebuildCommands();
    }

    private void preparePunchAnimation() {
        this.animating = true;
        this.animTick = 0;
        this.animImpactFlash = 0;
        this.animOldHoles = getCurrentHoles();
        this.pendingSuccess = null;
        this.pendingResultMsg = null;

        int s = this.equipSlotSize;
        // Bua se go truc tiep vao o trang bi dat giua cot trai
        int leftCenter = this.innerX + this.leftColW / 2;
        this.animTargetX = leftCenter;
        this.animTargetY = this.curSlotY + s / 2;
        this.animTargetSize = s;

        int maxHoleByH = Math.max(18, (this.matGridH - 22) / 2);
        int holeCell = clamp(Math.min((this.leftColW - 8) / 5, maxHoleByH), 18, 24);
        int holeGridW = holeCell * 5;
        int holeGridH = holeCell * 2;
        int holeX = this.innerX + (this.leftColW - holeGridW) / 2;
        int holeY = this.matGridY;
        int targetIdx = Math.min(this.animOldHoles, Math.max(0, this.punchMaxSlots - 1));
        int tr = targetIdx / 5;
        int tc = targetIdx % 5;
        this.animHoleX = holeX + tc * holeCell + holeCell / 2;
        this.animHoleY = holeY + tr * holeCell + holeCell / 2;
        this.animHoleSize = holeCell;

        // Chon hinh anh bua dang co trong game (145/146 theo NL yeu cau, mac dinh 145)
        this.animHammerItemId = 145;
        if (this.punchReqItems != null && this.punchReqItems.length > 0 && this.punchReqItems[0] != null) {
            this.animHammerItemId = this.punchReqItems[0].int_a();
        }
        this.requestSpecialIcon(this.animHammerItemId);

        // Bat dau ngay pha bua go len xuong vao trang bi
        this.flyingPieces = null;
        this.animPhase = ANIM_PHASE_FORGE;
        this.animFlyDuration = 0;
    }

    // ------------------------------------------------------------------
    // Thanh lenh Softkey (Trai / Giua / Phai)
    // ------------------------------------------------------------------

    private void rebuildCommands() {
        if (this.animating) {
            this.f = null;
            this.g = null;
            this.h = null;
            return;
        }
        this.h = new GameCommand("\u0110\u00f3ng", new IActionListener() {
            public void a() {
                closeScreen();
            }
        });

        if (this.activeTab == TAB_MAIN) {
            boolean canStart;
            String startLabel = "B\u1eaft \u0111\u1ea7u";
            if (this.mode == MODE_UPGRADE) {
                canStart = this.selectedEquip != null && !isEquipMaxUpgrade() && getTotalSelectedStones() > 0;
            } else if (this.mode == MODE_PUNCH) {
                canStart = this.selectedEquip != null && this.punchInfoLoaded && !isEquipMaxHoles();
            } else if (this.mode == MODE_TRANSFER) {
                canStart = this.selectedEquip != null && this.refineInfoLoaded && this.refineValid;
                startLabel = "D\u1ecbch chuy\u1ec3n";
            } else {
                canStart = this.selectedEquip != null && this.refineInfoLoaded && this.refineValid
                        && this.refineLevel >= 0 && this.refineLevel < MAX_REFINE_LEVEL;
                startLabel = "Tinh luy\u1ec7n";
            }
            if (canStart) {
                this.f = new GameCommand(startLabel, new IActionListener() {
                    public void a() {
                        startForgeAction();
                    }
                });
            } else {
                this.f = new GameCommand("H\u00e0nh trang", new IActionListener() {
                    public void a() {
                        switchTab(TAB_BAG);
                    }
                });
            }
            this.g = new GameCommand("Ch\u1ecdn", new IActionListener() {
                public void a() {
                    handleMainSelectAction();
                }
            });
        } else {
            String mainTabLabel = (this.mode == MODE_UPGRADE) ? "N\u00e2ng c\u1ea5p"
                    : (this.mode == MODE_PUNCH ? "\u0110\u1ee5c l\u1ed7"
                    : (this.mode == MODE_TRANSFER ? "D\u1ecbch chuy\u1ec3n" : "Tinh luy\u1ec7n"));
            this.f = new GameCommand(mainTabLabel, new IActionListener() {
                public void a() {
                    switchTab(TAB_MAIN);
                }
            });
            this.g = new GameCommand("Ch\u1ecdn", new IActionListener() {
                public void a() {
                    toggleBagSelection(getSelectedBagItem());
                }
            });
        }
    }

    // ------------------------------------------------------------------
    // Cap nhat tung frame (c) & Tinh bo cuc (computeLayout)
    // ------------------------------------------------------------------

    public final void c() {
        if (this.prevScreen != null) {
            this.prevScreen.c();
        }
        // Dong bo icon vat pham dac biet khi tai xong tu server
        for (int i = 0; i < this.bagItems.size(); ++i) {
            ItemTemplate it = (ItemTemplate) this.bagItems.elementAt(i);
            if (it != null && it.var_boolean_d && it.var_javax_microedition_lcdui_Image_a == null && GameHelper37.boolean_a(it.var_short_a)) {
                it.var_javax_microedition_lcdui_Image_a = GameHelper37.javax_microedition_lcdui_Image_a(it.var_short_a);
            }
        }
        // Cuon muot Hanh trang
        if (this.bagScrollY != this.bagTargetScrollY) {
            int diff = this.bagTargetScrollY - this.bagScrollY;
            if (Math.abs(diff) <= 2) {
                this.bagScrollY = this.bagTargetScrollY;
            } else {
                this.bagScrollY += diff / 3;
            }
        }

        // Xu ly hieu ung dap do / duc lo theo 3 pha:
        // Pha 0 (FLY): Da + trang bi bay vao o item dich
        // Pha 1 (FORGE): Tu nang luong & tia lua chay quanh item
        // Pha 2 (BURST): Bung no ket qua (Thanh cong / That bai)
        if (this.animating) {
            ++this.animTick;
            if (this.animImpactFlash > 0) {
                --this.animImpactFlash;
            }
            if (this.animPhase == ANIM_PHASE_FLY) {
                // Kiem tra co vien da nao vua cham dich de loe sang nhe
                if (this.flyingPieces != null) {
                    for (int i = 0; i < this.flyingPieces.length; ++i) {
                        FlyingPiece fp = this.flyingPieces[i];
                        if (fp != null && this.animTick == fp.delay + fp.duration) {
                            this.animImpactFlash = 4;
                        }
                    }
                }
                if (this.animTick >= this.animFlyDuration) {
                    this.animPhase = ANIM_PHASE_FORGE;
                    this.animTick = 0;
                    this.animImpactFlash = 5;
                }
            } else if (this.animPhase == ANIM_PHASE_FORGE) {
                // Che do Duc lo: bua go 3 nhat (11 tick/nhat = 33 tick); Nang cap: 22 tick
                int minForgeTicks = (this.mode == MODE_PUNCH) ? 33 : 22;
                if (this.pendingSuccess != null && this.animTick >= minForgeTicks) {
                    this.animResultOk = this.pendingSuccess.booleanValue();
                    this.animPhase = ANIM_PHASE_BURST;
                    this.animTick = 0;
                    if (this.mode == MODE_UPGRADE) {
                        if (this.selectedEquip != null) {
                            this.selectedEquip.h = this.pendingNewLevel;
                        }
                        this.animBannerText = this.animResultOk ? "Th\u00e0nh c\u00f4ng!" : "Th\u1ea5t b\u1ea1i!";
                    } else {
                        this.animBannerText = this.animResultOk ? "Th\u00e0nh c\u00f4ng!" : "Th\u1ea5t b\u1ea1i!";
                    }
                }
            } else if (this.animPhase == ANIM_PHASE_BURST) {
                if (this.animTick >= 28) {
                    boolean ok = this.animResultOk;
                    String resultMsg = this.pendingResultMsg;
                    byte newLv = this.pendingNewLevel;

                    this.animating = false;
                    this.animPhase = ANIM_PHASE_FLY;
                    this.animTick = 0;
                    this.flyingPieces = null;
                    this.pendingSuccess = null;
                    this.pendingResultMsg = null;

                    if (this.mode == MODE_UPGRADE) {
                        if (this.selectedEquip != null) {
                            this.selectedEquip.h = newLv;
                        }
                        this.materialSlots.removeAllElements();
                        this.syncWithInventory();
                    } else if (this.isRefinementMode()) {
                        this.refineLevel = this.pendingRefineLevel;
                        this.refineBasePct = this.pendingRefineBasePct;
                        this.refineTotalPct = this.pendingRefineTotalPct;
                        if (this.selectedEquipKey >= 0) {
                            this.refineInfoLoaded = false;
                            ConnectionWatchdog.game_ConnectionWatchdog_a().sendRefineInfo(this.selectedEquipKey);
                        }
                        this.syncWithInventory();
                    } else {
                        if (ok && this.selectedEquipKey >= 0) {
                            this.punchInfoLoaded = false;
                            ConnectionWatchdog.game_ConnectionWatchdog_a().h(this.selectedEquipKey);
                        }
                        this.syncWithInventory();
                    }
                    this.rebuildCommands();
                    if (resultMsg != null && resultMsg.length() > 0) {
                        GameCanvas.void_a(resultMsg);
                    }
                }
            }
        }
    }

    private void computeLayout() {
        int sw = GameCanvas.var_int_b;
        int sh = GameCanvas.var_int_c;
        int barH = BaseScreen.var_int_r;
        int availH = sh - barH;

        // Khop chinh xac BaseScreen.a(g, y, frameTiles, h, title): w = (tiles << 5) + 56
        int maxW = Math.min(sw - 10, 344);
        this.frameTiles = clamp((maxW - 56) / 32, 5, 9);
        this.boxW = (this.frameTiles << 5) + 56;
        this.boxH = clamp(availH - 10, 184, 230);
        this.boxX = sw / 2 - this.boxW / 2;
        this.boxY = Math.max(4, (availH - this.boxH) / 2);

        String title = getActiveTitle();
        this.headerTabW = FontRenderer.e.a(title) + 12;
        this.headerTabH = 18;
        this.headerTabX = sw / 2 - this.headerTabW / 2;
        this.headerTabY = this.boxY + 1;
        this.arrowSize = 14;
        this.leftArrowX = this.headerTabX - this.arrowSize - 6;
        this.leftArrowY = this.headerTabY + 2;
        this.rightArrowX = this.headerTabX + this.headerTabW + 6;
        this.rightArrowY = this.headerTabY + 2;

        // Noi dung trong khung
        this.innerX = this.boxX + 8;
        this.innerY = this.boxY + 24;
        this.innerW = this.boxW - 16;
        this.innerH = this.boxH - 32;

        // Cot trai: luoi 6x3 + 2 o trang bi + 3 dong thong so
        int maxCellW = (this.innerW * 55 / 100) / MAT_COLS;
        int maxCellH = (this.innerH - 80) / MAT_ROWS;
        this.matCell = clamp(Math.min(maxCellW, maxCellH), 19, 27);
        this.matGridW = this.matCell * MAT_COLS;
        this.matGridH = this.matCell * MAT_ROWS;
        this.leftColW = this.matGridW;

        this.equipSlotSize = clamp(this.matCell + 2, 24, 28);
        int topRowY = this.innerY + 3;
        int gapCenter = 20;
        int pairW = this.equipSlotSize * 2 + gapCenter;
        int leftCenter = this.innerX + this.leftColW / 2;
        this.curSlotX = leftCenter - pairW / 2;
        this.curSlotY = topRowY;
        this.nextSlotX = this.curSlotX + this.equipSlotSize + gapCenter;
        this.nextSlotY = topRowY;

        this.matGridX = this.innerX;
        this.matGridY = this.curSlotY + this.equipSlotSize + 6;
        this.infoTextY = this.matGridY + this.matGridH + 5;

        // Cot phai: khung chi tiet vat pham cao suot chieu cao noi dung
        this.rightBoxX = this.innerX + this.leftColW + 6;
        this.rightBoxY = this.innerY + 2;
        this.rightBoxW = this.innerX + this.innerW - this.rightBoxX;
        this.rightBoxH = this.innerH - 4;

        // Tab Hanh trang
        this.bagCell = GameCanvas.var_boolean_d ? 28 : 24;
        this.bagGridX = this.boxX + 10;
        this.bagGridY = this.boxY + 25;
        this.bagGridW = this.boxW - 20;
        this.bagGridH = this.boxH - 68;
        this.bagCols = Math.max(4, this.bagGridW / this.bagCell);
    }

    private String getActiveTitle() {
        if (this.activeTab == TAB_BAG) {
            return "H\u00e0nh trang";
        }
        if (this.mode == MODE_UPGRADE) return "N\u00e2ng c\u1ea5p";
        if (this.mode == MODE_PUNCH) return "\u0110\u1ee5c l\u1ed7";
        if (this.mode == MODE_TRANSFER) return "D\u1ecbch chuy\u1ec3n";
        return "Tinh luy\u1ec7n";
    }

    // ------------------------------------------------------------------
    // Ve giao dien theo border chuan Mobi Army 2
    // ------------------------------------------------------------------

    public final void a(Graphics g) {
        if (this.prevScreen != null) {
            this.prevScreen.a(g);
        }
        g.translate(-g.getTranslateX(), -g.getTranslateY());
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);

        this.computeLayout();
        String title = getActiveTitle();

        // Khung vien chuan cua Mobi Army 2 (giong TradeScreen / Shop / Trang bi)
        BaseScreen.a(g, this.boxY, this.frameTiles, this.boxH, title);
        this.paintTabArrows(g);

        if (this.activeTab == TAB_MAIN) {
            if (this.mode == MODE_UPGRADE) {
                this.paintUpgradeTab(g);
            } else if (this.mode == MODE_PUNCH) {
                this.paintPunchTab(g);
            } else if (this.mode == MODE_TRANSFER) {
                this.paintTransferTab(g);
            } else {
                this.paintRefineTab(g);
            }
            if (this.animating) {
                this.paintAnimationOverlay(g);
            }
        } else {
            this.paintBagTab(g);
        }

        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
        super.a(g);
    }

    private void paintTabArrows(Graphics g) {
        drawHorizontalArrow(g, this.leftArrowX + this.arrowSize / 2, this.leftArrowY + this.arrowSize / 2, true, COL_SELECT);
        drawHorizontalArrow(g, this.rightArrowX + this.arrowSize / 2, this.rightArrowY + this.arrowSize / 2, false, COL_SELECT);
    }

    private static void drawHorizontalArrow(Graphics g, int cx, int cy, boolean left, int color) {
        g.setColor(COL_PANEL_DARK);
        if (left) {
            for (int i = 0; i < 6; ++i) {
                g.fillRect(cx - 5 + i, cy - i, 1, i * 2 + 1);
            }
            g.fillRect(cx + 1, cy - 3, 5, 7);
        } else {
            for (int i = 0; i < 6; ++i) {
                g.fillRect(cx + 5 - i, cy - i, 1, i * 2 + 1);
            }
            g.fillRect(cx - 5, cy - 3, 5, 7);
        }
        g.setColor(color);
        if (left) {
            for (int i = 0; i < 5; ++i) {
                g.fillRect(cx - 4 + i, cy - i, 1, i * 2 + 1);
            }
            g.fillRect(cx + 1, cy - 2, 4, 5);
        } else {
            for (int i = 0; i < 5; ++i) {
                g.fillRect(cx + 4 - i, cy - i, 1, i * 2 + 1);
            }
            g.fillRect(cx - 4, cy - 2, 4, 5);
        }
    }

    private static void drawMiniRightArrow(Graphics g, int cx, int cy, int color) {
        g.setColor(COL_PANEL_DARK);
        g.fillRect(cx - 4, cy - 2, 5, 5);
        g.fillRect(cx + 1, cy - 4, 1, 9);
        g.fillRect(cx + 2, cy - 3, 1, 7);
        g.fillRect(cx + 3, cy - 2, 1, 5);
        g.fillRect(cx + 4, cy - 1, 1, 3);
        g.setColor(color);
        g.fillRect(cx - 3, cy - 1, 4, 3);
        g.fillRect(cx + 1, cy - 3, 1, 7);
        g.fillRect(cx + 2, cy - 2, 1, 5);
        g.fillRect(cx + 3, cy - 1, 1, 3);
    }

    private void drawSlotBox(Graphics g, int sx, int sy, int size, boolean selected, int borderColor) {
        g.setColor(COL_SLOT_BG);
        g.fillRect(sx, sy, size, size);

        // Hoa van nen o trong tong xanh Army 2 (giong TradeScreen / NSO)
        int cx = sx + size / 2;
        int cy = sy + size / 2;
        g.setColor(COL_SLOT_STAR);
        g.drawLine(cx - 4, cy, cx + 4, cy);
        g.drawLine(cx, cy - 4, cx, cy + 4);
        g.drawLine(cx - 3, cy - 3, cx + 3, cy + 3);
        g.drawLine(cx - 3, cy + 3, cx + 3, cy - 3);

        g.setColor(borderColor);
        g.drawRect(sx, sy, size, size);
        if (selected) {
            g.setColor(COL_SELECT);
            g.drawRect(sx + 1, sy + 1, size - 2, size - 2);
        }
    }

    private void paintChasingSparks(Graphics g, int sx, int sy, int size) {
        int perim = size * 4;
        for (int i = 0; i < SPARK_COLORS.length; ++i) {
            int pos = (this.animTick * 4 - i * 4) % perim;
            if (pos < 0) pos += perim;
            int px, py;
            if (pos < size) {
                px = sx + pos;
                py = sy;
            } else if (pos < size * 2) {
                px = sx + size;
                py = sy + (pos - size);
            } else if (pos < size * 3) {
                px = sx + size - (pos - size * 2);
                py = sy + size;
            } else {
                px = sx;
                py = sy + size - (pos - size * 3);
            }
            int sz = 4 - i / 2;
            g.setColor(SPARK_COLORS[i]);
            g.fillRect(px - sz / 2, py - sz / 2, sz, sz);
        }
        if (this.animTick % 6 < 3) {
            g.setColor(0xFFFFFF);
            g.drawRect(sx, sy, size, size);
        }
    }

    // ------------------------------------------------------------------
    // Ve Tab 0: Nang cap (Dap do) - giong 4 anh mau
    // ------------------------------------------------------------------

    private boolean isMatSlotHiddenByAnim(int slotIdx) {
        if (!this.animating || this.mode != MODE_UPGRADE) {
            return false;
        }
        if (this.animPhase != ANIM_PHASE_FLY) {
            return true;
        }
        if (this.flyingPieces != null) {
            for (int i = 0; i < this.flyingPieces.length; ++i) {
                FlyingPiece fp = this.flyingPieces[i];
                if (fp != null && fp.slotIndex == slotIdx) {
                    return this.animTick >= fp.delay;
                }
            }
        }
        return false;
    }

    private void paintUpgradeTab(Graphics g) {
        int s = this.equipSlotSize;
        boolean hideRealLevel = this.animating && this.animPhase != ANIM_PHASE_BURST;
        byte displayLv = (this.selectedEquip != null)
                ? (hideRealLevel ? this.animOldLevel : this.selectedEquip.h)
                : 0;
        boolean maxed = (this.selectedEquip != null && displayLv >= MAX_UPGRADE_LEVEL);

        // 1. Hang tren: (+cur) [Cur Equip] -> [Next Equip] (+next)
        drawSlotBox(g, this.curSlotX, this.curSlotY, s, !this.animating && this.mainFocus == FOCUS_CUR_EQUIP, COL_SLOT_LINE);
        drawSlotBox(g, this.nextSlotX, this.nextSlotY, s, !this.animating && this.mainFocus == FOCUS_NEXT_EQUIP, COL_SLOT_LINE);

        int midArrowX = (this.curSlotX + s + this.nextSlotX) / 2;
        int midArrowY = this.curSlotY + s / 2;
        drawMiniRightArrow(g, midArrowX, midArrowY, COL_SELECT);

        if (this.selectedEquip != null) {
            boolean equipLaunched = this.animating && (this.animPhase != ANIM_PHASE_FLY || this.animTick >= 2);
            byte realLv = this.selectedEquip.h;

            if (!equipLaunched) {
                int ix = this.curSlotX + (s - 16) / 2;
                int iy = this.curSlotY + (s - 16) / 2;
                this.selectedEquip.h = displayLv;
                this.selectedEquip.a(g, ix, iy);
                this.selectedEquip.h = realLv;
            }

            String curLbl = "(+" + displayLv + ")";
            FontRenderer.b.a(g, curLbl, this.curSlotX - 4, this.curSlotY + (s - 12) / 2, 1);

            if (this.animating && this.animPhase == ANIM_PHASE_BURST) {
                // Pha bung no: hien item ket qua (+cap moi) ngay tai o dich
                int nix = this.nextSlotX + (s - 16) / 2;
                int niy = this.nextSlotY + (s - 16) / 2;
                this.selectedEquip.h = this.pendingNewLevel;
                this.selectedEquip.a(g, nix, niy);
                this.selectedEquip.h = realLv;
                String resLbl = "(+" + this.pendingNewLevel + ")";
                (this.animResultOk ? FontRenderer.c : FontRenderer.d).a(g, resLbl, this.nextSlotX + s + 4, this.nextSlotY + (s - 12) / 2, 0);
            } else if (!maxed) {
                // Khong ve preview tinh khi dang trong pha FORGE (de overlay ve item dang rung/ren)
                if (!(this.animating && this.animPhase == ANIM_PHASE_FORGE)) {
                    int nix = this.nextSlotX + (s - 16) / 2;
                    int niy = this.nextSlotY + (s - 16) / 2;
                    this.selectedEquip.h = (byte) (displayLv + 1);
                    this.selectedEquip.a(g, nix, niy);
                    this.selectedEquip.h = realLv;
                }
                String nextLbl = "(+" + (displayLv + 1) + ")";
                FontRenderer.c.a(g, nextLbl, this.nextSlotX + s + 4, this.nextSlotY + (s - 12) / 2, 0);
            }
        }

        // 2. Luoi 6x3 (18 o nguyen lieu: da nang cap + bao hiem)
        g.setColor(COL_PANEL_STEEL);
        g.fillRoundRect(this.matGridX - 2, this.matGridY - 2, this.matGridW + 4, this.matGridH + 4, 4, 4);

        for (int i = 0; i < MAT_SLOTS; ++i) {
            int row = i / MAT_COLS;
            int col = i % MAT_COLS;
            int sx = this.matGridX + col * this.matCell;
            int sy = this.matGridY + row * this.matCell;
            MaterialSlot ms = (i < this.materialSlots.size()) ? (MaterialSlot) this.materialSlots.elementAt(i) : null;
            boolean hidden = isMatSlotHiddenByAnim(i);
            int bCol = (!hidden && ms != null && ms.isInsurance) ? COL_INSURANCE : COL_SLOT_LINE;
            drawSlotBox(g, sx, sy, this.matCell, !this.animating && this.mainFocus == i, bCol);

            if (ms != null && !hidden) {
                ItemTemplate bagRef = findSpecialById(ms.itemId);
                Image icon = (bagRef != null && bagRef.var_javax_microedition_lcdui_Image_a != null)
                        ? bagRef.var_javax_microedition_lcdui_Image_a
                        : (GameHelper37.boolean_a(ms.itemId) ? GameHelper37.javax_microedition_lcdui_Image_a(ms.itemId) : null);
                if (icon != null) {
                    g.drawImage(icon, sx + this.matCell / 2, sy + this.matCell / 2, 3);
                } else {
                    this.requestSpecialIcon(ms.itemId);
                }
                if (ms.isInsurance) {
                    g.setColor(COL_IN_USE);
                    g.fillRect(sx + 2, sy + 2, 4, 4);
                }
                if (ms.qty > 1) {
                    FontRenderer.h.a(g, String.valueOf(ms.qty), sx + this.matCell - 2, sy + this.matCell - 10, 1);
                }
            }
        }

        // 3. 3 dong thong so phia duoi luoi 6x3
        int ty = this.infoTextY;
        int lineStep = 13;
        if (this.selectedEquip != null && maxed) {
            String[] mLines = FontRenderer.c.a("Trang b\u1ecb \u0111\u00e3 \u0111\u01b0\u1ee3c n\u00e2ng c\u1ea5p t\u1ed1i \u0111a", this.leftColW);
            for (int i = 0; i < mLines.length; ++i) {
                FontRenderer.c.a(g, mLines[i], this.innerX, ty + i * lineStep, 0);
            }
        } else if (this.selectedEquip != null) {
            long fee = getUpgradePrice();
            boolean enoughXu = (TerrainMidlet.myInfo == null || TerrainMidlet.myInfo.getTotalXu() >= fee);
            String xuLine = "- C\u1ea7n: " + DataUtils.a(fee) + " xu";
            (enoughXu ? FontRenderer.e : FontRenderer.d).a(g, trimToWidth(xuLine, this.leftColW, FontRenderer.e), this.innerX, ty, 0);
            ty += lineStep;

            int insId = getSelectedInsuranceId();
            if (insId > 0) {
                ItemTemplate insRef = findSpecialById(insId);
                String insLabel = "- B\u1ea3o hi\u1ec3m: " + (insRef != null && insRef.var_java_lang_String_a != null ? insRef.var_java_lang_String_a : "C\u00f3");
                FontRenderer.c.a(g, trimToWidth(insLabel, this.leftColW, FontRenderer.c), this.innerX, ty, 0);
            } else {
                FontRenderer.e.a(g, "- C\u1ea7n: 0 l\u01b0\u1ee3ng", this.innerX, ty, 0);
            }
            ty += lineStep;

            int rate = getUpgradeSuccessRate();
            String rateLine = "- X\u00e1c su\u1ea5t th\u00e0nh c\u00f4ng: " + rate + "%";
            FontRenderer.e.a(g, trimToWidth(rateLine, this.leftColW, FontRenderer.e), this.innerX, ty, 0);
        } else {
            FontRenderer.e.a(g, "- C\u1ea7n: 0 xu", this.innerX, ty, 0);
            FontRenderer.e.a(g, "- C\u1ea7n: 0 l\u01b0\u1ee3ng", this.innerX, ty + lineStep, 0);
            FontRenderer.e.a(g, "- X\u00e1c su\u1ea5t th\u00e0nh c\u00f4ng: 0%", this.innerX, ty + lineStep * 2, 0);
        }

        // 4. Khung thong tin chi tiet ben phai
        this.paintDetailPanel(g);
    }

    // ------------------------------------------------------------------
    // Ve Tab 0: Duc lo - cung bo cuc 2 cot + khung Army 2
    // ------------------------------------------------------------------

    private void paintPunchTab(Graphics g) {
        int s = this.equipSlotSize;
        int curHoles = (this.animating && this.animPhase != ANIM_PHASE_BURST) ? this.animOldHoles : getCurrentHoles();
        int maxHoles = this.punchMaxSlots > 0 ? this.punchMaxSlots : 10;

        // 1. O trang bi dat o giua phia tren cot trai
        int leftCenter = this.innerX + this.leftColW / 2;
        int eqX = leftCenter - s / 2;
        int eqY = this.curSlotY;
        drawSlotBox(g, eqX, eqY, s, !this.animating, COL_SLOT_LINE);
        if (this.selectedEquip != null) {
            // Khi bua dang go trong pha FORGE, trang bi giat nhe xuong luc va cham
            int shakeX = 0;
            int shakeY = 0;
            if (this.animating && this.animPhase == ANIM_PHASE_FORGE) {
                int cyc = this.animTick % 11;
                if (cyc == 7 || cyc == 8) {
                    shakeX = -1;
                    shakeY = 2;
                }
            }
            this.selectedEquip.a(g, eqX + (s - 16) / 2 + shakeX, eqY + (s - 16) / 2 + shakeY);
            String slotTxt = "L\u1ed7: " + curHoles + "/" + maxHoles;
            FontRenderer.e.a(g, slotTxt, eqX + s + 6, eqY + (s - 12) / 2, 0);
        } else {
            FontRenderer.e.a(g, "Ch\u1ecdn \u0111\u1ed3", eqX + s + 6, eqY + (s - 12) / 2, 0);
        }

        // 2. Luoi 10 lo ngoc (2 hang x 5 cot) trong khung giua
        int maxHoleByH = Math.max(18, (this.matGridH - 22) / 2);
        int holeCell = clamp(Math.min((this.leftColW - 8) / 5, maxHoleByH), 18, 24);
        int holeGridW = holeCell * 5;
        int holeGridH = holeCell * 2;
        int holeX = this.innerX + (this.leftColW - holeGridW) / 2;
        int holeY = this.matGridY;

        g.setColor(COL_PANEL_STEEL);
        g.fillRoundRect(holeX - 2, holeY - 2, holeGridW + 4, holeGridH + 4, 4, 4);

        for (int i = 0; i < maxHoles; ++i) {
            int r = i / 5;
            int c = i % 5;
            int sx = holeX + c * holeCell;
            int sy = holeY + r * holeCell;
            boolean drilled = (this.selectedEquip != null && i < curHoles);
            if (drilled) {
                g.setColor(5612786);
                g.fillRect(sx, sy, holeCell, holeCell);
                g.setColor(COL_SELECT);
                g.drawRect(sx, sy, holeCell, holeCell);
                if (this.selectedEquip.var_int_arr_c != null && i < this.selectedEquip.var_int_arr_c.length) {
                    int rawGem = this.selectedEquip.var_int_arr_c[i];
                    int gemId = (rawGem == -1) ? -1 : (rawGem & 0xFF);
                    if (gemId != -1) {
                        if (GameHelper37.boolean_a(gemId)) {
                            Image gemImg = GameHelper37.javax_microedition_lcdui_Image_a(gemId);
                            if (gemImg != null) {
                                g.drawImage(gemImg, sx + holeCell / 2, sy + holeCell / 2, 3);
                            }
                        } else {
                            this.requestSpecialIcon(gemId);
                        }
                    }
                }
            } else {
                drawSlotBox(g, sx, sy, holeCell, false, COL_SLOT_LINE);
            }
        }

        // Vat pham yeu cau duc lo (can giua cot trai)
        int reqRowY = holeY + holeGridH + 5;
        if (this.selectedEquip != null && this.punchInfoLoaded && !isEquipMaxHoles()
                && this.punchReqItems != null && this.punchReqItems.length > 0) {
            int labelW = FontRenderer.e.a("NL:") + 4;
            int totalReqW = labelW;
            for (int i = 0; i < this.punchReqItems.length; ++i) {
                GameHelper43 req = this.punchReqItems[i];
                if (req == null) continue;
                int have = getSpecialQtyInBag(req.int_a());
                int need = req.b();
                String cnt = Math.min(have, need) + "/" + need;
                totalReqW += 21 + FontRenderer.e.a(cnt) + (i > 0 ? 6 : 0);
            }
            int rx = leftCenter - totalReqW / 2;
            FontRenderer.e.a(g, "NL:", rx, reqRowY + 3, 0);
            rx += labelW;
            for (int i = 0; i < this.punchReqItems.length; ++i) {
                GameHelper43 req = this.punchReqItems[i];
                if (req == null) continue;
                int id = req.int_a();
                int have = getSpecialQtyInBag(id);
                int need = req.b();
                g.setColor(COL_SLOT_BG);
                g.fillRect(rx, reqRowY, 18, 18);
                g.setColor(have >= need ? COL_IN_USE : 0xEF5350);
                g.drawRect(rx, reqRowY, 18, 18);
                if (GameHelper37.boolean_a(id)) {
                    Image img = GameHelper37.javax_microedition_lcdui_Image_a(id);
                    if (img != null) {
                        g.drawImage(img, rx + 9, reqRowY + 9, 3);
                    }
                } else {
                    this.requestSpecialIcon(id);
                }
                String cnt = Math.min(have, need) + "/" + need;
                (have >= need ? FontRenderer.e : FontRenderer.d).a(g, cnt, rx + 21, reqRowY + 3, 0);
                rx += 21 + FontRenderer.e.a(cnt) + 6;
            }
        }

        // 3. 3 dong thong so phia duoi
        int ty = this.infoTextY;
        int lineStep = 13;
        if (this.selectedEquip == null) {
            FontRenderer.e.a(g, "Sang H\u00e0nh trang ch\u1ecdn", this.innerX, ty, 0);
            FontRenderer.e.a(g, "trang b\u1ecb c\u1ea7n \u0111\u1ee5c l\u1ed7.", this.innerX, ty + lineStep, 0);
        } else if (!this.punchInfoLoaded) {
            FontRenderer.e.a(g, "\u0110ang t\u1ea3i th\u00f4ng tin...", this.innerX, ty, 0);
        } else if (isEquipMaxHoles()) {
            String[] mLines = FontRenderer.e.a("Trang b\u1ecb \u0111\u00e3 \u0111\u1ee5c \u0111\u1ee7 l\u1ed7 t\u1ed1i \u0111a", this.leftColW);
            for (int i = 0; i < mLines.length; ++i) {
                FontRenderer.e.a(g, mLines[i], this.innerX, ty + i * lineStep, 0);
            }
        } else {
            boolean enoughXu = (TerrainMidlet.myInfo == null || TerrainMidlet.myInfo.getTotalXu() >= (long) this.punchXuCost);
            boolean enoughLuong = (TerrainMidlet.myInfo == null || TerrainMidlet.myInfo.getTotalLuong() >= this.punchLuongCost);
            (enoughXu ? FontRenderer.e : FontRenderer.d).a(g, "- C\u1ea7n: " + DataUtils.a(this.punchXuCost) + " xu", this.innerX, ty, 0);
            (enoughLuong ? FontRenderer.e : FontRenderer.d).a(g, "- C\u1ea7n: " + DataUtils.a(this.punchLuongCost) + " l\u01b0\u1ee3ng", this.innerX, ty + lineStep, 0);
            FontRenderer.e.a(g, "- X\u00e1c su\u1ea5t th\u00e0nh c\u00f4ng: " + formatRate(this.punchRate) + "%", this.innerX, ty + lineStep * 2, 0);
        }

        // 4. Khung chi tiet ben phai
        this.paintDetailPanel(g);
    }

    // ------------------------------------------------------------------
    // Ve Tab 0: Dich chuyen & Tinh luyen trang bi
    // ------------------------------------------------------------------

    private void paintTransferTab(Graphics g) {
        int s = this.equipSlotSize;
        int leftCenter = this.innerX + this.leftColW / 2;
        int eqX = leftCenter - s / 2;
        int eqY = this.curSlotY;

        drawSlotBox(g, eqX, eqY, s, !this.animating, COL_SLOT_LINE);
        if (this.selectedEquip != null) {
            this.selectedEquip.a(g, eqX + (s - 16) / 2, eqY + (s - 16) / 2);
            if (this.refineInfoLoaded && this.refineValid) {
                String badge = (this.refineLevel >= 0) ? ("TL " + this.refineLevel) : "Ch\u01b0a DC";
                (this.refineLevel >= 0 ? FontRenderer.c : FontRenderer.e).a(g, badge, eqX + s + 5, eqY + (s - 12) / 2, 0);
            }
        } else {
            FontRenderer.e.a(g, "Ch\u1ecdn \u0111\u1ed3", eqX + s + 5, eqY + (s - 12) / 2, 0);
        }

        // Khung giua: Nguyen lieu Chuyen Tinh Thach & pham vi random
        int midX = this.matGridX;
        int midY = this.matGridY;
        int midW = this.matGridW;
        int midH = this.matGridH;
        g.setColor(COL_PANEL_STEEL);
        g.fillRoundRect(midX - 2, midY - 2, midW + 4, midH + 4, 4, 4);
        g.setColor(COL_PANEL_DARK);
        g.fillRoundRect(midX + 1, midY + 1, midW - 2, midH - 2, 3, 3);

        int have = getSpecialQtyInBag(this.transferItemId);
        int need = this.transferNeedQty > 0 ? this.transferNeedQty : 10;
        boolean enoughStone = have >= need;

        int iconBoxX = midX + 6;
        int iconBoxY = midY + 6;
        g.setColor(COL_SLOT_BG);
        g.fillRect(iconBoxX, iconBoxY, 22, 22);
        g.setColor(enoughStone ? COL_IN_USE : 0xEF5350);
        g.drawRect(iconBoxX, iconBoxY, 22, 22);
        if (GameHelper37.boolean_a(this.transferItemId)) {
            Image img = GameHelper37.javax_microedition_lcdui_Image_a(this.transferItemId);
            if (img != null) {
                g.drawImage(img, iconBoxX + 11, iconBoxY + 11, 3);
            }
        } else {
            this.requestSpecialIcon(this.transferItemId);
        }

        FontRenderer.b.a(g, trimToWidth("Chuy\u1ec3n Tinh Th\u1ea1ch", midW - 34, FontRenderer.b), iconBoxX + 26, iconBoxY, 0);
        (enoughStone ? FontRenderer.c : FontRenderer.d).a(g, "C\u00f3: " + have + "/" + need, iconBoxX + 26, iconBoxY + 12, 0);

        int descY = iconBoxY + 26;
        if (this.selectedEquip != null && this.refineInfoLoaded && this.refineValid) {
            String stShort = (this.refineStatIndex >= 0 && this.refineStatIndex < REFINE_STAT_SHORT.length)
                    ? REFINE_STAT_SHORT[this.refineStatIndex] : "";
            String rangeLine = "Random: 1-" + this.transferMaxPct + "% " + stShort;
            FontRenderer.e.a(g, trimToWidth(rangeLine, midW - 10, FontRenderer.e), midX + 6, descY, 0);
            if (this.refineLevel >= 0) {
                FontRenderer.c.a(g, trimToWidth("G\u1ed1c: +" + this.refineBasePct + "% (T\u1ed5ng +" + this.refineTotalPct + "%)", midW - 10, FontRenderer.c), midX + 6, descY + 13, 0);
            } else {
                FontRenderer.b.a(g, trimToWidth("M\u1edf kh\u00f3a Tinh luy\u1ec7n 0", midW - 10, FontRenderer.b), midX + 6, descY + 13, 0);
            }
        } else {
            FontRenderer.e.a(g, trimToWidth("S\u00fang/N\u00f3n/Gi\u00e1p: 1-10%", midW - 10, FontRenderer.e), midX + 6, descY, 0);
            FontRenderer.e.a(g, trimToWidth("K\u00ednh/C\u00e1nh: 1-5%", midW - 10, FontRenderer.e), midX + 6, descY + 13, 0);
        }

        // 3 dong thong so duoi cung
        int ty = this.infoTextY;
        int lineStep = 13;
        if (this.selectedEquip == null) {
            FontRenderer.e.a(g, "Sang H\u00e0nh trang ch\u1ecdn", this.innerX, ty, 0);
            FontRenderer.e.a(g, "trang b\u1ecb c\u1ea7n d\u1ecbch chuy\u1ec3n.", this.innerX, ty + lineStep, 0);
        } else if (!this.refineInfoLoaded) {
            FontRenderer.e.a(g, "\u0110ang t\u1ea3i th\u00f4ng tin...", this.innerX, ty, 0);
        } else {
            (enoughStone ? FontRenderer.e : FontRenderer.d).a(g, "- C\u1ea7n: " + need + " Chuy\u1ec3n Tinh", this.innerX, ty, 0);
            String stShort = (this.refineStatIndex >= 0 && this.refineStatIndex < REFINE_STAT_SHORT.length)
                    ? REFINE_STAT_SHORT[this.refineStatIndex] : "";
            FontRenderer.e.a(g, "- Nh\u1eadn: 1-" + this.transferMaxPct + "% " + stShort, this.innerX, ty + lineStep, 0);
            FontRenderer.c.a(g, this.refineLevel >= 0 ? "- \u0110\u1ed5i % g\u1ed1c, gi\u1eef c\u1ea5p TL" : "- M\u1edf kh\u00f3a Tinh luy\u1ec7n 0", this.innerX, ty + lineStep * 2, 0);
        }

        this.paintDetailPanel(g);
    }

    private void paintRefineTab(Graphics g) {
        int s = this.equipSlotSize;
        int leftCenter = this.innerX + this.leftColW / 2;
        int eqX = leftCenter - s / 2;
        int eqY = this.curSlotY;

        drawSlotBox(g, eqX, eqY, s, !this.animating, COL_SLOT_LINE);
        if (this.selectedEquip != null) {
            this.selectedEquip.a(g, eqX + (s - 16) / 2, eqY + (s - 16) / 2);
            if (this.refineInfoLoaded && this.refineValid) {
                String badge;
                FontRenderer bf;
                if (this.refineLevel < 0) {
                    badge = "Ch\u01b0a DC";
                    bf = FontRenderer.d;
                } else if (this.refineLevel >= MAX_REFINE_LEVEL) {
                    badge = "TL 9 MAX";
                    bf = FontRenderer.c;
                } else {
                    badge = "TL " + this.refineLevel + "->" + (this.refineLevel + 1);
                    bf = FontRenderer.b;
                }
                bf.a(g, badge, eqX + s + 5, eqY + (s - 12) / 2, 0);
            }
        } else {
            FontRenderer.e.a(g, "Ch\u1ecdn \u0111\u1ed3", eqX + s + 5, eqY + (s - 12) / 2, 0);
        }

        // Khung giua: 9 moc Tinh luyen + Tu Tinh Thach yeu cau
        int midX = this.matGridX;
        int midY = this.matGridY;
        int midW = this.matGridW;
        int midH = this.matGridH;
        g.setColor(COL_PANEL_STEEL);
        g.fillRoundRect(midX - 2, midY - 2, midW + 4, midH + 4, 4, 4);
        g.setColor(COL_PANEL_DARK);
        g.fillRoundRect(midX + 1, midY + 1, midW - 2, midH - 2, 3, 3);

        // Thanh 9 vien ngoc moc TL 1..9 (1-3: So, 4-6: Trung, 7-9: Cao)
        int gemStep = Math.max(11, (midW - 14) / 9);
        int gemsW = gemStep * 9;
        int gemStartX = midX + (midW - gemsW) / 2 + gemStep / 2;
        int gemY = midY + 10;
        for (int lv = 1; lv <= 9; ++lv) {
            boolean lit = this.refineInfoLoaded && this.refineLevel >= lv;
            int col;
            if (!lit) {
                col = 0x3A536B;
            } else if (lv <= 3) {
                col = 0xCE93D8; // So
            } else if (lv <= 6) {
                col = 0xE040FB; // Trung
            } else {
                col = 0xFFD54F; // Cao
            }
            drawDiamond(g, gemStartX + (lv - 1) * gemStep, gemY, col);
        }

        int reqY = midY + 22;
        if (this.selectedEquip != null && this.refineInfoLoaded && this.refineValid) {
            if (this.refineLevel < 0) {
                String[] lines = FontRenderer.d.a("C\u1ea7n D\u1ecbch chuy\u1ec3n tr\u01b0\u1edbc khi Tinh luy\u1ec7n!", midW - 10);
                for (int i = 0; i < lines.length; ++i) {
                    FontRenderer.d.a(g, lines[i], midX + midW / 2, reqY + i * 13, 2);
                }
            } else if (this.refineLevel >= MAX_REFINE_LEVEL) {
                String stShort = (this.refineStatIndex >= 0 && this.refineStatIndex < REFINE_STAT_SHORT.length)
                        ? REFINE_STAT_SHORT[this.refineStatIndex] : "";
                FontRenderer.c.a(g, "\u0110\u1ea1t Tinh luy\u1ec7n t\u1ed1i \u0111a!", midX + midW / 2, reqY + 2, 2);
                FontRenderer.b.a(g, "T\u1ed5ng: +" + this.refineTotalPct + "% " + stShort, midX + midW / 2, reqY + 16, 2);
            } else {
                int have = getSpecialQtyInBag(this.refineItemId);
                int need = this.refineNeedQty;
                boolean enoughStone = have >= need;
                int ix = midX + 6;
                g.setColor(COL_SLOT_BG);
                g.fillRect(ix, reqY, 22, 22);
                g.setColor(enoughStone ? COL_IN_USE : 0xEF5350);
                g.drawRect(ix, reqY, 22, 22);
                if (this.refineItemId > 0 && GameHelper37.boolean_a(this.refineItemId)) {
                    Image img = GameHelper37.javax_microedition_lcdui_Image_a(this.refineItemId);
                    if (img != null) {
                        g.drawImage(img, ix + 11, reqY + 11, 3);
                    }
                } else if (this.refineItemId > 0) {
                    this.requestSpecialIcon(this.refineItemId);
                }
                FontRenderer.b.a(g, trimToWidth(getRefineStoneShortName(this.refineItemId), midW - 34, FontRenderer.b), ix + 26, reqY, 0);
                (enoughStone ? FontRenderer.c : FontRenderer.d).a(g, "C\u00f3: " + have + "/" + need, ix + 26, reqY + 12, 0);

                String stShort = (this.refineStatIndex >= 0 && this.refineStatIndex < REFINE_STAT_SHORT.length)
                        ? REFINE_STAT_SHORT[this.refineStatIndex] : "";
                String prevLine = "+" + this.refineTotalPct + "% -> +" + (this.refineTotalPct + this.refineNextStepBonus) + "% " + stShort;
                FontRenderer.c.a(g, trimToWidth(prevLine, midW - 10, FontRenderer.c), midX + midW / 2, reqY + 26, 2);
            }
        } else {
            FontRenderer.e.a(g, "TL 1-3: S\u01a1 (+1%/c\u1ea5p)", midX + midW / 2, reqY, 2);
            FontRenderer.e.a(g, "TL 4-6: Trung (+2%/c\u1ea5p)", midX + midW / 2, reqY + 13, 2);
            FontRenderer.e.a(g, "TL 7-9: Cao (+3%/c\u1ea5p)", midX + midW / 2, reqY + 26, 2);
        }

        // 3 dong thong so duoi cung
        int ty = this.infoTextY;
        int lineStep = 13;
        if (this.selectedEquip == null) {
            FontRenderer.e.a(g, "Sang H\u00e0nh trang ch\u1ecdn", this.innerX, ty, 0);
            FontRenderer.e.a(g, "trang b\u1ecb \u0111\u00e3 d\u1ecbch chuy\u1ec3n.", this.innerX, ty + lineStep, 0);
        } else if (!this.refineInfoLoaded) {
            FontRenderer.e.a(g, "\u0110ang t\u1ea3i th\u00f4ng tin...", this.innerX, ty, 0);
        } else if (this.refineLevel < 0) {
            FontRenderer.d.a(g, "- Ch\u01b0a d\u1ecbch chuy\u1ec3n", this.innerX, ty, 0);
            FontRenderer.e.a(g, "- H\u00e3y m\u1edf D\u1ecbch chuy\u1ec3n tr\u01b0\u1edbc", this.innerX, ty + lineStep, 0);
        } else if (this.refineLevel >= MAX_REFINE_LEVEL) {
            FontRenderer.c.a(g, "- \u0110\u00e3 \u0111\u1ea1t c\u1ea5p t\u1ed1i \u0111a 9", this.innerX, ty, 0);
        } else {
            boolean enoughXu = (TerrainMidlet.myInfo == null || TerrainMidlet.myInfo.getTotalXu() >= (long) this.refineXuCost);
            boolean enoughLuong = (TerrainMidlet.myInfo == null || TerrainMidlet.myInfo.getTotalLuong() >= this.refineLuongCost);
            (enoughXu ? FontRenderer.e : FontRenderer.d).a(g, "- C\u1ea7n: " + DataUtils.a(this.refineXuCost) + " xu", this.innerX, ty, 0);
            (enoughLuong ? FontRenderer.e : FontRenderer.d).a(g, "- C\u1ea7n: " + DataUtils.a(this.refineLuongCost) + " l\u01b0\u1ee3ng", this.innerX, ty + lineStep, 0);
            FontRenderer.e.a(g, "- T\u1ec9 l\u1ec7: " + this.refineRate + "% (S\u1ecbt k t\u1ee5t)", this.innerX, ty + lineStep * 2, 0);
        }

        this.paintDetailPanel(g);
    }

    // ------------------------------------------------------------------
    // Hieu ung 3 pha: Bay vao -> Ren tu nang luong -> Bung no ket qua
    // ------------------------------------------------------------------

    private void paintAnimationOverlay(Graphics g) {
        g.setClip(this.boxX + 2, this.boxY + 2, this.boxW - 4, this.boxH - 4);
        int tx = this.animTargetX;
        int ty = this.animTargetY;
        int ts = this.animTargetSize;
        int slotLeft = tx - ts / 2;
        int slotTop = ty - ts / 2;

        if (this.animPhase == ANIM_PHASE_FLY) {
            // Vong hut nang luong nhe tai o dich
            int pullR = 14 - (this.animTick % 10);
            if (pullR > 4) {
                g.setColor(COL_SELECT);
                g.drawRect(tx - pullR, ty - pullR, pullR * 2, pullR * 2);
            }

            // Ve tat ca da + bao hiem + trang bi dang bay vao o item dich
            if (this.flyingPieces != null) {
                for (int i = 0; i < this.flyingPieces.length; ++i) {
                    FlyingPiece fp = this.flyingPieces[i];
                    if (fp == null) continue;
                    int elapsed = this.animTick - fp.delay;
                    if (elapsed < 0 || elapsed > fp.duration) continue;

                    int curX = evalBezier(fp.startX, (fp.startX + tx) / 2 + fp.arcX, tx, elapsed, fp.duration);
                    int curY = evalBezier(fp.startY, (fp.startY + ty) / 2 + fp.arcY, ty, elapsed, fp.duration);

                    // Duoi sao bang / tia lua theo sau vien da hoac trang bi
                    int trailCol1 = fp.isEquip ? 0xFFFFFF : (fp.isInsurance ? 0xE1F5FE : 0xFFF59D);
                    int trailCol2 = fp.isEquip ? 0xFFD54F : (fp.isInsurance ? 0x4FC3F7 : 0xFF9800);
                    int trailCol3 = fp.isEquip ? 0xFF6F00 : (fp.isInsurance ? 0x0288D1 : 0xFF3D00);
                    for (int tr = 1; tr <= 3; ++tr) {
                        int prevEl = elapsed - tr * 2;
                        if (prevEl < 0) continue;
                        int px = evalBezier(fp.startX, (fp.startX + tx) / 2 + fp.arcX, tx, prevEl, fp.duration);
                        int py = evalBezier(fp.startY, (fp.startY + ty) / 2 + fp.arcY, ty, prevEl, fp.duration);
                        int dotSz = 5 - tr;
                        g.setColor(tr == 1 ? trailCol1 : (tr == 2 ? trailCol2 : trailCol3));
                        g.fillRect(px - dotSz / 2, py - dotSz / 2, dotSz, dotSz);
                    }

                    // Ve icon trang bi hoac vien da dang bay
                    if (fp.isEquip && this.selectedEquip != null) {
                        byte savedLv = this.selectedEquip.h;
                        this.selectedEquip.h = this.animOldLevel;
                        this.selectedEquip.a(g, curX - 8, curY - 8);
                        this.selectedEquip.h = savedLv;
                        g.setColor(0xFFF59D);
                        g.drawRect(curX - 9, curY - 9, 18, 18);
                    } else if (fp.icon != null) {
                        g.drawImage(fp.icon, curX, curY, 3);
                    } else {
                        g.setColor(fp.isInsurance ? COL_INSURANCE : COL_SELECT);
                        g.fillRect(curX - 3, curY - 3, 6, 6);
                    }
                }
            }

            // Loe sang khi tung vien da dap vao o dich
            if (this.animImpactFlash > 0) {
                int r = ts / 2 + (5 - this.animImpactFlash) * 2;
                g.setColor(0xFFFFFF);
                g.drawRect(tx - r, ty - r, r * 2, r * 2);
                g.setColor(COL_SELECT);
                g.drawRect(tx - r + 1, ty - r + 1, r * 2 - 2, r * 2 - 2);
            }
        } else if (this.animPhase == ANIM_PHASE_FORGE) {
            if (this.mode == MODE_PUNCH) {
                // Che do Duc lo: Hinh anh bua dang co trong game go len xuong vao trang bi (3 nhip)
                int cyc = this.animTick % 11; // 0..4 nhac len, 5..6 dap xuong, 7..8 cham trang bi, 9..10 nay len
                int hammerOffX;
                int hammerOffY;
                int pose;
                if (cyc <= 4) {
                    // Nhac bua len
                    pose = 0;
                    hammerOffX = 4 + cyc;
                    hammerOffY = -4 - cyc * 2;
                } else if (cyc == 5) {
                    pose = 1;
                    hammerOffX = 5;
                    hammerOffY = -7;
                } else if (cyc == 6) {
                    pose = 1;
                    hammerOffX = 3;
                    hammerOffY = -3;
                } else if (cyc <= 8) {
                    // Dap xuong trung trang bi!
                    pose = 2;
                    hammerOffX = 1;
                    hammerOffY = 0;
                } else {
                    // Nay nhe len
                    pose = 1;
                    hammerOffX = 2 + (cyc - 8) * 2;
                    hammerOffY = -(cyc - 8) * 3;
                }

                // Tia lua va cham + song rung khi bua go trung (cyc == 7 hoac 8)
                if (cyc == 7 || cyc == 8) {
                    int r = ts / 2 + (cyc == 7 ? 1 : 4);
                    g.setColor(cyc == 7 ? 0xFFFFFF : COL_SELECT);
                    g.drawRect(tx - r, ty - r, r * 2, r * 2);
                    int sparkAge = cyc - 6;
                    for (int sp = 0; sp < 6; ++sp) {
                        int dIdx = (sp * 3 + this.animTick) % 16;
                        int dist = sparkAge * 7 + (sp % 2) * 3;
                        int sxp = tx + (DIR16_X[dIdx] * dist) / 100;
                        int syp = ty - 3 + (DIR16_Y[dIdx] * dist) / 100;
                        g.setColor(sp % 2 == 0 ? 0xFFFFFF : 0xFFD54F);
                        g.fillRect(sxp - 1, syp - 1, 3, 3);
                    }
                    // O lo muc tieu cung loe sang dong bo theo moi nhat bua
                    int hs = this.animHoleSize;
                    g.setColor(0xFFF59D);
                    g.drawRect(this.animHoleX - hs / 2, this.animHoleY - hs / 2, hs, hs);
                }

                // Ve anh bua that trong game (145/146) len xuong go vao trang bi
                Image hammerImg = getHammerSprite();
                if (hammerImg != null) {
                    int hx = tx + 5 + hammerOffX;
                    int hy = ty - 3 + hammerOffY;
                    if (pose == 1) {
                        // Vet chuyen dong nhe khi bua dap xuong
                        g.setColor(0xFFF59D);
                        g.drawLine(hx + 3, hy - 8, hx - 2, hy - 2);
                    }
                    g.drawImage(hammerImg, hx, hy, 3);
                } else {
                    paintBlacksmithHammer(g, tx + 2 + hammerOffX, ty - 2 + hammerOffY, pose);
                }

                // Tia lua nho chay quanh o lo muc tieu o duoi
                int hs = this.animHoleSize;
                paintChasingSparks(g, this.animHoleX - hs / 2, this.animHoleY - hs / 2, hs);
            } else {
                // Che do Nang cap: Tu nang luong & ren manh tai o item dich
                int pulse = (this.animTick % 8);
                int ringR = ts / 2 + 2 + pulse;
                g.setColor(0xFF9800);
                g.drawRect(tx - ringR, ty - ringR, ringR * 2, ringR * 2);
                if (pulse < 5) {
                    g.setColor(0xFFF59D);
                    g.drawRect(tx - ringR + 2, ty - ringR + 2, ringR * 2 - 4, ringR * 2 - 4);
                }

                // Ve trang bi dang rung nhe trong lo ren
                if (this.selectedEquip != null) {
                    int shakeX = (this.animTick % 2 == 0) ? 1 : -1;
                    int shakeY = ((this.animTick / 2) % 2 == 0) ? 0 : -1;
                    byte savedLv = this.selectedEquip.h;
                    this.selectedEquip.h = this.animOldLevel;
                    this.selectedEquip.a(g, tx - 8 + shakeX, ty - 8 + shakeY);
                    this.selectedEquip.h = savedLv;
                }

                // 2 chuoi tia lua chay nguoc chieu nhau quanh vien o dich
                paintChasingSparks(g, slotLeft, slotTop, ts);
                int perim = ts * 4;
                for (int i = 0; i < SPARK_COLORS.length; ++i) {
                    int pos = (perim / 2 + this.animTick * 5 - i * 4) % perim;
                    if (pos < 0) pos += perim;
                    int sx2, sy2;
                    if (pos < ts) {
                        sx2 = slotLeft + pos;
                        sy2 = slotTop;
                    } else if (pos < ts * 2) {
                        sx2 = slotLeft + ts;
                        sy2 = slotTop + (pos - ts);
                    } else if (pos < ts * 3) {
                        sx2 = slotLeft + ts - (pos - ts * 2);
                        sy2 = slotTop + ts;
                    } else {
                        sx2 = slotLeft;
                        sy2 = slotTop + ts - (pos - ts * 3);
                    }
                    int sz = 4 - i / 2;
                    g.setColor(SPARK_COLORS[i]);
                    g.fillRect(sx2 - sz / 2, sy2 - sz / 2, sz, sz);
                }

                // Tia lua nho bay len tu lo ren
                for (int e = 0; e < 6; ++e) {
                    int age = (this.animTick + e * 4) % 16;
                    int ex = tx + ((e * 11 - 27) * (16 - age)) / 18;
                    int ey = ty - age * 2;
                    int sz = age < 8 ? 3 : 2;
                    g.setColor(age < 6 ? 0xFFFFFF : (age < 11 ? 0xFFD54F : 0xFF5722));
                    g.fillRect(ex - sz / 2, ey - sz / 2, sz, sz);
                }
            }
        } else if (this.animPhase == ANIM_PHASE_BURST) {
            // Pha 3: Bung no ket qua (Thanh cong / That bai)
            int bxCenter = (this.mode == MODE_PUNCH) ? this.animHoleX : tx;
            int byCenter = (this.mode == MODE_PUNCH) ? this.animHoleY : ty;
            int bSize = (this.mode == MODE_PUNCH) ? this.animHoleSize : ts;
            int bLeft = bxCenter - bSize / 2;
            int bTop = byCenter - bSize / 2;

            int t = this.animTick;
            if (t <= 3) {
                g.setColor(this.animResultOk ? 0xFFFFFF : 0xFF5252);
                g.fillRect(bLeft - 2, bTop - 2, bSize + 4, bSize + 4);
                if (this.mode == MODE_PUNCH) {
                    g.fillRect(slotLeft - 1, slotTop - 1, ts + 2, ts + 2);
                }
            }

            if (this.animResultOk) {
                // Song lan toa vang / xanh ngoc
                int r1 = 8 + t * 2;
                if (t < 18) {
                    g.setColor(0xFFF59D);
                    g.drawRect(bxCenter - r1, byCenter - r1, r1 * 2, r1 * 2);
                }
                if (t >= 3 && t < 22) {
                    int r2 = 6 + (t - 3) * 2;
                    g.setColor(0x00E5FF);
                    g.drawRect(bxCenter - r2, byCenter - r2, r2 * 2, r2 * 2);
                }
                // 16 hat sang toa tron ruc ro
                for (int i = 0; i < 16; ++i) {
                    int dist = (t * (24 + (i % 3) * 7)) / 14;
                    int px = bxCenter + (DIR16_X[i] * dist) / 100;
                    int py = byCenter + (DIR16_Y[i] * dist) / 100;
                    int col = SUCCESS_BURST_COLORS[(i + t) % SUCCESS_BURST_COLORS.length];
                    int sz = (t < 10) ? 4 : ((t < 20) ? 3 : 2);
                    g.setColor(col);
                    g.fillRect(px - sz / 2, py - sz / 2, sz, sz);
                    if (i % 2 == 0 && t < 18) {
                        g.fillRect(px - sz, py, sz * 2 + 1, 1);
                        g.fillRect(px, py - sz, 1, sz * 2 + 1);
                    }
                }
            } else {
                // Hieu ung vo / khoi do khi that bai
                if (t < 14) {
                    int r1 = 8 + t * 2;
                    g.setColor(0xFF5252);
                    g.drawRect(bxCenter - r1, byCenter - r1, r1 * 2, r1 * 2);
                }
                for (int i = 0; i < 12; ++i) {
                    int dirIdx = (i * 16) / 12;
                    int dist = (t * (16 + (i % 3) * 5)) / 14;
                    int px = bxCenter + (DIR16_X[dirIdx] * dist) / 100;
                    int py = byCenter + (DIR16_Y[dirIdx] * dist) / 100 + (t * t) / 28;
                    int col = FAIL_BURST_COLORS[(i + t / 2) % FAIL_BURST_COLORS.length];
                    int sz = (t < 12) ? 4 : 2;
                    g.setColor(col);
                    g.fillRect(px - sz / 2, py - sz / 2, sz, sz);
                }
            }

            // Chu ket qua bay noi len tren o dich
            if (this.animBannerText != null && this.animBannerText.length() > 0) {
                int lift = Math.min(18, t);
                int by = Math.max(this.boxY + 24, bTop - 6 - lift / 2);
                int bw = FontRenderer.b.a(this.animBannerText) + 12;
                int bx = clamp(bxCenter, this.boxX + bw / 2 + 6, this.boxX + this.boxW - bw / 2 - 6);
                g.setColor(COL_PANEL_DARK);
                g.fillRoundRect(bx - bw / 2, by - 2, bw, 16, 4, 4);
                g.setColor(this.animResultOk ? COL_IN_USE : 0xFF5252);
                g.drawRoundRect(bx - bw / 2, by - 2, bw - 1, 15, 4, 4);
                (this.animResultOk ? FontRenderer.c : FontRenderer.d).a(g, this.animBannerText, bx, by, 2);
            }
        }
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
    }

    private Image getHammerSprite() {
        ItemTemplate ref = findSpecialById(this.animHammerItemId);
        if (ref != null && ref.var_javax_microedition_lcdui_Image_a != null) {
            return ref.var_javax_microedition_lcdui_Image_a;
        }
        if (GameHelper37.boolean_a(this.animHammerItemId)) {
            return GameHelper37.javax_microedition_lcdui_Image_a(this.animHammerItemId);
        }
        if (this.animHammerItemId != 145 && GameHelper37.boolean_a(145)) {
            return GameHelper37.javax_microedition_lcdui_Image_a(145);
        }
        if (this.animHammerItemId != 146 && GameHelper37.boolean_a(146)) {
            return GameHelper37.javax_microedition_lcdui_Image_a(146);
        }
        return null;
    }

    /**
     * Fallback ve cai bua pixel-art neu icon bua chua tai xong.
     */
    private static void paintBlacksmithHammer(Graphics g, int ix, int iy, int pose) {
        int colOutline = 0x16100E;
        int colWood = 0x986030;
        int colWoodHi = 0xC88A4B;
        int colSteel = 0x96A2B2;
        int colSteelHi = 0xE2ECF8;
        int colSteelDk = 0x586270;

        if (pose == 0) {
            // Can bua dung cheo len tren-phai
            for (int k = 0; k < 11; ++k) {
                int hx = ix + 13 + k;
                int hy = iy - 3 - k;
                g.setColor(colOutline);
                g.fillRect(hx - 1, hy - 1, 4, 4);
            }
            for (int k = 0; k < 11; ++k) {
                int hx = ix + 13 + k;
                int hy = iy - 3 - k;
                g.setColor(k % 2 == 0 ? colWood : colWoodHi);
                g.fillRect(hx, hy, 2, 2);
            }
            // Dau bua sat o dinh tren
            int headX = ix + 11;
            int headY = iy - 19;
            g.setColor(colOutline);
            g.fillRect(headX - 1, headY - 1, 13, 9);
            g.setColor(colSteel);
            g.fillRect(headX, headY, 11, 7);
            g.setColor(colSteelHi);
            g.fillRect(headX, headY, 11, 2);
            g.setColor(colSteelDk);
            g.fillRect(headX, headY + 5, 11, 2);
            g.fillRect(headX + 8, headY, 3, 7);
        } else if (pose == 1) {
            // Vet gio vung bua
            g.setColor(0xFFF59D);
            g.drawLine(ix + 10, iy - 16, ix + 2, iy - 8);
            g.setColor(0xFFB300);
            g.drawLine(ix + 13, iy - 14, ix + 5, iy - 6);

            // Can bua nghieng trung gian
            for (int k = 0; k < 12; ++k) {
                int hx = ix + 9 + k;
                int hy = iy - 6 - k / 2;
                g.setColor(colOutline);
                g.fillRect(hx - 1, hy - 1, 4, 4);
            }
            for (int k = 0; k < 12; ++k) {
                int hx = ix + 9 + k;
                int hy = iy - 6 - k / 2;
                g.setColor(k % 2 == 0 ? colWood : colWoodHi);
                g.fillRect(hx, hy, 2, 2);
            }
            // Dau bua nghieng xuong
            int headX = ix + 2;
            int headY = iy - 13;
            g.setColor(colOutline);
            g.fillRect(headX - 1, headY - 1, 12, 9);
            g.setColor(colSteel);
            g.fillRect(headX, headY, 10, 7);
            g.setColor(colSteelHi);
            g.fillRect(headX, headY, 10, 2);
            g.setColor(colSteelDk);
            g.fillRect(headX, headY + 5, 10, 2);
        } else {
            // Pose 2: BUA GO TRUNG TRANG BI (nam ngang dap xuong)
            // Can bua nam ngang ve ben phai
            g.setColor(colOutline);
            g.fillRect(ix + 4, iy - 5, 16, 5);
            g.setColor(colWood);
            g.fillRect(ix + 5, iy - 4, 14, 3);
            g.setColor(colWoodHi);
            g.fillRect(ix + 5, iy - 4, 14, 1);

            // Dau bua sat dap thang dung xuong (ix, iy)
            int headX = ix - 4;
            int headY = iy - 9;
            g.setColor(colOutline);
            g.fillRect(headX - 1, headY - 1, 10, 12);
            g.setColor(colSteel);
            g.fillRect(headX, headY, 8, 10);
            g.setColor(colSteelHi);
            g.fillRect(headX, headY, 2, 10);
            g.setColor(colSteelDk);
            g.fillRect(headX + 6, headY, 2, 10);
            g.fillRect(headX, headY + 8, 8, 2);
        }
    }

    /** Noi suy duong cong Bezier bac 2 co tang toc muot (ease-in). */
    private static int evalBezier(int p0, int p1, int p2, int step, int total) {
        if (total <= 0) return p2;
        if (step <= 0) return p0;
        if (step >= total) return p2;
        // t trong [0..1000], ket hop tuyen tinh + ease-in de khoi dau nhanh nhung ve dich co luc hut
        int linear = (step * 1000) / total;
        int quad = (linear * linear) / 1000;
        int t = (linear * 35 + quad * 65) / 100;
        int u = 1000 - t;
        long val = (long) u * u * p0 + 2L * u * t * p1 + (long) t * t * p2;
        return (int) (val / 1000000L);
    }

    // ------------------------------------------------------------------
    // Ve khung chi tiet vat pham ben phai (giong anh mau)
    // ------------------------------------------------------------------

    private void paintDetailPanel(Graphics g) {
        int rx = this.rightBoxX;
        int ry = this.rightBoxY;
        int rw = this.rightBoxW;
        int rh = this.rightBoxH;

        g.setColor(COL_PANEL_MID);
        g.fillRoundRect(rx, ry, rw, rh, 6, 6);
        g.setColor(COL_PANEL_STEEL);
        g.drawRoundRect(rx, ry, rw - 1, rh - 1, 6, 6);

        // Xac dinh vat pham dang duoc tro toi
        ItemTemplate eqToShow = null;
        boolean previewNext = false;
        ItemTemplate matToShow = null;

        if (this.mode == MODE_PUNCH || this.isRefinementMode()) {
            eqToShow = this.selectedEquip;
        } else if (this.mainFocus == FOCUS_CUR_EQUIP) {
            eqToShow = this.selectedEquip;
        } else if (this.mainFocus == FOCUS_NEXT_EQUIP) {
            if (this.selectedEquip != null && !isEquipMaxUpgrade()) {
                eqToShow = this.selectedEquip;
                previewNext = true;
            }
        } else if (this.mainFocus >= 0 && this.mainFocus < this.materialSlots.size()) {
            MaterialSlot ms = (MaterialSlot) this.materialSlots.elementAt(this.mainFocus);
            matToShow = findSpecialById(ms.itemId);
        }

        g.setClip(rx + 2, ry + 2, rw - 4, rh - 4);

        if (this.isRefinementMode()) {
            int padX = rx + 5;
            int textW = rw - 10;
            int startTy = ry + 4 - this.detailScrollY;
            int ty = startTy;

            // Khu vuc tong Buff Tinh Luyen (dang Item Clan - chi so that)
            FontRenderer.c.a(g, trimToWidth("Buff Tinh Luy\u1ec7n:", textW, FontRenderer.c), padX, ty, 0);
            ty += 12;
            for (int bIdx = 0; bIdx < 5; ++bIdx) {
                int val = this.totalRefineBuffs[bIdx];
                String bLine = REFINE_STAT_SHORT[bIdx] + ": +" + val + "%";
                (val > 0 ? FontRenderer.b : FontRenderer.e).a(g, trimToWidth(bLine, textW, FontRenderer.b), padX, ty, 0);
                ty += 11;
            }
            g.setColor(COL_PANEL_STEEL);
            g.fillRect(padX, ty + 1, textW, 1);
            ty += 5;

            if (eqToShow != null) {
                String name = (eqToShow.var_java_lang_String_a != null ? eqToShow.var_java_lang_String_a : "Trang b\u1ecb");
                if (eqToShow.h > 0) {
                    name = name + " +" + eqToShow.h;
                }
                String[] nLines = FontRenderer.b.a(name, textW);
                for (int i = 0; i < nLines.length; ++i) {
                    FontRenderer.b.a(g, nLines[i], padX, ty, 0);
                    ty += 12;
                }
                if (this.refineInfoLoaded && this.refineValid) {
                    if (this.refineLevel < 0) {
                        FontRenderer.d.a(g, "Ch\u01b0a d\u1ecbch chuy\u1ec3n", padX, ty, 0);
                        ty += 12;
                    } else {
                        String stShort = (this.refineStatIndex >= 0 && this.refineStatIndex < REFINE_STAT_SHORT.length)
                                ? REFINE_STAT_SHORT[this.refineStatIndex] : "";
                        int upgPct = Math.max(0, this.refineTotalPct - this.refineBasePct);
                        FontRenderer.c.a(g, "Tinh luy\u1ec7n: " + this.refineLevel + "/9", padX, ty, 0);
                        ty += 12;
                        FontRenderer.b.a(g, trimToWidth("G\u1ed1c DC: +" + this.refineBasePct + "% " + stShort, textW, FontRenderer.b), padX, ty, 0);
                        ty += 12;
                        FontRenderer.b.a(g, trimToWidth("C\u1ea5p TL: +" + upgPct + "% " + stShort, textW, FontRenderer.b), padX, ty, 0);
                        ty += 12;
                        FontRenderer.c.a(g, trimToWidth("T\u1ed5ng: +" + this.refineTotalPct + "% " + stShort, textW, FontRenderer.c), padX, ty, 0);
                        ty += 12;
                    }
                }
                if (eqToShow.isLocked) {
                    ItemTemplate.paintLockBadge(g, padX, ty + 1);
                    FontRenderer.c.a(g, "\u0110\u00e3 kh\u00f3a", padX + 12, ty, 0);
                    ty += 12;
                }
            } else {
                String[] hintLines = FontRenderer.e.a("Ch\u1ecdn trang b\u1ecb trong H\u00e0nh trang.", textW);
                for (int i = 0; i < hintLines.length; ++i) {
                    FontRenderer.e.a(g, hintLines[i], padX, ty, 0);
                    ty += 12;
                }
            }

            int contentH = ty - startTy + 6;
            this.detailMaxScroll = Math.max(0, contentH - (rh - 6));
            if (this.detailScrollY > this.detailMaxScroll) {
                this.detailScrollY = this.detailMaxScroll;
            }
            g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
            return;
        }

        if (eqToShow == null && matToShow == null) {
            this.detailMaxScroll = 0;
            this.detailScrollY = 0;
            String[] lines = FontRenderer.e.a("Ch\u1ecdn v\u1eadt ph\u1ea9m \u0111\u1ec3 xem th\u00f4ng tin.", rw - 10);
            int startY = ry + (rh - lines.length * 14) / 2;
            for (int i = 0; i < lines.length; ++i) {
                FontRenderer.e.a(g, lines[i], rx + rw / 2, startY + i * 14, 2);
            }
            g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
            return;
        }

        int padX = rx + 5;
        int textW = rw - 10;
        int startTy = ry + 4 - this.detailScrollY;
        int ty = startTy;

        if (eqToShow != null) {
            int showLv = previewNext ? (eqToShow.h + 1) : eqToShow.h;
            String name = (eqToShow.var_java_lang_String_a != null ? eqToShow.var_java_lang_String_a : "Trang b\u1ecb");
            if (showLv > 0) {
                name = name + " +" + showLv;
            }
            FontRenderer titleFont = showLv <= 0 ? FontRenderer.e
                    : (showLv <= 4 ? FontRenderer.b : (showLv <= 11 ? FontRenderer.c : FontRenderer.d));
            String[] nLines = titleFont.a(name, textW);
            for (int i = 0; i < nLines.length; ++i) {
                titleFont.a(g, nLines[i], padX, ty, 0);
                ty += 13;
            }

            // Hang kim cuong hien thi cap cuong hoa (giong anh NSO)
            if (showLv > 0) {
                int diamonds = Math.min(showLv, 10);
                int dCol = showLv >= 12 ? 0xFF7043 : (showLv >= 8 ? 0xFFD54F : 0xFFFFFF);
                for (int d = 0; d < diamonds; ++d) {
                    drawDiamond(g, padX + 3 + d * 8, ty + 4, dCol);
                }
                if (showLv > 10) {
                    int extra = showLv - 10;
                    ty += 9;
                    for (int d = 0; d < extra; ++d) {
                        drawDiamond(g, padX + 3 + d * 8, ty + 4, 0x4FC3F7);
                    }
                }
                ty += 11;
            }

            if (eqToShow.isLocked) {
                ItemTemplate.paintLockBadge(g, padX, ty + 1);
                FontRenderer.c.a(g, "\u0110\u00e3 kh\u00f3a", padX + 12, ty, 0);
                ty += 13;
            }

            if (eqToShow.var_byte_f > 0) {
                FontRenderer.e.a(g, "Y\u00eau c\u1ea7u c\u1ea5p: " + eqToShow.var_byte_f, padX, ty, 0);
                ty += 13;
            }

            boolean isPerm = eqToShow.var_boolean_e || eqToShow.var_byte_e < 0;
            String hsd = isPerm ? "HSD: V\u0129nh vi\u1ec5n"
                    : (eqToShow.var_byte_e > 0 ? ("HSD: " + eqToShow.var_byte_e + " ng\u00e0y") : "H\u1ebft h\u1ea1n");
            (isPerm ? FontRenderer.e : (eqToShow.var_byte_e > 0 ? FontRenderer.c : FontRenderer.d)).a(g, hsd, padX, ty, 0);
            ty += 13;

            int addPtsPreview = previewNext ? getPointsForLevel(showLv) : 0;
            for (int sIdx = 0; sIdx < 5; ++sIdx) {
                int pt = eqToShow.var_int_arr_a[sIdx] + addPtsPreview;
                int pctAdd = previewNext ? getMilestonePercentBonus(showLv, sIdx) : 0;
                int pct = eqToShow.var_int_arr_b[sIdx] + pctAdd;
                if (pt == 0 && pct == 0) continue;
                StringBuffer sb = new StringBuffer(STAT_NAMES[sIdx]).append(": ");
                if (pt != 0) sb.append("+").append(pt);
                if (pct != 0) {
                    if (pt != 0) sb.append(" ");
                    sb.append("+").append(pct).append("%");
                }
                FontRenderer sf = previewNext ? FontRenderer.c : FontRenderer.b;
                sf.a(g, trimToWidth(sb.toString(), textW, sf), padX, ty, 0);
                ty += 12;
            }

            int totalHoles = (eqToShow.var_int_arr_c != null) ? eqToShow.var_int_arr_c.length : 0;
            int filledGems = 0;
            if (eqToShow.var_int_arr_c != null) {
                for (int k = 0; k < eqToShow.var_int_arr_c.length; ++k) {
                    if (eqToShow.var_int_arr_c[k] != -1) ++filledGems;
                }
            }
            FontRenderer.e.a(g, "L\u1ed7 ng\u1ecdc: " + filledGems + "/" + totalHoles, padX, ty, 0);
            ty += 13;
        } else if (matToShow != null) {
            String name = matToShow.var_java_lang_String_a != null ? matToShow.var_java_lang_String_a : "V\u1eadt ph\u1ea9m";
            String[] nLines = FontRenderer.b.a(name, textW);
            for (int i = 0; i < nLines.length; ++i) {
                FontRenderer.b.a(g, nLines[i], padX, ty, 0);
                ty += 13;
            }
            if (matToShow.hasAnyLocked()) {
                FontRenderer.c.a(g, "Kh\u00f3a: " + matToShow.lockedQty + "/" + matToShow.var_int_b, padX, ty, 0);
                ty += 13;
            }
            FontRenderer.e.a(g, "Trong r\u01b0\u01a1ng: " + matToShow.var_int_b, padX, ty, 0);
            ty += 13;
            if (matToShow.var_java_lang_String_b != null && matToShow.var_java_lang_String_b.length() > 0) {
                String[] dLines = FontRenderer.e.a(matToShow.var_java_lang_String_b, textW);
                for (int i = 0; i < dLines.length; ++i) {
                    FontRenderer.e.a(g, dLines[i], padX, ty, 0);
                    ty += 13;
                }
            }
            FontRenderer.c.a(g, "B\u1ea5m Ch\u1ecdn \u0111\u1ec3 b\u1ecf ra", padX, ty + 2, 0);
            ty += 15;
        }

        int contentH = ty - startTy + 6;
        this.detailMaxScroll = Math.max(0, contentH - (rh - 6));
        if (this.detailScrollY > this.detailMaxScroll) {
            this.detailScrollY = this.detailMaxScroll;
        }
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
    }

    private static void drawDiamond(Graphics g, int cx, int cy, int color) {
        g.setColor(color);
        g.fillRect(cx, cy - 2, 1, 5);
        g.fillRect(cx - 1, cy - 1, 3, 3);
        g.fillRect(cx - 2, cy, 5, 1);
    }

    // ------------------------------------------------------------------
    // Ve Tab 1: Hanh trang
    // ------------------------------------------------------------------

    private void paintBagTab(Graphics g) {
        int gx = this.bagGridX;
        int gy = this.bagGridY;
        int gw = this.bagGridW;
        int gh = this.bagGridH;

        g.setColor(COL_PANEL_STEEL);
        g.fillRoundRect(gx, gy, gw, gh, 6, 6);
        g.setColor(COL_PANEL_BORDER);
        g.drawRoundRect(gx, gy, gw - 1, gh - 1, 6, 6);

        int totalRows = (this.bagItems.size() + this.bagCols - 1) / this.bagCols;
        int maxScroll = Math.max(0, totalRows * this.bagCell - (gh - 4));
        if (this.bagTargetScrollY > maxScroll) this.bagTargetScrollY = maxScroll;
        if (this.bagTargetScrollY < 0) this.bagTargetScrollY = 0;
        if (this.bagScrollY > maxScroll) this.bagScrollY = maxScroll;
        if (this.bagScrollY < 0) this.bagScrollY = 0;

        int gridUsedW = this.bagCols * this.bagCell;
        int startX = gx + (gw - gridUsedW) / 2;

        g.setClip(gx + 1, gy + 1, gw - 2, gh - 2);
        if (this.bagItems.size() == 0) {
            String emptyTxt = (this.mode == MODE_UPGRADE)
                    ? "Kh\u00f4ng c\u00f3 trang b\u1ecb ho\u1eb7c \u0111\u00e1 n\u00e2ng c\u1ea5p."
                    : (this.mode == MODE_PUNCH ? "Kh\u00f4ng c\u00f3 trang b\u1ecb \u0111\u1ec3 \u0111\u1ee5c l\u1ed7."
                    : "Kh\u00f4ng c\u00f3 trang b\u1ecb ho\u1eb7c tinh th\u1ea1ch.");
            FontRenderer.e.a(g, emptyTxt, gx + gw / 2, gy + gh / 2 - 6, 2);
        } else {
            for (int i = 0; i < this.bagItems.size(); ++i) {
                int r = i / this.bagCols;
                int c = i % this.bagCols;
                int sx = startX + c * this.bagCell;
                int sy = gy + 2 + r * this.bagCell - this.bagScrollY;
                if (sy + this.bagCell < gy || sy > gy + gh) continue;

                ItemTemplate it = (ItemTemplate) this.bagItems.elementAt(i);
                boolean inUse = false;
                int usedQty = 0;
                if (!it.var_boolean_d) {
                    inUse = (this.selectedEquipKey >= 0 && it.var_int_a == this.selectedEquipKey);
                } else if (this.mode == MODE_UPGRADE) {
                    usedQty = getUsedSpecialQty(it.var_short_a);
                    inUse = usedQty > 0;
                }

                g.setColor(COL_SLOT_BG);
                g.fillRect(sx + 1, sy + 1, this.bagCell - 2, this.bagCell - 2);
                if (inUse) {
                    g.setColor(0x1B5E20);
                    g.fillRect(sx + 2, sy + 2, this.bagCell - 4, this.bagCell - 4);
                }

                it.a(g, sx + (this.bagCell - 16) / 2, sy + (this.bagCell - 16) / 2);

                if (inUse && usedQty > 0) {
                    FontRenderer.g.a(g, "-" + usedQty, sx + this.bagCell - 2, sy + 1, 1);
                }
                g.setColor(inUse ? COL_IN_USE : COL_SLOT_LINE);
                g.drawRect(sx + 1, sy + 1, this.bagCell - 3, this.bagCell - 3);
                if (i == this.bagSel) {
                    g.setColor(COL_SELECT);
                    g.drawRect(sx, sy, this.bagCell - 1, this.bagCell - 1);
                }
            }
        }
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);

        // Thong tin vat pham dang tro o day
        int infoY = gy + gh + 4;
        ItemTemplate cur = getSelectedBagItem();
        if (cur != null) {
            String name = cur.var_java_lang_String_a != null ? cur.var_java_lang_String_a : "";
            if (!cur.var_boolean_d && cur.h > 0) {
                name = name + " +" + cur.h;
            } else if (cur.var_boolean_d) {
                name = name + " (SL: " + cur.var_int_b + ")";
            }
            name = name + cur.getLockSuffix();
            if (!cur.var_boolean_d && cur.var_java_lang_String_c != null && cur.var_java_lang_String_c.indexOf("TL ") >= 0) {
                int tlPos = cur.var_java_lang_String_c.indexOf("TL ");
                name = name + " [" + cur.var_java_lang_String_c.substring(tlPos) + "]";
            }
            if (!cur.var_boolean_d && this.selectedEquipKey >= 0 && cur.var_int_a == this.selectedEquipKey) {
                name = name + " [\u0110ang ch\u1ecdn]";
            } else if (cur.var_boolean_d && this.mode == MODE_UPGRADE) {
                int u = getUsedSpecialQty(cur.var_short_a);
                if (u > 0) name = name + " [\u0110\u00e3 b\u1ecf: " + u + "]";
            }
            FontRenderer.a.a(g, trimToWidth(name, this.boxW - 16, FontRenderer.a), this.boxX + this.boxW / 2, infoY, 2);
        }

        // Xu & Luong cua nguoi choi
        PlayerAccountInfo info = TerrainMidlet.myInfo;
        if (info != null) {
            String money = "Xu: " + DataUtils.a(info.getTotalXu()) + " - L\u01b0\u1ee3ng: " + DataUtils.a(info.getTotalLuong());
            FontRenderer.a.a(g, trimToWidth(money, this.boxW - 16, FontRenderer.a), this.boxX + this.boxW / 2, infoY + 14, 2);
        }
    }

    // ------------------------------------------------------------------
    // Xu ly Phim & Cham man hinh
    // ------------------------------------------------------------------

    public final void void_b() {
        super.void_b();
        if (this.animating) {
            return;
        }
        this.computeLayout();

        // Phim * hoac # chuyen tab nhanh
        if (GameCanvas.var_boolean_arr_a[10] || GameCanvas.var_boolean_arr_a[11]) {
            GameCanvas.var_boolean_arr_a[10] = false;
            GameCanvas.var_boolean_arr_a[11] = false;
            switchTab(this.activeTab == TAB_MAIN ? TAB_BAG : TAB_MAIN);
            return;
        }

        if (this.activeTab == TAB_MAIN) {
            handleMainTabInput();
        } else {
            handleBagTabInput();
        }
    }

    private void handleMainTabInput() {
        if (this.mode == MODE_UPGRADE) {
            if (GameCanvas.var_boolean_arr_a[4]) { // Trai
                GameCanvas.var_boolean_arr_a[4] = false;
                if (this.mainFocus == FOCUS_NEXT_EQUIP) {
                    this.mainFocus = FOCUS_CUR_EQUIP;
                } else if (this.mainFocus == FOCUS_CUR_EQUIP) {
                    switchTab(TAB_BAG);
                    return;
                } else if (this.mainFocus % MAT_COLS == 0) {
                    this.mainFocus = FOCUS_CUR_EQUIP;
                } else {
                    --this.mainFocus;
                }
                this.detailScrollY = 0;
            }
            if (GameCanvas.var_boolean_arr_a[6]) { // Phai
                GameCanvas.var_boolean_arr_a[6] = false;
                if (this.mainFocus == FOCUS_CUR_EQUIP) {
                    this.mainFocus = FOCUS_NEXT_EQUIP;
                } else if (this.mainFocus == FOCUS_NEXT_EQUIP) {
                    switchTab(TAB_BAG);
                    return;
                } else if (this.mainFocus < MAT_SLOTS - 1) {
                    ++this.mainFocus;
                }
                this.detailScrollY = 0;
            }
            if (GameCanvas.var_boolean_arr_a[2]) { // Len
                GameCanvas.var_boolean_arr_a[2] = false;
                if (this.mainFocus >= MAT_COLS) {
                    this.mainFocus -= MAT_COLS;
                } else if (this.mainFocus >= 0) {
                    this.mainFocus = (this.mainFocus < 3) ? FOCUS_CUR_EQUIP : FOCUS_NEXT_EQUIP;
                }
                this.detailScrollY = 0;
            }
            if (GameCanvas.var_boolean_arr_a[8]) { // Xuong
                GameCanvas.var_boolean_arr_a[8] = false;
                if (this.mainFocus == FOCUS_CUR_EQUIP) {
                    this.mainFocus = 1;
                } else if (this.mainFocus == FOCUS_NEXT_EQUIP) {
                    this.mainFocus = 4;
                } else if (this.mainFocus + MAT_COLS < MAT_SLOTS) {
                    this.mainFocus += MAT_COLS;
                }
                this.detailScrollY = 0;
            }
        } else {
            // Che do Duc lo: trai/phai chuyen tab, len/xuong cuon chi tiet
            if (GameCanvas.var_boolean_arr_a[4] || GameCanvas.var_boolean_arr_a[6]) {
                GameCanvas.var_boolean_arr_a[4] = false;
                GameCanvas.var_boolean_arr_a[6] = false;
                switchTab(TAB_BAG);
                return;
            }
            if (GameCanvas.var_boolean_arr_a[2]) {
                GameCanvas.var_boolean_arr_a[2] = false;
                this.detailScrollY = Math.max(0, this.detailScrollY - 14);
            }
            if (GameCanvas.var_boolean_arr_a[8]) {
                GameCanvas.var_boolean_arr_a[8] = false;
                this.detailScrollY = Math.min(this.detailMaxScroll, this.detailScrollY + 14);
            }
        }

        // Keo cuon khung chi tiet ben phai
        if (GameCanvas.var_boolean_b && hit(GameCanvas.f, GameCanvas.g, this.rightBoxX, this.rightBoxY, this.rightBoxW, this.rightBoxH)) {
            if (!this.detailDragging) {
                this.detailDragging = true;
                this.detailDragStartY = GameCanvas.g;
                this.detailDragBaseScroll = this.detailScrollY;
            }
            this.detailScrollY = clamp(this.detailDragBaseScroll + (this.detailDragStartY - GameCanvas.g), 0, this.detailMaxScroll);
        }

        // Xu ly cham / click
        if (GameCanvas.var_boolean_c) {
            this.detailDragging = false;
            int px = GameCanvas.f;
            int py = GameCanvas.g;
            if (py >= GameCanvas.var_int_c - BaseScreen.var_int_r) {
                return;
            }
            // Cham mui ten hoac tieu de tab -> doi tab
            if (hit(px, py, this.leftArrowX - 4, this.headerTabY - 2, this.arrowSize + 8, this.headerTabH + 4)
                    || hit(px, py, this.rightArrowX - 4, this.headerTabY - 2, this.arrowSize + 8, this.headerTabH + 4)
                    || hit(px, py, this.headerTabX, this.headerTabY, this.headerTabW, this.headerTabH)) {
                switchTab(TAB_BAG);
                return;
            }

            if (this.mode == MODE_UPGRADE) {
                int s = this.equipSlotSize;
                if (hit(px, py, this.curSlotX, this.curSlotY, s, s)) {
                    if (this.mainFocus == FOCUS_CUR_EQUIP) {
                        handleMainSelectAction();
                    } else {
                        this.mainFocus = FOCUS_CUR_EQUIP;
                        this.detailScrollY = 0;
                    }
                    return;
                }
                if (hit(px, py, this.nextSlotX, this.nextSlotY, s, s)) {
                    if (this.selectedEquip == null) {
                        switchTab(TAB_BAG);
                    } else {
                        this.mainFocus = FOCUS_NEXT_EQUIP;
                        this.detailScrollY = 0;
                    }
                    return;
                }
                if (hit(px, py, this.matGridX, this.matGridY, this.matGridW, this.matGridH)) {
                    int col = (px - this.matGridX) / this.matCell;
                    int row = (py - this.matGridY) / this.matCell;
                    int idx = row * MAT_COLS + col;
                    if (idx >= 0 && idx < MAT_SLOTS) {
                        if (this.mainFocus == idx) {
                            handleMainSelectAction();
                        } else {
                            this.mainFocus = idx;
                            this.detailScrollY = 0;
                            if (idx >= this.materialSlots.size()) {
                                switchTab(TAB_BAG);
                            }
                        }
                    }
                }
            } else {
                // Che do Duc lo: cham o trang bi o giua -> sang Hanh trang de chon/doi
                int eqX = this.innerX + this.leftColW / 2 - this.equipSlotSize / 2;
                if (hit(px, py, eqX, this.curSlotY, this.equipSlotSize, this.equipSlotSize)) {
                    switchTab(TAB_BAG);
                }
            }
        }
    }

    private void handleBagTabInput() {
        int n = this.bagItems.size();
        if (n > 0) {
            if (GameCanvas.var_boolean_arr_a[4]) {
                GameCanvas.var_boolean_arr_a[4] = false;
                if (this.bagSel > 0) --this.bagSel;
                else this.bagSel = n - 1;
                ensureBagSelectionVisible();
            }
            if (GameCanvas.var_boolean_arr_a[6]) {
                GameCanvas.var_boolean_arr_a[6] = false;
                if (this.bagSel < n - 1) ++this.bagSel;
                else this.bagSel = 0;
                ensureBagSelectionVisible();
            }
            if (GameCanvas.var_boolean_arr_a[2]) {
                GameCanvas.var_boolean_arr_a[2] = false;
                if (this.bagSel >= this.bagCols) {
                    this.bagSel -= this.bagCols;
                    ensureBagSelectionVisible();
                }
            }
            if (GameCanvas.var_boolean_arr_a[8]) {
                GameCanvas.var_boolean_arr_a[8] = false;
                if (this.bagSel + this.bagCols < n) {
                    this.bagSel += this.bagCols;
                    ensureBagSelectionVisible();
                }
            }
        }

        if (GameCanvas.var_boolean_b && hit(GameCanvas.f, GameCanvas.g, this.bagGridX, this.bagGridY, this.bagGridW, this.bagGridH)) {
            if (!this.bagDragging) {
                this.bagDragging = true;
                this.bagDragStartY = GameCanvas.g;
                this.bagDragBaseScroll = this.bagScrollY;
            }
            this.bagTargetScrollY = this.bagDragBaseScroll + (this.bagDragStartY - GameCanvas.g);
        }

        if (GameCanvas.var_boolean_c) {
            boolean wasDrag = this.bagDragging && Math.abs(GameCanvas.g - this.bagDragStartY) >= 10;
            this.bagDragging = false;
            int px = GameCanvas.f;
            int py = GameCanvas.g;
            if (py >= GameCanvas.var_int_c - BaseScreen.var_int_r) {
                return;
            }
            // Cham mui ten hoac tieu de tab -> quay lai tab chinh
            if (hit(px, py, this.leftArrowX - 4, this.headerTabY - 2, this.arrowSize + 8, this.headerTabH + 4)
                    || hit(px, py, this.rightArrowX - 4, this.headerTabY - 2, this.arrowSize + 8, this.headerTabH + 4)
                    || hit(px, py, this.headerTabX, this.headerTabY, this.headerTabW, this.headerTabH)) {
                switchTab(TAB_MAIN);
                return;
            }
            if (!wasDrag && hit(px, py, this.bagGridX, this.bagGridY, this.bagGridW, this.bagGridH)) {
                int gridUsedW = this.bagCols * this.bagCell;
                int startX = this.bagGridX + (this.bagGridW - gridUsedW) / 2;
                int col = (px - startX) / this.bagCell;
                int row = (py - (this.bagGridY + 2) + this.bagScrollY) / this.bagCell;
                if (col >= 0 && col < this.bagCols && row >= 0) {
                    int idx = row * this.bagCols + col;
                    if (idx >= 0 && idx < this.bagItems.size()) {
                        if (idx == this.bagSel) {
                            toggleBagSelection((ItemTemplate) this.bagItems.elementAt(idx));
                        } else {
                            this.bagSel = idx;
                        }
                    }
                }
            }
        }
    }

    private void ensureBagSelectionVisible() {
        int row = this.bagSel / this.bagCols;
        int top = row * this.bagCell;
        int bottom = top + this.bagCell;
        if (top < this.bagTargetScrollY) {
            this.bagTargetScrollY = top;
        } else if (bottom > this.bagTargetScrollY + this.bagGridH - 4) {
            this.bagTargetScrollY = bottom - (this.bagGridH - 4);
        }
    }

    // ------------------------------------------------------------------
    // Utility
    // ------------------------------------------------------------------

    private static String formatRate(double rate) {
        if (rate == (long) rate) {
            return String.valueOf((long) rate);
        }
        return String.valueOf(rate);
    }

    private static String trimToWidth(String text, int maxW, FontRenderer font) {
        if (text == null) return "";
        if (font.a(text) <= maxW) return text;
        String s = text;
        while (s.length() > 1 && font.a(s + "..") > maxW) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "..";
    }

    private static boolean hit(int px, int py, int x, int y, int w, int h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    private static int clamp(int val, int min, int max) {
        if (val < min) return min;
        if (val > max) return max;
        return val;
    }
}
