package tab.tab2;

import java.io.DataInputStream;
import java.util.Hashtable;
import java.util.Vector;

/**
 * Bo xu ly goi tin & bo nho dem cho He thong Chat da kenh (CMD = -82).
 * Kenh: 0 = He thong, 1 = Kenh the gioi, 2 = Biet doi, 3 = Sanh chung, 4 = Tin nhan rieng.
 */
public final class WorldChatHandler {
    public static final int CMD_WORLD_CHAT = -82;
    public static final int MAGIC = 0x4348; // "CH"
    public static final int VERSION = 1;

    public static final byte CH_SYSTEM = 0;
    public static final byte CH_WORLD = 1;
    public static final byte CH_CLAN = 2;
    public static final byte CH_PUBLIC = 3;
    public static final byte CH_PRIVATE = 4;
    public static final int CHANNEL_COUNT = 5;

    public static final byte TYPE_TEXT = 0;
    public static final byte TYPE_ITEM = 1;
    public static final byte TYPE_LOCATION = 2;
    public static final byte TYPE_VOICE = 3;

    public static final byte C2S_SYNC = 0;
    public static final byte C2S_SEND = 1;
    public static final byte C2S_SEND_PM = 2;
    public static final byte C2S_SEND_VOICE = 3;
    public static final byte C2S_GET_VOICE = 4;

    public static final byte S2C_HISTORY = 0;
    public static final byte S2C_MSG = 1;
    public static final byte S2C_ERROR = 2;
    public static final byte S2C_VOICE_DATA = 3;

    private static final int MAX_LOCAL_MSGS = 60;
    private static final int MAX_VOICE_CACHE = 40;

    public static final class ChatMessage {
        public int msgId;
        public byte channel;
        public byte msgType;
        public int senderId;
        public String senderName;
        public byte senderCharId;
        public int senderLevel;
        public short senderClanId;
        public String text;
        public long timestamp;
        public byte itemKind;
        public short itemIconId;
        public byte upgradeLevel;
        public String itemName;
        public String itemDesc;
        public int voiceId;
        public byte voiceDurationSec;
    }

    private static final Object LOCK = new Object();
    private static final Vector[] CHANNELS = new Vector[CHANNEL_COUNT];
    private static final int[] UNREAD = new int[CHANNEL_COUNT];
    private static final Hashtable VOICE_CACHE = new Hashtable();
    private static final Vector VOICE_CACHE_ORDER = new Vector();
    private static volatile int pendingPlayVoiceId = -1;
    private static volatile int pendingPlayDuration = 3;
    private static int localMsgSeq = -1;
    private static boolean syncedOnce = false;

    static {
        for (int i = 0; i < CHANNEL_COUNT; ++i) {
            CHANNELS[i] = new Vector();
        }
    }

    private WorldChatHandler() {
    }

    public static void resetSession() {
        synchronized (LOCK) {
            for (int i = 0; i < CHANNEL_COUNT; ++i) {
                CHANNELS[i].removeAllElements();
                UNREAD[i] = 0;
            }
            syncedOnce = false;
            VOICE_CACHE.clear();
            VOICE_CACHE_ORDER.removeAllElements();
            pendingPlayVoiceId = -1;
        }
        VoiceChatManager.resetSession();
        LiveVoiceManager.resetSession();
        WorldChatScreen.resetSession();
        UnifiedShopScreen.resetSession();
        FormulaCraftScreen.resetSession();
        EquipConvertScreen.resetSession();
        PetConvertScreen.resetSession();
    }

    public static boolean isFetchingVoice(int voiceId) {
        return voiceId > 0 && pendingPlayVoiceId == voiceId;
    }

    public static void playOrFetchVoice(int voiceId, int durationSec) {
        if (voiceId <= 0) {
            return;
        }
        if (VoiceChatManager.isPlaying(voiceId)) {
            VoiceChatManager.stopPlayback();
            return;
        }
        byte[] cached = null;
        synchronized (LOCK) {
            Object obj = VOICE_CACHE.get(Integer.valueOf(voiceId));
            if (obj instanceof byte[]) {
                cached = (byte[]) obj;
            }
        }
        if (cached != null && cached.length > 0) {
            pendingPlayVoiceId = -1;
            VoiceChatManager.playVoice(voiceId, cached, durationSec);
            return;
        }
        pendingPlayVoiceId = voiceId;
        pendingPlayDuration = durationSec > 0 ? durationSec : 3;
        ConnectionWatchdog.game_ConnectionWatchdog_a().requestWorldChatVoice(voiceId);
    }

    public static void requestSyncIfNeeded() {
        if (!syncedOnce) {
            syncedOnce = true;
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendWorldChatSync();
        }
    }

    public static void forceSync() {
        syncedOnce = true;
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendWorldChatSync();
    }

    public static Vector getChannelSnapshot(int ch) {
        Vector copy = new Vector();
        if (ch < 0 || ch >= CHANNEL_COUNT) {
            return copy;
        }
        synchronized (LOCK) {
            Vector src = CHANNELS[ch];
            for (int i = 0; i < src.size(); ++i) {
                copy.addElement(src.elementAt(i));
            }
        }
        return copy;
    }

    public static int getUnread(int ch) {
        if (ch < 0 || ch >= CHANNEL_COUNT) {
            return 0;
        }
        synchronized (LOCK) {
            return UNREAD[ch];
        }
    }

    public static int getTotalUnread() {
        int total = 0;
        synchronized (LOCK) {
            for (int i = 0; i < CHANNEL_COUNT; ++i) {
                total += UNREAD[i];
            }
        }
        return total;
    }

    public static void markChannelRead(int ch) {
        if (ch < 0 || ch >= CHANNEL_COUNT) {
            return;
        }
        synchronized (LOCK) {
            UNREAD[ch] = 0;
        }
    }

    public static void pushLocalSystemMessage(String text) {
        if (text == null || text.trim().length() == 0) {
            return;
        }
        ChatMessage m = new ChatMessage();
        m.msgId = localMsgSeq--;
        m.channel = CH_SYSTEM;
        m.msgType = TYPE_TEXT;
        m.senderId = 0;
        m.senderName = "H\u1ec7 th\u1ed1ng";
        m.senderCharId = 0;
        m.senderLevel = 0;
        m.senderClanId = 0;
        m.text = text.trim();
        m.timestamp = System.currentTimeMillis();
        m.itemName = "";
        m.itemDesc = "";
        appendMessage(m, true);
    }

    public static void pushLocalPublicMessage(int senderId, String senderName, byte charId, int level, short clanId, String text) {
        if (text == null || text.trim().length() == 0) {
            return;
        }
        ChatMessage m = new ChatMessage();
        m.msgId = localMsgSeq--;
        m.channel = CH_PUBLIC;
        m.msgType = TYPE_TEXT;
        m.senderId = senderId;
        m.senderName = senderName != null ? senderName : "";
        m.senderCharId = charId;
        m.senderLevel = level;
        m.senderClanId = clanId;
        m.text = text.trim();
        m.timestamp = System.currentTimeMillis();
        m.itemName = "";
        m.itemDesc = "";
        appendMessage(m, true);
    }

    private static void appendMessage(ChatMessage msg, boolean countUnread) {
        if (msg == null || msg.channel < 0 || msg.channel >= CHANNEL_COUNT) {
            return;
        }
        boolean screenWatchingThis = WorldChatScreen.isOpenOnChannel(msg.channel);
        int myId = (TerrainMidlet.myInfo != null) ? TerrainMidlet.myInfo.var_int_a : -999999;
        synchronized (LOCK) {
            Vector list = CHANNELS[msg.channel];
            if (msg.msgId > 0) {
                for (int i = list.size() - 1; i >= 0; --i) {
                    ChatMessage ex = (ChatMessage) list.elementAt(i);
                    if (ex.msgId == msg.msgId) {
                        return;
                    }
                }
            }
            list.addElement(msg);
            while (list.size() > MAX_LOCAL_MSGS) {
                list.removeElementAt(0);
            }
            if (countUnread && !screenWatchingThis && msg.senderId != myId) {
                if (UNREAD[msg.channel] < 99) {
                    UNREAD[msg.channel]++;
                }
            }
        }
        if (msg.msgType == TYPE_ITEM && msg.itemKind == 1 && msg.itemIconId >= 0 && !GameHelper37.boolean_a(msg.itemIconId)) {
            ConnectionWatchdog.game_ConnectionWatchdog_a().a((byte) 0, msg.itemIconId, (byte) -1);
        }
        WorldChatScreen.onChannelUpdated(msg.channel);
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
            int magic = in.readUnsignedShort();
            if (magic != MAGIC) {
                return;
            }
            int version = in.readUnsignedByte();
            if (version != VERSION) {
                return;
            }
            byte sub = in.readByte();
            switch (sub) {
                case S2C_HISTORY: {
                    byte ch = in.readByte();
                    int count = in.readUnsignedShort();
                    if (ch >= 0 && ch < CHANNEL_COUNT) {
                        Vector incoming = new Vector();
                        for (int i = 0; i < count; ++i) {
                            ChatMessage rec = readRecord(in);
                            incoming.addElement(rec);
                            if (rec.msgType == TYPE_ITEM && rec.itemKind == 1 && rec.itemIconId >= 0 && !GameHelper37.boolean_a(rec.itemIconId)) {
                                ConnectionWatchdog.game_ConnectionWatchdog_a().a((byte) 0, rec.itemIconId, (byte) -1);
                            }
                        }
                        synchronized (LOCK) {
                            Vector list = CHANNELS[ch];
                            // Giu lai tin nhan local (msgId < 0) neu co, chi thay phan server history
                            if (incoming.size() > 0) {
                                list.removeAllElements();
                                for (int i = 0; i < incoming.size(); ++i) {
                                    list.addElement(incoming.elementAt(i));
                                }
                            }
                        }
                        WorldChatScreen.onChannelUpdated(ch);
                    }
                    return;
                }
                case S2C_MSG: {
                    ChatMessage rec = readRecord(in);
                    appendMessage(rec, true);
                    return;
                }
                case S2C_ERROR: {
                    String err = in.readUTF();
                    if (err != null && err.length() > 0) {
                        GameCanvas.void_a(err);
                    }
                    return;
                }
                case S2C_VOICE_DATA: {
                    int voiceId = in.readInt();
                    int dur = in.readUnsignedByte();
                    int len = in.readInt();
                    if (len > 0 && len <= 65536) {
                        byte[] data = new byte[len];
                        in.readFully(data);
                        synchronized (LOCK) {
                            Integer key = Integer.valueOf(voiceId);
                            if (!VOICE_CACHE.containsKey(key)) {
                                VOICE_CACHE_ORDER.addElement(key);
                            }
                            VOICE_CACHE.put(key, data);
                            while (VOICE_CACHE_ORDER.size() > MAX_VOICE_CACHE) {
                                Object oldest = VOICE_CACHE_ORDER.elementAt(0);
                                VOICE_CACHE_ORDER.removeElementAt(0);
                                VOICE_CACHE.remove(oldest);
                            }
                        }
                        if (voiceId == pendingPlayVoiceId) {
                            int playDur = dur > 0 ? dur : pendingPlayDuration;
                            pendingPlayVoiceId = -1;
                            VoiceChatManager.playVoice(voiceId, data, playDur);
                        }
                    } else if (voiceId == pendingPlayVoiceId) {
                        pendingPlayVoiceId = -1;
                        GameCanvas.void_a("Tin nh\u1eafn tho\u1ea1i n\u00e0y \u0111\u00e3 h\u1ebft h\u1ea1n.");
                    }
                    return;
                }
            }
        } catch (Throwable t) {
            // Bo qua goi tin loi
        }
    }

    private static ChatMessage readRecord(DataInputStream in) throws Exception {
        ChatMessage m = new ChatMessage();
        m.msgId = in.readInt();
        m.channel = in.readByte();
        m.msgType = in.readByte();
        m.senderId = in.readInt();
        m.senderName = in.readUTF();
        m.senderCharId = in.readByte();
        m.senderLevel = in.readInt();
        m.senderClanId = in.readShort();
        m.text = in.readUTF();
        m.timestamp = in.readLong();
        if (m.msgType == TYPE_ITEM) {
            m.itemKind = in.readByte();
            m.itemIconId = in.readShort();
            m.upgradeLevel = in.readByte();
            m.itemName = in.readUTF();
            m.itemDesc = in.readUTF();
        } else if (m.msgType == TYPE_VOICE) {
            m.voiceId = in.readInt();
            m.voiceDurationSec = in.readByte();
            m.itemName = "";
            m.itemDesc = "";
        } else {
            m.itemName = "";
            m.itemDesc = "";
        }
        return m;
    }
}
