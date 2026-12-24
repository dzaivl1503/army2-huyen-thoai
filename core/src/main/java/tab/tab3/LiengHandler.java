package tab.tab3;

import java.io.DataInputStream;
import java.io.IOException;

/**
 * Bo dinh tuyen & giai ma goi tin LIENG (CMD = -76, magic 0x4C47 "LG", version 1).
 */
public final class LiengHandler {
    public static final int CMD_LIENG = -76;
    public static final int MAGIC = 0x4C47;
    public static final int VERSION = 1;

    // C2S sub-commands
    public static final int C2S_REQ_ROOMS = 1;
    public static final int C2S_REQ_BOARDS = 2;
    public static final int C2S_JOIN_BOARD = 3;
    public static final int C2S_JOIN_ANY = 4;
    public static final int C2S_LEAVE_BOARD = 5;
    public static final int C2S_READY = 6;
    public static final int C2S_SET_MONEY = 7;
    public static final int C2S_SET_PASSWORD = 8;
    public static final int C2S_KICK = 9;
    public static final int C2S_START_GAME = 10;
    public static final int C2S_CHAT = 11;
    public static final int C2S_FOLD = 20;
    public static final int C2S_CALL = 21;
    public static final int C2S_RAISE = 22;
    public static final int C2S_ALL_IN = 23;

    // S2C sub-commands
    public static final int S2C_ROOM_LIST = 1;
    public static final int S2C_BOARD_LIST = 2;
    public static final int S2C_BOARD_STATE = 3;
    public static final int S2C_LEFT_BOARD = 4;
    public static final int S2C_ALERT = 5;
    public static final int S2C_CHAT = 6;

    // Event types cho animation
    public static final int EVENT_NONE = 0;
    public static final int EVENT_DEAL = 1;
    public static final int EVENT_CHECK = 2;
    public static final int EVENT_CALL = 3;
    public static final int EVENT_RAISE = 4;
    public static final int EVENT_ALL_IN = 5;
    public static final int EVENT_FOLD = 6;
    public static final int EVENT_SHOWDOWN = 7;

    public static final int MAX_PLAYERS = 6;

    private LiengHandler() {
    }

    public static void handleMessage(Message msg) {
        if (msg == null) return;
        try {
            DataInputStream in = msg.java_io_DataInputStream_a();
            if (in == null) return;
            if (in.readUnsignedShort() != MAGIC) return;
            if (in.readUnsignedByte() != VERSION) return;
            int sub = in.readUnsignedByte();
            LiengScreen scr = LiengScreen.var_game_LiengScreen_a;

            if (sub == S2C_ROOM_LIST) {
                RoomEntry[] rooms = readRoomList(in);
                if (scr != null) scr.onRoomList(rooms);
            } else if (sub == S2C_BOARD_LIST) {
                BoardListPacket bl = readBoardList(in);
                if (scr != null) scr.onBoardList(bl);
            } else if (sub == S2C_BOARD_STATE) {
                BoardState bs = readBoardState(in);
                if (scr != null) scr.onBoardState(bs);
            } else if (sub == S2C_LEFT_BOARD) {
                byte roomId = in.readByte();
                String reason = in.readUTF();
                if (scr != null) scr.onLeftBoard(roomId, reason);
            } else if (sub == S2C_ALERT) {
                String text = in.readUTF();
                if (scr != null) {
                    scr.onAlert(text);
                } else if (text != null && text.length() > 0) {
                    GameCanvas.void_a(text);
                }
            } else if (sub == S2C_CHAT) {
                int uid = in.readInt();
                String uname = in.readUTF();
                String text = in.readUTF();
                if (scr != null) scr.onChat(uid, uname, text);
            }
        } catch (Throwable ignored) {
        }
    }

    public static RoomEntry[] readRoomList(DataInputStream in) throws IOException {
        int count = in.readUnsignedByte();
        if (count < 0 || count > 32) return new RoomEntry[0];
        RoomEntry[] out = new RoomEntry[count];
        for (int i = 0; i < count; ++i) {
            RoomEntry r = new RoomEntry();
            r.id = in.readByte();
            r.name = in.readUTF();
            r.level = in.readByte();
            r.freeLevel = in.readByte();
            r.activePlayers = in.readUnsignedShort();
            r.minBet = in.readLong();
            r.maxBet = in.readLong();
            out[i] = r;
        }
        return out;
    }

    public static BoardListPacket readBoardList(DataInputStream in) throws IOException {
        BoardListPacket p = new BoardListPacket();
        p.roomId = in.readByte();
        p.roomName = in.readUTF();
        p.minBet = in.readLong();
        p.maxBet = in.readLong();
        int count = in.readUnsignedByte();
        if (count < 0 || count > 64) count = 0;
        p.boards = new BoardEntry[count];
        for (int i = 0; i < count; ++i) {
            BoardEntry b = new BoardEntry();
            b.boardId = in.readByte();
            b.nPlayer = in.readUnsignedByte();
            b.maxPlayer = in.readUnsignedByte();
            b.playing = in.readBoolean();
            b.hasPass = in.readBoolean();
            b.betXu = in.readLong();
            p.boards[i] = b;
        }
        return p;
    }

    public static BoardState readBoardState(DataInputStream in) throws IOException {
        BoardState s = new BoardState();
        s.roomId = in.readByte();
        s.boardId = in.readByte();
        s.roomName = in.readUTF();
        s.ownerId = in.readInt();
        s.betXu = in.readLong();
        s.minBet = in.readLong();
        s.maxBet = in.readLong();
        s.hasPass = in.readBoolean();
        s.playing = in.readBoolean();
        s.mySeat = in.readByte();
        s.potXu = in.readLong();
        s.currentBet = in.readLong();
        s.currentTurnSeat = in.readByte();
        s.turnRemainSec = in.readUnsignedByte();
        s.myCallAmount = in.readLong();
        s.canRaise = in.readBoolean();

        int myLen = in.readUnsignedByte();
        s.myHand = new byte[myLen];
        for (int i = 0; i < myLen; ++i) {
            s.myHand[i] = in.readByte();
        }
        s.myHandLabel = in.readUTF();

        s.seats = new SeatInfo[MAX_PLAYERS];
        for (int i = 0; i < MAX_PLAYERS; ++i) {
            int uid = in.readInt();
            if (uid < 0) {
                s.seats[i] = null;
            } else {
                SeatInfo seat = new SeatInfo();
                seat.userId = uid;
                seat.username = in.readUTF();
                seat.xu = in.readLong();
                seat.charId = in.readByte();
                seat.equips = new short[5];
                for (int eqIdx = 0; eqIdx < 5; ++eqIdx) {
                    seat.equips[eqIdx] = in.readShort();
                }
                seat.rebuildEquipSet();
                seat.ready = in.readBoolean();
                seat.inHand = in.readBoolean();
                seat.folded = in.readBoolean();
                seat.allIn = in.readBoolean();
                seat.seatBet = in.readLong();
                seat.revealed = in.readBoolean();
                if (seat.revealed) {
                    seat.revealedHand = new byte[3];
                    for (int c = 0; c < 3; ++c) {
                        seat.revealedHand[c] = in.readByte();
                    }
                    seat.revealedLabel = in.readUTF();
                }
                s.seats[i] = seat;
            }
        }

        s.hasLastResult = in.readBoolean();
        if (s.hasLastResult) {
            s.lastBanner = in.readUTF();
            s.lastWinnerSeat = in.readByte();
            s.resultNames = new String[MAX_PLAYERS];
            s.resultLabels = new String[MAX_PLAYERS];
            s.resultMoney = new long[MAX_PLAYERS];
            s.resultFolded = new boolean[MAX_PLAYERS];
            for (int i = 0; i < MAX_PLAYERS; ++i) {
                s.resultNames[i] = in.readUTF();
                s.resultLabels[i] = in.readUTF();
                s.resultMoney[i] = in.readLong();
                s.resultFolded[i] = in.readBoolean();
            }
        }

        s.toast = in.readUTF();
        if (in.available() > 0) {
            s.eventType = in.readByte();
            s.eventActorSeat = in.readByte();
            s.eventXu = in.readLong();
            s.eventTag = in.readUTF();
        }
        return s;
    }

    public static final class RoomEntry {
        public byte id;
        public String name = "";
        public byte level;
        public byte freeLevel;
        public int activePlayers;
        public long minBet;
        public long maxBet;
    }

    public static final class BoardEntry {
        public byte boardId;
        public int nPlayer;
        public int maxPlayer;
        public boolean playing;
        public boolean hasPass;
        public long betXu;
    }

    public static final class BoardListPacket {
        public byte roomId;
        public String roomName = "";
        public long minBet;
        public long maxBet;
        public BoardEntry[] boards = new BoardEntry[0];
    }

    public static final class SeatInfo {
        public int userId;
        public String username = "";
        public long xu;
        public byte charId;
        public short[] equips = new short[]{-1, -1, -1, -1, -1};
        public EquipSlotSet equipSlotSet;
        public boolean ready;
        public boolean inHand;
        public boolean folded;
        public boolean allIn;
        public long seatBet;
        public boolean revealed;
        public byte[] revealedHand = new byte[0];
        public String revealedLabel = "";

        public void rebuildEquipSet() {
            try {
                if (TerrainMidlet.myInfo != null && this.userId == TerrainMidlet.myInfo.var_int_a) {
                    this.equipSlotSet = TerrainMidlet.resolveDisplayEquip(TerrainMidlet.myInfo);
                    return;
                }
                if (EquipSlotSet.var_java_util_Vector_a == null || EquipSlotSet.var_java_util_Vector_a.size() == 0) {
                    this.equipSlotSet = null;
                    return;
                }
                short[][] arr = new short[][]{
                    {this.charId, 0, this.equips[0]},
                    {this.charId, 1, this.equips[1]},
                    {this.charId, 2, this.equips[2]},
                    {this.charId, 3, this.equips[3]},
                    {this.charId, 4, this.equips[4]}
                };
                EquipSlotSet set = new EquipSlotSet(arr);
                if (set.var_game_ItemTemplate_arr_a != null && set.var_game_ItemTemplate_arr_a[0] != null) {
                    this.equipSlotSet = set;
                } else {
                    this.equipSlotSet = null;
                }
            } catch (Throwable t) {
                this.equipSlotSet = null;
            }
        }
    }

    public static final class BoardState {
        public byte roomId;
        public byte boardId;
        public String roomName = "";
        public int ownerId;
        public long betXu;
        public long minBet;
        public long maxBet;
        public boolean hasPass;
        public boolean playing;
        public int mySeat;
        public long potXu;
        public long currentBet;
        public int currentTurnSeat;
        public int turnRemainSec;
        public long myCallAmount;
        public boolean canRaise;
        public byte[] myHand = new byte[0];
        public String myHandLabel = "";
        public SeatInfo[] seats = new SeatInfo[MAX_PLAYERS];
        public boolean hasLastResult;
        public String lastBanner = "";
        public int lastWinnerSeat = -1;
        public String[] resultNames = new String[MAX_PLAYERS];
        public String[] resultLabels = new String[MAX_PLAYERS];
        public long[] resultMoney = new long[MAX_PLAYERS];
        public boolean[] resultFolded = new boolean[MAX_PLAYERS];
        public String toast = "";
        public int eventType = EVENT_NONE;
        public int eventActorSeat = -1;
        public long eventXu = 0L;
        public String eventTag = "";
    }
}
