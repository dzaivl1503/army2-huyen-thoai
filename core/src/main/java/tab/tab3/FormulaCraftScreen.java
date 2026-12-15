package tab.tab3;

import java.util.Vector;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Man hinh Che do (Formula / Ren do theo cong thuc) thiet ke dong bo 100% voi BlacksmithScreen (Nang cap):
 *  - Khung border & bang mau chuan Mobi Army 2, 2 tab: Che do | Hanh trang (chon quyen cong thuc)
 *  - Hang tren: [Trang bi goc] -> [Trang bi thanh pham], co thanh chon cap cong thuc (Cap 1, Cap 2...)
 *  - Luoi 6x3 (18 o hoa van sao) hien thi tung nguyen lieu yeu cau kem so luong co/can & vien xanh/do
 *  - Khung chi tiet cuon ben phai + nut "Che do" truc tiep
 *  - Hieu ung 3 pha (Nguyen lieu + trang bi bay vao -> Tia lua ren chay quanh -> Bung no thanh cong/that bai)
 */
public final class FormulaCraftScreen extends BaseScreen {
    private static FormulaCraftScreen instance;

    private static final int TAB_CRAFT = 0;
    private static final int TAB_BAG = 1;

    private static final int MAT_COLS = 6;
    private static final int MAT_ROWS = 3;
    private static final int MAT_SLOTS = MAT_COLS * MAT_ROWS; // 18 o (6x3)

    private static final int FOCUS_REQ_EQUIP = -2;
    private static final int FOCUS_RES_EQUIP = -1;
    // >= 0: chi so o 0..17 trong luoi nguyen lieu 6x3

    // Bang mau chuan Mobi Army 2 (dong bo hoan toan voi BlacksmithScreen)
    private static final int COL_PANEL_DARK = 1521982;   // 0x17395E
    private static final int COL_PANEL_MID = 2378093;    // 0x24496D
    private static final int COL_PANEL_STEEL = 4156571;  // 0x3F6C9B
    private static final int COL_PANEL_BORDER = 6985149; // 0x6A95BD
    private static final int COL_SLOT_BG = 0x153152;
    private static final int COL_SLOT_LINE = 0x5584B0;
    private static final int COL_SLOT_STAR = 0x284D76;
    private static final int COL_SELECT = 16767817;      // 0xFFD889
    private static final int COL_OK_GREEN = 0x00E676;
    private static final int COL_MISS_RED = 0xFF5252;
    private static final int COL_BTN_CRAFT = 0x1E6B42;
    private static final int COL_BTN_DISABLED = 0x2F4459;

    private static final int[] SPARK_COLORS = new int[]{
        0xFFFFFF, 16768329, 0xFF9900, 0xFF6600, 0xFF3300, 0xFF0000
    };
    private static final int[] SUCCESS_BURST_COLORS = new int[]{
        0xFFFFFF, 0xFFF59D, 0xFFD54F, 0x00E5FF, 0x69F0AE
    };
    private static final int[] FAIL_BURST_COLORS = new int[]{
        0xFF8A80, 0xFF5252, 0xD32F2F, 0x90A4AE, 0x546E7A
    };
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
        int slotIndex; // >= 0: o nguyen lieu, -1: trang bi goc
        int startX, startY;
        int arcX, arcY;
        int delay;
        int duration;
        boolean isEquip;
        Image icon;
    }

    private BaseScreen prevScreen;
    private int activeTab = TAB_CRAFT;

    // Danh sach cap cong thuc (tu server Cmd -18 action=1)
    private final Vector formulas = new Vector(); // Vector<GameHelper07>
    private int activeFormulaIdx = 0;
    private short currentMaterialId = -1;

    // Dieu huong & cuon Tab 0
    private int mainFocus = FOCUS_RES_EQUIP;
    private int detailScrollY = 0;
    private int detailMaxScroll = 0;
    private boolean detailDragging = false;
    private int detailDragStartY = 0;
    private int detailDragBaseScroll = 0;

    // Tab 1: Hanh trang (cac quyen cong thuc dang co)
    private final Vector bagFormulas = new Vector(); // Vector<ItemTemplate>
    private int bagSel = 0;
    private int bagScrollY = 0;
    private int bagTargetScrollY = 0;
    private boolean bagDragging = false;
    private int bagDragStartY = 0;
    private int bagDragBaseScroll = 0;

    // Hieu ung 3 pha khi che do (giong BlacksmithScreen)
    private boolean animating = false;
    private int animPhase = ANIM_PHASE_FLY;
    private int animTick = 0;
    private int animFlyDuration = 24;
    private int animTargetX = 0;
    private int animTargetY = 0;
    private int animImpactFlash = 0;
    private boolean animResultOk = false;
    private String animBannerText = "";
    private FlyingPiece[] flyingPieces = null;
    private Boolean pendingSuccess = null;
    private String pendingResultMsg = null;
    private GameHelper07 animSnapshotFormula = null;

    // Bo cuc dong theo man hinh (dong bo voi BlacksmithScreen)
    private int frameTiles;
    private int boxX, boxY, boxW, boxH;
    private int headerTabX, headerTabY, headerTabW, headerTabH;
    private int leftArrowX, leftArrowY, rightArrowX, rightArrowY, arrowSize;

    private int innerX, innerY, innerW, innerH;
    private int leftColW;
    private int tierBarY, tierBarH;
    private int curSlotX, curSlotY, nextSlotX, nextSlotY, equipSlotSize;
    private int matCell, matGridX, matGridY, matGridW, matGridH;
    private int infoTextY;
    private int rightBoxX, rightBoxY, rightBoxW, rightBoxH;
    private int craftBtnX, craftBtnY, craftBtnW, craftBtnH;

    private int bagGridX, bagGridY, bagGridW, bagGridH, bagCols, bagCell;

    private FormulaCraftScreen() {
    }

    public static FormulaCraftScreen getInstance() {
        if (instance == null) {
            instance = new FormulaCraftScreen();
        }
        return instance;
    }

    public static boolean isOpen() {
        return instance != null && GameCanvas.var_game_BaseScreen_a == instance;
    }

    public static boolean isCraftingBusy() {
        return isOpen() && instance.animating;
    }

    public static void resetSession() {
        if (instance != null) {
            instance.formulas.removeAllElements();
            instance.bagFormulas.removeAllElements();
            instance.activeFormulaIdx = 0;
            instance.currentMaterialId = -1;
            instance.animating = false;
            instance.flyingPieces = null;
            instance.pendingSuccess = null;
            instance.pendingResultMsg = null;
            instance.animSnapshotFormula = null;
            instance.prevScreen = null;
        }
    }

    /** Mo tu NPC Tho ren: tu nap danh sach quyen cong thuc trong Hanh trang. */
    public static void openFromBlacksmith(BaseScreen parent) {
        FormulaCraftScreen scr = getInstance();
        BaseScreen cur = (parent != null) ? parent : GameCanvas.var_game_BaseScreen_a;
        if (cur != null && cur != scr) {
            scr.prevScreen = cur;
        } else if (scr.prevScreen == null) {
            scr.prevScreen = MenuScreen.var_game_MenuScreen_a;
        }
        if (scr.prevScreen == MenuScreen.var_game_MenuScreen_a && MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.var_boolean_b = true;
        }
        scr.formulas.removeAllElements();
        scr.activeFormulaIdx = 0;
        scr.currentMaterialId = -1;
        scr.animating = false;
        scr.pendingSuccess = null;
        scr.pendingResultMsg = null;
        scr.refreshBagFormulas();
        scr.activeTab = TAB_BAG;
        scr.bagSel = 0;
        scr.bagScrollY = 0;
        scr.bagTargetScrollY = 0;

        ConnectionWatchdog cw = ConnectionWatchdog.game_ConnectionWatchdog_a();
        if (cw != null) {
            cw.sendTradeBlacksmithBusy(true);
        }
        scr.rebuildCommands();
        GameCanvas.d();
        scr.b_();

        // Neu trong hanh trang da co san quyen cong thuc dau tien -> tu dong tai luon cho tien
        if (scr.bagFormulas.size() > 0) {
            ItemTemplate first = (ItemTemplate) scr.bagFormulas.elementAt(0);
            if (first != null && isFormulaItem(first)) {
                scr.requestFormulaForItem(first.var_short_a);
            }
        }
    }

    /** Mo hoac cap nhat khi server tra ve Cmd -18 action=1 (danh sach cong thuc). */
    public static void openWithFormulas(BaseScreen returnTo, short materialId, Vector incoming) {
        FormulaCraftScreen scr = getInstance();
        if (!isOpen()) {
            BaseScreen back = (returnTo != null && returnTo != scr) ? returnTo : GameCanvas.var_game_BaseScreen_a;
            if (back == scr || back == null) {
                back = MenuScreen.var_game_MenuScreen_a;
            }
            scr.prevScreen = back;
            if (scr.prevScreen == MenuScreen.var_game_MenuScreen_a && MenuScreen.var_game_MenuScreen_a != null) {
                MenuScreen.var_game_MenuScreen_a.var_boolean_b = true;
            }
            ConnectionWatchdog cw = ConnectionWatchdog.game_ConnectionWatchdog_a();
            if (cw != null) {
                cw.sendTradeBlacksmithBusy(true);
            }
        }
        scr.currentMaterialId = materialId;
        scr.formulas.removeAllElements();
        if (incoming != null) {
            for (int i = 0; i < incoming.size(); ++i) {
                Object o = incoming.elementAt(i);
                if (o instanceof GameHelper07) {
                    scr.formulas.addElement(o);
                }
            }
        }
        if (scr.formulas.size() == 0) {
            scr.activeFormulaIdx = 0;
        } else {
            scr.activeFormulaIdx = clamp(scr.activeFormulaIdx, 0, scr.formulas.size() - 1);
        }
        scr.activeTab = TAB_CRAFT;
        scr.mainFocus = FOCUS_RES_EQUIP;
        scr.detailScrollY = 0;
        scr.refreshBagFormulas();
        scr.rebuildCommands();
        GameCanvas.d();
        if (!isOpen()) {
            scr.b_();
        }
    }

    /** Cap nhat icon nguyen lieu cong thuc khi server tra ve Cmd 126 (type=4). */
    public static void onMaterialIconLoaded(int formulaIndex, int iconId, Image img) {
        if (instance == null || img == null) {
            return;
        }
        if (formulaIndex >= 0 && formulaIndex < instance.formulas.size()) {
            GameHelper07 f = (GameHelper07) instance.formulas.elementAt(formulaIndex);
            applyIconToFormula(f, iconId, img);
        }
        // Dong bo cho tat ca cap cong thuc dung cung loai nguyen lieu
        for (int i = 0; i < instance.formulas.size(); ++i) {
            GameHelper07 f = (GameHelper07) instance.formulas.elementAt(i);
            applyIconToFormula(f, iconId, img);
        }
    }

    private static void applyIconToFormula(GameHelper07 f, int iconId, Image img) {
        if (f == null || f.var_int_arr_a == null || f.var_javax_microedition_lcdui_Image_arr_a == null) {
            return;
        }
        for (int k = 0; k < f.var_int_arr_a.length && k < f.var_javax_microedition_lcdui_Image_arr_a.length; ++k) {
            if (f.var_int_arr_a[k] == iconId) {
                f.var_javax_microedition_lcdui_Image_arr_a[k] = img;
            }
        }
    }

    /** Nhan ket qua che do tu server (CHANGE_EQUIP action=2 -> ok, hoac Cmd -18 action=0 -> fail). */
    public static boolean onCraftResult(boolean success, String message) {
        if (!isOpen() || !instance.animating) {
            return false;
        }
        instance.pendingSuccess = success ? Boolean.TRUE : Boolean.FALSE;
        instance.pendingResultMsg = (message != null && message.length() > 0)
                ? message
                : (success ? "Ch\u1ebf \u0111\u1ed3 th\u00e0nh c\u00f4ng!" : "Ch\u1ebf \u0111\u1ed3 th\u1ea5t b\u1ea1i!");
        return true;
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
        BaseScreen back = (this.prevScreen != null) ? this.prevScreen : MenuScreen.var_game_MenuScreen_a;
        if (back == MenuScreen.var_game_MenuScreen_a && MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.var_boolean_b = false;
        }
        if (back != null) {
            back.b_();
        }
    }

    private GameHelper07 getCurrentFormula() {
        if (this.formulas.size() == 0) {
            return null;
        }
        this.activeFormulaIdx = clamp(this.activeFormulaIdx, 0, this.formulas.size() - 1);
        return (GameHelper07) this.formulas.elementAt(this.activeFormulaIdx);
    }

    private void requestFormulaForItem(short materialId) {
        if (materialId < 0) {
            return;
        }
        this.currentMaterialId = materialId;
        ConnectionWatchdog cw = ConnectionWatchdog.game_ConnectionWatchdog_a();
        if (cw != null) {
            cw.b((byte) materialId, (byte) 1, (byte) -1);
        }
    }

    private static boolean isFormulaItem(ItemTemplate it) {
        if (it == null || !it.var_boolean_d || it.var_int_b <= 0) {
            return false;
        }
        return it.var_java_lang_String_b != null && it.var_java_lang_String_b.startsWith(StringUtils.j());
    }

    private void refreshBagFormulas() {
        this.bagFormulas.removeAllElements();
        Vector all = EquipScreen.var_java_util_Vector_a;
        if (all == null) {
            return;
        }
        // Uu tien liet ke cac quyen cong thuc truoc
        for (int i = 0; i < all.size(); ++i) {
            ItemTemplate it = (ItemTemplate) all.elementAt(i);
            if (isFormulaItem(it)) {
                ensureSpecialIcon(it);
                this.bagFormulas.addElement(it);
            }
        }
        if (this.bagFormulas.size() == 0) {
            this.bagSel = 0;
        } else {
            this.bagSel = clamp(this.bagSel, 0, this.bagFormulas.size() - 1);
        }
    }

    private static void ensureSpecialIcon(ItemTemplate it) {
        if (it == null || !it.var_boolean_d) {
            return;
        }
        if (it.var_javax_microedition_lcdui_Image_a == null && GameHelper37.boolean_a(it.var_short_a)) {
            it.var_javax_microedition_lcdui_Image_a = GameHelper37.javax_microedition_lcdui_Image_a(it.var_short_a);
        }
        if (it.var_javax_microedition_lcdui_Image_a == null) {
            ConnectionWatchdog cw = ConnectionWatchdog.game_ConnectionWatchdog_a();
            if (cw != null) {
                cw.a((byte) 0, it.var_short_a, (byte) -1);
            }
        }
    }

    private void switchTab(int tab) {
        if (this.animating) {
            return;
        }
        this.activeTab = clamp(tab, 0, 1);
        if (this.activeTab == TAB_BAG) {
            this.refreshBagFormulas();
        }
        this.detailScrollY = 0;
        this.rebuildCommands();
    }

    private void selectFormulaTier(int idx) {
        if (this.animating || this.formulas.size() == 0) {
            return;
        }
        this.activeFormulaIdx = clamp(idx, 0, this.formulas.size() - 1);
        this.mainFocus = FOCUS_RES_EQUIP;
        this.detailScrollY = 0;
        this.rebuildCommands();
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
        if (this.activeTab == TAB_BAG) {
            this.f = new GameCommand("Ch\u1ebf \u0111\u1ed3", new IActionListener() {
                public void a() {
                    switchTab(TAB_CRAFT);
                }
            });
            this.g = new GameCommand("Ch\u1ecdn", new IActionListener() {
                public void a() {
                    selectFormulaFromBag();
                }
            });
            return;
        }

        // Tab 0: Che do
        this.f = new GameCommand("Menu", new IActionListener() {
            public void a() {
                openCraftMenu();
            }
        });
        GameHelper07 fcur = getCurrentFormula();
        if (fcur != null && fcur.var_boolean_b) {
            this.g = new GameCommand("Ch\u1ebf \u0111\u1ed3", new IActionListener() {
                public void a() {
                    confirmCraft();
                }
            });
        } else {
            this.g = new GameCommand("H\u00e0nh trang", new IActionListener() {
                public void a() {
                    switchTab(TAB_BAG);
                }
            });
        }
    }

    private void openCraftMenu() {
        Vector cmds = new Vector();
        GameHelper07 fcur = getCurrentFormula();
        if (fcur != null && fcur.var_boolean_b) {
            cmds.addElement(new GameCommand("Ch\u1ebf \u0111\u1ed3 ngay", new IActionListener() {
                public void a() {
                    confirmCraft();
                }
            }));
        }
        for (int i = 0; i < this.formulas.size(); ++i) {
            final int ti = i;
            cmds.addElement(new GameCommand("C\u00f4ng th\u1ee9c c\u1ea5p " + (i + 1), new IActionListener() {
                public void a() {
                    selectFormulaTier(ti);
                }
            }));
        }
        cmds.addElement(new GameCommand("Ch\u1ecdn c\u00f4ng th\u1ee9c kh\u00e1c (H\u00e0nh trang)", new IActionListener() {
            public void a() {
                switchTab(TAB_BAG);
            }
        }));
        GameCanvas.var_game_GameHelper10_a.a(cmds, 0);
    }

    private void selectFormulaFromBag() {
        if (this.bagFormulas.size() == 0) {
            GameCanvas.void_a("H\u00e0nh trang ch\u01b0a c\u00f3 quy\u1ec3n c\u00f4ng th\u1ee9c n\u00e0o. H\u00e3y mua t\u1ea1i C\u1eeda h\u00e0ng -> Ng\u1ecdc!");
            return;
        }
        int idx = clamp(this.bagSel, 0, this.bagFormulas.size() - 1);
        ItemTemplate it = (ItemTemplate) this.bagFormulas.elementAt(idx);
        if (it != null) {
            GameCanvas.void_a(StringUtils.ds());
            requestFormulaForItem(it.var_short_a);
        }
    }

    // ------------------------------------------------------------------
    // Xac nhan & Phat hieu ung Che do 3 pha (giong BlacksmithScreen)
    // ------------------------------------------------------------------

    private void confirmCraft() {
        if (this.animating) {
            return;
        }
        final GameHelper07 f = getCurrentFormula();
        if (f == null) {
            GameCanvas.void_a("H\u00e3y ch\u1ecdn 1 quy\u1ec3n c\u00f4ng th\u1ee9c trong H\u00e0nh trang!");
            return;
        }
        if (!f.var_boolean_b) {
            GameCanvas.void_a(buildMissingReason(f));
            return;
        }
        String resName = (f.var_game_ItemTemplate_b != null && f.var_game_ItemTemplate_b.var_java_lang_String_a != null)
                ? f.var_game_ItemTemplate_b.var_java_lang_String_a
                : "Trang b\u1ecb m\u1edbi";
        String msg = "Ti\u1ebfn h\u00e0nh r\u00e8n ch\u1ebf " + resName + "?\n(Nguy\u00ean li\u1ec7u v\u00e0 trang b\u1ecb g\u1ed1c s\u1ebd \u0111\u01b0\u1ee3c ti\u00eau hao)";
        GameCanvas.a(msg, new IActionListener() {
            public void a() {
                GameCanvas.d();
                sendCraftPacket(f);
            }
        }, new IActionListener() {
            public void a() {
                GameCanvas.d();
            }
        });
    }

    private String buildMissingReason(GameHelper07 f) {
        if (f == null) return "Ch\u01b0a c\u00f3 c\u00f4ng th\u1ee9c.";
        int myLv = (TerrainMidlet.myInfo != null) ? TerrainMidlet.myInfo.var_int_b : 0;
        if (myLv < f.var_int_a) {
            return "Ch\u01b0a \u0111\u1ee7 c\u1ea5p \u0111\u1ed9! C\u1ea7n c\u1ea5p " + f.var_int_a + " (hi\u1ec7n c\u1ea5p " + myLv + ").";
        }
        if (!f.var_boolean_a) {
            String reqName = (f.var_game_ItemTemplate_a != null && f.var_game_ItemTemplate_a.var_java_lang_String_a != null)
                    ? f.var_game_ItemTemplate_a.var_java_lang_String_a
                    : "trang b\u1ecb g\u1ed1c";
            return "Thi\u1ebfu trang b\u1ecb y\u00eau c\u1ea7u: " + reqName + "!";
        }
        return "Ch\u01b0a \u0111\u1ee7 nguy\u00ean li\u1ec7u \u0111\u1ec3 ch\u1ebf \u0111\u1ed3!";
    }

    private void sendCraftPacket(GameHelper07 f) {
        if (f == null) return;
        this.computeLayout();
        this.prepareCraftAnimation(f);
        ConnectionWatchdog.game_ConnectionWatchdog_a().b((byte) f.var_int_b, (byte) 2, (byte) this.activeFormulaIdx);
        this.rebuildCommands();
    }

    private void prepareCraftAnimation(GameHelper07 f) {
        int s = this.equipSlotSize;
        this.animating = true;
        this.animPhase = ANIM_PHASE_FLY;
        this.animTick = 0;
        this.animImpactFlash = 0;
        this.animTargetX = this.nextSlotX + s / 2;
        this.animTargetY = this.nextSlotY + s / 2;
        this.pendingSuccess = null;
        this.pendingResultMsg = null;
        this.animSnapshotFormula = f;

        int matCount = (f.var_int_arr_a != null) ? Math.min(f.var_int_arr_a.length, MAT_SLOTS) : 0;
        FlyingPiece[] pieces = new FlyingPiece[matCount + 1];
        int maxEnd = 20;

        for (int i = 0; i < matCount; ++i) {
            int row = i / MAT_COLS;
            int col = i % MAT_COLS;
            FlyingPiece fp = new FlyingPiece();
            fp.slotIndex = i;
            fp.startX = this.matGridX + col * this.matCell + this.matCell / 2;
            fp.startY = this.matGridY + row * this.matCell + this.matCell / 2;
            fp.arcX = (col - 2) * 8 - 6;
            fp.arcY = -12 - row * 5;
            fp.delay = Math.min(i, 10);
            fp.duration = 16;
            fp.isEquip = false;
            Image ic = (f.var_javax_microedition_lcdui_Image_arr_a != null && i < f.var_javax_microedition_lcdui_Image_arr_a.length)
                    ? f.var_javax_microedition_lcdui_Image_arr_a[i]
                    : null;
            if (ic == null && f.var_int_arr_a != null && GameHelper37.boolean_a(f.var_int_arr_a[i])) {
                ic = GameHelper37.javax_microedition_lcdui_Image_a(f.var_int_arr_a[i]);
            }
            fp.icon = ic;
            pieces[i] = fp;
            if (fp.delay + fp.duration > maxEnd) {
                maxEnd = fp.delay + fp.duration;
            }
        }

        // Trang bi goc bay tu o ben trai sang o thanh pham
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

    private void updateAnimation() {
        ++this.animTick;
        if (this.animImpactFlash > 0) {
            --this.animImpactFlash;
        }
        if (this.animPhase == ANIM_PHASE_FLY) {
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
            return;
        }

        if (this.animPhase == ANIM_PHASE_FORGE) {
            if (this.pendingSuccess != null && this.animTick >= 16) {
                this.animResultOk = this.pendingSuccess.booleanValue();
                this.animBannerText = this.animResultOk ? "Ch\u1ebf \u0111\u1ed3 th\u00e0nh c\u00f4ng!" : "Ch\u1ebf \u0111\u1ed3 th\u1ea5t b\u1ea1i!";
                this.animPhase = ANIM_PHASE_BURST;
                this.animTick = 0;
                this.animImpactFlash = 6;
            } else if (this.animTick >= 140) {
                // Timeout an toan neu mang lag
                finishCraftAnimation();
            }
            return;
        }

        if (this.animPhase == ANIM_PHASE_BURST) {
            if (this.animTick >= 28) {
                finishCraftAnimation();
            }
        }
    }

    private void finishCraftAnimation() {
        boolean ok = this.animResultOk;
        String msg = this.pendingResultMsg;
        short reloadId = this.currentMaterialId;

        this.animating = false;
        this.animPhase = ANIM_PHASE_FLY;
        this.animTick = 0;
        this.flyingPieces = null;
        this.pendingSuccess = null;
        this.pendingResultMsg = null;
        this.animSnapshotFormula = null;
        this.refreshBagFormulas();
        this.rebuildCommands();

        // Tai lai cong thuc tu server de cap nhat ngay so luong nguyen lieu con lai
        if (ok && reloadId >= 0) {
            requestFormulaForItem(reloadId);
        }
        if (msg != null && msg.length() > 0) {
            GameCanvas.void_a(msg);
        }
    }

    // ------------------------------------------------------------------
    // Cap nhat & Tinh bo cuc dong (khop 100% BlacksmithScreen)
    // ------------------------------------------------------------------

    public final void c() {
        if (this.prevScreen != null) {
            this.prevScreen.c();
        }
        if (this.animating) {
            updateAnimation();
        }
        if (this.bagScrollY != this.bagTargetScrollY) {
            int diff = this.bagTargetScrollY - this.bagScrollY;
            if (Math.abs(diff) <= 2) {
                this.bagScrollY = this.bagTargetScrollY;
            } else {
                this.bagScrollY += diff / 3;
            }
        }
    }

    private void computeLayout() {
        int sw = GameCanvas.var_int_b;
        int sh = GameCanvas.var_int_c;
        int softH = BaseScreen.var_int_r;
        int availH = sh - softH;

        int maxW = Math.min(sw - 6, 376);
        this.frameTiles = clamp((maxW - 56) / 32, 5, 10);
        this.boxW = (this.frameTiles << 5) + 56;
        this.boxH = clamp(availH - 6, 190, 266);
        this.boxX = sw / 2 - this.boxW / 2;
        this.boxY = Math.max(3, (availH - this.boxH) / 2);

        // Header tab + mui ten trai/phai (giong BlacksmithScreen)
        this.arrowSize = 14;
        this.headerTabW = clamp(this.boxW * 42 / 100, 96, 146);
        this.headerTabH = 16;
        this.headerTabX = this.boxX + (this.boxW - this.headerTabW) / 2;
        this.headerTabY = this.boxY + 4;
        this.leftArrowX = this.headerTabX - this.arrowSize - 6;
        this.leftArrowY = this.headerTabY + 1;
        this.rightArrowX = this.headerTabX + this.headerTabW + 6;
        this.rightArrowY = this.headerTabY + 1;

        this.innerX = this.boxX + 9;
        this.innerY = this.boxY + 25;
        this.innerW = this.boxW - 18;
        this.innerH = this.boxH - 32;

        // Tab 0 layout (2 cot giong BlacksmithScreen)
        this.leftColW = clamp(this.innerW * 55 / 100, 126, 192);
        this.matCell = clamp((this.leftColW - 4) / MAT_COLS, 20, 28);
        this.matGridW = this.matCell * MAT_COLS;
        this.matGridH = this.matCell * MAT_ROWS;

        this.tierBarY = this.innerY;
        this.tierBarH = (this.formulas.size() > 1) ? 16 : 0;

        int topAfterTier = this.tierBarY + this.tierBarH + (this.tierBarH > 0 ? 3 : 0);
        this.equipSlotSize = clamp(this.matCell + 2, 24, 30);
        int gapArrow = 24;
        int pairW = this.equipSlotSize * 2 + gapArrow;
        this.curSlotX = this.innerX + Math.max(2, (this.leftColW - pairW) / 2);
        this.curSlotY = topAfterTier + 1;
        this.nextSlotX = this.curSlotX + this.equipSlotSize + gapArrow;
        this.nextSlotY = this.curSlotY;

        this.matGridX = this.innerX + Math.max(0, (this.leftColW - this.matGridW) / 2);
        this.matGridY = this.curSlotY + this.equipSlotSize + 6;
        this.infoTextY = this.matGridY + this.matGridH + 5;

        this.rightBoxX = this.innerX + this.leftColW + 6;
        this.rightBoxY = this.innerY;
        this.rightBoxW = this.innerX + this.innerW - this.rightBoxX;
        this.rightBoxH = this.innerH;

        this.craftBtnW = this.rightBoxW - 10;
        this.craftBtnH = 19;
        this.craftBtnX = this.rightBoxX + 5;
        this.craftBtnY = this.rightBoxY + this.rightBoxH - this.craftBtnH - 5;

        // Tab 1 (Hanh trang) layout
        this.bagGridX = this.innerX;
        this.bagGridY = this.innerY;
        this.bagGridW = this.leftColW;
        this.bagGridH = this.innerH;
        this.bagCell = clamp((this.bagGridW - 8) / 5, 24, 30);
        this.bagCols = Math.max(4, (this.bagGridW - 8) / this.bagCell);
    }

    // ------------------------------------------------------------------
    // Ve giao dien (dong bo 100% BlacksmithScreen)
    // ------------------------------------------------------------------

    public final void a(Graphics g) {
        if (this.prevScreen != null) {
            this.prevScreen.a(g);
        }
        g.translate(-g.getTranslateX(), -g.getTranslateY());
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);

        this.computeLayout();

        // 1. Khung border chuan Army 2 (tieu de trong de ve header tab)
        BaseScreen.a(g, this.boxY, this.frameTiles, this.boxH, "");
        paintHeaderTabs(g);

        if (this.activeTab == TAB_CRAFT) {
            paintCraftTab(g);
            paintDetailPanel(g);
            if (this.animating) {
                paintCraftAnimOverlay(g);
            }
        } else {
            paintBagTab(g);
        }

        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
        super.a(g);
    }

    private void paintHeaderTabs(Graphics g) {
        g.setColor(COL_PANEL_DARK);
        g.fillRoundRect(this.headerTabX, this.headerTabY, this.headerTabW, this.headerTabH, 4, 4);
        g.setColor(COL_SELECT);
        g.drawRoundRect(this.headerTabX, this.headerTabY, this.headerTabW - 1, this.headerTabH - 1, 4, 4);

        String title = (this.activeTab == TAB_CRAFT) ? "Ch\u1ebf \u0111\u1ed3" : "H\u00e0nh trang";
        FontRenderer.c.a(g, title, this.headerTabX + this.headerTabW / 2, this.headerTabY + 2, 2);

        drawHeaderArrow(g, this.leftArrowX + this.arrowSize / 2, this.leftArrowY + this.arrowSize / 2, true);
        drawHeaderArrow(g, this.rightArrowX + this.arrowSize / 2, this.rightArrowY + this.arrowSize / 2, false);
    }

    private static void drawHeaderArrow(Graphics g, int cx, int cy, boolean left) {
        g.setColor(COL_SELECT);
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

    private static void drawSlotBox(Graphics g, int sx, int sy, int size, boolean selected, int borderColor) {
        g.setColor(COL_SLOT_BG);
        g.fillRect(sx, sy, size, size);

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

    private void paintCraftTab(Graphics g) {
        GameHelper07 f = this.animating && this.animSnapshotFormula != null ? this.animSnapshotFormula : getCurrentFormula();
        int s = this.equipSlotSize;

        // 0. Thanh chon cap cong thuc (Cap 1 | Cap 2 | Cap 3...)
        if (this.formulas.size() > 1) {
            int n = this.formulas.size();
            int gap = 2;
            int pw = (this.leftColW - gap * (n - 1)) / n;
            for (int i = 0; i < n; ++i) {
                int px = this.innerX + i * (pw + gap);
                int cw = (i == n - 1) ? (this.innerX + this.leftColW - px) : pw;
                boolean act = (i == this.activeFormulaIdx);
                g.setColor(act ? COL_PANEL_DARK : COL_PANEL_STEEL);
                g.fillRoundRect(px, this.tierBarY, cw, this.tierBarH, 3, 3);
                g.setColor(act ? COL_SELECT : COL_PANEL_BORDER);
                g.drawRoundRect(px, this.tierBarY, cw - 1, this.tierBarH - 1, 3, 3);
                String lbl = "C\u1ea5p " + (i + 1);
                (act ? FontRenderer.c : FontRenderer.e).a(g, trimToWidth(lbl, cw - 2, FontRenderer.e), px + cw / 2, this.tierBarY + 2, 2);
            }
        }

        // 1. Hang tren: [Trang bi yeu cau] -> [Trang bi ket qua]
        int reqBorder = (f != null) ? (f.var_boolean_a ? COL_OK_GREEN : COL_MISS_RED) : COL_SLOT_LINE;
        int resBorder = (f != null && f.var_boolean_b) ? COL_SELECT : COL_SLOT_LINE;
        drawSlotBox(g, this.curSlotX, this.curSlotY, s, !this.animating && this.mainFocus == FOCUS_REQ_EQUIP, reqBorder);
        drawSlotBox(g, this.nextSlotX, this.nextSlotY, s, !this.animating && this.mainFocus == FOCUS_RES_EQUIP, resBorder);

        int midArrowX = (this.curSlotX + s + this.nextSlotX) / 2;
        int midArrowY = this.curSlotY + s / 2;
        drawMiniRightArrow(g, midArrowX, midArrowY, COL_SELECT);

        if (f != null) {
            boolean equipLaunched = this.animating && (this.animPhase != ANIM_PHASE_FLY || this.animTick >= 2);
            if (!equipLaunched && f.var_game_ItemTemplate_a != null) {
                f.var_game_ItemTemplate_a.a(g, this.curSlotX + (s - 16) / 2, this.curSlotY + (s - 16) / 2);
            }
            // Nhan 1/1 hoac 0/1 ben trai o trang bi goc
            String eqBadge = f.var_boolean_a ? "1/1" : "0/1";
            (f.var_boolean_a ? FontRenderer.c : FontRenderer.d).a(g, eqBadge, this.curSlotX - 3, this.curSlotY + (s - 10) / 2, 1);

            if (f.var_game_ItemTemplate_b != null && !(this.animating && this.animPhase == ANIM_PHASE_FORGE)) {
                f.var_game_ItemTemplate_b.a(g, this.nextSlotX + (s - 16) / 2, this.nextSlotY + (s - 16) / 2);
            }
            FontRenderer.c.a(g, "C" + (this.activeFormulaIdx + 1), this.nextSlotX + s + 3, this.nextSlotY + (s - 10) / 2, 0);
        }

        // 2. Luoi 6x3 (18 o nguyen lieu) giong het BlacksmithScreen
        g.setColor(COL_PANEL_STEEL);
        g.fillRoundRect(this.matGridX - 2, this.matGridY - 2, this.matGridW + 4, this.matGridH + 4, 4, 4);

        int matCount = (f != null && f.var_int_arr_a != null) ? Math.min(f.var_int_arr_a.length, MAT_SLOTS) : 0;
        for (int i = 0; i < MAT_SLOTS; ++i) {
            int row = i / MAT_COLS;
            int col = i % MAT_COLS;
            int sx = this.matGridX + col * this.matCell;
            int sy = this.matGridY + row * this.matCell;
            boolean hasMat = (i < matCount);
            boolean hidden = isMatSlotHiddenByAnim(i);
            int bCol = COL_SLOT_LINE;
            if (hasMat && !hidden) {
                bCol = isMaterialEnough(f.var_java_lang_String_arr_a[i]) ? COL_OK_GREEN : COL_MISS_RED;
            }
            drawSlotBox(g, sx, sy, this.matCell, !this.animating && this.mainFocus == i, bCol);

            if (hasMat && !hidden) {
                Image icon = (f.var_javax_microedition_lcdui_Image_arr_a != null && i < f.var_javax_microedition_lcdui_Image_arr_a.length)
                        ? f.var_javax_microedition_lcdui_Image_arr_a[i]
                        : null;
                if (icon == null && GameHelper37.boolean_a(f.var_int_arr_a[i])) {
                    icon = GameHelper37.javax_microedition_lcdui_Image_a(f.var_int_arr_a[i]);
                    if (f.var_javax_microedition_lcdui_Image_arr_a != null && i < f.var_javax_microedition_lcdui_Image_arr_a.length) {
                        f.var_javax_microedition_lcdui_Image_arr_a[i] = icon;
                    }
                }
                if (icon != null) {
                    g.drawImage(icon, sx + this.matCell / 2, sy + this.matCell / 2, 3);
                } else {
                    ConnectionWatchdog.game_ConnectionWatchdog_a().a((byte) 4, (short) f.var_int_arr_a[i], (byte) this.activeFormulaIdx);
                }
            }
        }

        // 3. 3 dong thong so phia duoi luoi 6x3
        int ty = this.infoTextY;
        int lineStep = 13;
        if (f == null) {
            FontRenderer.e.a(g, trimToWidth("Ch\u01b0a ch\u1ecdn c\u00f4ng th\u1ee9c", this.leftColW, FontRenderer.e), this.innerX, ty, 0);
            FontRenderer.c.a(g, trimToWidth("Sang tab H\u00e0nh trang \u0111\u1ec3 ch\u1ecdn", this.leftColW, FontRenderer.c), this.innerX, ty + lineStep, 0);
        } else {
            int myLv = (TerrainMidlet.myInfo != null) ? TerrainMidlet.myInfo.var_int_b : 0;
            boolean lvOk = myLv >= f.var_int_a;
            String lvLine = "- C\u1ea5p y\u00eau c\u1ea7u: " + myLv + "/" + f.var_int_a;
            (lvOk ? FontRenderer.c : FontRenderer.d).a(g, trimToWidth(lvLine, this.leftColW, FontRenderer.e), this.innerX, ty, 0);
            ty += lineStep;

            String eqLine = "- Trang b\u1ecb g\u1ed1c: " + (f.var_boolean_a ? "\u0110\u1ee7 (1/1)" : "Thi\u1ebfu (0/1)");
            (f.var_boolean_a ? FontRenderer.e : FontRenderer.d).a(g, trimToWidth(eqLine, this.leftColW, FontRenderer.e), this.innerX, ty, 0);
            ty += lineStep;

            String stLine = f.var_boolean_b ? "- S\u1eb5n s\u00e0ng ch\u1ebf \u0111\u1ed3!" : "- Ch\u01b0a \u0111\u1ee7 \u0111i\u1ec1u ki\u1ec7n";
            (f.var_boolean_b ? FontRenderer.c : FontRenderer.d).a(g, trimToWidth(stLine, this.leftColW, FontRenderer.e), this.innerX, ty, 0);
        }
    }

    private void paintDetailPanel(Graphics g) {
        int x = this.rightBoxX, y = this.rightBoxY, w = this.rightBoxW, h = this.rightBoxH;
        g.setColor(COL_PANEL_MID);
        g.fillRoundRect(x, y, w, h, 4, 4);
        g.setColor(COL_PANEL_BORDER);
        g.drawRoundRect(x, y, w - 1, h - 1, 4, 4);

        GameHelper07 f = getCurrentFormula();
        int textAreaH = h - this.craftBtnH - 12;

        g.setClip(x + 3, y + 3, w - 6, Math.max(20, textAreaH));
        if (f == null) {
            String[] lines = FontRenderer.e.a("Ch\u1ecdn quy\u1ec3n c\u00f4ng th\u1ee9c \u1edf tab H\u00e0nh trang \u0111\u1ec3 xem nguy\u00ean li\u1ec7u v\u00e0 r\u00e8n \u0111\u1ed3.", Math.max(40, w - 10));
            int ty = y + 8;
            for (int i = 0; i < lines.length; ++i) {
                FontRenderer.e.a(g, lines[i], x + 5, ty + i * 13, 0);
            }
            this.detailMaxScroll = 0;
            g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
            return;
        }

        Vector lines = new Vector();
        Vector colors = new Vector(); // 0=white, 1=gold, 2=red

        int maxW = Math.max(40, w - 10);
        if (this.mainFocus == FOCUS_REQ_EQUIP && f.var_game_ItemTemplate_a != null) {
            addWrapped(lines, colors, "C\u1ea7n: " + f.var_game_ItemTemplate_a.var_java_lang_String_a, maxW, 1);
            addWrapped(lines, colors, f.var_boolean_a ? "Tr\u1ea1ng th\u00e1i: \u0110\u00e3 c\u00f3 (1/1)" : "Tr\u1ea1ng th\u00e1i: Thi\u1ebfu (0/1)", maxW, f.var_boolean_a ? 0 : 2);
            addWrapped(lines, colors, "----------------", maxW, 0);
        } else if (this.mainFocus >= 0 && f.var_java_lang_String_arr_b != null && this.mainFocus < f.var_java_lang_String_arr_b.length) {
            String mName = f.var_java_lang_String_arr_b[this.mainFocus];
            String mCnt = f.var_java_lang_String_arr_a[this.mainFocus];
            boolean ok = isMaterialEnough(mCnt);
            addWrapped(lines, colors, mName, maxW, 1);
            addWrapped(lines, colors, "S\u1ed1 l\u01b0\u1ee3ng: " + mCnt + (ok ? " (\u0110\u1ee7)" : " (Thi\u1ebfu)"), maxW, ok ? 0 : 2);
            addWrapped(lines, colors, "----------------", maxW, 0);
        }

        // Ten trang bi thanh pham + chi so chi tiet tu server
        if (f.var_game_ItemTemplate_b != null && f.var_game_ItemTemplate_b.var_java_lang_String_a != null) {
            addWrapped(lines, colors, f.var_game_ItemTemplate_b.var_java_lang_String_a, maxW, 1);
        }
        if (f.var_java_lang_String_arr_c != null) {
            for (int i = 0; i < f.var_java_lang_String_arr_c.length; ++i) {
                if (f.var_java_lang_String_arr_c[i] != null && f.var_java_lang_String_arr_c[i].length() > 0) {
                    addWrapped(lines, colors, f.var_java_lang_String_arr_c[i], maxW, 0);
                }
            }
        }
        if (f.var_java_lang_String_arr_b != null && f.var_java_lang_String_arr_b.length > 0) {
            addWrapped(lines, colors, "Nguy\u00ean li\u1ec7u:", maxW, 1);
            for (int i = 0; i < f.var_java_lang_String_arr_b.length; ++i) {
                String mName = f.var_java_lang_String_arr_b[i];
                String mCnt = f.var_java_lang_String_arr_a[i];
                boolean ok = isMaterialEnough(mCnt);
                addWrapped(lines, colors, "- " + mName + ": " + mCnt, maxW, ok ? 0 : 2);
            }
        }

        int totalH = lines.size() * 12 + 4;
        this.detailMaxScroll = Math.max(0, totalH - textAreaH);
        this.detailScrollY = clamp(this.detailScrollY, 0, this.detailMaxScroll);

        int ty = y + 5 - this.detailScrollY;
        for (int i = 0; i < lines.size(); ++i) {
            int colType = ((Integer) colors.elementAt(i)).intValue();
            FontRenderer fnt = (colType == 1) ? FontRenderer.c : (colType == 2 ? FontRenderer.d : FontRenderer.e);
            fnt.a(g, (String) lines.elementAt(i), x + 5, ty, 0);
            ty += 12;
        }
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);

        // Nut "Che do" truc tiep o day panel phai
        boolean ready = f.var_boolean_b && !this.animating;
        g.setColor(ready ? COL_BTN_CRAFT : COL_BTN_DISABLED);
        g.fillRoundRect(this.craftBtnX, this.craftBtnY, this.craftBtnW, this.craftBtnH, 4, 4);
        g.setColor(ready ? COL_SELECT : COL_PANEL_BORDER);
        g.drawRoundRect(this.craftBtnX, this.craftBtnY, this.craftBtnW - 1, this.craftBtnH - 1, 4, 4);
        String btnTxt = this.animating ? "\u0110ang r\u00e8n..." : "Ch\u1ebf \u0111\u1ed3";
        (ready ? FontRenderer.c : FontRenderer.e).a(g, btnTxt, this.craftBtnX + this.craftBtnW / 2, this.craftBtnY + 3, 2);
    }

    private void paintBagTab(Graphics g) {
        int gx = this.bagGridX, gy = this.bagGridY, gw = this.bagGridW, gh = this.bagGridH;
        g.setColor(COL_PANEL_DARK);
        g.fillRoundRect(gx, gy, gw, gh, 4, 4);
        g.setColor(COL_PANEL_BORDER);
        g.drawRoundRect(gx, gy, gw - 1, gh - 1, 4, 4);

        g.setClip(gx + 2, gy + 2, gw - 4, gh - 4);
        if (this.bagFormulas.size() == 0) {
            String[] lines = FontRenderer.e.a("Ch\u01b0a c\u00f3 quy\u1ec3n c\u00f4ng th\u1ee9c n\u00e0o trong h\u00e0nh trang.", Math.max(40, gw - 10));
            int ty = gy + (gh - lines.length * 13) / 2;
            for (int i = 0; i < lines.length; ++i) {
                FontRenderer.e.a(g, lines[i], gx + gw / 2, ty + i * 13, 2);
            }
        } else {
            int padX = Math.max(3, (gw - 4 - this.bagCols * this.bagCell) / 2);
            int padY = 4;
            int rows = Math.max(4, (this.bagFormulas.size() + this.bagCols - 1) / this.bagCols);
            int totalCells = Math.max(this.bagFormulas.size(), rows * this.bagCols);
            for (int i = 0; i < totalCells; ++i) {
                int col = i % this.bagCols;
                int row = i / this.bagCols;
                int cx = gx + padX + col * this.bagCell;
                int cy = gy + padY + row * this.bagCell - this.bagScrollY;
                if (cy + this.bagCell < gy || cy > gy + gh) continue;
                boolean has = (i < this.bagFormulas.size());
                boolean sel = has && (i == this.bagSel);
                drawSlotBox(g, cx, cy, this.bagCell - 2, sel, COL_SLOT_LINE);
                if (has) {
                    ItemTemplate it = (ItemTemplate) this.bagFormulas.elementAt(i);
                    ensureSpecialIcon(it);
                    if (it.var_javax_microedition_lcdui_Image_a != null) {
                        g.drawImage(it.var_javax_microedition_lcdui_Image_a, cx + (this.bagCell - 2) / 2, cy + (this.bagCell - 2) / 2, 3);
                    } else {
                        it.a(g, cx + (this.bagCell - 18) / 2, cy + (this.bagCell - 18) / 2);
                    }
                    if (it.var_int_b > 1) {
                        FontRenderer.h.a(g, String.valueOf(it.var_int_b), cx + this.bagCell - 4, cy + this.bagCell - 11, 1);
                    }
                }
            }
        }
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);

        // Panel phai mo ta quyen cong thuc dang chon + nut "Mo cong thuc"
        int rx = this.rightBoxX, ry = this.rightBoxY, rw = this.rightBoxW, rh = this.rightBoxH;
        g.setColor(COL_PANEL_MID);
        g.fillRoundRect(rx, ry, rw, rh, 4, 4);
        g.setColor(COL_PANEL_BORDER);
        g.drawRoundRect(rx, ry, rw - 1, rh - 1, 4, 4);

        if (this.bagFormulas.size() > 0) {
            ItemTemplate it = (ItemTemplate) this.bagFormulas.elementAt(clamp(this.bagSel, 0, this.bagFormulas.size() - 1));
            int ty = ry + 6;
            if (it.var_java_lang_String_a != null) {
                String[] nl = FontRenderer.c.a(it.var_java_lang_String_a, Math.max(40, rw - 10));
                for (int i = 0; i < nl.length && ty < this.craftBtnY - 14; ++i) {
                    FontRenderer.c.a(g, nl[i], rx + 5, ty, 0);
                    ty += 12;
                }
            }
            FontRenderer.e.a(g, "S\u1ed1 l\u01b0\u1ee3ng: " + it.var_int_b, rx + 5, ty + 2, 0);
            ty += 16;
            if (it.var_java_lang_String_b != null) {
                String[] dl = FontRenderer.e.a(it.var_java_lang_String_b, Math.max(40, rw - 10));
                for (int i = 0; i < dl.length && ty < this.craftBtnY - 12; ++i) {
                    FontRenderer.e.a(g, dl[i], rx + 5, ty, 0);
                    ty += 12;
                }
            }
            g.setColor(COL_BTN_CRAFT);
            g.fillRoundRect(this.craftBtnX, this.craftBtnY, this.craftBtnW, this.craftBtnH, 4, 4);
            g.setColor(COL_SELECT);
            g.drawRoundRect(this.craftBtnX, this.craftBtnY, this.craftBtnW - 1, this.craftBtnH - 1, 4, 4);
            FontRenderer.c.a(g, "Ch\u1ecdn c\u00f4ng th\u1ee9c", this.craftBtnX + this.craftBtnW / 2, this.craftBtnY + 3, 2);
        } else {
            FontRenderer.e.a(g, "Mua c\u00f4ng th\u1ee9c", rx + rw / 2, ry + rh / 2 - 12, 2);
            FontRenderer.c.a(g, "t\u1ea1i C\u1eeda h\u00e0ng -> Ng\u1ecdc", rx + rw / 2, ry + rh / 2 + 2, 2);
        }
    }

    // ------------------------------------------------------------------
    // Ve Hieu ung Che do 3 pha (Bay vao -> Ren tia lua -> Bung no)
    // ------------------------------------------------------------------

    private boolean isMatSlotHiddenByAnim(int slotIdx) {
        if (!this.animating) {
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

    private void paintCraftAnimOverlay(Graphics g) {
        int tx = this.animTargetX;
        int ty = this.animTargetY;
        int s = this.equipSlotSize;
        GameHelper07 f = this.animSnapshotFormula != null ? this.animSnapshotFormula : getCurrentFormula();

        if (this.animPhase == ANIM_PHASE_FLY) {
            if (this.flyingPieces != null) {
                for (int i = 0; i < this.flyingPieces.length; ++i) {
                    FlyingPiece fp = this.flyingPieces[i];
                    if (fp == null) continue;
                    int elapsed = this.animTick - fp.delay;
                    if (elapsed < 0 || elapsed > fp.duration) continue;

                    int u = (elapsed * 100) / Math.max(1, fp.duration);
                    int inv = 100 - u;
                    int midX = (fp.startX + tx) / 2 + fp.arcX;
                    int midY = (fp.startY + ty) / 2 + fp.arcY;
                    int px = (inv * inv * fp.startX + 2 * inv * u * midX + u * u * tx) / 10000;
                    int py = (inv * inv * fp.startY + 2 * inv * u * midY + u * u * ty) / 10000;

                    // Vet sang duoi
                    int pu = Math.max(0, u - 14);
                    int pinv = 100 - pu;
                    int ppx = (pinv * pinv * fp.startX + 2 * pinv * pu * midX + pu * pu * tx) / 10000;
                    int ppy = (pinv * pinv * fp.startY + 2 * pinv * pu * midY + pu * pu * ty) / 10000;
                    g.setColor(COL_SELECT);
                    g.drawLine(ppx, ppy, px, py);

                    if (fp.isEquip && f != null && f.var_game_ItemTemplate_a != null) {
                        f.var_game_ItemTemplate_a.a(g, px - 8, py - 8);
                    } else if (fp.icon != null) {
                        g.drawImage(fp.icon, px, py, 3);
                    } else {
                        g.setColor(COL_SELECT);
                        g.fillArc(px - 4, py - 4, 8, 8, 0, 360);
                    }
                }
            }
            if (this.animImpactFlash > 0) {
                g.setColor(0xFFFFFF);
                g.drawRect(this.nextSlotX - 1, this.nextSlotY - 1, s + 2, s + 2);
            }
            return;
        }

        if (this.animPhase == ANIM_PHASE_FORGE) {
            paintChasingSparks(g, this.nextSlotX, this.nextSlotY, s);
            int shakeX = (this.animTick % 4 < 2) ? -1 : 1;
            int shakeY = (this.animTick % 6 < 3) ? 0 : -1;
            if (f != null && f.var_game_ItemTemplate_b != null) {
                f.var_game_ItemTemplate_b.a(g, this.nextSlotX + (s - 16) / 2 + shakeX, this.nextSlotY + (s - 16) / 2 + shakeY);
            }
            // Vong nang luong toa sang
            int r = 10 + (this.animTick % 8);
            g.setColor(COL_SELECT);
            g.drawArc(tx - r, ty - r, r * 2, r * 2, 0, 360);
            return;
        }

        if (this.animPhase == ANIM_PHASE_BURST) {
            int[] cols = this.animResultOk ? SUCCESS_BURST_COLORS : FAIL_BURST_COLORS;
            int dist = this.animTick * 2 + 6;
            for (int d = 0; d < 16; ++d) {
                int px = tx + (DIR16_X[d] * dist) / 100;
                int py = ty + (DIR16_Y[d] * dist) / 100;
                g.setColor(cols[(d + this.animTick) % cols.length]);
                int pSize = Math.max(1, 4 - this.animTick / 8);
                g.fillRect(px - pSize / 2, py - pSize / 2, pSize, pSize);
            }
            if (this.animImpactFlash > 0) {
                g.setColor(0xFFFFFF);
                g.fillRect(this.nextSlotX, this.nextSlotY, s, s);
            }
            // Banner thong bao ket qua noi bat giua khung
            if (this.animBannerText != null && this.animBannerText.length() > 0) {
                int bw = Math.min(this.boxW - 24, FontRenderer.c.a(this.animBannerText) + 20);
                int bh = 22;
                int bx = this.boxX + (this.boxW - bw) / 2;
                int by = this.boxY + (this.boxH - bh) / 2;
                g.setColor(this.animResultOk ? 0x103B2C : 0x4A1414);
                g.fillRoundRect(bx, by, bw, bh, 5, 5);
                g.setColor(this.animResultOk ? COL_SELECT : COL_MISS_RED);
                g.drawRoundRect(bx, by, bw - 1, bh - 1, 5, 5);
                (this.animResultOk ? FontRenderer.c : FontRenderer.d).a(g, this.animBannerText, bx + bw / 2, by + 5, 2);
            }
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

        // Phim dieu huong
        if (this.activeTab == TAB_CRAFT) {
            if (GameCanvas.var_boolean_arr_a[4]) {
                GameCanvas.var_boolean_arr_a[4] = false;
                if (this.formulas.size() > 1) {
                    selectFormulaTier((this.activeFormulaIdx + this.formulas.size() - 1) % this.formulas.size());
                }
            }
            if (GameCanvas.var_boolean_arr_a[6]) {
                GameCanvas.var_boolean_arr_a[6] = false;
                if (this.formulas.size() > 1) {
                    selectFormulaTier((this.activeFormulaIdx + 1) % this.formulas.size());
                }
            }
            if (GameCanvas.var_boolean_arr_a[2]) {
                GameCanvas.var_boolean_arr_a[2] = false;
                this.detailScrollY = clamp(this.detailScrollY - 16, 0, this.detailMaxScroll);
            }
            if (GameCanvas.var_boolean_arr_a[8]) {
                GameCanvas.var_boolean_arr_a[8] = false;
                this.detailScrollY = clamp(this.detailScrollY + 16, 0, this.detailMaxScroll);
            }
        } else if (this.bagFormulas.size() > 0) {
            if (GameCanvas.var_boolean_arr_a[4]) {
                GameCanvas.var_boolean_arr_a[4] = false;
                this.bagSel = (this.bagSel > 0) ? (this.bagSel - 1) : (this.bagFormulas.size() - 1);
            }
            if (GameCanvas.var_boolean_arr_a[6]) {
                GameCanvas.var_boolean_arr_a[6] = false;
                this.bagSel = (this.bagSel < this.bagFormulas.size() - 1) ? (this.bagSel + 1) : 0;
            }
            if (GameCanvas.var_boolean_arr_a[2]) {
                GameCanvas.var_boolean_arr_a[2] = false;
                this.bagSel = Math.max(0, this.bagSel - this.bagCols);
            }
            if (GameCanvas.var_boolean_arr_a[8]) {
                GameCanvas.var_boolean_arr_a[8] = false;
                this.bagSel = Math.min(this.bagFormulas.size() - 1, this.bagSel + this.bagCols);
            }
        }

        // Keo cuon khung chi tiet (Tab 0) hoac luoi Hanh trang (Tab 1)
        if (GameCanvas.var_boolean_b) {
            if (this.activeTab == TAB_CRAFT && hit(GameCanvas.f, GameCanvas.g, this.rightBoxX, this.rightBoxY, this.rightBoxW, this.craftBtnY - this.rightBoxY)) {
                if (!this.detailDragging) {
                    this.detailDragging = true;
                    this.detailDragStartY = GameCanvas.g;
                    this.detailDragBaseScroll = this.detailScrollY;
                }
                this.detailScrollY = clamp(this.detailDragBaseScroll + (this.detailDragStartY - GameCanvas.g), 0, this.detailMaxScroll);
            } else if (this.activeTab == TAB_BAG && hit(GameCanvas.f, GameCanvas.g, this.bagGridX, this.bagGridY, this.bagGridW, this.bagGridH)) {
                if (!this.bagDragging) {
                    this.bagDragging = true;
                    this.bagDragStartY = GameCanvas.g;
                    this.bagDragBaseScroll = this.bagScrollY;
                }
                int rows = (this.bagFormulas.size() + this.bagCols - 1) / this.bagCols;
                int maxBagScroll = Math.max(0, 8 + rows * this.bagCell - (this.bagGridH - 4));
                this.bagTargetScrollY = clamp(this.bagDragBaseScroll + (this.bagDragStartY - GameCanvas.g), 0, maxBagScroll);
            }
        }

        if (GameCanvas.var_boolean_c) {
            boolean wasDetailDrag = this.detailDragging && Math.abs(GameCanvas.g - this.detailDragStartY) >= 10;
            boolean wasBagDrag = this.bagDragging && Math.abs(GameCanvas.g - this.bagDragStartY) >= 10;
            this.detailDragging = false;
            this.bagDragging = false;

            int px = GameCanvas.f;
            int py = GameCanvas.g;
            if (py >= GameCanvas.var_int_c - BaseScreen.var_int_r) {
                return;
            }

            // 1. Cham mui ten trai/phai hoac header tab de doi Tab Che do <-> Hanh trang
            if (hit(px, py, this.leftArrowX - 4, this.leftArrowY - 2, this.arrowSize + 8, this.arrowSize + 6)
                    || hit(px, py, this.rightArrowX - 4, this.rightArrowY - 2, this.arrowSize + 8, this.arrowSize + 6)
                    || hit(px, py, this.headerTabX, this.headerTabY, this.headerTabW, this.headerTabH)) {
                switchTab(this.activeTab == TAB_CRAFT ? TAB_BAG : TAB_CRAFT);
                return;
            }

            if (this.activeTab == TAB_CRAFT) {
                // 2. Cham thanh chon cap cong thuc (Cap 1, Cap 2...)
                if (this.formulas.size() > 1 && hit(px, py, this.innerX, this.tierBarY, this.leftColW, this.tierBarH)) {
                    int n = this.formulas.size();
                    int gap = 2;
                    int pw = (this.leftColW - gap * (n - 1)) / n;
                    for (int i = 0; i < n; ++i) {
                        int tx = this.innerX + i * (pw + gap);
                        int cw = (i == n - 1) ? (this.innerX + this.leftColW - tx) : pw;
                        if (px >= tx && px < tx + cw) {
                            selectFormulaTier(i);
                            return;
                        }
                    }
                }
                // 3. Cham 2 o trang bi tren cung
                if (hit(px, py, this.curSlotX, this.curSlotY, this.equipSlotSize, this.equipSlotSize)) {
                    this.mainFocus = FOCUS_REQ_EQUIP;
                    this.detailScrollY = 0;
                    return;
                }
                if (hit(px, py, this.nextSlotX, this.nextSlotY, this.equipSlotSize, this.equipSlotSize)) {
                    this.mainFocus = FOCUS_RES_EQUIP;
                    this.detailScrollY = 0;
                    return;
                }
                // 4. Cham o nguyen lieu trong luoi 6x3
                if (hit(px, py, this.matGridX, this.matGridY, this.matGridW, this.matGridH)) {
                    int col = (px - this.matGridX) / this.matCell;
                    int row = (py - this.matGridY) / this.matCell;
                    if (col >= 0 && col < MAT_COLS && row >= 0 && row < MAT_ROWS) {
                        this.mainFocus = row * MAT_COLS + col;
                        this.detailScrollY = 0;
                        return;
                    }
                }
                // 5. Cham nut "Che do" trong panel phai
                if (!wasDetailDrag && hit(px, py, this.craftBtnX, this.craftBtnY, this.craftBtnW, this.craftBtnH)) {
                    confirmCraft();
                    return;
                }
            } else {
                // Tab 1: Hanh trang
                if (hit(px, py, this.craftBtnX, this.craftBtnY, this.craftBtnW, this.craftBtnH)) {
                    selectFormulaFromBag();
                    return;
                }
                if (!wasBagDrag && this.bagFormulas.size() > 0 && hit(px, py, this.bagGridX, this.bagGridY, this.bagGridW, this.bagGridH)) {
                    int padX = Math.max(3, (this.bagGridW - 4 - this.bagCols * this.bagCell) / 2);
                    int rx = px - (this.bagGridX + padX);
                    int ry = py - (this.bagGridY + 4) + this.bagScrollY;
                    if (rx >= 0 && ry >= 0) {
                        int col = rx / this.bagCell;
                        int row = ry / this.bagCell;
                        if (col >= 0 && col < this.bagCols) {
                            int idx = row * this.bagCols + col;
                            if (idx >= 0 && idx < this.bagFormulas.size()) {
                                if (this.bagSel == idx) {
                                    selectFormulaFromBag();
                                } else {
                                    this.bagSel = idx;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Tien ich
    // ------------------------------------------------------------------

    private static boolean isMaterialEnough(String ratio) {
        if (ratio == null) return false;
        int slash = ratio.indexOf('/');
        if (slash <= 0 || slash >= ratio.length() - 1) return false;
        try {
            int have = Integer.parseInt(ratio.substring(0, slash).trim());
            int need = Integer.parseInt(ratio.substring(slash + 1).trim());
            return have >= need;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void addWrapped(Vector lines, Vector colors, String text, int maxW, int colorType) {
        if (text == null || text.length() == 0) return;
        String[] wrapped = FontRenderer.e.a(text, maxW);
        for (int i = 0; i < wrapped.length; ++i) {
            lines.addElement(wrapped[i]);
            colors.addElement(Integer.valueOf(colorType));
        }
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
