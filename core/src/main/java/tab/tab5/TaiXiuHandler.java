package tab.tab5;

import java.io.DataInputStream;
import java.io.IOException;

/**
 * Bo dinh tuyen goi tin TAI XIU (command byte -88).
 *
 * Format goi trang thai (server -> client):
 *   short magic (21592 = 0x5458 "TX"), byte version (1), byte replyType (0 = state, 1 = alert), UTF message
 *   long nonce, long serverTime, long round, byte phase (0=BETTING, 1=ROLLING, 2=RESULT), long phaseEndsAt
 *   long taiTotal, int taiPlayers, long xiuTotal, int xiuPlayers
 *   long ownTai, long ownXiu, long balance, long lastWin
 *   byte d1, byte d2, byte d3 (0 khi chua mo, 1..6 khi PHASE_RESULT)
 *   byte taxPercent
 *   byte historyLen (0..12), historyLen bytes (0=XIU, 1=TAI)
 */
public final class TaiXiuHandler {
    public static final int CMD_TAI_XIU = -88;
    public static final int MAGIC = 21592;
    public static final int VERSION = 1;
    public static final int MAX_HISTORY = 12;

    public static final int PHASE_BETTING = 0;
    public static final int PHASE_ROLLING = 1;
    public static final int PHASE_RESULT = 2;

    public static final int SIDE_XIU = 0;
    public static final int SIDE_TAI = 1;

    public static final int ADMIN_OP_CLEAR = 0;
    public static final int ADMIN_OP_TAI = 1;
    public static final int ADMIN_OP_XIU = 2;
    public static final int ADMIN_OP_DICE = 3;
    public static final int ADMIN_OP_CLEAR_ALL = 4;

    private TaiXiuHandler() {
    }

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
            TaiXiuScreen screen = TaiXiuScreen.var_game_TaiXiuScreen_a;
            if (screen != null) {
                screen.applyPacket(p);
            }
        }
        catch (Throwable t) {
            // Goi khong hop le: bo qua, khong crash.
        }
    }

    public static Packet read(DataInputStream in) throws IOException {
        if (in == null) {
            return null;
        }
        if (in.readUnsignedShort() != MAGIC) {
            return null;
        }
        int version = in.readUnsignedByte();
        if (version != VERSION) {
            return null;
        }
        Packet p = new Packet();
        p.version = version;
        p.replyType = in.readUnsignedByte();
        p.message = in.readUTF();
        p.nonce = in.readLong();
        p.serverTime = in.readLong();
        p.round = in.readLong();
        p.phase = in.readUnsignedByte();
        p.phaseEndsAt = in.readLong();
        p.taiTotal = in.readLong();
        p.taiPlayers = in.readInt();
        p.xiuTotal = in.readLong();
        p.xiuPlayers = in.readInt();
        p.ownTai = in.readLong();
        p.ownXiu = in.readLong();
        p.balance = in.readLong();
        p.lastWin = in.readLong();
        p.d1 = in.readUnsignedByte();
        p.d2 = in.readUnsignedByte();
        p.d3 = in.readUnsignedByte();
        p.tax = in.readUnsignedByte();
        int hLen = in.readUnsignedByte();
        if (hLen < 0 || hLen > MAX_HISTORY) {
            return null;
        }
        p.history = new byte[hLen];
        for (int i = 0; i < hLen; ++i) {
            p.history[i] = in.readByte();
        }
        if (in.available() > 0) {
            p.isAdmin = in.readUnsignedByte() == 1;
            if (p.isAdmin && in.available() > 0) {
                p.adminCurrentForced = in.readUTF();
                p.adminCurrentSide = in.readByte();
                int sCount = in.readUnsignedByte();
                if (sCount < 0 || sCount > 10) {
                    sCount = 0;
                }
                p.scheduledRounds = new long[sCount];
                p.scheduledSides = new byte[sCount];
                p.scheduledD1 = new byte[sCount];
                p.scheduledD2 = new byte[sCount];
                p.scheduledD3 = new byte[sCount];
                for (int i = 0; i < sCount; ++i) {
                    p.scheduledRounds[i] = in.readLong();
                    p.scheduledSides[i] = in.readByte();
                    p.scheduledD1[i] = in.readByte();
                    p.scheduledD2[i] = in.readByte();
                    p.scheduledD3[i] = in.readByte();
                }
            }
        }
        if (p.taiTotal < 0L || p.xiuTotal < 0L || p.ownTai < 0L || p.ownXiu < 0L || p.taiPlayers < 0 || p.xiuPlayers < 0) {
            return null;
        }
        return p;
    }

    public static final class Packet {
        public int version;
        public int replyType;
        public String message = "";
        public long nonce;
        public long serverTime;
        public long round;
        public int phase;
        public long phaseEndsAt;
        public long taiTotal;
        public int taiPlayers;
        public long xiuTotal;
        public int xiuPlayers;
        public long ownTai;
        public long ownXiu;
        public long balance;
        public long lastWin;
        public int d1;
        public int d2;
        public int d3;
        public int tax;
        public byte[] history = new byte[0];
        public boolean isAdmin;
        public String adminCurrentForced = "";
        public int adminCurrentSide = -1;
        public long[] scheduledRounds = new long[0];
        public byte[] scheduledSides = new byte[0];
        public byte[] scheduledD1 = new byte[0];
        public byte[] scheduledD2 = new byte[0];
        public byte[] scheduledD3 = new byte[0];
    }
}
