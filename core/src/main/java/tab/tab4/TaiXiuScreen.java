package tab.tab4;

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

    // Trang thai & Form cai cau Tai Xiu danh rieng cho Admin (server quyet dinh isAdmin)
    private boolean isAdmin = false;
    private String adminCurrentForced = "";
    private int adminCurrentSide = -1;
    private long[] scheduledRounds = new long[0];
    private byte[] scheduledSides = new byte[0];
    private byte[] scheduledD1 = new byte[0];
    private byte[] scheduledD2 = new byte[0];
    private byte[] scheduledD3 = new byte[0];

    private boolean adminFormOpen = false;
    private long adminTargetRound = 1L;
    private int adminDice1 = 4;
    private int adminDice2 = 5;
    private int adminDice3 = 6;
    private int adminScroll = 0;
    private int adminMaxScroll = 0;
    private int adminFocus = 0; // 0=Tai, 1=Xiu, 2=PhienNay, 3=PhienSau, 4=Cai3XX, 5=HuyPhien, 6=HuyTatCa
    private long adminNonce = 0L;
    private String adminFeedback = "";

    private int adminBtnX;
    private int adminBtnY;
    private int adminBtnW;
    private int adminBtnH;

    private int afCloseX, afCloseY, afCloseW, afCloseH;
    private int afBodyY, afBodyH;
    private int afCurBtnX, afCurBtnY, afCurBtnW, afCurBtnH;
    private int afNextBtnX, afNextBtnY, afNextBtnW, afNextBtnH;
    private int afMinusX, afMinusY, afMinusW, afMinusH;
    private int afPlusX, afPlusY, afPlusW, afPlusH;
    private int afTaiX, afTaiY, afTaiW, afTaiH;
    private int afXiuX, afXiuY, afXiuW, afXiuH;
    private int afD1X, afD1Y, afD2X, afD2Y, afD3X, afD3Y, afDiceBtnW, afDiceBtnH;
    private int afSetDiceX, afSetDiceY, afSetDiceW, afSetDiceH;
    private int afClearOneX, afClearOneY, afClearOneW, afClearOneH;
    private int afClearAllX, afClearAllY, afClearAllW, afClearAllH;

    private GameCommand cmdBet;
    private GameCommand cmdSwitch;
    private GameCommand cmdExit;
    private GameCommand cmdAdminSelect;
    private GameCommand cmdAdminClose;

    public TaiXiuScreen() {
        ensureImages();
        this.cmdBet = new GameCommand("Đặt Tài", new CmdBet());
        this.cmdSwitch = new GameCommand("Đổi cửa", new CmdSwitch());
        this.cmdExit = new GameCommand("Trở ra", new CmdExit());
        this.cmdAdminSelect = new GameCommand("Chọn", new CmdAdminSelect());
        this.cmdAdminClose = new GameCommand("Đóng", new CmdAdminClose());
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
        this.adminFormOpen = false;
        this.adminScroll = 0;
        this.adminFeedback = "";
        this.adminNonce = 0L;
        this.updateSoftkeys();
        super.b_();
        this.poll();
    }

    private void updateSoftkeys() {
        if (this.adminFormOpen) {
            this.f = this.cmdAdminSelect;
            this.g = null;
            this.h = this.cmdAdminClose;
        } else {
            this.cmdBet.var_java_lang_String_a = (this.selectedSide == TaiXiuHandler.SIDE_TAI) ? "Đặt Tài" : "Đặt Xỉu";
            this.f = this.cmdBet;
            this.g = this.cmdSwitch;
            this.h = this.cmdExit;
        }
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
        this.isAdmin = p.isAdmin;
        if (p.isAdmin) {
            this.adminCurrentForced = p.adminCurrentForced == null ? "" : p.adminCurrentForced;
            this.adminCurrentSide = p.adminCurrentSide;
            this.scheduledRounds = p.scheduledRounds == null ? new long[0] : p.scheduledRounds;
            this.scheduledSides = p.scheduledSides == null ? new byte[0] : p.scheduledSides;
            this.scheduledD1 = p.scheduledD1 == null ? new byte[0] : p.scheduledD1;
            this.scheduledD2 = p.scheduledD2 == null ? new byte[0] : p.scheduledD2;
            this.scheduledD3 = p.scheduledD3 == null ? new byte[0] : p.scheduledD3;
            long minEdit = this.minEditableRound();
            if (this.adminTargetRound < minEdit) {
                this.adminTargetRound = minEdit;
            }
        } else {
            this.adminCurrentForced = "";
            this.adminCurrentSide = -1;
            this.scheduledRounds = new long[0];
            if (this.adminFormOpen) {
                this.closeAdminForm();
            }
        }
        this.loaded = true;
        this.lastReply = this.receivedAt;
        if (p.nonce != 0L && p.nonce == this.adminNonce) {
            this.adminNonce = 0L;
            this.adminFeedback = p.message == null ? "" : p.message;
        } else if (p.nonce != 0L && p.nonce == this.nonce) {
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

        // 1b. Dong trang thai cau danh rieng cho Admin (nguoi choi thuong khong thay)
        if (this.isAdmin && this.loaded) {
            String curLabel = (this.adminCurrentForced != null && this.adminCurrentForced.length() > 0)
                    ? this.adminCurrentForced
                    : "Ngẫu nhiên";
            int stripBg = (this.adminCurrentSide == TaiXiuHandler.SIDE_TAI) ? C_TAI_DOT
                    : (this.adminCurrentSide == TaiXiuHandler.SIDE_XIU ? C_XIU_DOT : 0x3A4F6B);
            g.setColor(stripBg);
            g.fillRect(innerX, y, innerW, lh + 4);
            g.setColor(C_BOX_SEL);
            g.drawRect(innerX, y, innerW, lh + 4);
            FontRenderer.e.a(g, fit("ADMIN #" + this.round + ": " + curLabel, innerW - 8, FontRenderer.e), w / 2, y + 2, 2);
            y += lh + 7;
        }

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

        // 2b. Nut chon che do Hien bat / An bat (+ nut Cai cau cho Admin)
        this.toggleW = 114;
        this.toggleH = lh + 4;
        this.toggleY = y;
        if (this.isAdmin) {
            this.adminBtnW = 84;
            this.adminBtnH = this.toggleH;
            int totalBtnW = this.toggleW + 6 + this.adminBtnW;
            this.toggleX = (w - totalBtnW) / 2;
            this.adminBtnX = this.toggleX + this.toggleW + 6;
            this.adminBtnY = y;
        } else {
            this.toggleX = (w - this.toggleW) / 2;
            this.adminBtnW = 0;
            this.adminBtnH = 0;
        }
        g.setColor(this.showBowl ? C_OWN : C_PANEL_BG);
        g.fillRect(this.toggleX, this.toggleY, this.toggleW, this.toggleH);
        g.setColor(C_PANEL_BORDER);
        g.drawRect(this.toggleX, this.toggleY, this.toggleW, this.toggleH);
        FontRenderer.e.a(g, this.showBowl ? "Hiện bát: Bật" : "Hiện bát: Tắt", this.toggleX + this.toggleW / 2, this.toggleY + 2, 2);
        if (this.isAdmin) {
            g.setColor(0xB83227);
            g.fillRect(this.adminBtnX, this.adminBtnY, this.adminBtnW, this.adminBtnH);
            g.setColor(C_BOX_SEL);
            g.drawRect(this.adminBtnX, this.adminBtnY, this.adminBtnW, this.adminBtnH);
            FontRenderer.e.a(g, "Cài cầu", this.adminBtnX + this.adminBtnW / 2, this.adminBtnY + 2, 2);
        }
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

        if (this.adminFormOpen && this.isAdmin) {
            this.paintAdminForm(g, w, h, lh);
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

        if (this.adminFormOpen && this.isAdmin) {
            this.handleAdminFormInput(lh);
            return;
        }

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
            if (this.isAdmin && this.adminBtnW > 0 && GameCanvas.a(this.adminBtnX, this.adminBtnY, this.adminBtnW, this.adminBtnH)) {
                GameCanvas.var_boolean_c = false;
                this.openAdminForm();
            } else if (GameCanvas.a(this.toggleX, this.toggleY, this.toggleW, this.toggleH)) {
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
    // Form cai cau Tai Xiu cho Admin (chi hien khi server xac nhan isAdmin)
    // ------------------------------------------------------------------

    private long minEditableRound() {
        if (!this.loaded || this.round <= 0L) {
            return 1L;
        }
        return (this.phase == TaiXiuHandler.PHASE_RESULT) ? (this.round + 1L) : this.round;
    }

    private void openAdminForm() {
        if (!this.isAdmin || !this.loaded) {
            return;
        }
        this.adminFormOpen = true;
        this.adminTargetRound = this.minEditableRound();
        this.adminScroll = 0;
        this.adminFocus = 0;
        this.adminFeedback = "";
        this.draggingBowl = false;
        this.updateSoftkeys();
    }

    private void closeAdminForm() {
        this.adminFormOpen = false;
        this.adminScroll = 0;
        this.updateSoftkeys();
    }

    private void sendAdminOp(int op) {
        if (!this.isAdmin) {
            return;
        }
        long target = this.adminTargetRound;
        if (op != TaiXiuHandler.ADMIN_OP_CLEAR_ALL && target < this.minEditableRound()) {
            target = this.minEditableRound();
            this.adminTargetRound = target;
        }
        this.adminNonce = ++serial;
        this.adminFeedback = "Đang gửi lệnh cài cầu...";
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendTaiXiuAdmin(
                target,
                this.adminNonce,
                (byte)op,
                (byte)this.adminDice1,
                (byte)this.adminDice2,
                (byte)this.adminDice3);
    }

    private int scheduledSideFor(long r) {
        if (r == this.round && this.adminCurrentSide >= 0) {
            return this.adminCurrentSide;
        }
        for (int i = 0; i < this.scheduledRounds.length; ++i) {
            if (this.scheduledRounds[i] == r) {
                return this.scheduledSides[i];
            }
        }
        return -1;
    }

    private String scheduledDescFor(long r) {
        for (int i = 0; i < this.scheduledRounds.length; ++i) {
            if (this.scheduledRounds[i] == r) {
                int side = this.scheduledSides[i];
                int d1v = this.scheduledD1[i];
                int d2v = this.scheduledD2[i];
                int d3v = this.scheduledD3[i];
                String sideName = (side == TaiXiuHandler.SIDE_TAI) ? "TÀI" : "XỈU";
                if (d1v >= 1 && d1v <= 6 && d2v >= 1 && d2v <= 6 && d3v >= 1 && d3v <= 6) {
                    return sideName + " (" + d1v + "-" + d2v + "-" + d3v + " = " + (d1v + d2v + d3v) + ")";
                }
                return sideName + " (ngẫu nhiên)";
            }
        }
        if (r == this.round && this.adminCurrentForced != null && this.adminCurrentForced.length() > 0) {
            return this.adminCurrentForced;
        }
        return "Ngẫu nhiên";
    }

    private String phaseShortText() {
        if (this.phase == TaiXiuHandler.PHASE_BETTING) {
            return this.isBetLocked() ? "Khóa cược" : "Đang cược";
        }
        if (this.phase == TaiXiuHandler.PHASE_ROLLING) {
            return "Đang lắc";
        }
        return "Kết quả";
    }

    private void paintAdminForm(Graphics g, int w, int h, int lh) {
        int fw = Math.min(w - 14, 340);
        int fh = Math.min(h - 42, 330);
        int fx = (w - fw) / 2;
        int fy = Math.max(4, (h - 32 - fh) / 2);

        g.setColor(0x162436);
        g.fillRect(fx, fy, fw, fh);
        g.setColor(C_BOX_SEL);
        g.drawRect(fx, fy, fw, fh);
        g.drawRect(fx + 1, fy + 1, fw - 2, fh - 2);

        // Header
        int hdrH = lh + 10;
        g.setColor(0x274060);
        g.fillRect(fx + 2, fy + 2, fw - 4, hdrH);
        g.setColor(C_BOX_SEL);
        g.drawLine(fx + 2, fy + 2 + hdrH, fx + fw - 3, fy + 2 + hdrH);

        this.afCloseW = 24;
        this.afCloseH = hdrH - 4;
        this.afCloseX = fx + fw - this.afCloseW - 5;
        this.afCloseY = fy + 4;
        g.setColor(0xB83227);
        g.fillRect(this.afCloseX, this.afCloseY, this.afCloseW, this.afCloseH);
        g.setColor(0xFFFFFF);
        g.drawRect(this.afCloseX, this.afCloseY, this.afCloseW, this.afCloseH);
        FontRenderer.e.a(g, "X", this.afCloseX + this.afCloseW / 2, this.afCloseY + 1, 2);

        FontRenderer.e.a(g, fit("CÀI CẦU TÀI XỈU (ADMIN)", fw - this.afCloseW - 16, FontRenderer.e),
                fx + (fw - this.afCloseW) / 2, fy + 5, 2);

        int pad = 8;
        int ix = fx + pad;
        int iw = fw - pad * 2;
        boolean hasFeedback = this.adminFeedback != null && this.adminFeedback.length() > 0;
        int fbH = hasFeedback ? (lh + 6) : 0;
        this.afBodyY = fy + hdrH + 5;
        this.afBodyH = fh - hdrH - 9 - fbH;
        this.adminScroll = Math.max(0, Math.min(this.adminScroll, this.adminMaxScroll));

        int clipX = g.getClipX();
        int clipY = g.getClipY();
        int clipW = g.getClipWidth();
        int clipH = g.getClipHeight();
        g.setClip(fx + 3, this.afBodyY, fw - 6, this.afBodyH);

        int y = this.afBodyY - this.adminScroll + 2;

        // 1. Thong tin phien hien tai
        String info1 = "Hiện tại: Phiên #" + this.round + " | " + this.phaseShortText() + " (" + this.remainSec() + "s)";
        FontRenderer.e.a(g, fit(info1, iw, FontRenderer.e), fx + fw / 2, y, 2);
        y += lh + 2;
        String curForcedStr = (this.adminCurrentForced != null && this.adminCurrentForced.length() > 0)
                ? this.adminCurrentForced : "Ngẫu nhiên";
        FontRenderer.e.a(g, fit("Cầu phiên #" + this.round + ": " + curForcedStr, iw, FontRenderer.e), fx + fw / 2, y, 2);
        y += lh + 6;

        // 2. Chon phien muon cai
        String targetLine = "Chọn phiên cài: #" + this.adminTargetRound + " (" + this.scheduledDescFor(this.adminTargetRound) + ")";
        g.setColor(0x22364E);
        g.fillRect(ix, y, iw, lh + 4);
        g.setColor(C_PANEL_BORDER);
        g.drawRect(ix, y, iw, lh + 4);
        FontRenderer.e.a(g, fit(targetLine, iw - 6, FontRenderer.e), fx + fw / 2, y + 2, 2);
        y += lh + 7;

        int btnH = lh + 8;
        int smallW = 26;
        int gap = 4;
        int chipW = (iw - smallW * 2 - gap * 3) / 2;
        long curEdit = this.minEditableRound();
        long nextRound = this.round + 1L;

        this.afCurBtnX = ix;
        this.afCurBtnY = y;
        this.afCurBtnW = chipW;
        this.afCurBtnH = btnH;
        drawAdminBtn(g, this.afCurBtnX, this.afCurBtnY, this.afCurBtnW, this.afCurBtnH,
                (this.phase == TaiXiuHandler.PHASE_RESULT) ? ("#" + curEdit) : "Phiên này",
                this.adminTargetRound == curEdit ? 0x3B7A57 : 0x314964, this.adminFocus == 2, lh);

        this.afNextBtnX = this.afCurBtnX + chipW + gap;
        this.afNextBtnY = y;
        this.afNextBtnW = chipW;
        this.afNextBtnH = btnH;
        drawAdminBtn(g, this.afNextBtnX, this.afNextBtnY, this.afNextBtnW, this.afNextBtnH,
                "Phiên sau",
                this.adminTargetRound == nextRound && nextRound != curEdit ? 0x3B7A57 : 0x314964, this.adminFocus == 3, lh);

        this.afMinusX = this.afNextBtnX + chipW + gap;
        this.afMinusY = y;
        this.afMinusW = smallW;
        this.afMinusH = btnH;
        drawAdminBtn(g, this.afMinusX, this.afMinusY, this.afMinusW, this.afMinusH, "-", 0x314964, false, lh);

        this.afPlusX = this.afMinusX + smallW + gap;
        this.afPlusY = y;
        this.afPlusW = smallW;
        this.afPlusH = btnH;
        drawAdminBtn(g, this.afPlusX, this.afPlusY, this.afPlusW, this.afPlusH, "+", 0x314964, false, lh);
        y += btnH + 7;

        // 3. Nut lon: VE TAI / VE XIU
        int bigW = (iw - 6) / 2;
        int bigH = lh + 14;
        int targetSide = this.scheduledSideFor(this.adminTargetRound);

        this.afTaiX = ix;
        this.afTaiY = y;
        this.afTaiW = bigW;
        this.afTaiH = bigH;
        drawAdminBtn(g, this.afTaiX, this.afTaiY, this.afTaiW, this.afTaiH,
                targetSide == TaiXiuHandler.SIDE_TAI ? "[*] VỀ TÀI" : "VỀ TÀI (11-18)",
                0xC92A2A, this.adminFocus == 0 || targetSide == TaiXiuHandler.SIDE_TAI, lh);

        this.afXiuX = ix + bigW + 6;
        this.afXiuY = y;
        this.afXiuW = bigW;
        this.afXiuH = bigH;
        drawAdminBtn(g, this.afXiuX, this.afXiuY, this.afXiuW, this.afXiuH,
                targetSide == TaiXiuHandler.SIDE_XIU ? "[*] VỀ XỈU" : "VỀ XỈU (3-10)",
                0x1D5B9E, this.adminFocus == 1 || targetSide == TaiXiuHandler.SIDE_XIU, lh);
        y += bigH + 8;

        // 4. Tuy chon cai chinh xac 3 xuc xac
        int dSum = this.adminDice1 + this.adminDice2 + this.adminDice3;
        String dSide = (dSum >= 11) ? "TÀI" : "XỈU";
        FontRenderer.e.a(g, fit("Hoặc cài 3 xúc xắc (Tổng " + dSum + " - " + dSide + "):", iw, FontRenderer.e), fx + fw / 2, y, 2);
        y += lh + 3;

        int diceGap = 4;
        this.afDiceBtnW = 36;
        this.afDiceBtnH = btnH;
        this.afSetDiceW = Math.max(70, iw - this.afDiceBtnW * 3 - diceGap * 3);
        this.afSetDiceH = btnH;

        this.afD1X = ix;
        this.afD1Y = y;
        drawAdminBtn(g, this.afD1X, this.afD1Y, this.afDiceBtnW, this.afDiceBtnH, "1:" + this.adminDice1, 0x3A506B, false, lh);

        this.afD2X = this.afD1X + this.afDiceBtnW + diceGap;
        this.afD2Y = y;
        drawAdminBtn(g, this.afD2X, this.afD2Y, this.afDiceBtnW, this.afDiceBtnH, "2:" + this.adminDice2, 0x3A506B, false, lh);

        this.afD3X = this.afD2X + this.afDiceBtnW + diceGap;
        this.afD3Y = y;
        drawAdminBtn(g, this.afD3X, this.afD3Y, this.afDiceBtnW, this.afDiceBtnH, "3:" + this.adminDice3, 0x3A506B, false, lh);

        this.afSetDiceX = this.afD3X + this.afDiceBtnW + diceGap;
        this.afSetDiceY = y;
        drawAdminBtn(g, this.afSetDiceX, this.afSetDiceY, this.afSetDiceW, this.afSetDiceH, "Cài 3 số", 0x9C6B19, this.adminFocus == 4, lh);
        y += btnH + 7;

        // 5. Huy cau
        this.afClearOneX = ix;
        this.afClearOneY = y;
        this.afClearOneW = bigW;
        this.afClearOneH = btnH;
        drawAdminBtn(g, this.afClearOneX, this.afClearOneY, this.afClearOneW, this.afClearOneH,
                "Hủy #" + this.adminTargetRound, 0x555E6B, this.adminFocus == 5, lh);

        this.afClearAllX = ix + bigW + 6;
        this.afClearAllY = y;
        this.afClearAllW = bigW;
        this.afClearAllH = btnH;
        drawAdminBtn(g, this.afClearAllX, this.afClearAllY, this.afClearAllW, this.afClearAllH,
                "Hủy tất cả", 0x555E6B, this.adminFocus == 6, lh);
        y += btnH + 7;

        // 6. Danh sach phien da cai truoc
        FontRenderer.e.a(g, fit("Các phiên đang cài (" + this.scheduledRounds.length + "):", iw, FontRenderer.e), ix, y, 0);
        y += lh + 2;
        if (this.scheduledRounds.length == 0) {
            FontRenderer.e.a(g, fit("- Chưa cài phiên nào (đang random)", iw, FontRenderer.e), ix + 4, y, 0);
            y += lh + 2;
        } else {
            for (int i = 0; i < this.scheduledRounds.length; ++i) {
                long sr = this.scheduledRounds[i];
                String lineTxt = "#" + sr + ": " + this.scheduledDescFor(sr);
                g.setColor(sr == this.adminTargetRound ? 0x2E4B6E : 0x1D2F45);
                g.fillRect(ix, y, iw, lh + 3);
                FontRenderer.e.a(g, fit(lineTxt, iw - 8, FontRenderer.e), ix + 4, y + 1, 0);
                y += lh + 4;
            }
        }

        this.adminMaxScroll = Math.max(0, y + this.adminScroll - this.afBodyY - this.afBodyH);
        g.setClip(clipX, clipY, clipW, clipH);

        if (hasFeedback) {
            int fbY = fy + fh - fbH - 2;
            g.setColor(0x284361);
            g.fillRect(fx + 4, fbY, fw - 8, fbH);
            g.setColor(C_BOX_SEL);
            g.drawRect(fx + 4, fbY, fw - 8, fbH);
            FontRenderer.e.a(g, fit(this.adminFeedback, fw - 16, FontRenderer.e), fx + fw / 2, fbY + 3, 2);
        }
    }

    private static void drawAdminBtn(Graphics g, int x, int y, int bw, int bh, String label, int bg, boolean highlight, int lh) {
        g.setColor(bg);
        g.fillRect(x, y, bw, bh);
        g.setColor(highlight ? C_OWN : C_PANEL_BORDER);
        g.drawRect(x, y, bw, bh);
        if (highlight) {
            g.drawRect(x + 1, y + 1, bw - 2, bh - 2);
        }
        int ty = y + Math.max(1, (bh - lh) / 2);
        FontRenderer.e.a(g, fit(label, bw - 4, FontRenderer.e), x + bw / 2, ty, 2);
    }

    private void executeAdminFocus() {
        switch (this.adminFocus) {
            case 0:
                this.sendAdminOp(TaiXiuHandler.ADMIN_OP_TAI);
                break;
            case 1:
                this.sendAdminOp(TaiXiuHandler.ADMIN_OP_XIU);
                break;
            case 2:
                this.adminTargetRound = this.minEditableRound();
                break;
            case 3:
                this.adminTargetRound = this.round + 1L;
                break;
            case 4:
                this.sendAdminOp(TaiXiuHandler.ADMIN_OP_DICE);
                break;
            case 5:
                this.sendAdminOp(TaiXiuHandler.ADMIN_OP_CLEAR);
                break;
            case 6:
                this.sendAdminOp(TaiXiuHandler.ADMIN_OP_CLEAR_ALL);
                break;
            default:
                break;
        }
    }

    private void handleAdminFormInput(int lh) {
        if (GameCanvas.var_boolean_arr_a[2]) {
            GameCanvas.var_boolean_arr_a[2] = false;
            if (this.adminScroll > 0) {
                this.adminScroll = Math.max(0, this.adminScroll - lh * 2);
            } else {
                this.adminFocus = (this.adminFocus + 6) % 7;
            }
        }
        if (GameCanvas.var_boolean_arr_a[8]) {
            GameCanvas.var_boolean_arr_a[8] = false;
            if (this.adminScroll < this.adminMaxScroll) {
                this.adminScroll = Math.min(this.adminMaxScroll, this.adminScroll + lh * 2);
            } else {
                this.adminFocus = (this.adminFocus + 1) % 7;
            }
        }
        if (GameCanvas.var_boolean_arr_a[4]) {
            GameCanvas.var_boolean_arr_a[4] = false;
            this.adminFocus = (this.adminFocus + 6) % 7;
        }
        if (GameCanvas.var_boolean_arr_a[6]) {
            GameCanvas.var_boolean_arr_a[6] = false;
            this.adminFocus = (this.adminFocus + 1) % 7;
        }
        if (GameCanvas.var_boolean_arr_a[5]) {
            GameCanvas.var_boolean_arr_a[5] = false;
            this.executeAdminFocus();
        }
        if (GameCanvas.var_boolean_c) {
            if (GameCanvas.a(this.afCloseX, this.afCloseY, this.afCloseW, this.afCloseH)) {
                GameCanvas.var_boolean_c = false;
                this.closeAdminForm();
            } else if (GameCanvas.g >= this.afBodyY && GameCanvas.g <= this.afBodyY + this.afBodyH) {
                if (GameCanvas.a(this.afCurBtnX, this.afCurBtnY, this.afCurBtnW, this.afCurBtnH)) {
                    GameCanvas.var_boolean_c = false;
                    this.adminFocus = 2;
                    this.adminTargetRound = this.minEditableRound();
                } else if (GameCanvas.a(this.afNextBtnX, this.afNextBtnY, this.afNextBtnW, this.afNextBtnH)) {
                    GameCanvas.var_boolean_c = false;
                    this.adminFocus = 3;
                    this.adminTargetRound = this.round + 1L;
                } else if (GameCanvas.a(this.afMinusX, this.afMinusY, this.afMinusW, this.afMinusH)) {
                    GameCanvas.var_boolean_c = false;
                    long minR = this.minEditableRound();
                    this.adminTargetRound = Math.max(minR, this.adminTargetRound - 1L);
                } else if (GameCanvas.a(this.afPlusX, this.afPlusY, this.afPlusW, this.afPlusH)) {
                    GameCanvas.var_boolean_c = false;
                    this.adminTargetRound = this.adminTargetRound + 1L;
                } else if (GameCanvas.a(this.afTaiX, this.afTaiY, this.afTaiW, this.afTaiH)) {
                    GameCanvas.var_boolean_c = false;
                    this.adminFocus = 0;
                    this.sendAdminOp(TaiXiuHandler.ADMIN_OP_TAI);
                } else if (GameCanvas.a(this.afXiuX, this.afXiuY, this.afXiuW, this.afXiuH)) {
                    GameCanvas.var_boolean_c = false;
                    this.adminFocus = 1;
                    this.sendAdminOp(TaiXiuHandler.ADMIN_OP_XIU);
                } else if (GameCanvas.a(this.afD1X, this.afD1Y, this.afDiceBtnW, this.afDiceBtnH)) {
                    GameCanvas.var_boolean_c = false;
                    this.adminDice1 = (this.adminDice1 % 6) + 1;
                } else if (GameCanvas.a(this.afD2X, this.afD2Y, this.afDiceBtnW, this.afDiceBtnH)) {
                    GameCanvas.var_boolean_c = false;
                    this.adminDice2 = (this.adminDice2 % 6) + 1;
                } else if (GameCanvas.a(this.afD3X, this.afD3Y, this.afDiceBtnW, this.afDiceBtnH)) {
                    GameCanvas.var_boolean_c = false;
                    this.adminDice3 = (this.adminDice3 % 6) + 1;
                } else if (GameCanvas.a(this.afSetDiceX, this.afSetDiceY, this.afSetDiceW, this.afSetDiceH)) {
                    GameCanvas.var_boolean_c = false;
                    this.adminFocus = 4;
                    this.sendAdminOp(TaiXiuHandler.ADMIN_OP_DICE);
                } else if (GameCanvas.a(this.afClearOneX, this.afClearOneY, this.afClearOneW, this.afClearOneH)) {
                    GameCanvas.var_boolean_c = false;
                    this.adminFocus = 5;
                    this.sendAdminOp(TaiXiuHandler.ADMIN_OP_CLEAR);
                } else if (GameCanvas.a(this.afClearAllX, this.afClearAllY, this.afClearAllW, this.afClearAllH)) {
                    GameCanvas.var_boolean_c = false;
                    this.adminFocus = 6;
                    this.sendAdminOp(TaiXiuHandler.ADMIN_OP_CLEAR_ALL);
                }
            }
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

    private final class CmdAdminSelect implements IActionListener {
        public final void a() {
            TaiXiuScreen.this.executeAdminFocus();
        }
    }

    private final class CmdAdminClose implements IActionListener {
        public final void a() {
            TaiXiuScreen.this.closeAdminForm();
        }
    }
}
