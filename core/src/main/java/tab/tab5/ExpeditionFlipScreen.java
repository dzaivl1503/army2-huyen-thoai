package tab.tab5;

import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Man hinh Lat The Chien Thang Ai Vien Chinh (phong cach Gunny 4x3 = 12 the).
 * - Dung chung cho to doi toi da 4 nguoi choi sau khi ha guc Hac Long Vien Chinh.
 * - Moi nguoi co 2 luot lat mien phi + 1 luot lat them bang 50.000 xu.
 * - The VIP vien vang ruc ro; moi the da lat hien ten nguoi choi da lat.
 * - Het gio (20s) hoac ca doi lat xong -> tu dong lat mo toan bo 12 the.
 */
public final class ExpeditionFlipScreen extends BaseScreen {
    private static ExpeditionFlipScreen instance;

    private static final int COLS = 4;
    private static final int ROWS = 3;
    public static final int MAX_CARDS = 12;

    // Bang mau phong cach Gunny (vang hoang kim + nen toi sang trong)
    private static final int COL_BG_DARK = 0x141824;
    private static final int COL_PANEL_BG = 0x201918;
    private static final int COL_GOLD_BORDER = 0xD9A441;
    private static final int COL_GOLD_BRIGHT = 0xFFE57F;
    private static final int COL_CARD_BACK_BG = 0x6E1D1B;
    private static final int COL_CARD_BACK_INNER = 0x8F2924;
    private static final int COL_CARD_FACE_BG = 0xFCE4B0;
    private static final int COL_CARD_VIP_BG = 0xFFE066;
    private static final int COL_NAMEPLATE_BG = 0xC87122;
    private static final int COL_NAMEPLATE_EMPTY = 0x8C5623;
    private static final int COL_ICON_BOX = 0x1E172A;

    private int sessionId = 0;
    private int cardCount = MAX_CARDS;
    private int durationSec = 20;
    private long openAtMs = 0L;
    private int freeLeft = 2;
    private int paidLeft = 1;
    private int paidCostXu = 50000;
    private boolean revealedAll = false;
    private boolean waitingFlip = false;
    private boolean pendingOpen = false;
    private int selIndex = 0;
    private int animTick = 0;
    private String toastMsg = "";

    private FlipCardHandler.ExpCardInfo[] cards = new FlipCardHandler.ExpCardInfo[MAX_CARDS];
    private int[] cardFlashTick = new int[MAX_CARDS];
    private BaseScreen prevScreen;

    // Layout tinh theo kich thuoc man hinh
    private int panelX, panelY, panelW, panelH;
    private int gridX, gridY, cardW, cardH, gapX, gapY;
    private int footerY;

    public static ExpeditionFlipScreen getInstance() {
        if (instance == null) {
            instance = new ExpeditionFlipScreen();
        }
        return instance;
    }

    public static void openFromServer(int sessionId, int cardCount, int durationSec,
                                      int freeLeft, int paidLeft, int paidCostXu, String title) {
        ExpeditionFlipScreen scr = getInstance();
        scr.sessionId = sessionId;
        scr.cardCount = (cardCount > 0 && cardCount <= MAX_CARDS) ? cardCount : MAX_CARDS;
        scr.durationSec = durationSec > 0 ? durationSec : 20;
        scr.openAtMs = System.currentTimeMillis();
        scr.freeLeft = freeLeft;
        scr.paidLeft = paidLeft;
        scr.paidCostXu = paidCostXu > 0 ? paidCostXu : 50000;
        scr.revealedAll = false;
        scr.waitingFlip = false;
        scr.selIndex = 0;
        scr.animTick = 0;
        scr.toastMsg = "Chọn thẻ để lật (2 miễn phí + 1 lượt 50k xu)";
        scr.cards = new FlipCardHandler.ExpCardInfo[MAX_CARDS];
        scr.cardFlashTick = new int[MAX_CARDS];
        for (int i = 0; i < MAX_CARDS; ++i) {
            scr.cards[i] = null;
            scr.cardFlashTick[i] = 0;
        }

        BaseScreen cur = GameCanvas.var_game_BaseScreen_a;
        if (cur != null && cur == BattleScreen.var_game_BattleScreen_a) {
            scr.prevScreen = BoardScreen.var_game_BoardScreen_a != null
                    ? (BaseScreen) BoardScreen.var_game_BoardScreen_a
                    : (BaseScreen) MenuScreen.var_game_MenuScreen_a;
            scr.pendingOpen = true;
            scr.rebuildCommands();
            return;
        }
        scr.pendingOpen = false;
        if (cur != null && cur != scr) {
            scr.prevScreen = cur;
        } else if (scr.prevScreen == null) {
            scr.prevScreen = BoardScreen.var_game_BoardScreen_a != null
                    ? (BaseScreen) BoardScreen.var_game_BoardScreen_a
                    : (BaseScreen) MenuScreen.var_game_MenuScreen_a;
        }
        scr.rebuildCommands();
        GameCanvas.d();
        scr.b_();
    }

    public static boolean openPendingIfAny() {
        if (instance != null && instance.pendingOpen) {
            instance.pendingOpen = false;
            instance.openAtMs = System.currentTimeMillis();
            if (BoardScreen.var_game_BoardScreen_a != null) {
                instance.prevScreen = BoardScreen.var_game_BoardScreen_a;
            }
            instance.rebuildCommands();
            GameCanvas.d();
            instance.b_();
            return true;
        }
        return false;
    }

    public static void onCardFlipped(int sessionId, int cardIdx, FlipCardHandler.ExpCardInfo card,
                                     int myFreeLeft, int myPaidLeft, String toast) {
        if (instance == null || instance.sessionId != sessionId) {
            return;
        }
        if (cardIdx >= 0 && cardIdx < MAX_CARDS) {
            instance.cards[cardIdx] = card;
            instance.cardFlashTick[cardIdx] = 10;
        }
        instance.freeLeft = myFreeLeft;
        instance.paidLeft = myPaidLeft;
        instance.waitingFlip = false;
        if (toast != null && toast.length() > 0) {
            instance.toastMsg = toast;
            TradeScreen.showBottomTicker(toast);
        }
        instance.rebuildCommands();
    }

    public static void onRevealAll(int sessionId, FlipCardHandler.ExpCardInfo[] allCards) {
        if (instance == null || instance.sessionId != sessionId) {
            return;
        }
        instance.revealedAll = true;
        instance.waitingFlip = false;
        if (allCards != null) {
            for (int i = 0; i < MAX_CARDS && i < allCards.length; ++i) {
                if (instance.cards[i] == null && allCards[i] != null) {
                    instance.cardFlashTick[i] = 8;
                }
                instance.cards[i] = allCards[i];
            }
        }
        instance.toastMsg = "Đã mở toàn bộ 12 thẻ thưởng!";
        instance.rebuildCommands();
    }

    public static void onError(String err) {
        if (instance != null && GameCanvas.var_game_BaseScreen_a == instance) {
            instance.waitingFlip = false;
            if (err != null && err.length() > 0) {
                instance.toastMsg = err;
            }
            instance.rebuildCommands();
        }
    }

    public static boolean isActive() {
        return instance != null && GameCanvas.var_game_BaseScreen_a == instance;
    }

    private void closeScreen() {
        BaseScreen back = this.prevScreen;
        this.prevScreen = null;
        if (back == null) {
            back = BoardScreen.var_game_BoardScreen_a != null
                    ? (BaseScreen) BoardScreen.var_game_BoardScreen_a
                    : (BaseScreen) MenuScreen.var_game_MenuScreen_a;
        }
        if (back != null) {
            back.b_();
        }
    }

    private void rebuildCommands() {
        this.h = new GameCommand("Đóng", new IActionListener() {
            public void a() {
                ExpeditionFlipScreen.this.closeScreen();
            }
        });
        if (!this.revealedAll && !this.waitingFlip && (this.freeLeft > 0 || this.paidLeft > 0)) {
            this.f = new GameCommand("Lật thẻ", new IActionListener() {
                public void a() {
                    ExpeditionFlipScreen.this.tryFlip(ExpeditionFlipScreen.this.selIndex);
                }
            });
            this.g = new GameCommand("Lật", new IActionListener() {
                public void a() {
                    ExpeditionFlipScreen.this.tryFlip(ExpeditionFlipScreen.this.selIndex);
                }
            });
        } else {
            this.f = null;
            this.g = null;
        }
    }

    private void tryFlip(int idx) {
        if (this.revealedAll || this.waitingFlip) {
            return;
        }
        if (idx < 0 || idx >= this.cardCount) {
            return;
        }
        if (this.cards[idx] != null) {
            this.toastMsg = "Thẻ này đã được lật!";
            return;
        }
        if (this.freeLeft <= 0 && this.paidLeft <= 0) {
            this.toastMsg = "Bạn đã hết lượt lật thẻ.";
            return;
        }
        this.waitingFlip = true;
        this.rebuildCommands();
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendExpeditionFlip(this.sessionId, (byte) idx);
    }

    private int getRemainSec() {
        if (this.revealedAll) {
            return 0;
        }
        long elapsed = (System.currentTimeMillis() - this.openAtMs) / 1000L;
        int rem = this.durationSec - (int) elapsed;
        return rem > 0 ? rem : 0;
    }

    private void computeLayout() {
        int sw = GameCanvas.var_int_b;
        int sh = GameCanvas.var_int_c;
        int barH = BaseScreen.var_int_r;
        int hudTop = GameCanvas.iosHudShift();

        int marginX = sw >= 360 ? 10 : 4;
        this.panelX = marginX;
        this.panelW = sw - marginX * 2;
        int availH = sh - barH - hudTop - 6;
        this.panelH = Math.min(availH, Math.max(180, availH));
        this.panelY = hudTop + (sh - barH - hudTop - this.panelH) / 2;
        if (this.panelY < hudTop + 2) {
            this.panelY = hudTop + 2;
        }

        int headerH = 30;
        int footerH = 22;
        int gridAreaX = this.panelX + 6;
        int gridAreaY = this.panelY + headerH;
        int gridAreaW = this.panelW - 12;
        int gridAreaH = Math.max(96, this.panelH - headerH - footerH - 4);

        this.gapX = sw >= 320 ? 6 : 4;
        this.gapY = sh >= 260 ? 6 : 4;

        this.cardW = (gridAreaW - this.gapX * (COLS - 1)) / COLS;
        if (this.cardW > 76) this.cardW = 76;
        if (this.cardW < 44) this.cardW = 44;

        this.cardH = (gridAreaH - this.gapY * (ROWS - 1)) / ROWS;
        if (this.cardH > 72) this.cardH = 72;
        if (this.cardH < 34) this.cardH = 34;

        int totalW = this.cardW * COLS + this.gapX * (COLS - 1);
        int totalH = this.cardH * ROWS + this.gapY * (ROWS - 1);
        this.gridX = gridAreaX + (gridAreaW - totalW) / 2;
        this.gridY = gridAreaY + (gridAreaH - totalH) / 2;
        this.footerY = this.panelY + this.panelH - footerH + 3;
    }

    public final void c() {
        ++this.animTick;
        for (int i = 0; i < MAX_CARDS; ++i) {
            if (this.cardFlashTick[i] > 0) {
                --this.cardFlashTick[i];
            }
        }
    }

    public final void a(Graphics g) {
        this.computeLayout();
        int sw = GameCanvas.var_int_b;
        int sh = GameCanvas.var_int_c;

        // Nen toi hoang gia
        g.setColor(COL_BG_DARK);
        g.fillRect(0, 0, sw, sh);

        // Khung vien vang Gunny
        g.setColor(COL_PANEL_BG);
        g.fillRect(this.panelX, this.panelY, this.panelW, this.panelH);
        g.setColor(COL_GOLD_BORDER);
        g.drawRect(this.panelX, this.panelY, this.panelW - 1, this.panelH - 1);
        g.setColor(0x6E4C1B);
        g.drawRect(this.panelX + 2, this.panelY + 2, this.panelW - 5, this.panelH - 5);

        // Thanh Header: Dem nguoc + Tieu de + Luot lat
        int hy = this.panelY + 4;
        g.setColor(0x36221B);
        g.fillRect(this.panelX + 4, hy, this.panelW - 8, 24);
        g.setColor(0x9E6B24);
        g.drawLine(this.panelX + 4, hy + 24, this.panelX + this.panelW - 5, hy + 24);

        int rem = this.getRemainSec();
        String timeStr = (rem < 10 ? "0" : "") + rem + "s";
        // O dem nguoc noi bat mau cam do (giong Gunny 02)
        g.setColor(rem <= 5 && (this.animTick / 4) % 2 == 0 ? 0xE53935 : 0xB7410E);
        g.fillRoundRect(this.panelX + 7, hy + 3, 28, 18, 4, 4);
        g.setColor(COL_GOLD_BRIGHT);
        g.drawRoundRect(this.panelX + 7, hy + 3, 28, 18, 4, 4);
        FontRenderer.c.a(g, timeStr, this.panelX + 21, hy + 6, 2);

        // Tieu de + so luot con lai
        FontRenderer.c.a(g, "Lật thẻ Viễn Chinh", this.panelX + 40, hy + 2, 0);
        String turnLine;
        if (this.revealedAll) {
            turnLine = "Đã mở toàn bộ thẻ thưởng";
        } else {
            turnLine = "Miễn phí: " + this.freeLeft + " - Xu(50k): " + this.paidLeft;
        }
        FontRenderer.e.a(g, turnLine, this.panelX + 40, hy + 13, 0);

        // Ve luoi 4x3 = 12 the
        for (int i = 0; i < this.cardCount; ++i) {
            int col = i % COLS;
            int row = i / COLS;
            int cx = this.gridX + col * (this.cardW + this.gapX);
            int cy = this.gridY + row * (this.cardH + this.gapY);
            paintCard(g, i, cx, cy, this.cardW, this.cardH);
        }

        // Thanh Footer hien thong tin the dang chon hoac thong bao
        g.setColor(0x161215);
        g.fillRect(this.panelX + 4, this.footerY - 2, this.panelW - 8, 18);
        g.setColor(0x7A5520);
        g.drawRect(this.panelX + 4, this.footerY - 2, this.panelW - 9, 17);

        String footerText = this.toastMsg;
        if (this.selIndex >= 0 && this.selIndex < MAX_CARDS && this.cards[this.selIndex] != null) {
            FlipCardHandler.ExpCardInfo sc = this.cards[this.selIndex];
            String qty = (sc.kind == FlipCardHandler.KIND_SPECIAL && sc.amount > 1) ? (" x" + sc.amount) : "";
            String who = (sc.pickerName != null && sc.pickerName.length() > 0) ? (" - " + sc.pickerName) : "";
            footerText = (sc.vip ? "VIP " : "") + sc.name + qty + who;
        }
        FontRenderer.c.a(g, trimToWidth(FontRenderer.c, footerText, this.panelW - 16),
                this.panelX + this.panelW / 2, this.footerY + 1, 2);

        super.a(g);
    }

    private void paintCard(Graphics g, int idx, int x, int y, int w, int h) {
        FlipCardHandler.ExpCardInfo card = this.cards[idx];
        boolean isSel = (idx == this.selIndex);
        boolean isFlash = this.cardFlashTick[idx] > 0;

        if (card == null) {
            // MAT UP THE (phong cach hoang gia do-vang)
            g.setColor(COL_CARD_BACK_BG);
            g.fillRoundRect(x, y, w, h, 5, 5);
            g.setColor(COL_CARD_BACK_INNER);
            g.fillRect(x + 3, y + 3, w - 6, h - 6);
            g.setColor(COL_GOLD_BORDER);
            g.drawRoundRect(x, y, w - 1, h - 1, 5, 5);
            g.setColor(0xB87A28);
            g.drawRect(x + 3, y + 3, w - 7, h - 7);

            // Hoa van kim cuong + dau ? o giua
            int midX = x + w / 2;
            int midY = y + h / 2;
            g.setColor(0xD9A441);
            g.drawLine(midX, midY - 9, midX + 9, midY);
            g.drawLine(midX + 9, midY, midX, midY + 9);
            g.drawLine(midX, midY + 9, midX - 9, midY);
            g.drawLine(midX - 9, midY, midX, midY - 9);
            FontRenderer.c.a(g, "?", midX, midY - 5, 2);
        } else {
            // MAT MO THE (giong Gunny!)
            boolean vip = card.vip;
            g.setColor(vip ? COL_CARD_VIP_BG : COL_CARD_FACE_BG);
            g.fillRoundRect(x, y, w, h, 5, 5);

            // Vien vang (VIP nhap nhay anh kim)
            int borderCol = vip
                    ? ((this.animTick / 4) % 2 == 0 ? 0xFFF176 : 0xFFAB00)
                    : 0xC88A2E;
            g.setColor(borderCol);
            g.drawRoundRect(x, y, w - 1, h - 1, 5, 5);
            g.setColor(vip ? 0xFFF9C4 : 0xE8B960);
            g.drawRect(x + 2, y + 2, w - 5, h - 5);

            // Huy hieu VIP o mep tren (giong anh mau Gunny)
            if (vip) {
                int bw = 24;
                int bx = x + (w - bw) / 2;
                g.setColor(0xC62828);
                g.fillRect(bx, y - 1, bw, 9);
                g.setColor(0xFFD54F);
                g.drawRect(bx, y - 1, bw - 1, 8);
                FontRenderer.e.a(g, "VIP", x + w / 2, y, 2);
            } else if (h >= 54) {
                // Ten ngan o tren neu du cao
                String topLabel = trimToWidth(FontRenderer.e, card.name, w - 6);
                FontRenderer.e.a(g, topLabel, x + w / 2, y + 3, 2);
            }

            // O bieu tuong vat pham o giua (20x20)
            int boxS = 20;
            int iconX = x + (w - boxS) / 2;
            int iconY = y + (h - 14 - boxS) / 2 + (vip ? 3 : (h >= 54 ? 4 : 0));
            g.setColor(COL_ICON_BOX);
            g.fillRect(iconX, iconY, boxS, boxS);
            g.setColor(vip ? 0xFFD54F : 0x8D6E63);
            g.drawRect(iconX, iconY, boxS - 1, boxS - 1);

            if (card.kind == FlipCardHandler.KIND_XU) {
                // Ve dong tien vang Xu
                g.setColor(0xFFB300);
                g.fillArc(iconX + 3, iconY + 3, 14, 14, 0, 360);
                g.setColor(0xFFF176);
                g.drawArc(iconX + 3, iconY + 3, 14, 14, 0, 360);
                g.setColor(0x8D4E00);
                g.drawRect(iconX + 8, iconY + 8, 4, 4);
            } else {
                Image icon = getSpecialIcon(card);
                if (icon != null) {
                    g.drawImage(icon, iconX + boxS / 2, iconY + boxS / 2, 3);
                } else {
                    g.setColor(0x64B5F6);
                    g.fillRect(iconX + 4, iconY + 4, 12, 12);
                }
            }

            // So luong o goc phai o icon (hoac "300k" cho Xu)
            String badge;
            if (card.kind == FlipCardHandler.KIND_XU) {
                badge = (card.amount / 1000) + "k";
            } else {
                badge = "x" + card.amount;
            }
            FontRenderer.c.a(g, badge, iconX + boxS - 1, iconY + boxS - 9, 1);

            // Khung ten nguoi choi da lat o day the (giong Gunny: "Hae Joon...", "Gunny Kute")
            int plateH = 12;
            int plateY = y + h - plateH - 2;
            boolean hasPicker = card.pickerName != null && card.pickerName.length() > 0;
            g.setColor(hasPicker ? COL_NAMEPLATE_BG : COL_NAMEPLATE_EMPTY);
            g.fillRect(x + 3, plateY, w - 6, plateH);
            g.setColor(0x6D3B0F);
            g.drawRect(x + 3, plateY, w - 7, plateH - 1);
            if (hasPicker) {
                String pName = trimToWidth(FontRenderer.e, card.pickerName, w - 8);
                FontRenderer.e.a(g, pName, x + w / 2, plateY + 2, 2);
            }
        }

        // Hieu ung sang loe khi vua lat
        if (isFlash && (this.cardFlashTick[idx] % 2 == 0)) {
            g.setColor(0xFFFFFF);
            g.drawRoundRect(x - 1, y - 1, w + 1, h + 1, 6, 6);
        }

        // Vien chon dang focus
        if (isSel) {
            g.setColor((this.animTick / 4) % 2 == 0 ? 0xFFFFFF : COL_GOLD_BRIGHT);
            g.drawRoundRect(x - 1, y - 1, w + 1, h + 1, 6, 6);
        }
    }

    private static Image getSpecialIcon(FlipCardHandler.ExpCardInfo card) {
        if (card == null) {
            return null;
        }
        if (card.icon != null) {
            return card.icon;
        }
        if (GameHelper37.boolean_a(card.itemId)) {
            card.icon = GameHelper37.javax_microedition_lcdui_Image_a(card.itemId);
            return card.icon;
        }
        if (!card.iconRequested) {
            card.iconRequested = true;
            ConnectionWatchdog.game_ConnectionWatchdog_a().a((byte) 0, card.itemId, (byte) -1);
        }
        return null;
    }

    private static String trimToWidth(FontRenderer font, String text, int maxW) {
        if (text == null) {
            return "";
        }
        if (font.a(text) <= maxW) {
            return text;
        }
        int len = text.length();
        while (len > 1 && font.a(text.substring(0, len) + "..") > maxW) {
            --len;
        }
        return text.substring(0, len) + "..";
    }

    public final void void_b() {
        super.void_b();
        this.computeLayout();

        // Phim dieu huong luoi 4x3
        if (GameCanvas.var_boolean_arr_a[4]) {
            GameCanvas.var_boolean_arr_a[4] = false;
            int col = this.selIndex % COLS;
            int row = this.selIndex / COLS;
            col = (col + COLS - 1) % COLS;
            this.selIndex = row * COLS + col;
        } else if (GameCanvas.var_boolean_arr_a[6]) {
            GameCanvas.var_boolean_arr_a[6] = false;
            int col = this.selIndex % COLS;
            int row = this.selIndex / COLS;
            col = (col + 1) % COLS;
            this.selIndex = row * COLS + col;
        } else if (GameCanvas.var_boolean_arr_a[2]) {
            GameCanvas.var_boolean_arr_a[2] = false;
            int col = this.selIndex % COLS;
            int row = this.selIndex / COLS;
            row = (row + ROWS - 1) % ROWS;
            this.selIndex = row * COLS + col;
        } else if (GameCanvas.var_boolean_arr_a[8]) {
            GameCanvas.var_boolean_arr_a[8] = false;
            int col = this.selIndex % COLS;
            int row = this.selIndex / COLS;
            row = (row + 1) % ROWS;
            this.selIndex = row * COLS + col;
        }

        // Cham / Click truc tiep vao the
        if (GameCanvas.var_boolean_c) {
            int px = GameCanvas.f;
            int py = GameCanvas.g;
            if (py >= GameCanvas.var_int_c - BaseScreen.var_int_r) {
                return;
            }
            for (int i = 0; i < this.cardCount; ++i) {
                int col = i % COLS;
                int row = i / COLS;
                int cx = this.gridX + col * (this.cardW + this.gapX);
                int cy = this.gridY + row * (this.cardH + this.gapY);
                if (px >= cx && px <= cx + this.cardW && py >= cy && py <= cy + this.cardH) {
                    this.selIndex = i;
                    if (!this.revealedAll && this.cards[i] == null) {
                        this.tryFlip(i);
                    }
                    return;
                }
            }
        }
    }
}
