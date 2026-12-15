package tab.tab2;

import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * TAI XIU - man hinh dat xu 2 cua Tai / Xiu voi dia + bat (che do Hien bat / An bat, keo bat nan xuc xac).
 *
 * - Chu ky server: 50s dat cuoc (khoa 5s cuoi) -> 3s lac xuc xac -> 7s mo ket qua & tra thuong -> phien moi.
 * - Hien bat: dau van lac & up bat che dia -> quay 3s rung bat -> ra ket qua nguoi choi keo bat de mo xuc xac.
 * - An bat: hien dia + 3 xuc xac truc tiep, quay 6 frame muot va mo tung vien khi ra ket qua.
 */
public final class TaiXiuScreen
extends BaseScreen {
    public static TaiXiuScreen var_game_TaiXiuScreen_a;

    public static final String TITLE = "TÀI XỈU";

    static final long MIN_BET = 1000L;
    static final long MAX_SAFE_BET = 92000000000000L;
    static final long LOCK_MS = 5000L;
    static final long RESEND_MS = 6000L;
    static final long POLL_MS = 1000L;
    static final long LOST_MS = 10000L;

    private static final int DICE_SIZE = 54;
    private static final int DISH_W = 148;
    private static final int DISH_H = 148;
    private static final int SPIN_FRAME_START = 6;
    private static final int SPIN_FRAME_COUNT = 6;
    private static final long REVEAL_STEP_MS = 700L;
    private static final long REVEAL_ALL_MS = REVEAL_STEP_MS * 2L;
    private static final long START_SHAKE_MS = 1200L;
    private static final int BOWL_OPEN_DX = 68;
    private static final int BOWL_OPEN_DY = 68;

    private static final int C_PANEL_BG = 0x8EACCB;
    private static final int C_PANEL_BORDER = 0x315978;
    private static final int C_BOX_BG = 0x6E8EAD;
    private static final int C_BOX_SEL = 0xD4AF37;
    private static final int C_BOX_WIN = 0x3CB371;
    private static final int C_OWN = 0xFFD743;
    private static final int C_STATUS_BG = 0xC5D5ED;
    private static final int C_TAI_DOT = 0xD93838;
    private static final int C_XIU_DOT = 0x2B6CB0;

    private static Image imgDice;
    private static Image imgDia;
    private static Image imgBat;
    private static long serial = 0L;

    private long round;
    private int phase;
    private long phaseEndsAt;
    private long serverTime;
    private long receivedAt;
    private long taiTotal;
    private int taiPlayers;
    private long xiuTotal;
    private int xiuPlayers;
    private long ownTai;
    private long ownXiu;
    private long balance;
    private long lastWin;
    private int d1;
    private int d2;
    private int d3;
    private int lastD1 = 1;
    private int lastD2 = 2;
    private int lastD3 = 3;
    private long resultRoundRevealed = -1L;
    private long resultShownAt = 0L;
    private long lastBetRound = -1L;
    private long startShakeUntil = 0L;
    private int tax = 2;
    private byte[] history = new byte[0];

    // Che do Hien bat / An bat va trang thai keo bat
    private boolean showBowl = true;
    private boolean bowlOpened = false;
    private boolean draggingBowl = false;
    private int dragStartX;
    private int dragStartY;
    private int dragBaseOffX;
    private int dragBaseOffY;
    private int bowlOffX;
    private int bowlOffY;
    private long dicePosRound = -1L;
    private int[] diceOffX = new int[]{-26, 26, 0};
    private int[] diceOffY = new int[]{-16, -16, 24};

    private int selectedSide = TaiXiuHandler.SIDE_TAI;
    private long nextPoll;
    private long lastReply;
    private long waitingSince;
    private long nonce;
    private long betAmount;
    private int betSide;
    private long betRound;
    private boolean waiting;
    private boolean loaded;
    private String message = "Đang tải Tài Xỉu...";

    private int scroll;
    private int maxScroll;
    private int bodyY;
    private int bodyH;
    private int panelX;
    private int panelW;
    private int dishX;
    private int dishY;
    private int toggleX;
    private int toggleY;
    private int toggleW;
    private int toggleH;
    private int taiBoxX;
    private int taiBoxY;
    private int xiuBoxX;
    private int xiuBoxY;
    private int doorBoxW;
    private int doorBoxH;

    private GameCommand cmdBet;
    private GameCommand cmdSwitch;
    private GameCommand cmdExit;

    public TaiXiuScreen() {
        ensureImages();
        this.cmdBet = new GameCommand("Đặt Tài", new CmdBet());
        this.cmdSwitch = new GameCommand("Đổi cửa", new CmdSwitch());
        this.cmdExit = new GameCommand("Trở ra", new CmdExit());
        this.f = this.cmdBet;
        this.g = this.cmdSwitch;
        this.h = this.cmdExit;
    }

    private static void ensureImages() {
        if (imgDice == null) {
            try {
                imgDice = RemoteImageManager.getImage("/xucxac.png");
            }
            catch (Throwable t) {
                imgDice = null;
            }
        }
        if (imgDia == null) {
            try {
                imgDia = RemoteImageManager.getImage("/dia.png");
            }
            catch (Throwable t) {
                imgDia = null;
            }
        }
        if (imgBat == null) {
            try {
                imgBat = RemoteImageManager.getImage("/bat.png");
            }
            catch (Throwable t) {
                imgBat = null;
            }
        }
    }

    public static void open(BaseScreen back) {
        if (var_game_TaiXiuScreen_a == null) {
            var_game_TaiXiuScreen_a = new TaiXiuScreen();
        }
        var_game_TaiXiuScreen_a.a(back);
    }

    public final void a(BaseScreen backScreen) {
        ensureImages();
        this.b = backScreen;
        serial = System.currentTimeMillis();
        this.nonce = 0L;
        this.waiting = false;
        this.waitingSince = 0L;
        this.nextPoll = 0L;
        this.scroll = 0;
        this.draggingBowl = false;
        this.updateSoftkeys();
        super.b_();
        this.poll();
    }

    private void updateSoftkeys() {
        this.cmdBet.var_java_lang_String_a = (this.selectedSide == TaiXiuHandler.SIDE_TAI) ? "Đặt Tài" : "Đặt Xỉu";
    }

    private void resetBowlClosed() {
        this.bowlOpened = false;
        this.draggingBowl = false;
        this.bowlOffX = 0;
        this.bowlOffY = 0;
    }

    /**
     * Random vi tri 3 vien xuc xac trong dia tron (cach nhau >= ~48px, nam gon trong ban kinh 60px).
     */
    private void randomizeDicePositions(long forRound) {
        if (forRound == this.dicePosRound) {
            return;
        }
        this.dicePosRound = forRound;
        int baseAngle = DataUtils.b(0, 360);
        for (int i = 0; i < 3; ++i) {
            int angle = DataUtils.c(baseAngle + i * 120 + DataUtils.b(-14, 15));
            int radius = DataUtils.b(26, 33);
            this.diceOffX[i] = (radius * DataUtils.b(angle)) >> 10;
            this.diceOffY[i] = (radius * DataUtils.int_a(angle)) >> 10;
        }
    }

    void applyPacket(TaiXiuHandler.Packet p) {
        if (p == null) {
            return;
        }
        this.serverTime = p.serverTime;
        this.receivedAt = System.currentTimeMillis();
        this.round = p.round;
        this.phase = p.phase;
        this.phaseEndsAt = p.phaseEndsAt;
        this.taiTotal = p.taiTotal;
        this.taiPlayers = p.taiPlayers;
        this.xiuTotal = p.xiuTotal;
        this.xiuPlayers = p.xiuPlayers;
        this.ownTai = p.ownTai;
        this.ownXiu = p.ownXiu;
        this.balance = p.balance;
        this.lastWin = p.lastWin;
        this.d1 = p.d1;
        this.d2 = p.d2;
        this.d3 = p.d3;
        if (p.d1 >= 1 && p.d1 <= 6 && p.d2 >= 1 && p.d2 <= 6 && p.d3 >= 1 && p.d3 <= 6) {
            this.lastD1 = p.d1;
            this.lastD2 = p.d2;
            this.lastD3 = p.d3;
        }
        if (p.phase == TaiXiuHandler.PHASE_BETTING) {
            if (p.round != this.lastBetRound) {
                this.lastBetRound = p.round;
                this.resetBowlClosed();
                this.randomizeDicePositions(p.round);
                // Khi bat dau phien moi: lac xuc xac & dong bat che dia trong 1.2s
                long remMs = p.phaseEndsAt - p.serverTime;
                if (remMs >= 46000L) {
                    this.startShakeUntil = this.receivedAt + START_SHAKE_MS;
                } else {
                    this.startShakeUntil = 0L;
                }
            }
            this.resultShownAt = 0L;
        } else if (p.phase == TaiXiuHandler.PHASE_ROLLING) {
            this.resetBowlClosed();
            this.randomizeDicePositions(p.round);
            this.resultShownAt = 0L;
        } else if (p.phase == TaiXiuHandler.PHASE_RESULT && p.round != this.resultRoundRevealed) {
            this.resultRoundRevealed = p.round;
            this.randomizeDicePositions(p.round);
            long remMs = p.phaseEndsAt - p.serverTime;
            boolean joinedLate = (remMs > 0L && remMs < 5500L);
            this.resultShownAt = joinedLate
                    ? (this.receivedAt - REVEAL_ALL_MS - 1L)
                    : this.receivedAt;
            this.bowlOpened = !this.showBowl || joinedLate;
            this.draggingBowl = false;
            this.bowlOffX = 0;
            this.bowlOffY = 0;
        }
        this.tax = p.tax;
        this.history = p.history == null ? new byte[0] : p.history;
        this.loaded = true;
        this.lastReply = this.receivedAt;
        if (p.nonce != 0L && p.nonce == this.nonce) {
            this.waiting = false;
            this.nonce = 0L;
            this.message = p.message == null ? "" : p.message;
            if (p.replyType != 0 && this.message.length() > 0) {
                GameCanvas.void_a(this.message);
            }
        } else if (!this.waiting && this.phase == TaiXiuHandler.PHASE_BETTING) {
            this.message = "";
        }
    }

    private long nowServer() {
        return this.serverTime + (System.currentTimeMillis() - this.receivedAt);
    }

    private long remainSec() {
        if (!this.loaded || this.phaseEndsAt <= 0L) {
            return 0L;
        }
        long diff = this.phaseEndsAt - this.nowServer();
        return diff <= 0L ? 0L : (diff + 999L) / 1000L;
    }

    private boolean isBetLocked() {
        if (!this.loaded || this.phase != TaiXiuHandler.PHASE_BETTING) {
            return true;
        }
        return this.phaseEndsAt > 0L && this.nowServer() >= this.phaseEndsAt - LOCK_MS;
    }

    private boolean isResultVisible(long nowMs) {
        if (this.phase != TaiXiuHandler.PHASE_RESULT || this.d1 < 1 || this.d2 < 1 || this.d3 < 1) {
            return false;
        }
        if (this.showBowl) {
            return this.bowlOpened;
        }
        return (nowMs - this.resultShownAt) >= REVEAL_ALL_MS;
    }

    private String statusText(long nowMs) {
        if (!this.loaded) {
            return "Đang tải phiên Tài Xỉu...";
        }
        long sec = this.remainSec();
        if (this.phase == TaiXiuHandler.PHASE_BETTING) {
            if (this.showBowl && nowMs < this.startShakeUntil) {
                return "Phiên " + this.round + " - Lắc bát chuẩn bị (" + sec + "s)";
            }
            if (this.isBetLocked()) {
                return "Phiên " + this.round + " - Khóa cược (" + sec + "s)";
            }
            return "Phiên " + this.round + " - Đặt cược (" + sec + "s)";
        }
        if (this.phase == TaiXiuHandler.PHASE_ROLLING) {
            return "Phiên " + this.round + " - Đang lắc xúc xắc (" + sec + "s)";
        }
        if (!this.isResultVisible(nowMs)) {
            if (this.showBowl) {
                return "Kéo bát để xem kết quả (" + sec + "s)";
            }
            return "Phiên " + this.round + " - Đang mở kết quả...";
        }
        int sum = this.d1 + this.d2 + this.d3;
        String side = sum >= 11 ? "Tài" : "Xỉu";
        return "Kết quả: " + side + " (" + sum + ") - Trả thưởng (" + sec + "s)";
    }

    private void poll() {
        long t = System.currentTimeMillis();
        if (t >= this.nextPoll) {
            long interval = (this.phase == TaiXiuHandler.PHASE_BETTING) ? POLL_MS : 500L;
            this.nextPoll = t + interval;
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendTaiXiuPoll();
        }
    }

    private void sendBet() {
        try {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendTaiXiuBet(this.betRound, this.nonce, (byte)this.betSide, this.betAmount);
            this.waitingSince = System.currentTimeMillis();
        }
        catch (Exception e) {
            this.message = "Mất kết nối. Đang gửi lại cược...";
        }
    }

    private void openBetInput() {
        if (!this.loaded) {
            GameCanvas.void_a("Đang tải Tài Xỉu, vui lòng chờ.");
            return;
        }
        if (this.waiting) {
            GameCanvas.void_a("Đang xử lý lệnh đặt trước, vui lòng chờ.");
            return;
        }
        if (this.phase != TaiXiuHandler.PHASE_BETTING) {
            GameCanvas.void_a("Chưa đến thời gian đặt cược, chờ phiên mới nhé.");
            return;
        }
        if (this.isBetLocked()) {
            GameCanvas.void_a("Đã khóa đặt cược trong 5 giây cuối!");
            return;
        }
        String doorName = (this.selectedSide == TaiXiuHandler.SIDE_TAI) ? "Tài" : "Xỉu";
        GameCanvas.var_game_InputScreen_a.a("Đặt " + doorName + " (xu): tối thiểu 1.000 - tối đa " + LuckyWheelScreen.money(this.balance), new BetAccept(), new BetCancel(), 16);
        GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_InputScreen_a;
    }

    private void acceptBet() {
        String text = GameCanvas.var_game_InputScreen_a.a.java_lang_String_a();
        GameCanvas.d();
        try {
            long value = LuckyWheelScreen.parse(text);
            if (value < MIN_BET || value > MAX_SAFE_BET) {
                throw new IllegalArgumentException();
            }
            if (value > this.balance) {
                GameCanvas.void_a("Bạn không đủ xu.");
                return;
            }
            if (this.isBetLocked()) {
                GameCanvas.void_a("Đã khóa đặt cược trong 5 giây cuối!");
                return;
            }
            this.nonce = ++serial;
            this.betAmount = value;
            this.betSide = this.selectedSide;
            this.betRound = this.round;
            this.waiting = true;
            this.waitingSince = System.currentTimeMillis();
            this.message = "Đang ghi nhận cược...";
            this.sendBet();
        }
        catch (Exception e) {
            GameCanvas.void_a("Mỗi lần đặt tối thiểu 1.000 xu.");
        }
    }

    public final void c() {
        if (this.b != null) {
            this.b.c();
        }
        this.poll();
        if (this.waiting && System.currentTimeMillis() - this.waitingSince >= RESEND_MS) {
            this.sendBet();
        }
        // Tu dong mo bat o giay cuoi cua PHASE_RESULT neu nguoi choi chua keo
        if (this.phase == TaiXiuHandler.PHASE_RESULT && this.showBowl && !this.bowlOpened && this.remainSec() <= 1L) {
            this.bowlOpened = true;
            this.draggingBowl = false;
            this.bowlOffX = 0;
            this.bowlOffY = 0;
        }
    }

    private static int line() {
        int h = FontRenderer.e.a();
        return h < 13 ? 13 : h;
    }

    private static String fit(String s, int maxWidth, FontRenderer font) {
        if (s == null) {
            return "";
        }
        while (s.length() > 0 && font.a(s) > maxWidth) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    public final void a(Graphics g) {
        int w = GameCanvas.var_int_b;
        int h = GameCanvas.var_int_c;
        int lh = line();
        ClanScreen.c(g);

        this.panelW = Math.min(w - 12, 420);
        this.panelX = (w - this.panelW) / 2;
        int top = 5;
        int panelH = h - 37;
        BaseScreen.a(this.panelX, top, this.panelW, panelH, g);

        int innerX = this.panelX + 12;
        int titleY = top + 9;
        int innerW = this.panelW - 24;
        int titleH = 26;
        g.setColor(C_PANEL_BG);
        g.fillRect(innerX, titleY, innerW, titleH);
        g.setColor(C_PANEL_BORDER);
        g.drawRect(innerX, titleY, innerW, titleH);
        FontRenderer.f.a(g, TITLE, w / 2, titleY + 3, 2);

        long nowMs = System.currentTimeMillis();
        boolean revealedAll = this.isResultVisible(nowMs);
        String barMsg = this.message;
        if (revealedAll && this.lastWin > 0L && (barMsg == null || barMsg.length() == 0)) {
            barMsg = "Bạn thắng +" + LuckyWheelScreen.money(this.lastWin) + " xu!";
        }
        boolean showBar = (barMsg != null && barMsg.length() > 0)
                || (this.loaded && nowMs - this.lastReply > LOST_MS);
        this.bodyY = titleY + titleH + 5;
        this.bodyH = top + panelH - 10 - this.bodyY - (showBar ? lh + 4 : 0);
        this.scroll = Math.max(0, Math.min(this.scroll, this.maxScroll));

        int clipX = g.getClipX();
        int clipY = g.getClipY();
        int clipW = g.getClipWidth();
        int clipH = g.getClipHeight();
        g.clipRect(this.panelX + 9, this.bodyY, this.panelW - 18, this.bodyH);

        int y = this.bodyY - this.scroll + 2;

        // 1. Trang thai & dem nguoc
        FontRenderer.e.a(g, fit(this.statusText(nowMs), innerW, FontRenderer.e), w / 2, y, 2);
        y += lh + 3;

        // 2. Dia + 3 xuc xac + Bat (co rung lac & keo bat)
        boolean shaking = (this.phase == TaiXiuHandler.PHASE_ROLLING)
                || (this.phase == TaiXiuHandler.PHASE_BETTING && this.showBowl && nowMs < this.startShakeUntil);
        int shakeX = 0;
        int shakeY = 0;
        if (shaking) {
            int step = (int)((nowMs / 45L) % 4L);
            shakeX = (step == 0) ? -5 : (step == 1 ? 5 : (step == 2 ? -3 : 3));
            shakeY = (step == 0 || step == 2) ? -2 : 2;
        }

        this.dishX = (w - DISH_W) / 2;
        this.dishY = y;

        // Ve dia
        if (imgDia != null) {
            g.drawImage(imgDia, this.dishX + shakeX, this.dishY + shakeY, 0);
        } else {
            g.setColor(0x183E36);
            g.fillRect(this.dishX + shakeX, this.dishY + shakeY, DISH_W, DISH_H);
            g.setColor(C_PANEL_BORDER);
            g.drawRect(this.dishX + shakeX, this.dishY + shakeY, DISH_W, DISH_H);
        }

        // Ve 3 con xuc xac ben trong dia tron o vi tri ngau nhien
        boolean bowlCoversDish = this.showBowl && (this.phase != TaiXiuHandler.PHASE_RESULT || !this.bowlOpened);
        boolean drawDiceUnder = !bowlCoversDish
                || (this.phase == TaiXiuHandler.PHASE_RESULT && this.d1 >= 1 && this.d2 >= 1 && this.d3 >= 1);
        if (drawDiceUnder) {
            int centerX = this.dishX + DISH_W / 2 + shakeX;
            int centerY = this.dishY + DISH_H / 2 + shakeY;
            long revealElapsed = nowMs - this.resultShownAt;
            for (int i = 0; i < 3; ++i) {
                int dx = centerX + this.diceOffX[i] - DICE_SIZE / 2;
                int dy = centerY + this.diceOffY[i] - DICE_SIZE / 2;
                boolean spinning = false;
                int frameIdx;
                if (this.phase == TaiXiuHandler.PHASE_ROLLING) {
                    spinning = true;
                    frameIdx = SPIN_FRAME_START + (int)((nowMs / 75L + (long)(i * 2)) % (long)SPIN_FRAME_COUNT);
                } else if (this.phase == TaiXiuHandler.PHASE_RESULT && this.d1 >= 1 && this.d2 >= 1 && this.d3 >= 1) {
                    if (!this.showBowl && revealElapsed < (long)i * REVEAL_STEP_MS) {
                        spinning = true;
                        frameIdx = SPIN_FRAME_START + (int)((nowMs / 75L + (long)(i * 2)) % (long)SPIN_FRAME_COUNT);
                    } else {
                        int val = (i == 0) ? this.d1 : (i == 1 ? this.d2 : this.d3);
                        frameIdx = val - 1;
                    }
                } else {
                    int val = (i == 0) ? this.lastD1 : (i == 1 ? this.lastD2 : this.lastD3);
                    frameIdx = (val >= 1 && val <= 6) ? (val - 1) : i;
                }
                if (imgDice != null) {
                    int maxFrames = imgDice.getHeight() / DICE_SIZE;
                    if (frameIdx < 0 || frameIdx >= maxFrames) {
                        frameIdx = 0;
                    }
                    DataUtils.a(g, imgDice, 0, frameIdx * DICE_SIZE, DICE_SIZE, DICE_SIZE, 0, dx, dy, 0);
                } else {
                    g.setColor(0xFAF4E0);
                    g.fillRect(dx + 4, dy + 4, DICE_SIZE - 8, DICE_SIZE - 8);
                    g.setColor(0x315978);
                    g.drawRect(dx + 4, dy + 4, DICE_SIZE - 8, DICE_SIZE - 8);
                    FontRenderer.f.a(g, spinning ? "?" : Integer.toString(frameIdx + 1), dx + DICE_SIZE / 2, dy + 18, 2);
                }
            }
        }

        // Ve bat che dia (khi o che do Hien bat va bat chua mo)
        if (bowlCoversDish) {
            int bx = this.dishX + shakeX + (this.phase == TaiXiuHandler.PHASE_RESULT ? this.bowlOffX : 0);
            int by = this.dishY + shakeY + (this.phase == TaiXiuHandler.PHASE_RESULT ? this.bowlOffY : 0);
            if (imgBat != null) {
                g.drawImage(imgBat, bx, by, 0);
            } else {
                g.setColor(0x3A6094);
                g.fillRect(bx + 10, by + 6, DISH_W - 20, DISH_H - 12);
                g.setColor(C_BOX_SEL);
                g.drawRect(bx + 10, by + 6, DISH_W - 20, DISH_H - 12);
            }
        }

        y += DISH_H + 3;

        // 2b. Nut chon che do Hien bat / An bat
        this.toggleW = 114;
        this.toggleH = lh + 4;
        this.toggleX = (w - this.toggleW) / 2;
        this.toggleY = y;
        g.setColor(this.showBowl ? C_OWN : C_PANEL_BG);
        g.fillRect(this.toggleX, this.toggleY, this.toggleW, this.toggleH);
        g.setColor(C_PANEL_BORDER);
        g.drawRect(this.toggleX, this.toggleY, this.toggleW, this.toggleH);
        FontRenderer.e.a(g, this.showBowl ? "Hiện bát: Bật" : "Hiện bát: Tắt", w / 2, this.toggleY + 2, 2);
        y += this.toggleH + 5;

        // 3. 2 cua dat cuoc: Tai (trai) | Xiu (phai)
        int boxGap = 8;
        this.doorBoxW = (innerW - boxGap) / 2;
        this.doorBoxH = lh * 4 + 14;
        this.taiBoxX = innerX;
        this.taiBoxY = y;
        this.xiuBoxX = innerX + this.doorBoxW + boxGap;
        this.xiuBoxY = y;

        int resultSum = this.d1 + this.d2 + this.d3;
        boolean taiWon = (revealedAll && resultSum >= 11);
        boolean xiuWon = (revealedAll && resultSum >= 3 && resultSum <= 10);

        drawDoorBox(g, this.taiBoxX, this.taiBoxY, this.doorBoxW, this.doorBoxH,
                "Tài (11-18)", this.taiTotal, this.taiPlayers, this.ownTai,
                this.selectedSide == TaiXiuHandler.SIDE_TAI, taiWon, lh);
        drawDoorBox(g, this.xiuBoxX, this.xiuBoxY, this.doorBoxW, this.doorBoxH,
                "Xỉu (3-10)", this.xiuTotal, this.xiuPlayers, this.ownXiu,
                this.selectedSide == TaiXiuHandler.SIDE_XIU, xiuWon, lh);

        y += this.doorBoxH + 6;

        // 4. Thong tin so du & thue
        FontRenderer.e.a(g, fit("Xu của bạn: " + LuckyWheelScreen.money(this.balance) + " xu", innerW, FontRenderer.e), w / 2, y, 2);
        y += lh + 2;
        FontRenderer.e.a(g, fit("Thuế thắng: " + this.tax + "% (ăn 1:" + (100 - this.tax) + "%)", innerW, FontRenderer.e), w / 2, y, 2);
        y += lh + 4;

        // 5. Lich su cau (toi da 12 phien gan nhat)
        if (this.history != null && this.history.length > 0) {
            int dotSize = 15;
            int dotGap = 3;
            int count = this.history.length;
            int maxDots = Math.min(count, Math.max(1, (innerW - 34) / (dotSize + dotGap)));
            int startIdx = count - maxDots;
            int totalDotW = maxDots * dotSize + (maxDots - 1) * dotGap;
            int sx = (w - totalDotW) / 2;
            for (int i = 0; i < maxDots; ++i) {
                boolean isTai = this.history[startIdx + i] == TaiXiuHandler.SIDE_TAI;
                int bx = sx + i * (dotSize + dotGap);
                g.setColor(isTai ? C_TAI_DOT : C_XIU_DOT);
                g.fillRect(bx, y, dotSize, dotSize);
                g.setColor(0xFFFFFF);
                g.drawRect(bx, y, dotSize, dotSize);
                FontRenderer.e.a(g, isTai ? "T" : "X", bx + dotSize / 2 + 1, y + 1, 2);
            }
            y += dotSize + 5;
        }

        this.maxScroll = Math.max(0, y + this.scroll - this.bodyY - this.bodyH);
        g.setClip(clipX, clipY, clipW, clipH);

        if (showBar) {
            int barY = top + panelH - lh - 8;
            g.setColor(C_STATUS_BG);
            g.fillRect(this.panelX + 8, barY - 2, this.panelW - 16, lh + 2);
            String s = (barMsg != null && barMsg.length() > 0) ? barMsg : "Đang kết nối lại...";
            FontRenderer.e.a(g, fit(s, this.panelW - 24, FontRenderer.e), w / 2, barY, 2);
        }

        super.a(g);
    }

    private void drawDoorBox(Graphics g, int x, int y, int bw, int bh,
                             String title, long total, int players, long own,
                             boolean selected, boolean won, int lh) {
        g.setColor(won ? C_BOX_WIN : C_BOX_BG);
        g.fillRect(x, y, bw, bh);

        g.setColor(selected ? C_OWN : C_PANEL_BG);
        g.fillRect(x + 1, y + 1, bw - 2, lh + 4);

        g.setColor(selected ? C_BOX_SEL : C_PANEL_BORDER);
        g.drawRect(x, y, bw, bh);
        if (selected || won) {
            g.drawRect(x + 1, y + 1, bw - 2, bh - 2);
        }

        int cx = x + bw / 2;
        int ty = y + 3;
        FontRenderer.e.a(g, fit(title, bw - 6, FontRenderer.e), cx, ty, 2);
        ty += lh + 5;
        FontRenderer.e.a(g, fit(LuckyWheelScreen.money(total) + " xu", bw - 6, FontRenderer.e), cx, ty, 2);
        ty += lh + 1;
        FontRenderer.e.a(g, fit(players + " người", bw - 6, FontRenderer.e), cx, ty, 2);
        ty += lh + 1;
        String ownStr = own > 0L ? ("Bạn: " + LuckyWheelScreen.money(own)) : "Chưa đặt";
        FontRenderer.e.a(g, fit(ownStr, bw - 6, FontRenderer.e), cx, ty, 2);
    }

    public final void void_b() {
        if (GameCanvas.var_game_GameHelper21_a != null) {
            this.draggingBowl = false;
            super.void_b();
            return;
        }
        super.void_b();
        int lh = line();

        // Xu ly keo bat khi ra ket qua (che do Hien bat)
        if (this.phase == TaiXiuHandler.PHASE_RESULT && this.showBowl && !this.bowlOpened) {
            if (GameCanvas.var_boolean_b) {
                int bx = this.dishX + this.bowlOffX;
                int by = this.dishY + this.bowlOffY;
                if (!this.draggingBowl) {
                    if (GameCanvas.f >= bx && GameCanvas.f <= bx + DISH_W
                            && GameCanvas.g >= by && GameCanvas.g <= by + DISH_H) {
                        this.draggingBowl = true;
                        this.dragStartX = GameCanvas.f;
                        this.dragStartY = GameCanvas.g;
                        this.dragBaseOffX = this.bowlOffX;
                        this.dragBaseOffY = this.bowlOffY;
                    }
                } else {
                    this.bowlOffX = this.dragBaseOffX + (GameCanvas.f - this.dragStartX);
                    this.bowlOffY = this.dragBaseOffY + (GameCanvas.g - this.dragStartY);
                    if (Math.abs(this.bowlOffX) >= BOWL_OPEN_DX || Math.abs(this.bowlOffY) >= BOWL_OPEN_DY) {
                        this.bowlOpened = true;
                        this.draggingBowl = false;
                        this.bowlOffX = 0;
                        this.bowlOffY = 0;
                    }
                }
            } else if (this.draggingBowl) {
                this.draggingBowl = false;
                GameCanvas.var_boolean_c = false;
            }
            if (GameCanvas.var_boolean_arr_a[5]) {
                GameCanvas.var_boolean_arr_a[5] = false;
                this.bowlOpened = true;
                this.draggingBowl = false;
                this.bowlOffX = 0;
                this.bowlOffY = 0;
            }
        } else {
            this.draggingBowl = false;
        }

        if (GameCanvas.var_boolean_arr_a[0]) {
            GameCanvas.var_boolean_arr_a[0] = false;
            this.toggleBowlMode();
        }
        if (GameCanvas.var_boolean_arr_a[4]) {
            GameCanvas.var_boolean_arr_a[4] = false;
            this.selectedSide = TaiXiuHandler.SIDE_TAI;
            this.updateSoftkeys();
        }
        if (GameCanvas.var_boolean_arr_a[6]) {
            GameCanvas.var_boolean_arr_a[6] = false;
            this.selectedSide = TaiXiuHandler.SIDE_XIU;
            this.updateSoftkeys();
        }
        if (GameCanvas.var_boolean_arr_a[2]) {
            GameCanvas.var_boolean_arr_a[2] = false;
            this.scroll = Math.max(0, this.scroll - lh);
        }
        if (GameCanvas.var_boolean_arr_a[8]) {
            GameCanvas.var_boolean_arr_a[8] = false;
            this.scroll = Math.min(this.maxScroll, this.scroll + lh);
        }
        if (GameCanvas.var_boolean_c) {
            if (GameCanvas.a(this.toggleX, this.toggleY, this.toggleW, this.toggleH)) {
                GameCanvas.var_boolean_c = false;
                this.toggleBowlMode();
            } else if (GameCanvas.a(this.taiBoxX, this.taiBoxY, this.doorBoxW, this.doorBoxH)) {
                GameCanvas.var_boolean_c = false;
                if (this.selectedSide == TaiXiuHandler.SIDE_TAI) {
                    this.openBetInput();
                } else {
                    this.selectedSide = TaiXiuHandler.SIDE_TAI;
                    this.updateSoftkeys();
                }
            } else if (GameCanvas.a(this.xiuBoxX, this.xiuBoxY, this.doorBoxW, this.doorBoxH)) {
                GameCanvas.var_boolean_c = false;
                if (this.selectedSide == TaiXiuHandler.SIDE_XIU) {
                    this.openBetInput();
                } else {
                    this.selectedSide = TaiXiuHandler.SIDE_XIU;
                    this.updateSoftkeys();
                }
            }
        }
    }

    private void toggleBowlMode() {
        this.showBowl = !this.showBowl;
        this.draggingBowl = false;
        this.bowlOffX = 0;
        this.bowlOffY = 0;
        if (!this.showBowl && this.phase == TaiXiuHandler.PHASE_RESULT) {
            this.bowlOpened = true;
        }
    }

    // ------------------------------------------------------------------
    // Tich hop menu: chen "TAI XIU" ngay duoi muc "VONG XOAY MAY MAN"
    // ------------------------------------------------------------------

    static void injectMenuItems() {
        MenuScreen.var_java_lang_String_arr_a = insertAfterLuckyWheel(MenuScreen.var_java_lang_String_arr_a);
        String[][] subs = MenuScreen.var_java_lang_String_arr_arr_a;
        if (subs == null || subs.length == 0) {
            return;
        }
        subs[0] = insertAfterLuckyWheel(subs[0]);
    }

    private static String[] insertAfterLuckyWheel(String[] labels) {
        if (labels == null || menuIndex(labels) >= 0) {
            return labels;
        }
        int at = LuckyWheelScreen.menuIndex(labels);
        if (at < 0) {
            return labels;
        }
        String[] out = new String[labels.length + 1];
        System.arraycopy(labels, 0, out, 0, at + 1);
        out[at + 1] = TITLE;
        System.arraycopy(labels, at + 1, out, at + 2, labels.length - at - 1);
        return out;
    }

    public static int menuIndex(String[] labels) {
        if (labels == null) {
            return -1;
        }
        for (int i = 0; i < labels.length; ++i) {
            if (labels[i] != null && TITLE.equalsIgnoreCase(labels[i])) {
                return i;
            }
        }
        return -1;
    }

    public static boolean isMenuIndex(String[] labels, int selected) {
        return selected >= 0 && selected == menuIndex(labels);
    }

    // ------------------------------------------------------------------
    // Softkey & Dialog listeners
    // ------------------------------------------------------------------

    private final class CmdBet implements IActionListener {
        public final void a() {
            TaiXiuScreen.this.openBetInput();
        }
    }

    private final class CmdSwitch implements IActionListener {
        public final void a() {
            TaiXiuScreen.this.selectedSide = (TaiXiuScreen.this.selectedSide == TaiXiuHandler.SIDE_TAI)
                    ? TaiXiuHandler.SIDE_XIU
                    : TaiXiuHandler.SIDE_TAI;
            TaiXiuScreen.this.updateSoftkeys();
        }
    }

    private final class CmdExit implements IActionListener {
        public final void a() {
            if (TaiXiuScreen.this.b != null) {
                TaiXiuScreen.this.b.b_();
            }
        }
    }

    private final class BetAccept implements IActionListener {
        public final void a() {
            TaiXiuScreen.this.acceptBet();
        }
    }

    private final class BetCancel implements IActionListener {
        public final void a() {
            GameCanvas.d();
        }
    }
}
