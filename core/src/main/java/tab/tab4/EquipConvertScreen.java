package tab.tab4;

import java.util.Vector;
import javax.microedition.lcdui.Graphics;

/**
 * Man hinh Hoan chuyen / Chuyen hoa trang bi (So cap / Trung cap / Cao cap)
 * dong bo bo cuc & bang mau Mobi Army 2 giong BlacksmithScreen / FormulaCraftScreen.
 */
public final class EquipConvertScreen extends BaseScreen {
    private static EquipConvertScreen instance;

    private static final int TAB_MAIN = 0;
    private static final int TAB_BAG = 1;
    private static final int DEFAULT_SLOT_COUNT = 3;

    private static final byte CURRENCY_MODE_UNKNOWN = -1;
    private static final byte CURRENCY_MODE_UNLOCKED = 0;
    private static final byte CURRENCY_MODE_PRIORITY_LOCKED = 1;
    private static final byte CURRENCY_MODE_LOCKED = 2;

    private static final int[] TIER_MAX_LV = new int[]{12, 14, 16};
    private static final long[] TIER_LUONG_COST = new long[]{50000L, 100000L, 200000L};
    private static byte serverCurrencyMode = CURRENCY_MODE_UNKNOWN;
    private static final String[] TIER_NAMES = new String[]{
        "S\u01a1 c\u1ea5p (\u2264+12)",
        "Trung c\u1ea5p (\u2264+14)",
        "Cao c\u1ea5p (\u2264+16)"
    };
    private static final String[] TIER_COST_LABELS = new String[]{
        "50k L", "100k L", "200k L"
    };

    private static final int COL_PANEL_DARK = 1521982;
    private static final int COL_PANEL_MID = 2378093;
    private static final int COL_PANEL_STEEL = 4156571;
    private static final int COL_PANEL_BORDER = 6985149;
    private static final int COL_SLOT_BG = 0x153152;
    private static final int COL_SLOT_LINE = 0x5584B0;
    private static final int COL_SLOT_STAR = 0x284D76;
    private static final int COL_SELECT = 16767817;
    private static final int COL_IN_USE = 0x00E676;

    private static final int ANIM_PHASE_FORGE = 1;
    private static final int ANIM_PHASE_BURST = 2;

    private BaseScreen prevScreen;
    private int activeTab = TAB_MAIN;
    private int selectedTier = 0; // 0: So cap, 1: Trung cap, 2: Cao cap
    private int focusSlot = 0;    // 0: Do goc, 1: Do dich

    private int srcKey = -1;
    private int dstKey = -1;
    private ItemTemplate srcEquip;
    private ItemTemplate dstEquip;

    private final Vector bagItems = new Vector();
    private int bagSel = 0;
    private int bagCols = 6;
    private int bagCell = 24;
    private int bagScrollY = 0;
    private int bagTargetScrollY = 0;
    private boolean bagDragging = false;
    private int bagDragStartY = 0;
    private int bagDragBaseScroll = 0;

    private int detailScrollY = 0;
    private int detailMaxScroll = 0;
    private boolean detailDragging = false;
    private int detailDragStartY = 0;
    private int detailDragBaseScroll = 0;

    // Animation
    private boolean animating = false;
    private int animPhase = ANIM_PHASE_FORGE;
    private int animTick = 0;
    private Boolean pendingSuccess = null;
    private String pendingResultMsg = null;
    private boolean animResultOk = false;

    // Layout metrics
    private int boxX, boxY, boxW, boxH, frameTiles;
    private int headerTabX, headerTabY, headerTabW, headerTabH;
    private int leftArrowX, leftArrowY, rightArrowX, rightArrowY, arrowSize;
    private int innerX, innerY, innerW, innerH;
    private int leftColW;
    private int tierBoxX, tierBoxY, tierBoxW, tierBoxH;
    private int tierLeftX, tierRightX;
    private int srcSlotX, dstSlotX, slotY, slotSize;
    private int infoY;
    private int rightBoxX, rightBoxY, rightBoxW, rightBoxH;
    private int bagGridX, bagGridY, bagGridW, bagGridH;

    private EquipConvertScreen() {
    }

    public static EquipConvertScreen getInstance() {
        if (instance == null) {
            instance = new EquipConvertScreen();
        }
        return instance;
    }

    public static boolean isOpen() {
        return instance != null && GameCanvas.var_game_BaseScreen_a == instance;
    }

    public static void resetSession() {
        serverCurrencyMode = CURRENCY_MODE_UNKNOWN;
        TIER_LUONG_COST[0] = 50000L;
        TIER_LUONG_COST[1] = 100000L;
        TIER_LUONG_COST[2] = 200000L;
        if (instance != null) {
            instance.srcKey = -1;
            instance.dstKey = -1;
            instance.srcEquip = null;
            instance.dstEquip = null;
            instance.bagItems.removeAllElements();
            instance.animating = false;
            instance.pendingSuccess = null;
            instance.pendingResultMsg = null;
            instance.prevScreen = null;
        }
    }

    public static void onConvertConfig(byte mode, long cost0, long cost1, long cost2) {
        if (mode >= CURRENCY_MODE_UNLOCKED && mode <= CURRENCY_MODE_LOCKED) {
            serverCurrencyMode = mode;
        } else {
            serverCurrencyMode = CURRENCY_MODE_UNKNOWN;
        }
        if (cost0 >= 0L) TIER_LUONG_COST[0] = cost0;
        if (cost1 >= 0L) TIER_LUONG_COST[1] = cost1;
        if (cost2 >= 0L) TIER_LUONG_COST[2] = cost2;
    }

    private static String getCurrencyLabel() {
        if (serverCurrencyMode == CURRENCY_MODE_UNLOCKED) {
            return "l\u01b0\u1ee3ng m\u1edf";
        }
        if (serverCurrencyMode == CURRENCY_MODE_LOCKED) {
            return "l\u01b0\u1ee3ng kh\u00f3a";
        }
        return "l\u01b0\u1ee3ng";
    }

    private static boolean hasEnoughVisualLuong(long cost) {
        if (cost <= 0L || TerrainMidlet.myInfo == null) {
            return true;
        }
        if (serverCurrencyMode == CURRENCY_MODE_UNLOCKED) {
            return TerrainMidlet.myInfo.e >= cost;
        }
        if (serverCurrencyMode == CURRENCY_MODE_LOCKED) {
            return TerrainMidlet.myInfo.luongKhoa >= cost;
        }
        return TerrainMidlet.myInfo.getTotalLuong() >= cost;
    }

    public static void openFromBlacksmith(BaseScreen parent) {
        EquipConvertScreen scr = getInstance();
        BaseScreen cur = parent != null ? parent : GameCanvas.var_game_BaseScreen_a;
        if (cur != null && cur != scr) {
            scr.prevScreen = cur;
        } else if (scr.prevScreen == null) {
            scr.prevScreen = MenuScreen.var_game_MenuScreen_a;
        }
        if (scr.prevScreen == MenuScreen.var_game_MenuScreen_a && MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.var_boolean_b = true;
        }
        scr.activeTab = TAB_MAIN;
        scr.selectedTier = 0;
        scr.focusSlot = 0;
        scr.srcKey = -1;
        scr.dstKey = -1;
        scr.srcEquip = null;
        scr.dstEquip = null;
        scr.animating = false;
        scr.pendingSuccess = null;
        scr.pendingResultMsg = null;
        scr.detailScrollY = 0;
        scr.bagSel = 0;
        scr.bagScrollY = 0;
        scr.bagTargetScrollY = 0;
        scr.refreshBagItems();
        scr.rebuildCommands();
        GameCanvas.d();
        ConnectionWatchdog cw = ConnectionWatchdog.game_ConnectionWatchdog_a();
        if (cw != null) {
            cw.sendTradeBlacksmithBusy(true);
            cw.sendConvertEquipConfigRequest();
        }
        scr.b_();
    }

    public static void onInventoryUpdated() {
        if (instance == null || !isOpen()) {
            return;
        }
        instance.syncWithInventory();
    }

    public static void onConvertResult(boolean success, String message) {
        if (instance == null) {
            return;
        }
        instance.pendingSuccess = Boolean.valueOf(success);
        instance.pendingResultMsg = (message != null && message.length() > 0)
                ? message
                : (success ? "Ho\u00e1n chuy\u1ec3n th\u00e0nh c\u00f4ng!" : "Ho\u00e1n chuy\u1ec3n th\u1ea5t b\u1ea1i!");
    }

    private void syncWithInventory() {
        this.srcEquip = findEquipByKey(this.srcKey);
        if (this.srcEquip == null) {
            this.srcKey = -1;
        }
        this.dstEquip = findEquipByKey(this.dstKey);
        if (this.dstEquip == null) {
            this.dstKey = -1;
        }
        this.refreshBagItems();
        this.rebuildCommands();
    }

    public void closeScreen() {
        if (this.animating) {
            return;
        }
        ConnectionWatchdog cw = ConnectionWatchdog.game_ConnectionWatchdog_a();
        if (cw != null) {
            cw.sendTradeBlacksmithBusy(false);
        }
        GameCanvas.d();
        BaseScreen back = this.prevScreen != null ? this.prevScreen : MenuScreen.var_game_MenuScreen_a;
        if (back == MenuScreen.var_game_MenuScreen_a && MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.var_boolean_b = false;
        }
        if (back != null) {
            back.b_();
        }
    }

    private static int clamp(int v, int lo, int hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static boolean hit(int px, int py, int x, int y, int w, int h) {
        return px >= x && px <= x + w && py >= y && py <= y + h;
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

    private static int getEquipTierRank(ItemTemplate it) {
        if (it == null || it.var_boolean_d || it.var_byte_d != 0) {
            return -1;
        }
        String raw = it.var_java_lang_String_a != null ? it.var_java_lang_String_a.toLowerCase() : "";
        if (it.var_int_g > 0) {
            String vipSuffix = " c\u1ea5p " + it.var_int_g;
            if (raw.endsWith(vipSuffix)) {
                raw = raw.substring(0, raw.length() - vipSuffix.length());
            }
        }
        if (raw.indexOf("h\u01b0 kh\u00f4ng") >= 0 || raw.indexOf("hu khong") >= 0
                || raw.indexOf("h\u1eafc long") >= 0 || raw.indexOf("hac long") >= 0) return 13;
        if (raw.indexOf("th\u00e1nh v\u1ec7") >= 0 || raw.indexOf("thanh ve") >= 0
                || raw.indexOf("ho\u00e0ng kim") >= 0 || raw.indexOf("hoang kim") >= 0) return 12;
        if (raw.indexOf("th\u00e1ch \u0111\u1ea5u") >= 0 || raw.indexOf("thach dau") >= 0) return 11;
        if (raw.indexOf("th\u1ee7 l\u0129nh") >= 0 || raw.indexOf("thu linh") >= 0) return 10;
        if (raw.indexOf("tinh anh") >= 0) return 9;
        if (raw.indexOf("kim c\u01b0\u01a1ng") >= 0 || raw.indexOf("kim cuong") >= 0) return 8;
        if (raw.indexOf("b\u1ea1ch kim") >= 0 || raw.indexOf("bach kim") >= 0) return 7;
        if (raw.indexOf("v\u00e0ng") >= 0 || raw.indexOf("vang") >= 0) return 6;
        if (raw.indexOf("b\u1ea1c") >= 0 || raw.indexOf("bac") >= 0) return 5;
        if (raw.endsWith(" 4") || raw.indexOf(" 4 ") >= 0) return 4;
        if (raw.endsWith(" 3") || raw.indexOf(" 3 ") >= 0) return 3;
        if (raw.endsWith(" 2") || raw.indexOf(" 2 ") >= 0) return 2;
        if (raw.endsWith(" 1") || raw.indexOf(" 1 ") >= 0) return 1;
        int lvl = it.var_byte_f;
        if (lvl >= 80) return 7;
        if (lvl >= 50) return 6;
        if (lvl >= 20) return 4;
        if (lvl >= 15) return 3;
        if (lvl >= 10) return 2;
        if (lvl >= 5) return 1;
        return 0;
    }

    private static boolean isHigherTier(ItemTemplate src, ItemTemplate dst) {
        int srcRank = getEquipTierRank(src);
        int dstRank = getEquipTierRank(dst);
        if (srcRank < 0 || dstRank < 0) {
            return false;
        }
        return dstRank > srcRank || (dstRank == srcRank && dst.var_int_g > src.var_int_g);
    }

    private static int getGemCount(ItemTemplate it) {
        if (it == null || it.var_int_arr_c == null) {
            return 0;
        }
        int cnt = 0;
        for (int i = 0; i < it.var_int_arr_c.length; ++i) {
            if (it.var_int_arr_c[i] != -1) {
                ++cnt;
            }
        }
        return cnt;
    }

    private static boolean hasAnyGems(ItemTemplate it) {
        return getGemCount(it) > 0;
    }

    private static int getHoleCount(ItemTemplate it) {
        return (it != null && it.var_int_arr_c != null) ? it.var_int_arr_c.length : 0;
    }

    private static boolean hasTransferableProgress(ItemTemplate it) {
        if (it == null) return false;
        return it.h > 0 || getHoleCount(it) > DEFAULT_SLOT_COUNT || hasAnyGems(it) || it.getRefineLevel() >= 0;
    }

    private void refreshBagItems() {
        this.bagItems.removeAllElements();
        Vector all = EquipScreen.var_java_util_Vector_a;
        if (all == null) {
            this.bagSel = 0;
            return;
        }
        Vector matching = new Vector();
        Vector others = new Vector();
        int activeChar = (TerrainMidlet.myInfo != null) ? TerrainMidlet.myInfo.var_byte_a : -1;
        for (int i = 0; i < all.size(); ++i) {
            ItemTemplate it = (ItemTemplate) all.elementAt(i);
            if (it == null || it.var_boolean_d || it.var_byte_d != 0) {
                continue;
            }
            if (it.var_byte_a < 0 || it.var_byte_a > 4) {
                continue;
            }
            if (activeChar >= 0 && it.var_byte_b != activeChar) {
                continue;
            }
            if (this.focusSlot == 1 && this.srcEquip != null) {
                if (it.var_int_a == this.srcEquip.var_int_a) continue;
                if (it.var_byte_a == this.srcEquip.var_byte_a && isHigherTier(this.srcEquip, it)) {
                    if (!hasTransferableProgress(it)) {
                        matching.addElement(it);
                    } else {
                        others.addElement(it);
                    }
                }
            } else {
                if (hasTransferableProgress(it)) {
                    matching.addElement(it);
                } else {
                    others.addElement(it);
                }
            }
        }
        for (int i = 0; i < matching.size(); ++i) this.bagItems.addElement(matching.elementAt(i));
        for (int i = 0; i < others.size(); ++i) this.bagItems.addElement(others.elementAt(i));
        if (this.bagSel >= this.bagItems.size()) {
            this.bagSel = Math.max(0, this.bagItems.size() - 1);
        }
    }

    private void switchTab(int tab) {
        if (this.animating) {
            return;
        }
        this.activeTab = (tab == TAB_BAG) ? TAB_BAG : TAB_MAIN;
        this.detailScrollY = 0;
        if (this.activeTab == TAB_BAG) {
            this.refreshBagItems();
            this.bagScrollY = 0;
            this.bagTargetScrollY = 0;
        }
        this.rebuildCommands();
    }

    private void cycleTier(int delta) {
        if (this.animating) {
            return;
        }
        this.selectedTier = (this.selectedTier + delta + 3) % 3;
        this.detailScrollY = 0;
    }

    private String validateConversionError() {
        if (this.srcEquip == null) {
            return "Ch\u01b0a ch\u1ecdn \u0111\u1ed3 g\u1ed1c!";
        }
        if (this.dstEquip == null) {
            return "Ch\u01b0a ch\u1ecdn \u0111\u1ed3 \u0111\u00edch!";
        }
        if (this.srcEquip.var_int_a == this.dstEquip.var_int_a) {
            return "Hai trang b\u1ecb ph\u1ea3i kh\u00e1c nhau!";
        }
        if (this.srcEquip.var_byte_b != this.dstEquip.var_byte_b || this.srcEquip.var_byte_a != this.dstEquip.var_byte_a) {
            return "Ph\u1ea3i c\u00f9ng nh\u00e2n v\u1eadt & c\u00f9ng lo\u1ea1i \u0111\u1ed3!";
        }
        if (TerrainMidlet.myInfo != null && (this.srcEquip.var_byte_b != TerrainMidlet.myInfo.var_byte_a || this.dstEquip.var_byte_b != TerrainMidlet.myInfo.var_byte_a)) {
            return "Ch\u1ec9 chuy\u1ec3n \u0111\u1ed3 c\u1ee7a gun \u0111ang ch\u1ecdn!";
        }
        if (this.srcEquip.var_byte_e == 0 && !this.srcEquip.var_boolean_e) {
            return "\u0110\u1ed3 g\u1ed1c \u0111\u00e3 h\u1ebft h\u1ea1n!";
        }
        if (this.dstEquip.var_byte_e == 0 && !this.dstEquip.var_boolean_e) {
            return "\u0110\u1ed3 \u0111\u00edch \u0111\u00e3 h\u1ebft h\u1ea1n!";
        }
        if (!isHigherTier(this.srcEquip, this.dstEquip)) {
            return "Ch\u1ec9 chuy\u1ec3n l\u00ean b\u1eadc cao h\u01a1n, kh\u00f4ng chuy\u1ec3n xu\u1ed1ng!";
        }
        if (hasAnyGems(this.dstEquip)) {
            return "\u0110\u1ed3 \u0111\u00edch \u0111ang g\u1eafn ng\u1ecdc, ch\u1ec9 chuy\u1ec3n sang \u0111\u1ed3 tr\u1ed1ng!";
        }
        if (!hasTransferableProgress(this.srcEquip)) {
            return "\u0110\u1ed3 g\u1ed1c ch\u01b0a c\u00f3 +, \u0111\u1ee5c th\u00eam l\u1ed7, ng\u1ecdc hay TL!";
        }
        if (hasTransferableProgress(this.dstEquip)) {
            return "\u0110\u1ed3 \u0111\u00edch ph\u1ea3i \u1edf tr\u1ea1ng th\u00e1i g\u1ed1c (+0, ch\u01b0a \u0111\u1ee5c th\u00eam l\u1ed7, ch\u01b0a TL)!";
        }
        int maxLv = TIER_MAX_LV[this.selectedTier];
        if (this.srcEquip.h > maxLv) {
            return TIER_NAMES[this.selectedTier] + " t\u1ed1i \u0111a +" + maxLv + "!";
        }
        // Khong chan tien phia client: server toan quyen quyet dinh loai luong (mo/khoa) va so du.
        return null;
    }

    private void confirmAndConvert() {
        if (this.animating) {
            return;
        }
        String err = validateConversionError();
        if (err != null) {
            GameCanvas.void_a(err);
            return;
        }
        long cost = TIER_LUONG_COST[this.selectedTier];
        StringBuffer sb = new StringBuffer();
        sb.append("X\u00e1c nh\u1eadn ").append(TIER_NAMES[this.selectedTier]).append(":\n");
        sb.append(this.srcEquip.var_java_lang_String_a);
        if (this.srcEquip.h > 0) sb.append(" +").append(this.srcEquip.h);
        sb.append(" -> ").append(this.dstEquip.var_java_lang_String_a).append("\n");
        sb.append("Ph\u00ed: ").append(DataUtils.a(cost)).append(" ").append(getCurrencyLabel()).append(".\n");
        sb.append("\u0110\u1ed3 g\u1ed1c s\u1ebd v\u1ec1 +0, 3 l\u1ed7 tr\u1ed1ng (chuy\u1ec3n +, l\u1ed7, ng\u1ecdc & TL).");
        GameCanvas.a(sb.toString(), new IActionListener() {
            public void a() {
                GameCanvas.d();
                sendConvertRequest();
            }
        }, new IActionListener() {
            public void a() {
                GameCanvas.d();
            }
        });
    }

    private void sendConvertRequest() {
        if (this.srcEquip == null || this.dstEquip == null) {
            return;
        }
        this.animating = true;
        this.animPhase = ANIM_PHASE_FORGE;
        this.animTick = 0;
        this.pendingSuccess = null;
        this.pendingResultMsg = null;
        this.rebuildCommands();
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendConvertEquip(
                (byte) this.selectedTier, this.srcEquip.var_int_a, this.dstEquip.var_int_a);
    }

    private void assignFromBag(ItemTemplate it) {
        if (it == null) {
            return;
        }
        if (this.focusSlot == 0) {
            this.srcKey = it.var_int_a;
            this.srcEquip = it;
            if (this.dstKey == this.srcKey) {
                this.dstKey = -1;
                this.dstEquip = null;
            }
            if (it.h > 14) this.selectedTier = 2;
            else if (it.h > 12) this.selectedTier = 1;
        } else {
            this.dstKey = it.var_int_a;
            this.dstEquip = it;
            if (this.srcKey == this.dstKey) {
                this.srcKey = -1;
                this.srcEquip = null;
            }
        }
        switchTab(TAB_MAIN);
    }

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
            this.f = new GameCommand("Ho\u00e1n chuy\u1ec3n", new IActionListener() {
                public void a() {
                    confirmAndConvert();
                }
            });
            this.g = new GameCommand("Ch\u1ecdn \u0111\u1ed3", new IActionListener() {
                public void a() {
                    switchTab(TAB_BAG);
                }
            });
        } else {
            this.f = new GameCommand("Quay l\u1ea1i", new IActionListener() {
                public void a() {
                    switchTab(TAB_MAIN);
                }
            });
            this.g = new GameCommand("Ch\u1ecdn", new IActionListener() {
                public void a() {
                    if (bagSel >= 0 && bagSel < bagItems.size()) {
                        assignFromBag((ItemTemplate) bagItems.elementAt(bagSel));
                    }
                }
            });
        }
    }

    public final void c() {
        if (this.prevScreen != null) {
            this.prevScreen.c();
        }
        if (this.bagScrollY != this.bagTargetScrollY) {
            int diff = this.bagTargetScrollY - this.bagScrollY;
            if (Math.abs(diff) <= 2) this.bagScrollY = this.bagTargetScrollY;
            else this.bagScrollY += diff / 3;
        }
        if (this.animating) {
            ++this.animTick;
            if (this.animPhase == ANIM_PHASE_FORGE) {
                if (this.pendingSuccess != null && this.animTick >= 18) {
                    this.animResultOk = this.pendingSuccess.booleanValue();
                    this.animPhase = ANIM_PHASE_BURST;
                    this.animTick = 0;
                } else if (this.animTick >= 140) {
                    finishAnimation();
                }
            } else if (this.animPhase == ANIM_PHASE_BURST && this.animTick >= 20) {
                finishAnimation();
            }
        }
    }

    private void finishAnimation() {
        String msg = this.pendingResultMsg;
        this.animating = false;
        this.animPhase = ANIM_PHASE_FORGE;
        this.animTick = 0;
        this.pendingSuccess = null;
        this.pendingResultMsg = null;
        this.syncWithInventory();
        if (msg != null && msg.length() > 0) {
            GameCanvas.void_a(msg);
        }
    }

    private void computeLayout() {
        int sw = GameCanvas.var_int_b;
        int sh = GameCanvas.var_int_c;
        int hudShift = GameCanvas.iosHudShift();
        int minTop = 4 + hudShift;
        int availH = sh - BaseScreen.var_int_r - minTop - 2;

        this.boxW = Math.min(sw - 10, 340);
        if (this.boxW < 236) this.boxW = sw - 6;
        this.frameTiles = Math.max(10, (this.boxW + 19) / 20);
        this.boxW = this.frameTiles * 20;
        this.boxX = (sw - this.boxW) / 2;

        int targetH = sh < 260 ? availH : Math.min(availH, 232);
        int steps = Math.max(8, (targetH + 17) / 18);
        this.boxH = steps * 18;
        if (this.boxH > availH) {
            steps = Math.max(7, availH / 18);
            this.boxH = steps * 18;
        }
        this.boxY = minTop + Math.max(0, (availH - this.boxH) / 2);

        this.headerTabW = 104;
        this.headerTabH = 18;
        this.headerTabX = sw / 2 - this.headerTabW / 2;
        this.headerTabY = this.boxY + 1;
        this.arrowSize = 14;
        this.leftArrowX = this.headerTabX - this.arrowSize - 6;
        this.leftArrowY = this.headerTabY + 2;
        this.rightArrowX = this.headerTabX + this.headerTabW + 6;
        this.rightArrowY = this.headerTabY + 2;

        this.innerX = this.boxX + 8;
        this.innerY = this.boxY + 24;
        this.innerW = this.boxW - 16;
        this.innerH = this.boxH - 32;

        this.leftColW = Math.max(106, this.innerW * 52 / 100);
        this.tierBoxX = this.innerX;
        this.tierBoxY = this.innerY + 2;
        this.tierBoxW = this.leftColW;
        this.tierBoxH = 20;
        this.tierLeftX = this.tierBoxX + 2;
        this.tierRightX = this.tierBoxX + this.tierBoxW - 16;

        this.slotSize = GameCanvas.var_boolean_d ? 28 : 26;
        int gapCenter = 22;
        int pairW = this.slotSize * 2 + gapCenter;
        int leftCenter = this.innerX + this.leftColW / 2;
        this.srcSlotX = leftCenter - pairW / 2;
        this.dstSlotX = this.srcSlotX + this.slotSize + gapCenter;
        this.slotY = this.tierBoxY + this.tierBoxH + 10;
        this.infoY = this.slotY + this.slotSize + 10;

        this.rightBoxX = this.innerX + this.leftColW + 6;
        this.rightBoxY = this.innerY + 2;
        this.rightBoxW = this.innerX + this.innerW - this.rightBoxX;
        this.rightBoxH = this.innerH - 4;

        this.bagCell = GameCanvas.var_boolean_d ? 28 : 24;
        this.bagGridX = this.boxX + 10;
        this.bagGridY = this.boxY + 25;
        this.bagGridW = this.boxW - 20;
        this.bagGridH = this.boxH - 68;
        this.bagCols = Math.max(4, this.bagGridW / this.bagCell);
    }

    private void drawSlotBox(Graphics g, int sx, int sy, int size, boolean selected) {
        g.setColor(COL_SLOT_BG);
        g.fillRect(sx, sy, size, size);
        int cx = sx + size / 2;
        int cy = sy + size / 2;
        g.setColor(COL_SLOT_STAR);
        g.drawLine(cx - 4, cy, cx + 4, cy);
        g.drawLine(cx, cy - 4, cx, cy + 4);
        g.setColor(selected ? COL_SELECT : COL_SLOT_LINE);
        g.drawRect(sx, sy, size - 1, size - 1);
        if (selected) {
            g.drawRect(sx + 1, sy + 1, size - 3, size - 3);
        }
    }

    private static void drawArrow(Graphics g, int cx, int cy, boolean left, int color) {
        g.setColor(color);
        if (left) {
            for (int i = 0; i < 4; ++i) g.fillRect(cx - 3 + i, cy - i, 1, i * 2 + 1);
            g.fillRect(cx + 1, cy - 1, 3, 3);
        } else {
            for (int i = 0; i < 4; ++i) g.fillRect(cx + 3 - i, cy - i, 1, i * 2 + 1);
            g.fillRect(cx - 3, cy - 1, 3, 3);
        }
    }

    private static String trimToWidth(String s, int maxW, FontRenderer font) {
        if (s == null) return "";
        if (font.a(s) <= maxW) return s;
        String t = s;
        while (t.length() > 1 && font.a(t + "..") > maxW) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "..";
    }

    public final void a(Graphics g) {
        if (this.prevScreen != null) {
            this.prevScreen.a(g);
        }
        g.translate(-g.getTranslateX(), -g.getTranslateY());
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
        this.computeLayout();

        String title = (this.activeTab == TAB_BAG)
                ? (this.focusSlot == 0 ? "Ch\u1ecdn \u0111\u1ed3 g\u1ed1c" : "Ch\u1ecdn \u0111\u1ed3 \u0111\u00edch")
                : "Ho\u00e1n chuy\u1ec3n";
        BaseScreen.a(g, this.boxY, this.frameTiles, this.boxH, title);
        drawArrow(g, this.leftArrowX + this.arrowSize / 2, this.leftArrowY + this.arrowSize / 2, true, COL_SELECT);
        drawArrow(g, this.rightArrowX + this.arrowSize / 2, this.rightArrowY + this.arrowSize / 2, false, COL_SELECT);

        if (this.activeTab == TAB_MAIN) {
            paintMainTab(g);
        } else {
            paintBagTab(g);
        }

        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
        super.a(g);
    }

    private void paintMainTab(Graphics g) {
        // 1. Khung chon bac So / Trung / Cao
        g.setColor(COL_PANEL_DARK);
        g.fillRoundRect(this.tierBoxX, this.tierBoxY, this.tierBoxW, this.tierBoxH, 4, 4);
        g.setColor(COL_PANEL_BORDER);
        g.drawRoundRect(this.tierBoxX, this.tierBoxY, this.tierBoxW - 1, this.tierBoxH - 1, 4, 4);
        drawArrow(g, this.tierLeftX + 6, this.tierBoxY + this.tierBoxH / 2, true, COL_SELECT);
        drawArrow(g, this.tierRightX + 6, this.tierBoxY + this.tierBoxH / 2, false, COL_SELECT);
        FontRenderer.c.a(g, TIER_NAMES[this.selectedTier], this.tierBoxX + this.tierBoxW / 2, this.tierBoxY + 3, 2);

        // 2. Hai o chon do: Do goc => Do dich
        drawSlotBox(g, this.srcSlotX, this.slotY, this.slotSize, this.focusSlot == 0);
        if (this.srcEquip != null) {
            this.srcEquip.a(g, this.srcSlotX + (this.slotSize - 16) / 2, this.slotY + (this.slotSize - 16) / 2);
            if (this.srcEquip.h > 0) {
                FontRenderer.c.a(g, "+" + this.srcEquip.h, this.srcSlotX + this.slotSize - 2, this.slotY + this.slotSize - 11, 1);
            }
        } else {
            FontRenderer.e.a(g, "G\u1ed1c", this.srcSlotX + this.slotSize / 2, this.slotY + (this.slotSize - 10) / 2, 2);
        }

        int midArrowX = this.srcSlotX + this.slotSize + (this.dstSlotX - (this.srcSlotX + this.slotSize)) / 2;
        int midArrowY = this.slotY + this.slotSize / 2;
        if (this.animating) {
            g.setColor((this.animTick % 6 < 3) ? COL_SELECT : COL_IN_USE);
        } else {
            g.setColor(COL_SELECT);
        }
        drawArrow(g, midArrowX, midArrowY, false, (this.animating && this.animTick % 6 < 3) ? COL_IN_USE : COL_SELECT);

        drawSlotBox(g, this.dstSlotX, this.slotY, this.slotSize, this.focusSlot == 1);
        if (this.dstEquip != null) {
            this.dstEquip.a(g, this.dstSlotX + (this.slotSize - 16) / 2, this.slotY + (this.slotSize - 16) / 2);
            if (this.dstEquip.h > 0) {
                FontRenderer.c.a(g, "+" + this.dstEquip.h, this.dstSlotX + this.slotSize - 2, this.slotY + this.slotSize - 11, 1);
            }
        } else {
            FontRenderer.e.a(g, "\u0110\u00edch", this.dstSlotX + this.slotSize / 2, this.slotY + (this.slotSize - 10) / 2, 2);
        }

        // 3. Thong tin chi phi & canh bao duoi 2 o (chi hien thi hinh thuc, server quyet dinh)
        int ty = this.infoY;
        int mw = this.leftColW;
        long cost = TIER_LUONG_COST[this.selectedTier];
        boolean enoughLuong = hasEnoughVisualLuong(cost);
        (enoughLuong ? FontRenderer.c : FontRenderer.d).a(g,
                trimToWidth("Ph\u00ed: " + DataUtils.a(cost) + " " + getCurrencyLabel(), mw, FontRenderer.c),
                this.innerX, ty, 0);
        ty += 13;
        FontRenderer.b.a(g,
                trimToWidth("Gi\u1edbi h\u1ea1n: \u0111\u1ed3 \u2264 +" + TIER_MAX_LV[this.selectedTier], mw, FontRenderer.b),
                this.innerX, ty, 0);
        ty += 13;

        String err = validateConversionError();
        if (err != null) {
            String[] errs = FontRenderer.d.a(err, mw);
            for (int i = 0; i < errs.length && ty + 12 <= this.innerY + this.innerH; ++i) {
                FontRenderer.d.a(g, errs[i], this.innerX, ty, 0);
                ty += 12;
            }
        } else {
            FontRenderer.c.a(g, trimToWidth("S\u1eb5n s\u00e0ng ho\u00e1n chuy\u1ec3n!", mw, FontRenderer.c), this.innerX, ty, 0);
            ty += 12;
            FontRenderer.e.a(g, trimToWidth("Chuy\u1ec3n +, l\u1ed7, ng\u1ecdc, tinh luy\u1ec7n", mw, FontRenderer.e), this.innerX, ty, 0);
        }

        // 4. Khung ben phai: xem truoc chi tiet
        paintDetailPanel(g);
    }

    private void paintDetailPanel(Graphics g) {
        int rx = this.rightBoxX, ry = this.rightBoxY, rw = this.rightBoxW, rh = this.rightBoxH;
        g.setColor(COL_PANEL_MID);
        g.fillRoundRect(rx, ry, rw, rh, 4, 4);
        g.setColor(COL_PANEL_BORDER);
        g.drawRoundRect(rx, ry, rw - 1, rh - 1, 4, 4);

        g.setClip(rx + 2, ry + 2, rw - 4, rh - 4);
        int px = rx + 5;
        int tw = rw - 10;
        int startY = ry + 4 - this.detailScrollY;
        int ty = startY;

        if (this.srcEquip == null && this.dstEquip == null) {
            String[] hint = FontRenderer.e.a("Ch\u1ecdn \u0111\u1ed3 g\u1ed1c & \u0111\u1ed3 \u0111\u00edch \u0111\u1ec3 chuy\u1ec3n +, \u0111\u1ee5c l\u1ed7, ng\u1ecdc v\u00e0 tinh luy\u1ec7n.", tw);
            for (int i = 0; i < hint.length; ++i) {
                FontRenderer.e.a(g, hint[i], px, ty, 0);
                ty += 12;
            }
        } else {
            if (this.srcEquip != null) {
                String sName = this.srcEquip.var_java_lang_String_a + (this.srcEquip.h > 0 ? " +" + this.srcEquip.h : "");
                FontRenderer.b.a(g, trimToWidth("G\u1ed1c: " + sName, tw, FontRenderer.b), px, ty, 0);
                ty += 13;
                int gems = getGemCount(this.srcEquip);
                FontRenderer.e.a(g, "L\u1ed7: " + getHoleCount(this.srcEquip) + " l\u1ed7" + (gems > 0 ? " (" + gems + " ng\u1ecdc)" : ""), px, ty, 0);
                ty += 12;
                int ref = this.srcEquip.getRefineLevel();
                FontRenderer.e.a(g, "Tinh luy\u1ec7n: " + (ref >= 0 ? ("TL " + ref) : "Ch\u01b0a"), px, ty, 0);
                ty += 14;
            }
            if (this.dstEquip != null) {
                String dName = this.dstEquip.var_java_lang_String_a + (this.dstEquip.h > 0 ? " +" + this.dstEquip.h : "");
                FontRenderer.c.a(g, trimToWidth("\u0110\u00edch: " + dName, tw, FontRenderer.c), px, ty, 0);
                ty += 13;
                if (this.srcEquip != null) {
                    int gems = getGemCount(this.srcEquip);
                    int targetHoles = Math.max(DEFAULT_SLOT_COUNT, Math.max(getHoleCount(this.srcEquip), getHoleCount(this.dstEquip)));
                    int ref = this.srcEquip.getRefineLevel();
                    String afterStr = "Sau chuy\u1ec3n: +" + this.srcEquip.h + ", " + targetHoles + " l\u1ed7"
                            + (gems > 0 ? ", " + gems + " ng\u1ecdc" : "")
                            + (ref >= 0 ? ", TL " + ref : "");
                    FontRenderer.c.a(g, trimToWidth(afterStr, tw, FontRenderer.c), px, ty, 0);
                    ty += 12;
                }
            }
            FontRenderer.d.a(g, trimToWidth("L\u01b0u \u00fd: \u0110\u1ed3 g\u1ed1c v\u1ec1 +0, 3 l\u1ed7 tr\u1ed1ng!", tw, FontRenderer.d), px, ty + 2, 0);
            ty += 14;
        }

        int contentH = ty - startY + 6;
        this.detailMaxScroll = Math.max(0, contentH - (rh - 6));
        this.detailScrollY = clamp(this.detailScrollY, 0, this.detailMaxScroll);
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
    }

    private void paintBagTab(Graphics g) {
        int gx = this.bagGridX, gy = this.bagGridY, gw = this.bagGridW, gh = this.bagGridH;
        g.setColor(COL_PANEL_DARK);
        g.fillRoundRect(gx, gy, gw, gh, 4, 4);
        g.setColor(COL_PANEL_BORDER);
        g.drawRoundRect(gx, gy, gw - 1, gh - 1, 4, 4);

        g.setClip(gx + 2, gy + 2, gw - 4, gh - 4);
        if (this.bagItems.size() == 0) {
            FontRenderer.e.a(g, "Kh\u00f4ng c\u00f3 trang b\u1ecb ph\u00f9 h\u1ee3p.", gx + gw / 2, gy + gh / 2 - 6, 2);
        } else {
            int padX = Math.max(3, (gw - 4 - this.bagCols * this.bagCell) / 2);
            int padY = 4;
            int rows = Math.max(4, (this.bagItems.size() + this.bagCols - 1) / this.bagCols);
            int totalCells = Math.max(this.bagItems.size(), rows * this.bagCols);
            for (int i = 0; i < totalCells; ++i) {
                int col = i % this.bagCols;
                int row = i / this.bagCols;
                int cx = gx + padX + col * this.bagCell;
                int cy = gy + padY + row * this.bagCell - this.bagScrollY;
                if (cy + this.bagCell < gy || cy > gy + gh) continue;
                boolean has = (i < this.bagItems.size());
                boolean sel = has && (i == this.bagSel);
                drawSlotBox(g, cx, cy, this.bagCell - 2, sel);
                if (has) {
                    ItemTemplate it = (ItemTemplate) this.bagItems.elementAt(i);
                    it.a(g, cx + (this.bagCell - 2 - 16) / 2, cy + (this.bagCell - 2 - 16) / 2);
                    if (it.h > 0) {
                        FontRenderer.c.a(g, "+" + it.h, cx + this.bagCell - 4, cy + this.bagCell - 12, 1);
                    }
                    if (it.var_int_a == this.srcKey || it.var_int_a == this.dstKey) {
                        g.setColor(COL_IN_USE);
                        g.drawRect(cx + 1, cy + 1, this.bagCell - 5, this.bagCell - 5);
                    }
                }
            }
        }
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);

        // Thanh ten mon dang chon o day
        ItemTemplate selIt = (this.bagSel >= 0 && this.bagSel < this.bagItems.size())
                ? (ItemTemplate) this.bagItems.elementAt(this.bagSel) : null;
        int footY = gy + gh + 4;
        if (selIt != null) {
            String desc = selIt.var_java_lang_String_a + (selIt.h > 0 ? " +" + selIt.h : "")
                    + " (" + getHoleCount(selIt) + " l\u1ed7"
                    + (selIt.getRefineLevel() >= 0 ? ", TL " + selIt.getRefineLevel() : "") + ")";
            FontRenderer.c.a(g, trimToWidth(desc, gw, FontRenderer.c), gx, footY, 0);
        }
    }

    public final void void_b() {
        super.void_b();
        if (this.animating) {
            return;
        }
        this.computeLayout();

        if (this.activeTab == TAB_MAIN) {
            if (GameCanvas.var_boolean_arr_a[4]) {
                GameCanvas.var_boolean_arr_a[4] = false;
                if (this.focusSlot == 1) this.focusSlot = 0;
                else cycleTier(-1);
            }
            if (GameCanvas.var_boolean_arr_a[6]) {
                GameCanvas.var_boolean_arr_a[6] = false;
                if (this.focusSlot == 0) this.focusSlot = 1;
                else cycleTier(1);
            }
            if (GameCanvas.var_boolean_arr_a[2]) {
                GameCanvas.var_boolean_arr_a[2] = false;
                cycleTier(-1);
            }
            if (GameCanvas.var_boolean_arr_a[8]) {
                GameCanvas.var_boolean_arr_a[8] = false;
                cycleTier(1);
            }

            if (GameCanvas.var_boolean_c) {
                int px = GameCanvas.f;
                int py = GameCanvas.g;
                if (py >= GameCanvas.var_int_c - BaseScreen.var_int_r) {
                    return;
                }
                if (hit(px, py, this.leftArrowX - 4, this.headerTabY - 2, this.arrowSize + 8, this.headerTabH + 4)
                        || hit(px, py, this.rightArrowX - 4, this.headerTabY - 2, this.arrowSize + 8, this.headerTabH + 4)
                        || hit(px, py, this.headerTabX, this.headerTabY, this.headerTabW, this.headerTabH)) {
                    switchTab(TAB_BAG);
                    return;
                }
                if (hit(px, py, this.tierBoxX, this.tierBoxY, this.tierBoxW, this.tierBoxH)) {
                    if (px < this.tierBoxX + this.tierBoxW / 2) cycleTier(-1);
                    else cycleTier(1);
                    return;
                }
                if (hit(px, py, this.srcSlotX, this.slotY, this.slotSize, this.slotSize)) {
                    this.focusSlot = 0;
                    switchTab(TAB_BAG);
                    return;
                }
                if (hit(px, py, this.dstSlotX, this.slotY, this.slotSize, this.slotSize)) {
                    this.focusSlot = 1;
                    switchTab(TAB_BAG);
                    return;
                }
            }
        } else {
            int n = this.bagItems.size();
            if (n > 0) {
                if (GameCanvas.var_boolean_arr_a[4]) {
                    GameCanvas.var_boolean_arr_a[4] = false;
                    this.bagSel = (this.bagSel > 0) ? this.bagSel - 1 : n - 1;
                }
                if (GameCanvas.var_boolean_arr_a[6]) {
                    GameCanvas.var_boolean_arr_a[6] = false;
                    this.bagSel = (this.bagSel < n - 1) ? this.bagSel + 1 : 0;
                }
                if (GameCanvas.var_boolean_arr_a[2]) {
                    GameCanvas.var_boolean_arr_a[2] = false;
                    if (this.bagSel >= this.bagCols) this.bagSel -= this.bagCols;
                }
                if (GameCanvas.var_boolean_arr_a[8]) {
                    GameCanvas.var_boolean_arr_a[8] = false;
                    if (this.bagSel + this.bagCols < n) this.bagSel += this.bagCols;
                }
            }
            if (GameCanvas.var_boolean_b && hit(GameCanvas.f, GameCanvas.g, this.bagGridX, this.bagGridY, this.bagGridW, this.bagGridH)) {
                if (!this.bagDragging) {
                    this.bagDragging = true;
                    this.bagDragStartY = GameCanvas.g;
                    this.bagDragBaseScroll = this.bagScrollY;
                }
                this.bagTargetScrollY = Math.max(0, this.bagDragBaseScroll + (this.bagDragStartY - GameCanvas.g));
            }
            if (GameCanvas.var_boolean_c) {
                boolean wasDrag = this.bagDragging && Math.abs(GameCanvas.g - this.bagDragStartY) >= 10;
                this.bagDragging = false;
                int px = GameCanvas.f;
                int py = GameCanvas.g;
                if (py >= GameCanvas.var_int_c - BaseScreen.var_int_r) {
                    return;
                }
                if (hit(px, py, this.leftArrowX - 4, this.headerTabY - 2, this.arrowSize + 8, this.headerTabH + 4)
                        || hit(px, py, this.rightArrowX - 4, this.headerTabY - 2, this.arrowSize + 8, this.headerTabH + 4)
                        || hit(px, py, this.headerTabX, this.headerTabY, this.headerTabW, this.headerTabH)) {
                    switchTab(TAB_MAIN);
                    return;
                }
                if (!wasDrag && hit(px, py, this.bagGridX, this.bagGridY, this.bagGridW, this.bagGridH)) {
                    int padX = Math.max(3, (this.bagGridW - 4 - this.bagCols * this.bagCell) / 2);
                    int col = (px - (this.bagGridX + padX)) / this.bagCell;
                    int row = (py - (this.bagGridY + 4) + this.bagScrollY) / this.bagCell;
                    int idx = row * this.bagCols + col;
                    if (col >= 0 && col < this.bagCols && idx >= 0 && idx < this.bagItems.size()) {
                        if (this.bagSel == idx) {
                            assignFromBag((ItemTemplate) this.bagItems.elementAt(idx));
                        } else {
                            this.bagSel = idx;
                        }
                    }
                }
            }
        }
    }
}
