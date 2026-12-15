package tab.tab2;

import javax.microedition.lcdui.Graphics;

/**
 * Man hinh Minigame Lat Hinh (3x3 = 9 o) su dung khung vien chuan Mobi Army 2.
 * - Mo o nao hien o do truoc (~0.75s), sau do lat mo toan bo 8 o con lai.
 * - Ben trai: luoi 3x3; ben phai: thong tin chi tiet vat pham dang chon; duoi: gia & luong hien co.
 */
public final class FlipCardScreen extends BaseScreen {
    private static FlipCardScreen instance;

    private static final int STATE_READY = 0;
    private static final int STATE_WAITING = 1;
    private static final int STATE_REVEAL_PICKED = 2;
    private static final int STATE_REVEAL_ALL = 3;

    private static final int PICKED_BLINK_TICKS = 12;
    private static final int REVEAL_ALL_START_TICK = 26;
    private static final int REVEAL_WAVE_STEP_TICKS = 2;
    private static final int REVEAL_ALL_DONE_TICK = REVEAL_ALL_START_TICK + 8 * REVEAL_WAVE_STEP_TICKS + 6;

    // Bang mau chuan Army 2 (dong bo voi TradeScreen / EquipScreen)
    private static final int COL_PANEL_DARK = 1521982;   // 0x17395E
    private static final int COL_PANEL_MID = 2378093;    // 0x24496D
    private static final int COL_PANEL_STEEL = 4156571;  // 0x3F6C9B
    private static final int COL_SLOT_BG = 0x153152;
    private static final int COL_SLOT_LINE = 0x5584B0;
    private static final int COL_SELECT = 0xFFFFFF;
    private static final int COL_PICKED_BG = 0x1B5E20;
    private static final int COL_PICKED_BORDER = 0xFFD54F;
    private static final int COL_PERM_BORDER = 0xFFAB00;

    private int costLuong = 200;
    private int state = STATE_READY;
    private int selIndex = 4; // giua 3x3
    private int pickedIndex = -1;
    private int revealTick = 0;
    private int animTick = 0;
    private String lastSummary = "";
    private FlipCardHandler.CardInfo[] cards = new FlipCardHandler.CardInfo[FlipCardHandler.CARD_COUNT];

    private BaseScreen prevScreen;

    // Layout tinh theo kich thuoc man hinh
    private int frameTiles;
    private int boxX, boxY, boxW, boxH;
    private int leftPaneX, leftPaneY, leftPaneW, leftPaneH;
    private int rightPaneX, rightPaneY, rightPaneW, rightPaneH;
    private int gridX, gridY, cellSize, cellGap;
    private int footerY;

    public static FlipCardScreen getInstance() {
        if (instance == null) {
            instance = new FlipCardScreen();
        }
        return instance;
    }

    public static void requestOpen() {
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendFlipCardOpen();
        GameCanvas.void_a(StringUtils.ds());
    }

    public static void openFromServer(int costLuong) {
        FlipCardScreen scr = getInstance();
        scr.costLuong = costLuong > 0 ? costLuong : 200;
        scr.resetBoard();
        BaseScreen cur = GameCanvas.var_game_BaseScreen_a;
        if (cur != null && cur != scr) {
            scr.prevScreen = cur;
        } else if (scr.prevScreen == null) {
            scr.prevScreen = MenuScreen.var_game_MenuScreen_a;
        }
        if (scr.prevScreen == MenuScreen.var_game_MenuScreen_a && MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.var_boolean_b = true;
        }
        GameCanvas.d();
        scr.b_();
    }

    public static void onFlipResult(byte pickedIdx, long remainLuong, String summary, FlipCardHandler.CardInfo[] serverCards) {
        if (instance == null) {
            return;
        }
        GameCanvas.d();
        instance.cards = serverCards != null ? serverCards : new FlipCardHandler.CardInfo[FlipCardHandler.CARD_COUNT];
        instance.pickedIndex = (pickedIdx >= 0 && pickedIdx < FlipCardHandler.CARD_COUNT) ? pickedIdx : 0;
        instance.selIndex = instance.pickedIndex;
        instance.lastSummary = summary != null ? summary : "";
        instance.state = STATE_REVEAL_PICKED;
        instance.revealTick = 0;
        instance.rebuildCommands();
        if (instance.lastSummary.length() > 0) {
            TradeScreen.showBottomTicker(instance.lastSummary);
        }
    }

    public static void onFlipError(String err) {
        GameCanvas.d();
        if (instance != null && instance.state == STATE_WAITING) {
            instance.state = STATE_READY;
            instance.rebuildCommands();
        }
        if (err != null && err.length() > 0) {
            GameCanvas.void_a(err);
        }
    }

    public static void resetSession() {
        if (instance != null) {
            instance.prevScreen = null;
            instance.resetBoard();
        }
    }

    private void resetBoard() {
        this.state = STATE_READY;
        this.pickedIndex = -1;
        this.revealTick = 0;
        this.lastSummary = "";
        this.cards = new FlipCardHandler.CardInfo[FlipCardHandler.CARD_COUNT];
        this.rebuildCommands();
    }

    private void closeScreen() {
        BaseScreen back = this.prevScreen != null ? this.prevScreen : MenuScreen.var_game_MenuScreen_a;
        this.prevScreen = null;
        if (back != null) {
            back.b_();
        }
    }

    private void rebuildCommands() {
        this.h = new GameCommand("Đóng", new IActionListener() {
            public void a() {
                FlipCardScreen.this.closeScreen();
            }
        });
        if (this.state == STATE_READY) {
            this.f = new GameCommand("Chọn", new IActionListener() {
                public void a() {
                    FlipCardScreen.this.doFlipSelected();
                }
            });
            this.g = new GameCommand("Lật", new IActionListener() {
                public void a() {
                    FlipCardScreen.this.doFlipSelected();
                }
            });
        } else if (this.state == STATE_WAITING) {
            this.f = null;
            this.g = null;
        } else if (this.state == STATE_REVEAL_PICKED) {
            this.f = null;
            this.g = null;
        } else {
            this.f = new GameCommand("Chơi tiếp", new IActionListener() {
                public void a() {
                    FlipCardScreen.this.resetBoard();
                }
            });
            this.g = new GameCommand("Chơi tiếp", new IActionListener() {
                public void a() {
                    FlipCardScreen.this.resetBoard();
                }
            });
        }
    }

    private void doFlipSelected() {
        if (this.state != STATE_READY) {
            return;
        }
        if (this.selIndex < 0 || this.selIndex >= FlipCardHandler.CARD_COUNT) {
            this.selIndex = 0;
        }
        long myLuong = TerrainMidlet.myInfo != null ? TerrainMidlet.myInfo.getTotalLuong() : 0L;
        if (myLuong < this.costLuong) {
            GameCanvas.void_a("B\u1ea1n kh\u00f4ng \u0111\u1ee7 " + this.costLuong + " l\u01b0\u1ee3ng \u0111\u1ec3 l\u1eadt h\u00ecnh.");
            return;
        }
        this.state = STATE_WAITING;
        this.rebuildCommands();
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendFlipCardPick((byte) this.selIndex);
    }

    private void computeLayout() {
        int sw = GameCanvas.var_int_b;
        int sh = GameCanvas.var_int_c;
        int barH = BaseScreen.var_int_r;
        int hudTop = GameCanvas.iosHudShift();

        int maxTiles = (sw - 40) / 32;
        if (maxTiles < 6) maxTiles = 6;
        if (maxTiles > 11) maxTiles = 11;
        this.frameTiles = maxTiles;
        this.boxW = this.frameTiles * 32 + 32;
        this.boxX = (sw - this.boxW) / 2;

        int availH = sh - barH - hudTop - 10;
        this.boxH = Math.min(availH, Math.max(176, sh - barH - 28));
        if (this.boxH > availH) {
            this.boxH = availH;
        }
        this.boxY = hudTop + (sh - barH - hudTop - this.boxH) / 2;
        if (this.boxY < hudTop + 2) {
            this.boxY = hudTop + 2;
        }

        int contentTop = this.boxY + 26;
        int contentBottom = this.boxY + this.boxH - 24;
        int contentH = Math.max(88, contentBottom - contentTop);
        int innerX = this.boxX + 10;
        int innerW = this.boxW - 20;

        this.leftPaneX = innerX;
        this.leftPaneY = contentTop;
        this.leftPaneW = (innerW * 52) / 100;
        this.leftPaneH = contentH;

        this.rightPaneX = this.leftPaneX + this.leftPaneW + 4;
        this.rightPaneY = contentTop;
        this.rightPaneW = innerW - this.leftPaneW - 4;
        this.rightPaneH = contentH;

        this.cellGap = (this.leftPaneW >= 135 && this.leftPaneH >= 120) ? 8 : 4;
        int maxCellW = (this.leftPaneW - 12 - this.cellGap * 2) / 3;
        int maxCellH = (this.leftPaneH - 12 - this.cellGap * 2) / 3;
        this.cellSize = Math.min(maxCellW, maxCellH);
        if (this.cellSize < 22) this.cellSize = 22;
        if (this.cellSize > 38) this.cellSize = 38;

        int gridTotal = this.cellSize * 3 + this.cellGap * 2;
        this.gridX = this.leftPaneX + (this.leftPaneW - gridTotal) / 2;
        this.gridY = this.leftPaneY + (this.leftPaneH - gridTotal) / 2;

        this.footerY = this.boxY + this.boxH - 18;
    }

    public final void c() {
        ++this.animTick;
        if (this.state == STATE_REVEAL_PICKED) {
            ++this.revealTick;
            if (this.revealTick >= REVEAL_ALL_DONE_TICK) {
                this.state = STATE_REVEAL_ALL;
                this.rebuildCommands();
            }
        }
    }

    public final void a(Graphics g) {
        if (this.prevScreen != null) {
            this.prevScreen.a(g);
        }
        g.translate(-g.getTranslateX(), -g.getTranslateY());
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);

        this.computeLayout();

        // Khung vien chuan Mobi Army 2
        BaseScreen.a(g, this.boxY, this.frameTiles, this.boxH, "Lật hình");

        // 2 khung trai (luoi 3x3) va phai (thong tin vat pham)
        g.setColor(COL_PANEL_MID);
        g.fillRoundRect(this.leftPaneX, this.leftPaneY, this.leftPaneW, this.leftPaneH, 5, 5);
        g.setColor(COL_PANEL_STEEL);
        g.drawRoundRect(this.leftPaneX, this.leftPaneY, this.leftPaneW - 1, this.leftPaneH - 1, 5, 5);

        g.setColor(COL_PANEL_MID);
        g.fillRoundRect(this.rightPaneX, this.rightPaneY, this.rightPaneW, this.rightPaneH, 5, 5);
        g.setColor(COL_PANEL_STEEL);
        g.drawRoundRect(this.rightPaneX, this.rightPaneY, this.rightPaneW - 1, this.rightPaneH - 1, 5, 5);

        this.paintCardGrid(g);
        this.paintInfoPanel(g);

        // Dong thong tin gia & so luong hien co o phia duoi
        long myLuong = TerrainMidlet.myInfo != null ? TerrainMidlet.myInfo.e : 0L;
        long myLuongKhoa = TerrainMidlet.myInfo != null ? TerrainMidlet.myInfo.luongKhoa : 0L;
        String footer = "Gi\u00e1: " + this.costLuong + " l\u01b0\u1ee3ng  |  L\u01b0\u1ee3ng: " + DataUtils.a(myLuong) + " (Kh\u00f3a: " + DataUtils.a(myLuongKhoa) + ")";
        FontRenderer.b.a(g, footer, this.boxX + this.boxW / 2, this.footerY, 2);

        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
        super.a(g);
    }

    private void paintCardGrid(Graphics g) {
        for (int i = 0; i < FlipCardHandler.CARD_COUNT; ++i) {
            int col = i % 3;
            int row = i / 3;
            int cx = this.gridX + col * (this.cellSize + this.cellGap);
            int cy = this.gridY + row * (this.cellSize + this.cellGap);

            boolean revealed = isCardRevealed(i);
            int blinkAge = getCardBlinkAge(i);
            boolean isBlinking = (blinkAge >= 0);
            boolean blinkBright = isBlinking && ((blinkAge / 2) % 2 == 0);
            boolean isPicked = (i == this.pickedIndex && (this.state == STATE_REVEAL_PICKED || this.state == STATE_REVEAL_ALL));
            boolean isSelected = (i == this.selIndex);
            FlipCardHandler.CardInfo card = (i < this.cards.length) ? this.cards[i] : null;
            boolean isPermDisguise = revealed && card != null
                    && card.kind == FlipCardHandler.KIND_DISGUISE && card.expirationDays < 0;

            // Nen o the
            if (blinkBright) {
                g.setColor(isPicked ? 0xFFF59D : 0xB3E5FC);
            } else if (isPicked) {
                g.setColor(COL_PICKED_BG);
            } else {
                g.setColor(COL_SLOT_BG);
            }
            g.fillRect(cx + 1, cy + 1, this.cellSize - 2, this.cellSize - 2);

            if (!revealed) {
                // Mat sau la bai: khung thep quan doi + huy hieu ngoi sao vang (thay dau ?)
                paintCardBack(g, cx, cy, this.cellSize, isSelected, blinkBright);
            } else if (card != null && card.item != null) {
                // Tu dong cap nhat icon special item neu vua tai xong tu server
                if (card.kind == FlipCardHandler.KIND_SPECIAL
                        && card.item.var_javax_microedition_lcdui_Image_a == null
                        && GameHelper37.boolean_a(card.item.var_short_a)) {
                    card.item.var_javax_microedition_lcdui_Image_a = GameHelper37.javax_microedition_lcdui_Image_a(card.item.var_short_a);
                }
                int ix = cx + (this.cellSize - 16) / 2;
                int iy = cy + (this.cellSize - 16) / 2;
                card.item.a(g, ix, iy);
                if (card.kind == FlipCardHandler.KIND_DISGUISE) {
                    if (isPermDisguise) {
                        FontRenderer.b.a(g, "VV", cx + this.cellSize - 2, cy + 1, 1);
                    }
                    FontRenderer.c.a(g, "+" + card.uniformPct + "%", cx + this.cellSize - 2, cy + this.cellSize - 11, 1);
                }
                // Hieu ung sao lap lanh tren o vua mo hoac cai trang vinh vien
                if (isPicked || isPermDisguise) {
                    paintSparkles(g, cx, cy, this.cellSize, this.animTick + i * 3);
                }
            }

            // Vien o
            if (isBlinking) {
                g.setColor(blinkBright ? 0xFFFFFF : COL_PICKED_BORDER);
                g.drawRect(cx + 1, cy + 1, this.cellSize - 3, this.cellSize - 3);
                g.drawRect(cx + 2, cy + 2, this.cellSize - 5, this.cellSize - 5);
            } else if (isPicked) {
                g.setColor(((this.animTick / 4) % 2 == 0) ? COL_PICKED_BORDER : 0xFFF59D);
                g.drawRect(cx + 1, cy + 1, this.cellSize - 3, this.cellSize - 3);
            } else if (isPermDisguise) {
                g.setColor(((this.animTick / 3) % 2 == 0) ? COL_PERM_BORDER : 0xFFF59D);
                g.drawRect(cx + 1, cy + 1, this.cellSize - 3, this.cellSize - 3);
            } else {
                g.setColor(COL_SLOT_LINE);
                g.drawRect(cx + 1, cy + 1, this.cellSize - 3, this.cellSize - 3);
            }

            // Vien sang cho o dang chon (nhap nhay nhe)
            if (isSelected) {
                int selCol = ((this.animTick / 5) % 2 == 0) ? COL_SELECT : COL_PICKED_BORDER;
                g.setColor(selCol);
                g.drawRect(cx - 1, cy - 1, this.cellSize + 1, this.cellSize + 1);
                g.drawRect(cx, cy, this.cellSize - 1, this.cellSize - 1);
            }
        }
    }

    private void paintCardBack(Graphics g, int x, int y, int size, boolean selected, boolean flash) {
        int pad = 3;
        int ix = x + pad;
        int iy = y + pad;
        int iw = size - pad * 2;
        int ih = size - pad * 2;

        // Nen the xanh dam
        g.setColor(flash ? 0xFFE082 : (selected ? 0x1E4670 : 0x0E243D));
        g.fillRect(ix, iy, iw, ih);

        // Vien noi 3D nhe
        g.setColor(flash ? 0xFFFFFF : 0x4B7AA8);
        g.drawLine(ix, iy, ix + iw - 1, iy);
        g.drawLine(ix, iy, ix, iy + ih - 1);
        g.setColor(0x091727);
        g.drawLine(ix, iy + ih - 1, ix + iw - 1, iy + ih - 1);
        g.drawLine(ix + iw - 1, iy, ix + iw - 1, iy + ih - 1);

        // 4 dinh tan goc the
        g.setColor(selected ? 0xFFD54F : 0x64B5F6);
        g.fillRect(ix + 2, iy + 2, 2, 2);
        g.fillRect(ix + iw - 4, iy + 2, 2, 2);
        g.fillRect(ix + 2, iy + ih - 4, 2, 2);
        g.fillRect(ix + iw - 4, iy + ih - 4, 2, 2);

        // Bieu tuong huy hieu sao 4 canh o giua the
        int mx = x + size / 2;
        int my = y + size / 2;
        int r = Math.max(4, Math.min(7, size / 5));
        int starOuter = flash ? 0xFFFFFF : (selected && ((this.animTick / 4) % 2 == 0) ? 0xFFF59D : 0xFFD54F);
        int starInner = flash ? 0xFFF59D : 0xFF8F00;

        // Vien kim cuong nen toi
        g.setColor(0x091727);
        for (int dy = -r; dy <= r; ++dy) {
            int half = r - Math.abs(dy);
            g.fillRect(mx - half - 1, my + dy, half * 2 + 3, 1);
        }
        // Sao 4 canh vang sang
        g.setColor(starOuter);
        g.fillRect(mx - 1, my - r, 3, r * 2 + 1);
        g.fillRect(mx - r, my - 1, r * 2 + 1, 3);
        int d = Math.max(2, r / 2);
        for (int dy = -d; dy <= d; ++dy) {
            int half = d - Math.abs(dy);
            g.fillRect(mx - half, my + dy, half * 2 + 1, 1);
        }
        // Tam sang
        g.setColor(starInner);
        g.fillRect(mx - 1, my - 1, 3, 3);
        g.setColor(0xFFFFFF);
        g.fillRect(mx, my, 1, 1);
    }

    private static void paintSparkles(Graphics g, int x, int y, int size, int tick) {
        int phase = (tick / 4) % 4;
        int sx;
        int sy;
        if (phase == 0) {
            sx = x + 5;
            sy = y + 5;
        } else if (phase == 1) {
            sx = x + size - 6;
            sy = y + 6;
        } else if (phase == 2) {
            sx = x + size - 6;
            sy = y + size - 6;
        } else {
            sx = x + 5;
            sy = y + size - 6;
        }
        g.setColor(0xFFFFFF);
        g.fillRect(sx - 2, sy, 5, 1);
        g.fillRect(sx, sy - 2, 1, 5);
    }

    private void paintInfoPanel(Graphics g) {
        int px = this.rightPaneX + 5;
        int py = this.rightPaneY + 5;
        int pw = this.rightPaneW - 10;
        int ph = this.rightPaneH - 10;

        g.setClip(this.rightPaneX + 2, this.rightPaneY + 2, this.rightPaneW - 4, this.rightPaneH - 4);

        if (this.state == STATE_READY || this.state == STATE_WAITING
                || (this.state == STATE_REVEAL_PICKED && !isCardRevealed(this.pickedIndex))) {
            int ty = py + 2;
            FontRenderer.b.a(g, "Lật Hình May Mắn", px, ty, 0);
            ty += 15;
            String guide = (this.state == STATE_READY)
                    ? "Chọn 1 trong 9 ô bên trái để mở thưởng (" + this.costLuong + " lượng/lượt)."
                    : "Đang mở ô...";
            ty = drawWrapped(g, FontRenderer.e, guide, px, ty, pw, py + ph);
            ty += 4;
            String pool = "Phần thưởng: Ngọc 1-8, Đá đập 1-10, Bảo hiểm Sơ/Trung/Cao, Cải trang +1% đến +15% (có tỷ lệ VĨNH VIỄN).";
            drawWrapped(g, FontRenderer.c, pool, px, ty, pw, py + ph);
            return;
        }

        boolean selRevealed = isCardRevealed(this.selIndex);
        int showIdx = selRevealed ? this.selIndex : this.pickedIndex;
        FlipCardHandler.CardInfo card = (showIdx >= 0 && showIdx < this.cards.length) ? this.cards[showIdx] : null;
        if (card == null) {
            return;
        }

        int ty = py + 1;
        String title = card.name != null ? card.name : "Vật phẩm";
        ty = drawWrapped(g, FontRenderer.b, title, px, ty, pw, py + ph);

        if (showIdx == this.pickedIndex) {
            FontRenderer.c.a(g, "Bạn đã nhận ô này!", px, ty, 0);
            ty += 13;
        } else {
            FontRenderer.e.a(g, "(Ô chưa chọn)", px, ty, 0);
            ty += 13;
        }

        if (card.kind == FlipCardHandler.KIND_DISGUISE) {
            if (card.expirationDays < 0) {
                FontRenderer.b.a(g, "Hạn dùng: VĨNH VIỄN", px, ty, 0);
            } else {
                FontRenderer.e.a(g, "Hạn dùng: " + card.expirationDays + " ngày", px, ty, 0);
            }
            ty += 13;
            int pct = card.uniformPct;
            String[] stats = new String[]{
                "Máu: +" + pct + "%",
                "Sát thương: +" + pct + "%",
                "Giáp: +" + pct + "%",
                "May mắn: +" + pct + "%",
                "Đồng đội: +" + pct + "%"
            };
            for (int s = 0; s < stats.length && ty <= py + ph - 10; ++s) {
                FontRenderer.c.a(g, stats[s], px, ty, 0);
                ty += 12;
            }
            if (ty <= py + ph - 10) {
                FontRenderer.e.a(g, "3 lỗ khảm ngọc", px, ty, 0);
            }
        } else {
            if (card.quantity > 1 && ty <= py + ph - 10) {
                FontRenderer.e.a(g, "Số lượng: " + card.quantity, px, ty, 0);
                ty += 13;
            }
            if (card.detail != null && card.detail.length() > 0) {
                drawWrapped(g, FontRenderer.e, card.detail, px, ty, pw, py + ph);
            }
        }
    }

    private static int drawWrapped(Graphics g, FontRenderer font, String text, int x, int y, int maxW, int maxY) {
        if (text == null || text.length() == 0) {
            return y;
        }
        String[] lines = font.a(text, maxW);
        int curY = y;
        for (int i = 0; i < lines.length && curY <= maxY - 10; ++i) {
            font.a(g, lines[i], x, curY, 0);
            curY += 13;
        }
        return curY;
    }

    private int getWaveOrder(int idx) {
        if (idx == this.pickedIndex) {
            return -1;
        }
        return (idx < this.pickedIndex) ? idx : (idx - 1);
    }

    private int getCardBlinkAge(int idx) {
        if (this.state != STATE_REVEAL_PICKED) {
            return -1;
        }
        if (idx == this.pickedIndex) {
            return (this.revealTick < PICKED_BLINK_TICKS) ? this.revealTick : -1;
        }
        int order = getWaveOrder(idx);
        int start = REVEAL_ALL_START_TICK + order * REVEAL_WAVE_STEP_TICKS;
        int age = this.revealTick - start;
        return (age >= 0 && age < 6) ? age : -1;
    }

    private boolean isCardRevealed(int idx) {
        if (this.state == STATE_REVEAL_ALL) {
            return true;
        }
        if (this.state == STATE_REVEAL_PICKED) {
            if (idx == this.pickedIndex) {
                return this.revealTick >= 6;
            }
            int order = getWaveOrder(idx);
            int start = REVEAL_ALL_START_TICK + order * REVEAL_WAVE_STEP_TICKS;
            return this.revealTick >= start + 2;
        }
        return false;
    }

    public final void void_b() {
        super.void_b();
        this.computeLayout();

        // Dieu huong ban phim tren luoi 3x3
        if (GameCanvas.var_boolean_arr_a[4]) {
            GameCanvas.var_boolean_arr_a[4] = false;
            int col = this.selIndex % 3;
            int row = this.selIndex / 3;
            col = (col + 2) % 3;
            this.selIndex = row * 3 + col;
        } else if (GameCanvas.var_boolean_arr_a[6]) {
            GameCanvas.var_boolean_arr_a[6] = false;
            int col = this.selIndex % 3;
            int row = this.selIndex / 3;
            col = (col + 1) % 3;
            this.selIndex = row * 3 + col;
        } else if (GameCanvas.var_boolean_arr_a[2]) {
            GameCanvas.var_boolean_arr_a[2] = false;
            int col = this.selIndex % 3;
            int row = this.selIndex / 3;
            row = (row + 2) % 3;
            this.selIndex = row * 3 + col;
        } else if (GameCanvas.var_boolean_arr_a[8]) {
            GameCanvas.var_boolean_arr_a[8] = false;
            int col = this.selIndex % 3;
            int row = this.selIndex / 3;
            row = (row + 1) % 3;
            this.selIndex = row * 3 + col;
        }

        // Xu ly cham / click truc tiep len luoi 3x3
        if (GameCanvas.var_boolean_c) {
            int px = GameCanvas.f;
            int py = GameCanvas.g;
            if (py >= GameCanvas.var_int_c - BaseScreen.var_int_r) {
                return;
            }
            int step = this.cellSize + this.cellGap;
            for (int i = 0; i < FlipCardHandler.CARD_COUNT; ++i) {
                int col = i % 3;
                int row = i / 3;
                int cx = this.gridX + col * step;
                int cy = this.gridY + row * step;
                if (px >= cx && px <= cx + this.cellSize && py >= cy && py <= cy + this.cellSize) {
                    this.selIndex = i;
                    if (this.state == STATE_READY) {
                        this.doFlipSelected();
                    }
                    return;
                }
            }
        }
    }
}
