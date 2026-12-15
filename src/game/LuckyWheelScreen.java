package game;

import game.BaseScreen;
import game.ClanScreen;
import game.ConnectionWatchdog;
import game.FontRenderer;
import game.GameCanvas;
import game.GameCommand;
import game.IActionListener;
import javax.microedition.lcdui.Graphics;

/**
 * VONG XOAY MAY MAN - man hinh jackpot dat luong (chi ve + gui yeu cau len server).
 *
 * KHONG phai vong quay trung vat pham: moi nguoi cung dat luong vao 1 quy chung, het gio
 * server quay so chon 1 nguoi thang ca quy tru thue. Ti le thang = luong da dat / tong quy.
 * Man hinh chi la bang du lieu (dem nguoc, cot ti le, quy, nguoi thang vong truoc),
 * khong ve vong quay xoay, khong tu chon nguoi thang, khong tu tinh tien thang.
 *
 * Moi thao tac dat cuoc deu gui goi tin len server qua lop mang san co
 * (ConnectionWatchdog -> MessageHandler). Ket qua chi hien thi lai tu goi trang thai.
 */
public final class LuckyWheelScreen
extends BaseScreen {
    public static LuckyWheelScreen var_game_LuckyWheelScreen_a;

    /** Ten muc menu / tieu de man hinh. */
    public static final String TITLE = "VÒNG XOAY MAY MẮN";

    /** Moi luot dat toi thieu 1.000 luong; khong gioi han toi da. */
    static final long MIN_BET = 1000L;

    /** Chan tren ky thuat de (luong * 100000) khong tran so nguyen - thuc te khong gioi han. */
    static final long MAX_SAFE_BET = 92000000000000L;
    static final long LOCK_MS = 10000L;
    static final long RESEND_MS = 7000L;
    static final long POLL_MS = 2000L;
    static final long LOST_MS = 10000L;

    private static final int C_PANEL_BG = 0x8EACCB;
    private static final int C_PANEL_BORDER = 0x315978;
    private static final int C_OWN = 0xFFD743;
    private static final int C_STATUS_BG = 0xC5D5ED;

    /*
     * TEST ONLY - bat true de man hinh tu nap 1 goi trang thai gia khi mo (chua co server).
     * Xoa ca khoi test nay (bien + testMode + buildTestPacket) khi noi server that.
     */
    static final boolean TEST_MODE = false;

    private static long serial = 0L;

    private long round;
    private long ends;
    private long serverTime;
    private long receivedAt;
    private long total;
    private long own;
    private long balance;
    private long pending;
    private long nextPoll;
    private long lastReply;
    private long waitingSince;
    private long nonce;
    private long amount;
    private long betRound;
    private int count;
    private int tax;
    private int page;
    private int scroll;
    private int rows;
    private int maxScroll;
    private int bodyY;
    private int bodyH;
    private int panelX;
    private int panelW;
    private boolean waiting;
    private boolean loaded;
    private String message = "Đang tải vòng quay...";
    private String winner = "";
    private String[] names = new String[0];
    private long[] amounts = new long[0];
    private boolean[] owners = new boolean[0];
    private long resultRound;
    private long resultPool;
    private long resultPrize;
    private long resultStake;
    private int resultTax;

    private GameCommand cmdJoin;
    private GameCommand cmdRefresh;
    private GameCommand cmdExit;

    public LuckyWheelScreen() {
        this.cmdJoin = new GameCommand("Tham gia", new CmdJoin());
        this.cmdRefresh = new GameCommand("Cập nhật", new CmdRefresh());
        this.cmdExit = new GameCommand("Trở ra", new CmdExit());
        this.f = this.cmdJoin;
        this.g = this.cmdRefresh;
        this.h = this.cmdExit;
    }

    // ------------------------------------------------------------------
    // Mo / dong man hinh
    // ------------------------------------------------------------------

    public static void open(BaseScreen back) {
        if (var_game_LuckyWheelScreen_a == null) {
            var_game_LuckyWheelScreen_a = new LuckyWheelScreen();
        }
        var_game_LuckyWheelScreen_a.a(back);
        if (TEST_MODE) {
            testMode();
        }
    }

    /** Mo man hinh: giu lai man hinh truoc (tran dau van chay nen) + poll ngay lan dau. */
    public final void a(BaseScreen backScreen) {
        this.b = backScreen;
        serial = System.currentTimeMillis();
        this.nonce = 0L;
        this.waiting = false;
        this.waitingSince = 0L;
        this.nextPoll = 0L;
        super.b_();
        this.poll();
    }

    // ------------------------------------------------------------------
    // Nhan goi trang thai (da validate o LuckyWheelHandler)
    // ------------------------------------------------------------------

    void applyPacket(LuckyWheelHandler.Packet p) {
        if (p == null) {
            return;
        }
        if (p.round != this.round) {
            this.scroll = 0;
        }
        this.serverTime = p.serverTime;
        this.receivedAt = System.currentTimeMillis();
        this.round = p.round;
        this.ends = p.ends;
        this.total = p.total;
        this.own = p.own;
        this.balance = p.balance;
        this.pending = p.pending;
        this.count = p.count;
        this.tax = p.tax;
        this.page = p.page;
        this.rows = p.rows;
        this.names = p.names;
        this.amounts = p.amounts;
        this.owners = p.owners;
        this.loaded = true;
        this.lastReply = this.receivedAt;
        this.resultRound = p.resultRound;
        this.winner = p.winner == null ? "" : p.winner;
        this.resultPool = p.resultPool;
        this.resultTax = p.resultTax;
        this.resultPrize = p.resultPrize;
        this.resultStake = p.resultStake;
        if (p.nonce != 0L && p.nonce == this.nonce) {
            this.waiting = false;
            this.nonce = 0L;
            this.message = p.message == null ? "" : p.message;
            if (p.type != 0 && this.message.length() > 0) {
                GameCanvas.void_a(this.message);
            }
        } else if (!this.waiting) {
            this.message = "";
        }
    }

    // ------------------------------------------------------------------
    // Dong bo gio server
    // ------------------------------------------------------------------

    /** Gio hien tai theo server = serverTime + thoi gian troi qua ke tu luc nhan goi. */
    private long now() {
        return this.serverTime + (System.currentTimeMillis() - this.receivedAt);
    }

    private boolean locked() {
        return this.ends > 0L && this.now() >= this.ends - LOCK_MS;
    }

    public String countdown() {
        long sec = this.ends <= 0L ? 120L : Math.max(0L, (this.ends - this.now() + 999L) / 1000L);
        return (sec / 60L < 10L ? "0" : "") + sec / 60L + ":" + (sec % 60L < 10L ? "0" : "") + sec % 60L;
    }

    private String statusText() {
        if (!this.loaded) {
            return "Đang tải vòng quay...";
        }
        if (this.ends == 0L) {
            return "Chờ người chơi thứ 2";
        }
        return this.locked() ? "Đã khóa đặt lượng" : "Đang nhận lượng";
    }

    // ------------------------------------------------------------------
    // Dinh dang so
    // ------------------------------------------------------------------

    /** 60000000 -> "60.000.000". */
    public static String money(long value) {
        String s = Long.toString(value);
        StringBuffer out = new StringBuffer();
        for (int i = 0; i < s.length(); ++i) {
            if (i > 0 && (s.length() - i) % 3 == 0) {
                out.append('.');
            }
            out.append(s.charAt(i));
        }
        return out.toString();
    }

    /**
     * Ti le thang dang chuoi, tinh bang so nguyen (nhan 10000 roi chia) de khong loi so thuc.
     * 25.00% / 0.200% / 0.999% / <0.001% / 0%.
     */
    public static String percent(long own, long total) {
        if (total <= 0L) {
            return "0%";
        }
        long v4 = own * 10000L / total;
        if (own > 0L && v4 < 100L) {
            long v6 = own * 100000L / total;
            return v6 == 0L ? "<0.001%" : "0." + (v6 < 100L ? "0" : "") + (v6 < 10L ? "0" : "") + v6 + "%";
        }
        return Long.toString(v4 / 100L) + "." + (v4 % 100L < 10L ? "0" : "") + v4 % 100L + "%";
    }

    // ------------------------------------------------------------------
    // Gui goi tin
    // ------------------------------------------------------------------

    private void poll() {
        long t = System.currentTimeMillis();
        if (t >= this.nextPoll) {
            this.nextPoll = t + POLL_MS;
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendLuckyWheelPoll(this.page);
        }
    }

    private void bet() {
        try {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendLuckyWheelBet(this.betRound, this.nonce, this.amount);
            this.waitingSince = System.currentTimeMillis();
        }
        catch (Exception e) {
            this.message = "Mất kết nối. Đang kiểm tra lượt đặt...";
        }
    }

    // ------------------------------------------------------------------
    // Dat cuoc
    // ------------------------------------------------------------------

    private void betInput() {
        if (!this.loaded) {
            GameCanvas.void_a("Đang tải vòng quay, vui lòng chờ.");
            return;
        }
        if (this.waiting) {
            GameCanvas.void_a("Đang kiểm tra lượt đặt trước, vui lòng chờ.");
            return;
        }
        if (this.locked()) {
            GameCanvas.void_a("Đã khóa đặt lượng trong 10 giây cuối.");
            return;
        }
        GameCanvas.var_game_InputScreen_a.a("Nhập lượng: tối thiểu 1.000 - tối đa " + money(this.balance), new BetAccept(), new BetCancel(), 16);
        GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_InputScreen_a;
    }

    private void accept() {
        String text = GameCanvas.var_game_InputScreen_a.a.java_lang_String_a();
        GameCanvas.d();
        try {
            long value = parse(text);
            if (value < MIN_BET || value > MAX_SAFE_BET) {
                throw new IllegalArgumentException();
            }
            if (value > this.balance) {
                GameCanvas.void_a("Bạn không đủ lượng.");
                return;
            }
            // Kiem tra lai khoa 10 giay cuoi ngay truoc khi gui (nguoi choi co the nhap lau).
            if (this.locked()) {
                GameCanvas.void_a("Đã khóa đặt lượng trong 10 giây cuối.");
                return;
            }
            this.nonce = ++serial;
            this.amount = value;
            this.betRound = this.round;
            this.waiting = true;
            this.waitingSince = System.currentTimeMillis();
            this.message = "Đang ghi nhận lượt đặt...";
            this.bet();
        }
        catch (Exception e) {
            GameCanvas.void_a("Mỗi lần đặt tối thiểu 1.000 lượng.");
        }
    }

    public static long parse(String text) {
        if (text == null || text.length() == 0 || text.length() > 16) {
            throw new IllegalArgumentException();
        }
        long value = 0L;
        for (int i = 0; i < text.length(); ++i) {
            char c = text.charAt(i);
            if (c < '0' || c > '9') {
                throw new IllegalArgumentException();
            }
            value = value * 10L + (long)c - 48L;
            if (value > MAX_SAFE_BET) {
                throw new IllegalArgumentException();
            }
        }
        return value;
    }

    // ------------------------------------------------------------------
    // Vong cap nhat
    // ------------------------------------------------------------------

    public final void c() {
        if (this.b != null) {
            // Man hinh truoc van chay nen (tran dau tiep tuc).
            this.b.c();
        }
        this.poll();
        if (this.waiting && System.currentTimeMillis() - this.waitingSince >= RESEND_MS) {
            this.bet();
        }
    }

    // ------------------------------------------------------------------
    // Ve man hinh
    // ------------------------------------------------------------------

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

    private int row(Graphics g, String s, int y, int advance) {
        FontRenderer.e.a(g, fit(s, this.panelW - 24, FontRenderer.e), GameCanvas.var_int_b / 2, y, 2);
        return y + advance;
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
        boolean twoLines = FontRenderer.f.a(TITLE) > innerW - 10;
        int titleH = twoLines ? 46 : 26;
        g.setColor(C_PANEL_BG);
        g.fillRect(innerX, titleY, innerW, titleH);
        g.setColor(C_PANEL_BORDER);
        g.drawRect(innerX, titleY, innerW, titleH);
        if (twoLines) {
            FontRenderer.f.a(g, "VÒNG XOAY", w / 2, titleY + 3, 2);
            FontRenderer.f.a(g, "MAY MẮN", w / 2, titleY + 24, 2);
        } else {
            FontRenderer.f.a(g, TITLE, w / 2, titleY + 3, 2);
        }

        boolean showBar = (this.message != null && this.message.length() > 0)
                || this.pending > 0L
                || System.currentTimeMillis() - this.lastReply > LOST_MS;
        this.bodyY = titleY + titleH + 6;
        this.bodyH = top + panelH - 10 - this.bodyY - (showBar ? lh + 4 : 0);
        this.scroll = Math.max(0, Math.min(this.scroll, this.maxScroll));

        int clipX = g.getClipX();
        int clipY = g.getClipY();
        int clipW = g.getClipWidth();
        int clipH = g.getClipHeight();
        g.clipRect(this.panelX + 9, this.bodyY, this.panelW - 18, this.bodyH);

        int gap = Math.min(12, Math.max(0, (this.bodyH - ((this.winner.length() > 0 ? 12 : 9) * lh + 50)) / 8));
        int y = this.bodyY - this.scroll + 2 * gap;

        FontRenderer.f.a(g, this.countdown(), w / 2, y, 2);
        y += 23 + gap;

        y = this.row(g, this.statusText(), y, lh);
        y += 4 + gap;

        y = this.row(g, "Tỷ lệ thắng", y, lh);

        // Cot phan tram ti le thang: nen xanh, phan da dat to vang tu mep trai, chu % o giua.
        int pctW = Math.min(this.panelW - 46, 240);
        int pctX = (w - pctW) / 2;
        int pctH = lh + 4;
        g.setColor(C_PANEL_BG);
        g.fillRect(pctX, y, pctW, pctH);
        int fill = this.total <= 0L ? 0 : (int)Math.min((long)pctW, this.own * (long)pctW / this.total);
        if (fill > 0) {
            g.setColor(C_OWN);
            g.fillRect(pctX, y, fill, pctH);
        }
        g.setColor(C_PANEL_BORDER);
        g.drawRect(pctX, y, pctW, pctH);
        FontRenderer.e.a(g, percent(this.own, this.total), w / 2, y + 2, 2);
        y += pctH + 7 + gap;

        y = this.row(g, "Quỹ: " + money(this.total) + " lượng", y, lh);
        y = this.row(g, "Số người tham gia: " + this.count, y, lh);
        y = this.row(g, "Bạn đã tham gia: " + money(this.own) + " lượng", y, lh);
        y = this.row(g, "Lượng của bạn: " + money(this.balance) + " lượng", y, lh);
        y = this.row(g, "Thuế: " + this.tax + "%", y, lh);

        y += 5 + 2 * gap;
        g.setColor(C_PANEL_BG);
        g.drawLine(this.panelX + 18, y, this.panelX + this.panelW - 18, y);
        y += 7 + gap;

        if (this.winner.length() > 0) {
            y = this.row(g, "Người vừa chiến thắng", y, lh);
            y = this.row(g, this.winner, y, lh);
            y = this.row(g, "Số lượng thắng: " + money(this.resultPrize) + " lượng", y, lh);
            y = this.row(g, "Số lượng tham gia: " + money(this.resultStake) + " lượng", y, lh);
        } else {
            y = this.row(g, "Chưa có kết quả vòng trước", y, lh);
        }

        this.maxScroll = Math.max(0, y + this.scroll - this.bodyY - this.bodyH);
        g.setClip(clipX, clipY, clipW, clipH);

        if (this.maxScroll > 0) {
            g.setColor(C_PANEL_BORDER);
            int ax = this.panelX + this.panelW - 10;
            if (this.scroll > 0) {
                g.fillTriangle(ax - 4, this.bodyY + 7, ax + 3, this.bodyY + 7, ax, this.bodyY + 2);
            }
            if (this.scroll < this.maxScroll) {
                g.fillTriangle(ax - 4, this.bodyY + this.bodyH - 7, ax + 3, this.bodyY + this.bodyH - 7, ax, this.bodyY + this.bodyH - 2);
            }
        }

        if (showBar) {
            int barY = top + panelH - lh - 8;
            g.setColor(C_STATUS_BG);
            g.fillRect(this.panelX + 8, barY - 2, this.panelW - 16, lh + 2);
            String s = this.pending > 0L
                    ? "Thưởng chờ cộng: " + money(this.pending) + " lượng"
                    : (this.message == null ? "" : this.message);
            if (s.length() == 0) {
                s = "Đang kết nối lại...";
            }
            FontRenderer.e.a(g, fit(s, this.panelW - 24, FontRenderer.e), w / 2, barY, 2);
        }

        super.a(g);
    }

    public final void void_b() {
        if (GameCanvas.var_game_GameHelper21_a != null) {
            // Dang co dialog (nhap luong / canh bao): khong cuon.
            super.void_b();
            return;
        }
        super.void_b();
        int lh = line();
        if (GameCanvas.var_boolean_arr_a[2]) {
            GameCanvas.var_boolean_arr_a[2] = false;
            this.scroll = Math.max(0, this.scroll - lh);
        }
        if (GameCanvas.var_boolean_arr_a[8]) {
            GameCanvas.var_boolean_arr_a[8] = false;
            this.scroll = Math.min(this.maxScroll, this.scroll + lh);
        }
        if (GameCanvas.var_boolean_c) {
            int ax = this.panelX + this.panelW - 22;
            if (GameCanvas.a(ax, this.bodyY, 22, 22)) {
                GameCanvas.var_boolean_c = false;
                this.scroll = Math.max(0, this.scroll - lh);
            }
            else if (GameCanvas.a(ax, this.bodyY + this.bodyH - 22, 22, 22)) {
                GameCanvas.var_boolean_c = false;
                this.scroll = Math.min(this.maxScroll, this.scroll + lh);
            }
        }
    }

    // ------------------------------------------------------------------
    // Tich hop menu: chen "VONG XOAY MAY MAN" ngay sau muc "Quay so"
    // ------------------------------------------------------------------

    /** Goi tu MenuScreen sau khi dung xong cac mang nhan menu. */
    static void injectMenuItems() {
        MenuScreen.var_java_lang_String_arr_a = insertAfterQuaySo(MenuScreen.var_java_lang_String_arr_a, true);
        String[][] subs = MenuScreen.var_java_lang_String_arr_arr_a;
        if (subs == null || subs.length == 0) {
            return;
        }
        // Menu "Choi ngay" (index 0) la menu chua muc "Quay so" -> chen ngay sau no.
        subs[0] = insertAfterQuaySo(subs[0], false);
    }

    private static String[] insertAfterQuaySo(String[] labels, boolean mainRow) {
        if (labels == null || menuIndex(labels) >= 0) {
            return labels;
        }
        if (mainRow) {
            // Hang menu chinh: chi them khi dung 6 muc va muc cuoi la "QUAY SO".
            if (labels.length != 6 || labels[5] == null || !isQuaySo(labels[5])) {
                return labels;
            }
            String[] out = new String[7];
            System.arraycopy(labels, 0, out, 0, 6);
            out[6] = TITLE;
            return out;
        }
        int at = -1;
        for (int i = 0; i < labels.length; ++i) {
            if (isQuaySo(labels[i])) {
                at = i;
                break;
            }
        }
        if (at < 0) {
            return labels;
        }
        String[] out = new String[labels.length + 1];
        System.arraycopy(labels, 0, out, 0, at + 1);
        out[at + 1] = TITLE;
        System.arraycopy(labels, at + 1, out, at + 2, labels.length - at - 1);
        return out;
    }

    private static boolean isQuaySo(String s) {
        return s != null && ("Quay số".equalsIgnoreCase(s) || "Quay so".equalsIgnoreCase(s));
    }

    /** Vi tri muc "VONG XOAY MAY MAN" trong mang nhan, -1 neu khong co. */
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

    /** Dung cho MenuScreen: muc dang chon co phai muc vong xoay khong. */
    public static boolean isMenuIndex(String[] labels, int selected) {
        return selected >= 0 && selected == menuIndex(labels);
    }

    // ------------------------------------------------------------------
    // TEST ONLY - xoa khoi nay khi noi server that
    // ------------------------------------------------------------------

    /**
     * TEST ONLY: dung 1 goi trang thai gia (quy 60.000 luong, minh dat 15.000, 8 nguoi,
     * thue 5%, con 83 giay, co nguoi thang vong truoc) roi dua qua dung ham nhan goi that.
     */
    static void testMode() {
        Message msg = new Message((byte)LuckyWheelHandler.CMD_WHEEL, buildTestPacket());
        LuckyWheelHandler.handleMessage(msg);
    }

    /** TEST ONLY: dong goi byte theo dung format server -> client. */
    static byte[] buildTestPacket() {
        long serverTime = System.currentTimeMillis();
        String[] testNames = new String[]{"Test", "Hùng", "Lan", "Minh", "Tú", "Hà", "Nam", "Bình"};
        long[] testAmounts = new long[]{15000L, 12000L, 10000L, 8000L, 6000L, 4000L, 3000L, 2000L};
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        java.io.DataOutputStream out = new java.io.DataOutputStream(bytes);
        try {
            out.writeShort(LuckyWheelHandler.MAGIC);
            out.writeByte(2);
            out.writeByte(0);
            out.writeUTF("");
            out.writeLong(0L);
            out.writeLong(serverTime);
            out.writeLong(1L);
            out.writeLong(serverTime - 1000L);
            out.writeLong(serverTime + 83000L);
            out.writeLong(60000L);
            out.writeLong(15000L);
            out.writeLong(200000L);
            out.writeLong(0L);
            out.writeInt(8);
            out.writeByte(5);
            out.writeInt(0);
            out.writeByte(8);
            for (int i = 0; i < 8; ++i) {
                out.writeUTF(testNames[i]);
                out.writeLong(testAmounts[i]);
                out.writeBoolean(i == 0);
            }
            out.writeBoolean(true);
            out.writeLong(0L);
            out.writeUTF("Nguyễn Văn Thắng");
            out.writeLong(48000L);
            out.writeByte(5);
            out.writeLong(45600L);
            out.writeLong(12000L);
            out.flush();
        }
        catch (Exception e) {
            return new byte[0];
        }
        return bytes.toByteArray();
    }

    // ------------------------------------------------------------------
    // Nut bam
    // ------------------------------------------------------------------

    private static final class CmdJoin
    implements IActionListener {
        public final void a() {
            if (var_game_LuckyWheelScreen_a != null) {
                var_game_LuckyWheelScreen_a.betInput();
            }
        }
    }

    private static final class CmdRefresh
    implements IActionListener {
        public final void a() {
            if (var_game_LuckyWheelScreen_a != null) {
                var_game_LuckyWheelScreen_a.nextPoll = 0L;
                var_game_LuckyWheelScreen_a.poll();
            }
        }
    }

    private static final class CmdExit
    implements IActionListener {
        public final void a() {
            LuckyWheelScreen s = var_game_LuckyWheelScreen_a;
            if (s == null) {
                return;
            }
            var_game_LuckyWheelScreen_a = null;
            GameCanvas.d();
            if (s.b != null) {
                s.b.b_();
            }
        }
    }

    private static final class BetAccept
    implements IActionListener {
        public final void a() {
            if (var_game_LuckyWheelScreen_a != null) {
                var_game_LuckyWheelScreen_a.accept();
            }
        }
    }

    private static final class BetCancel
    implements IActionListener {
        public final void a() {
            GameCanvas.d();
        }
    }
}
