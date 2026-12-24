package tab.tab2;

import java.io.DataInputStream;
import java.io.IOException;

/**
 * Bo dinh tuyen & giai ma goi tin PHOM (CMD = -77, magic 0x5048 "PH", version 1).
 */
public final class PhomHandler {
    public static final int CMD_PHOM = -77;
    public static final int MAGIC = 0x5048;
    public static final int VERSION = 1;

    // C2S sub-commands
    public static final int C2S_REQ_ROOMS = 0;
    public static final int C2S_REQ_BOARDS = 1;
    public static final int C2S_JOIN_BOARD = 2;
    public static final int C2S_JOIN_ANY = 3;
    public static final int C2S_LEAVE_BOARD = 4;
    public static final int C2S_READY = 5;
    public static final int C2S_SET_MONEY = 6;
    public static final int C2S_SET_PASSWORD = 7;
    public static final int C2S_KICK = 8;
    public static final int C2S_START_GAME = 9;
    public static final int C2S_CHAT = 10;
    public static final int C2S_DRAW = 11;
    public static final int C2S_EAT = 12;
    public static final int C2S_DISCARD = 13;
    public static final int C2S_LOWER_PHOM = 14;
    public static final int C2S_SEND_CARD = 15;

    // S2C sub-commands
    public static final int S2C_ROOM_LIST = 0;
    public static final int S2C_BOARD_LIST = 1;
    public static final int S2C_BOARD_STATE = 2;
    public static final int S2C_LEFT_BOARD = 3;
    public static final int S2C_ALERT = 4;
    public static final int S2C_CHAT = 5;

    public static final int STAGE_DRAW_OR_EAT = 0;
    public static final int STAGE_DISCARD = 1;

    public static final int EVENT_NONE = 0;
    public static final int EVENT_DEAL = 1;
    public static final int EVENT_DRAW = 2;
    public static final int EVENT_DISCARD = 3;
    public static final int EVENT_EAT = 4;
    public static final int EVENT_EAT_CHOT = 5;
    public static final int EVENT_LOWER = 6;
    public static final int EVENT_SEND = 7;
    public static final int EVENT_FINISH = 8;

    private PhomHandler() {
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
            if (in.readUnsignedShort() != MAGIC) {
                return;
            }
            if (in.readUnsignedByte() != VERSION) {
                return;
            }
            int sub = in.readUnsignedByte();
            PhomScreen scr = PhomScreen.var_game_PhomScreen_a;
            if (sub == S2C_ROOM_LIST) {
                RoomEntry[] rooms = readRoomList(in);
                if (scr != null) {
                    scr.onRoomList(rooms);
                }
            } else if (sub == S2C_BOARD_LIST) {
                BoardListPacket bl = readBoardList(in);
                if (scr != null) {
                    scr.onBoardList(bl);
                }
            } else if (sub == S2C_BOARD_STATE) {
                BoardState bs = readBoardState(in);
                if (scr != null) {
                    scr.onBoardState(bs);
                }
            } else if (sub == S2C_LEFT_BOARD) {
                byte roomId = in.readByte();
                String reason = in.readUTF();
                if (scr != null) {
                    scr.onLeftBoard(roomId, reason);
                }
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
                if (scr != null) {
                    scr.onChat(uid, uname, text);
                }
            }
        } catch (Throwable t) {
            // Bo qua goi tin loi
        }
    }

    public static RoomEntry[] readRoomList(DataInputStream in) throws IOException {
        int count = in.readUnsignedByte();
        if (count < 0 || count > 32) {
            return new RoomEntry[0];
        }
        RoomEntry[] out = new RoomEntry[count];
        for (int i = 0; i < count; ++i) {
            RoomEntry r = new RoomEntry();
            r.id = in.readByte();
            r.level = in.readByte();
            r.freeLevel = in.readByte();
            r.name = in.readUTF();
            r.minBet = in.readLong();
            r.maxBet = in.readLong();
            r.activePlayers = in.readUnsignedShort();
            r.boardCount = in.readUnsignedByte();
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
        if (count < 0 || count > 64) {
            count = 0;
        }
        p.boards = new BoardEntry[count];
        for (int i = 0; i < count; ++i) {
            BoardEntry b = new BoardEntry();
            b.boardId = in.readByte();
            b.nPlayer = in.readUnsignedByte();
            b.maxPlayer = in.readUnsignedByte();
            int flags = in.readUnsignedByte();
            b.hasPass = (flags & 1) != 0;
            b.playing = (flags & 2) != 0;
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
        s.deckCount = in.readUnsignedByte();
        s.currentTurnSeat = in.readByte();
        s.turnStage = in.readByte();
        s.turnRemainSec = in.readUnsignedByte();
        s.lastFiredSeat = in.readByte();
        s.lastFiredCard = in.readByte();
        s.firstHaSeat = in.readByte();
        s.canLowerOrSend = in.readBoolean();

        int handLen = in.readUnsignedByte();
        s.myHand = new byte[handLen];
        for (int i = 0; i < handLen; ++i) {
            s.myHand[i] = in.readByte();
        }
        int eatenLen = in.readUnsignedByte();
        s.myEaten = new byte[eatenLen];
        for (int i = 0; i < eatenLen; ++i) {
            s.myEaten[i] = in.readByte();
        }
        s.canEatNow = in.readBoolean();

        s.seats = new SeatInfo[4];
        for (int i = 0; i < 4; ++i) {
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
                seat.handCount = in.readUnsignedByte();

                int fLen = in.readUnsignedByte();
                seat.fired = new byte[fLen];
                for (int j = 0; j < fLen; ++j) {
                    seat.fired[j] = in.readByte();
                }

                int eLen = in.readUnsignedByte();
                seat.eaten = new byte[eLen];
                for (int j = 0; j < eLen; ++j) {
                    seat.eaten[j] = in.readByte();
                }

                int pLen = in.readUnsignedByte();
                seat.loweredPhoms = new byte[pLen][];
                for (int j = 0; j < pLen; ++j) {
                    int gLen = in.readUnsignedByte();
                    seat.loweredPhoms[j] = new byte[gLen];
                    for (int k = 0; k < gLen; ++k) {
                        seat.loweredPhoms[j][k] = in.readByte();
                    }
                }

                int rLen = in.readUnsignedByte();
                seat.revealedHand = new byte[rLen];
                for (int j = 0; j < rLen; ++j) {
                    seat.revealedHand[j] = in.readByte();
                }
                s.seats[i] = seat;
            }
        }

        s.hasLastResult = in.readBoolean();
        if (s.hasLastResult) {
            s.lastBanner = in.readUTF();
            s.resultNames = new String[4];
            s.resultScores = new int[4];
            s.resultMoney = new long[4];
            s.resultTags = new String[4];
            for (int i = 0; i < 4; ++i) {
                s.resultNames[i] = in.readUTF();
                s.resultScores[i] = in.readInt();
                s.resultMoney[i] = in.readLong();
                s.resultTags[i] = in.readUTF();
            }
        }
        s.toast = in.readUTF();
        if (in.available() > 0) {
            s.eventType = in.readByte();
            s.eventActorSeat = in.readByte();
            s.eventVictimSeat = in.readByte();
            s.eventCard = in.readByte();
            s.eventXu = in.readLong();
            s.eventTag = in.readUTF();
        }
        return s;
    }

    public static final class RoomEntry {
        public byte id;
        public byte level;
        public byte freeLevel;
        public String name = "";
        public long minBet;
        public long maxBet;
        public int activePlayers;
        public int boardCount;
    }

    public static final class BoardEntry {
        public byte boardId;
        public int nPlayer;
        public int maxPlayer;
        public boolean hasPass;
        public boolean playing;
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
        public int handCount;
        public byte[] fired = new byte[0];
        public byte[] eaten = new byte[0];
        public byte[][] loweredPhoms = new byte[0][];
        public byte[] revealedHand = new byte[0];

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
        public int mySeat = -1;
        public int deckCount;
        public int currentTurnSeat = -1;
        public int turnStage;
        public int turnRemainSec;
        public int lastFiredSeat = -1;
        public byte lastFiredCard = -1;
        public int firstHaSeat = -1;
        public boolean canLowerOrSend;
        public byte[] myHand = new byte[0];
        public byte[] myEaten = new byte[0];
        public boolean canEatNow;
        public SeatInfo[] seats = new SeatInfo[4];
        public boolean hasLastResult;
        public String lastBanner = "";
        public String[] resultNames = new String[4];
        public int[] resultScores = new int[4];
        public long[] resultMoney = new long[4];
        public String[] resultTags = new String[4];
        public String toast = "";
        public int eventType = EVENT_NONE;
        public int eventActorSeat = -1;
        public int eventVictimSeat = -1;
        public byte eventCard = -1;
        public long eventXu = 0L;
        public String eventTag = "";
    }
}
