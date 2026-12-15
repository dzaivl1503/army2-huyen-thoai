package tab.tab3;

import java.io.DataInputStream;
import java.io.IOException;

/**
 * Bo dinh tuyen goi tin VONG XOAY MAY MAN (command byte -89).
 *
 * Day la jackpot dat luong: server quan ly vong / nhan cuoc / quay so chon nguoi thang /
 * tinh thue / tra thuong. Client chi doc goi trang thai + validate, khong quyet dinh gi.
 *
 * Format goi trang thai (server -> client):
 *   short magic (22354), byte version (1|2), byte type (0 = cap nhat, khac 0 = hien canh bao), UTF message
 *   long nonce, long serverTime, long round, long starts (doc, khong dung), long ends
 *   long total, long own, long balance, long pending
 *   int count, byte tax, int page, byte rows (toi da 20)
 *   moi dong: UTF ten, long so luong da dat, boolean la cua minh
 *   boolean hasResult; neu co: long resultRound, UTF ten nguoi thang, long resultPool,
 *       byte resultTax, long resultPrize, long resultStake (chi version 2)
 *   khong con byte nao sau do.
 */
public final class LuckyWheelHandler {
    /** Command byte cua goi Vong Xoay May Man. */
    public static final int CMD_WHEEL = -89;
    /** Magic short 0x5742 ("WB"). */
    public static final int MAGIC = 22354;
    /** Moi luot dat toi thieu 1.000 luong, khong gioi han toi da (chi chan tran so). */
    public static final long MIN_STAKE = 1000L;
    public static final long MAX_STAKE = 92000000000000L;
    public static final int MAX_ROWS = 20;
    public static final int MAX_TAX = 10;
    public static final int VERSION_MIN = 1;
    public static final int VERSION_MAX = 2;

    private LuckyWheelHandler() {
    }

    /** Noi vao bo dinh tuyen goi tin cua project (GameHelper01, case CMD_WHEEL). */
    public static void handleMessage(Message msg) {
        if (msg == null) {
            return;
        }
        try {
            DataInputStream in = msg.java_io_DataInputStream_a();
            if (in == null) {
                return;
            }
            Packet p = read(in);
            if (p == null) {
                return;
            }
            LuckyWheelScreen screen = LuckyWheelScreen.var_game_LuckyWheelScreen_a;
            if (screen != null) {
                screen.applyPacket(p);
            }
        }
        catch (Throwable t) {
            // Goi khong hop le / thieu field: bo qua, khong crash.
        }
    }

    /**
     * Doc + validate 1 goi trang thai. Tra ve null neu goi khong hop le.
     * Moi rang buoc cua goi deu duoc kiem tra truoc khi tra ve.
     */
    public static Packet read(DataInputStream in) throws IOException {
        if (in == null) {
            return null;
        }
        if (in.readUnsignedShort() != MAGIC) {
            return null;
        }
        int version = in.readUnsignedByte();
        if (version < VERSION_MIN || version > VERSION_MAX) {
            return null;
        }
        Packet p = new Packet();
        p.version = version;
        p.type = in.readUnsignedByte();
        p.message = in.readUTF();
        p.nonce = in.readLong();
        p.serverTime = in.readLong();
        p.round = in.readLong();
        p.starts = in.readLong();
        p.ends = in.readLong();
        p.total = in.readLong();
        p.own = in.readLong();
        p.balance = in.readLong();
        p.pending = in.readLong();
        p.count = in.readInt();
        p.tax = in.readUnsignedByte();
        p.page = in.readInt();
        p.rows = in.readUnsignedByte();
        if (p.rows > MAX_ROWS || p.count < 0 || p.rows > p.count || p.tax > MAX_TAX) {
            return null;
        }
        if (p.total < 0L || p.own < 0L || p.own > p.total || p.own > MAX_STAKE) {
            return null;
        }
        p.names = new String[p.rows];
        p.amounts = new long[p.rows];
        p.owners = new boolean[p.rows];
        for (int i = 0; i < p.rows; ++i) {
            p.names[i] = in.readUTF();
            p.amounts[i] = in.readLong();
            p.owners[i] = in.readBoolean();
            if (p.amounts[i] < 0L || p.amounts[i] > MAX_STAKE) {
                return null;
            }
        }
        p.hasResult = in.readBoolean();
        if (p.hasResult) {
            p.resultRound = in.readLong();
            p.winner = in.readUTF();
            p.resultPool = in.readLong();
            p.resultTax = in.readUnsignedByte();
            p.resultPrize = in.readLong();
            if (version >= 2) {
                p.resultStake = in.readLong();
                if (p.resultStake < 0L || p.resultStake > MAX_STAKE) {
                    return null;
                }
            }
        }
        if (in.available() != 0) {
            return null;
        }
        return p;
    }

    /** Du lieu 1 goi trang thai da validate. */
    public static final class Packet {
        public int version;
        public int type;
        public String message = "";
        public long nonce;
        public long serverTime;
        public long round;
        /** Doc theo format nhung khong dung. */
        public long starts;
        public long ends;
        public long total;
        public long own;
        public long balance;
        public long pending;
        public int count;
        public int tax;
        public int page;
        public int rows;
        public String[] names = new String[0];
        public long[] amounts = new long[0];
        public boolean[] owners = new boolean[0];
        public boolean hasResult;
        public long resultRound;
        public String winner = "";
        public long resultPool;
        public int resultTax;
        public long resultPrize;
        public long resultStake;
    }
}
