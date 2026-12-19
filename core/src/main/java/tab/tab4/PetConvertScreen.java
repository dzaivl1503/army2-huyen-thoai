package tab.tab4;

import java.util.Vector;
import javax.microedition.lcdui.Graphics;

/**
 * Man hinh Hoan chuyen Pet (Swap full Lv, sao tien hoa, 5 chi so goc & noi tai giua 2 Pet,
 * giu nguyen hinh thai/templateId cua moi Pet).
 * Phi: 500.000 luong mo (khong dung luong khoa).
 */
public final class PetConvertScreen extends BaseScreen {
    private static PetConvertScreen instance;

    private static final int TAB_MAIN = 0;
    private static final int TAB_BAG = 1;
    private static final byte CURRENCY_MODE_UNKNOWN = -1;
    private static final byte CURRENCY_MODE_UNLOCKED = 0;
    private static final byte CURRENCY_MODE_PRIORITY_LOCKED = 1;
    private static final byte CURRENCY_MODE_LOCKED = 2;
    private static final long DEFAULT_CONVERT_LUONG_COST = 500000L;

    private static byte serverCurrencyMode = CURRENCY_MODE_UNKNOWN;
    private static long serverConvertLuongCost = DEFAULT_CONVERT_LUONG_COST;

    private static final int COL_PANEL_DARK = 1521982;
    private static final int COL_PANEL_MID = 2378093;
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
    private int focusSlot = 0; // 0: Pet 1, 1: Pet 2
    private int uiTick = 0;

    private int pet1Uid = -1;
    private int pet2Uid = -1;
    private PetData.OwnedPet pet1;
    private PetData.OwnedPet pet2;

    private final Vector bagPets = new Vector();
    private int bagSel = 0;
    private int bagCols = 5;
    private int bagCell = 36;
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

    // Layout metrics
    private int boxX, boxY, boxW, boxH, frameTiles;
    private int headerTabX, headerTabY, headerTabW, headerTabH;
    private int leftArrowX, leftArrowY, rightArrowX, rightArrowY, arrowSize;
    private int innerX, innerY, innerW, innerH;
    private int leftColW;
    private int bannerX, bannerY, bannerW, bannerH;
    private int slot1X, slot2X, slotY, slotSize;
    private int infoY;
    private int rightBoxX, rightBoxY, rightBoxW, rightBoxH;
    private int bagGridX, bagGridY, bagGridW, bagGridH;

    private PetConvertScreen() {
    }

    public static PetConvertScreen getInstance() {
        if (instance == null) {
            instance = new PetConvertScreen();
        }
        return instance;
    }

    public static boolean isOpen() {
        return instance != null && GameCanvas.var_game_BaseScreen_a == instance;
    }

    public static void resetSession() {
        serverCurrencyMode = CURRENCY_MODE_UNKNOWN;
        serverConvertLuongCost = DEFAULT_CONVERT_LUONG_COST;
        if (instance != null) {
            instance.pet1Uid = -1;
            instance.pet2Uid = -1;
            instance.pet1 = null;
            instance.pet2 = null;
            instance.bagPets.removeAllElements();
            instance.animating = false;
            instance.pendingSuccess = null;
            instance.pendingResultMsg = null;
            instance.prevScreen = null;
        }
    }

    public static void onConvertConfig(byte mode, long cost) {
        if (mode >= CURRENCY_MODE_UNLOCKED && mode <= CURRENCY_MODE_LOCKED) {
            serverCurrencyMode = mode;
        } else {
            serverCurrencyMode = CURRENCY_MODE_UNKNOWN;
        }
        if (cost >= 0L) {
            serverConvertLuongCost = cost;
        }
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

    private static long getVisualLuongBalance() {
        if (TerrainMidlet.myInfo == null) {
            return 0L;
        }
        if (serverCurrencyMode == CURRENCY_MODE_UNLOCKED) {
            return TerrainMidlet.myInfo.e;
        }
        if (serverCurrencyMode == CURRENCY_MODE_LOCKED) {
            return TerrainMidlet.myInfo.luongKhoa;
        }
        return TerrainMidlet.myInfo.getTotalLuong();
    }

    public static void openFromBlacksmith(BaseScreen parent) {
        PetConvertScreen scr = getInstance();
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
        scr.focusSlot = 0;
        scr.pet1Uid = -1;
        scr.pet2Uid = -1;
        scr.pet1 = null;
        scr.pet2 = null;
        scr.animating = false;
        scr.pendingSuccess = null;
        scr.pendingResultMsg = null;
        scr.detailScrollY = 0;
        scr.bagSel = 0;
        scr.bagScrollY = 0;
        scr.bagTargetScrollY = 0;
        scr.refreshBagPets();
        scr.rebuildCommands();
        GameCanvas.d();
        ConnectionWatchdog cw = ConnectionWatchdog.game_ConnectionWatchdog_a();
        if (cw != null) {
            cw.sendTradeBlacksmithBusy(true);
            cw.sendPetOpen(false);
            cw.sendPetRequestAssets();
        }
        scr.b_();
    }

    public static void onPetDataUpdated() {
        if (instance == null || !isOpen()) {
            return;
        }
        instance.syncWithPetData();
    }

    public static void onConvertResult(boolean success, String message) {
        if (instance == null) {
            return;
        }
        instance.pendingSuccess = Boolean.valueOf(success);
        instance.pendingResultMsg = (message != null && message.length() > 0)
                ? message
                : (success ? "Ho\u00e1n chuy\u1ec3n Pet th\u00e0nh c\u00f4ng!" : "Ho\u00e1n chuy\u1ec3n Pet th\u1ea5t b\u1ea1i!");
    }

    private void syncWithPetData() {
        this.pet1 = PetData.findOwnedPet(this.pet1Uid);
        if (this.pet1 == null) {
            this.pet1Uid = -1;
        }
        this.pet2 = PetData.findOwnedPet(this.pet2Uid);
        if (this.pet2 == null) {
            this.pet2Uid = -1;
        }
        this.refreshBagPets();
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

    private static String getPetDisplayName(PetData.OwnedPet p) {
        if (p == null) {
            return "";
        }
        PetData.PetTemplate tpl = PetData.findPetTemplate(p.templateId);
        return PetData.getEvolvedPetName(p.templateId, p.evoStage, tpl != null ? tpl.name : ("Pet #" + p.uid));
    }

    private static String getPetFormBaseName(PetData.OwnedPet p, int previewEvoStage) {
        if (p == null) {
            return "";
        }
        PetData.PetTemplate tpl = PetData.findPetTemplate(p.templateId);
        return PetData.getEvolvedPetName(p.templateId, previewEvoStage, tpl != null ? tpl.name : ("Pet #" + p.uid));
    }

    private void refreshBagPets() {
        this.bagPets.removeAllElements();
        PetData.OwnedPet[] arr = PetData.ownedPets;
        if (arr == null || arr.length == 0) {
            this.bagSel = 0;
            return;
        }
        int otherUid = (this.focusSlot == 0) ? this.pet2Uid : this.pet1Uid;
        for (int i = 0; i < arr.length; ++i) {
            PetData.OwnedPet p = arr[i];
            if (p == null) {
                continue;
            }
            if (otherUid > 0 && p.uid == otherUid) {
                continue;
            }
            this.bagPets.addElement(p);
        }
        if (this.bagSel >= this.bagPets.size()) {
            this.bagSel = Math.max(0, this.bagPets.size() - 1);
        }
    }

    private void switchTab(int tab) {
        if (this.animating) {
            return;
        }
        this.activeTab = (tab == TAB_BAG) ? TAB_BAG : TAB_MAIN;
        this.detailScrollY = 0;
        if (this.activeTab == TAB_BAG) {
            this.refreshBagPets();
            this.bagScrollY = 0;
            this.bagTargetScrollY = 0;
        }
        this.rebuildCommands();
    }

    private String validateConversionError() {
        if (PetData.ownedPets == null || PetData.ownedPets.length < 2) {
            return "C\u1ea7n c\u00f3 \u00edt nh\u1ea5t 2 Pet trong kho!";
        }
        if (this.pet1 == null) {
            return "Ch\u01b0a ch\u1ecdn Pet 1!";
        }
        if (this.pet2 == null) {
            return "Ch\u01b0a ch\u1ecdn Pet 2!";
        }
        if (this.pet1.uid == this.pet2.uid) {
            return "Hai Pet ph\u1ea3i kh\u00e1c nhau!";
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
        long cost = serverConvertLuongCost;
        StringBuffer sb = new StringBuffer();
        sb.append("X\u00e1c nh\u1eadn Ho\u00e1n chuy\u1ec3n Pet:\n");
        sb.append(getPetDisplayName(this.pet1)).append(" (Lv.").append(this.pet1.level)
                .append(" ").append(this.pet1.evoStage).append("*)\n<-> ");
        sb.append(getPetDisplayName(this.pet2)).append(" (Lv.").append(this.pet2.level)
                .append(" ").append(this.pet2.evoStage).append("*)\n");
        sb.append("Ph\u00ed: ").append(DataUtils.a(cost)).append(" ").append(getCurrencyLabel()).append(".\n");
        sb.append("Swap full Lv, sao, 5 ch\u1ec9 s\u1ed1 & n\u1ed9i t\u1ea1i (gi\u1eef nguy\u00ean h\u00ecnh th\u00e1i).");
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
        if (this.pet1 == null || this.pet2 == null) {
            return;
        }
        this.animating = true;
        this.animPhase = ANIM_PHASE_FORGE;
        this.animTick = 0;
        this.pendingSuccess = null;
        this.pendingResultMsg = null;
        this.rebuildCommands();
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetConvert(this.pet1.uid, this.pet2.uid);
    }

    private void assignFromBag(PetData.OwnedPet p) {
        if (p == null) {
            return;
        }
        if (this.focusSlot == 0) {
            this.pet1Uid = p.uid;
            this.pet1 = p;
            if (this.pet2Uid == this.pet1Uid) {
                this.pet2Uid = -1;
                this.pet2 = null;
            }
        } else {
            this.pet2Uid = p.uid;
            this.pet2 = p;
            if (this.pet1Uid == this.pet2Uid) {
                this.pet1Uid = -1;
                this.pet1 = null;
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
            this.g = new GameCommand("Ch\u1ecdn Pet", new IActionListener() {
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
                    if (bagSel >= 0 && bagSel < bagPets.size()) {
                        assignFromBag((PetData.OwnedPet) bagPets.elementAt(bagSel));
                    }
                }
            });
        }
    }

    public final void c() {
        ++this.uiTick;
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
        this.syncWithPetData();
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

        this.headerTabW = 114;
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

        this.leftColW = Math.max(110, this.innerW * 48 / 100);
        this.bannerX = this.innerX;
        this.bannerY = this.innerY + 2;
        this.bannerW = this.leftColW;
        this.bannerH = 20;

        this.slotSize = GameCanvas.var_boolean_d ? 36 : 32;
        int gapCenter = 22;
        int pairW = this.slotSize * 2 + gapCenter;
        int leftCenter = this.innerX + this.leftColW / 2;
        this.slot1X = leftCenter - pairW / 2;
        this.slot2X = this.slot1X + this.slotSize + gapCenter;
        this.slotY = this.bannerY + this.bannerH + 8;
        this.infoY = this.slotY + this.slotSize + 8;

        this.rightBoxX = this.innerX + this.leftColW + 6;
        this.rightBoxY = this.innerY + 2;
        this.rightBoxW = this.innerX + this.innerW - this.rightBoxX;
        this.rightBoxH = this.innerH - 4;

        this.bagCell = GameCanvas.var_boolean_d ? 40 : 36;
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

    private void paintPetThumbInBox(Graphics g, PetData.OwnedPet p, int bx, int by, int size, int phaseOffset,
                                    int restoreClipX, int restoreClipY, int restoreClipW, int restoreClipH) {
        if (p == null) {
            return;
        }
        PetData.PetTemplate tpl = PetData.findPetTemplate(p.templateId);
        int type = tpl != null ? tpl.type : 0;
        int eqCnt = PetData.countSharedEquipped();
        int cX1 = Math.max(bx + 1, restoreClipX);
        int cY1 = Math.max(by + 1, restoreClipY);
        int cX2 = Math.min(bx + size - 1, restoreClipX + restoreClipW);
        int cY2 = Math.min(by + size - 1, restoreClipY + restoreClipH);
        if (cX2 > cX1 && cY2 > cY1) {
            g.setClip(cX1, cY1, cX2 - cX1, cY2 - cY1);
            PetSprite.paintPet(g, p.templateId, type, p.level, eqCnt, Math.min(2, p.evoStage),
                    bx + size / 2, by + size - 3, 2, this.uiTick + phaseOffset, false, false, false);
        }
        g.setClip(restoreClipX, restoreClipY, restoreClipW, restoreClipH);
        FontRenderer.c.a(g, p.evoStage + "*", bx + 2, by + 1, 0);
        FontRenderer.b.a(g, "L" + p.level, bx + size - 2, by + size - 11, 1);
    }

    public final void a(Graphics g) {
        if (this.prevScreen != null) {
            this.prevScreen.a(g);
        }
        g.translate(-g.getTranslateX(), -g.getTranslateY());
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
        this.computeLayout();

        String title = (this.activeTab == TAB_BAG)
                ? (this.focusSlot == 0 ? "Ch\u1ecdn Pet 1" : "Ch\u1ecdn Pet 2")
                : "Ho\u00e1n chuy\u1ec3n Pet";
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
        // 1. Banner che do swap Pet
        g.setColor(COL_PANEL_DARK);
        g.fillRoundRect(this.bannerX, this.bannerY, this.bannerW, this.bannerH, 4, 4);
        g.setColor(COL_PANEL_BORDER);
        g.drawRoundRect(this.bannerX, this.bannerY, this.bannerW - 1, this.bannerH - 1, 4, 4);
        FontRenderer.c.a(g, trimToWidth("Swap Full - Gi\u1eef h\u00ecnh th\u00e1i", this.bannerW - 6, FontRenderer.c),
                this.bannerX + this.bannerW / 2, this.bannerY + 3, 2);

        // 2. Hai o chon Pet: Pet 1 <-> Pet 2
        drawSlotBox(g, this.slot1X, this.slotY, this.slotSize, this.focusSlot == 0);
        if (this.pet1 != null) {
            paintPetThumbInBox(g, this.pet1, this.slot1X, this.slotY, this.slotSize, 0,
                    0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
        } else {
            FontRenderer.e.a(g, "Pet 1", this.slot1X + this.slotSize / 2, this.slotY + (this.slotSize - 10) / 2, 2);
        }

        int midArrowX = this.slot1X + this.slotSize + (this.slot2X - (this.slot1X + this.slotSize)) / 2;
        int midArrowY = this.slotY + this.slotSize / 2;
        int arrowColor = (this.animating && this.animTick % 6 < 3) ? COL_IN_USE : COL_SELECT;
        drawArrow(g, midArrowX, midArrowY - 4, false, arrowColor);
        drawArrow(g, midArrowX, midArrowY + 4, true, arrowColor);

        drawSlotBox(g, this.slot2X, this.slotY, this.slotSize, this.focusSlot == 1);
        if (this.pet2 != null) {
            paintPetThumbInBox(g, this.pet2, this.slot2X, this.slotY, this.slotSize, 5,
                    0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
        } else {
            FontRenderer.e.a(g, "Pet 2", this.slot2X + this.slotSize / 2, this.slotY + (this.slotSize - 10) / 2, 2);
        }

        // 3. Thong tin chi phi & canh bao duoi 2 o (chi hien thi hinh thuc, server quyet dinh)
        int ty = this.infoY;
        int mw = this.leftColW;
        long cost = serverConvertLuongCost;
        long myBal = getVisualLuongBalance();
        boolean enoughLuong = cost <= 0L || myBal >= cost;
        String label = getCurrencyLabel();
        (enoughLuong ? FontRenderer.c : FontRenderer.d).a(g,
                trimToWidth("Ph\u00ed: " + DataUtils.a(cost) + " " + label, mw, FontRenderer.c),
                this.innerX, ty, 0);
        ty += 13;
        FontRenderer.b.a(g,
                trimToWidth("C\u00f3: " + DataUtils.a(myBal) + " " + label, mw, FontRenderer.b),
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
            FontRenderer.e.a(g, trimToWidth("Swap Lv, sao, ch\u1ec9 s\u1ed1 & NT", mw, FontRenderer.e), this.innerX, ty, 0);
        }

        // 4. Khung ben phai: xem chi tiet & preview sau swap
        paintDetailPanel(g);
    }

    private int drawPetInfoBlock(Graphics g, String label, PetData.OwnedPet p, int px, int ty, int tw, FontRenderer titleFont) {
        String header = label + ": " + getPetDisplayName(p);
        titleFont.a(g, trimToWidth(header, tw, titleFont), px, ty, 0);
        ty += 12;
        String lvLine = "Lv." + p.level + " | " + p.evoStage + "* | " + PetData.getPassiveName(p.passiveId);
        FontRenderer.e.a(g, trimToWidth(lvLine, tw, FontRenderer.e), px, ty, 0);
        ty += 11;
        String statLine = "D:" + p.baseDame + " HP:" + p.baseHp + " PT:" + p.baseDef
                + " MM:" + p.baseLuck + " DD:" + p.baseTeam;
        FontRenderer.e.a(g, trimToWidth(statLine, tw, FontRenderer.e), px, ty, 0);
        ty += 13;
        return ty;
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

        if (this.pet1 == null && this.pet2 == null) {
            String[] hint = FontRenderer.e.a(
                    "Ch\u1ecdn 2 Pet \u0111\u1ec3 swap to\u00e0n b\u1ed9 Lv, sao, 5 ch\u1ec9 s\u1ed1 g\u1ed1c & n\u1ed9i t\u1ea1i (gi\u1eef nguy\u00ean h\u00ecnh th\u00e1i m\u1ed7i Pet).",
                    tw);
            for (int i = 0; i < hint.length; ++i) {
                FontRenderer.e.a(g, hint[i], px, ty, 0);
                ty += 12;
            }
        } else {
            if (this.pet1 != null) {
                ty = drawPetInfoBlock(g, "Pet 1", this.pet1, px, ty, tw, FontRenderer.b);
            }
            if (this.pet2 != null) {
                ty = drawPetInfoBlock(g, "Pet 2", this.pet2, px, ty, tw, FontRenderer.c);
            }
            if (this.pet1 != null && this.pet2 != null) {
                FontRenderer.c.a(g, trimToWidth("Sau ho\u00e1n chuy\u1ec3n:", tw, FontRenderer.c), px, ty, 0);
                ty += 12;
                String after1 = getPetFormBaseName(this.pet1, this.pet2.evoStage)
                        + " -> Lv." + this.pet2.level + " " + this.pet2.evoStage + "*";
                String after2 = getPetFormBaseName(this.pet2, this.pet1.evoStage)
                        + " -> Lv." + this.pet1.level + " " + this.pet1.evoStage + "*";
                FontRenderer.e.a(g, trimToWidth(after1, tw, FontRenderer.e), px, ty, 0);
                ty += 11;
                FontRenderer.e.a(g, trimToWidth(after2, tw, FontRenderer.e), px, ty, 0);
                ty += 12;
            }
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
        if (this.bagPets.size() == 0) {
            FontRenderer.e.a(g, "Kh\u00f4ng c\u00f3 Pet ph\u00f9 h\u1ee3p.", gx + gw / 2, gy + gh / 2 - 6, 2);
        } else {
            int padX = Math.max(3, (gw - 4 - this.bagCols * this.bagCell) / 2);
            int padY = 4;
            int rows = Math.max(3, (this.bagPets.size() + this.bagCols - 1) / this.bagCols);
            int totalCells = Math.max(this.bagPets.size(), rows * this.bagCols);
            for (int i = 0; i < totalCells; ++i) {
                int col = i % this.bagCols;
                int row = i / this.bagCols;
                int cx = gx + padX + col * this.bagCell;
                int cy = gy + padY + row * this.bagCell - this.bagScrollY;
                if (cy + this.bagCell < gy || cy > gy + gh) continue;
                boolean has = (i < this.bagPets.size());
                boolean sel = has && (i == this.bagSel);
                drawSlotBox(g, cx, cy, this.bagCell - 2, sel);
                if (has) {
                    PetData.OwnedPet p = (PetData.OwnedPet) this.bagPets.elementAt(i);
                    paintPetThumbInBox(g, p, cx, cy, this.bagCell - 2, i * 3,
                            gx + 2, gy + 2, gw - 4, gh - 4);
                    if (p.uid == this.pet1Uid || p.uid == this.pet2Uid) {
                        g.setColor(COL_IN_USE);
                        g.drawRect(cx + 1, cy + 1, this.bagCell - 5, this.bagCell - 5);
                    } else if (p.uid == PetData.activePetUid) {
                        g.setColor(COL_IN_USE);
                        g.fillRect(cx + this.bagCell - 7, cy + 2, 3, 3);
                    }
                }
            }
        }
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);

        PetData.OwnedPet selPet = (this.bagSel >= 0 && this.bagSel < this.bagPets.size())
                ? (PetData.OwnedPet) this.bagPets.elementAt(this.bagSel) : null;
        int footY = gy + gh + 4;
        if (selPet != null) {
            String desc = getPetDisplayName(selPet) + " Lv." + selPet.level
                    + " (" + selPet.evoStage + "*, " + PetData.getPassiveName(selPet.passiveId) + ")";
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
                this.focusSlot = 0;
            }
            if (GameCanvas.var_boolean_arr_a[6]) {
                GameCanvas.var_boolean_arr_a[6] = false;
                this.focusSlot = 1;
            }
            if (GameCanvas.var_boolean_arr_a[2]) {
                GameCanvas.var_boolean_arr_a[2] = false;
                this.detailScrollY = clamp(this.detailScrollY - 14, 0, this.detailMaxScroll);
            }
            if (GameCanvas.var_boolean_arr_a[8]) {
                GameCanvas.var_boolean_arr_a[8] = false;
                this.detailScrollY = clamp(this.detailScrollY + 14, 0, this.detailMaxScroll);
            }

            if (GameCanvas.var_boolean_b && hit(GameCanvas.f, GameCanvas.g, this.rightBoxX, this.rightBoxY, this.rightBoxW, this.rightBoxH)) {
                if (!this.detailDragging) {
                    this.detailDragging = true;
                    this.detailDragStartY = GameCanvas.g;
                    this.detailDragBaseScroll = this.detailScrollY;
                }
                this.detailScrollY = clamp(this.detailDragBaseScroll + (this.detailDragStartY - GameCanvas.g), 0, this.detailMaxScroll);
            }
            if (GameCanvas.var_boolean_c) {
                this.detailDragging = false;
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
                if (hit(px, py, this.slot1X, this.slotY, this.slotSize, this.slotSize)) {
                    this.focusSlot = 0;
                    switchTab(TAB_BAG);
                    return;
                }
                if (hit(px, py, this.slot2X, this.slotY, this.slotSize, this.slotSize)) {
                    this.focusSlot = 1;
                    switchTab(TAB_BAG);
                    return;
                }
            }
        } else {
            int n = this.bagPets.size();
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
                    if (col >= 0 && col < this.bagCols && idx >= 0 && idx < this.bagPets.size()) {
                        if (this.bagSel == idx) {
                            assignFromBag((PetData.OwnedPet) this.bagPets.elementAt(idx));
                        } else {
                            this.bagSel = idx;
                        }
                    }
                }
            }
        }
    }
}
