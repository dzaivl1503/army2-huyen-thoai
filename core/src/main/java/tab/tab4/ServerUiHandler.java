package tab.tab4;

import java.io.DataInputStream;

/**
 * Bo giai ma goi tin Server-Driven UI & Display List v3 (CMD = -75, magic = 0x5355 "SU", version = 1).
 * Client chi chua bo thuc thi lenh ve tong quat; toan bo bo cuc & logic man hinh nam phia Server.
 */
public final class ServerUiHandler {

    public static final int CMD_SERVER_UI = -75;
    public static final int MAGIC = 0x5355;
    public static final int VERSION = 1;

    // C2S sub-commands
    public static final int C2S_OPEN = 1;
    public static final int C2S_ACTION = 2;
    public static final int C2S_CLOSE = 3;

    // S2C sub-commands
    public static final int S2C_RENDER = 1;
    public static final int S2C_CLOSE = 2;
    public static final int S2C_TOAST = 3;
    public static final int S2C_OPEN_LOCAL = 4;
    public static final int S2C_PROMPT_INPUT = 5;
    public static final int S2C_EFFECT = 6;
    public static final int S2C_POPUP_MENU = 7;

    // Generic VFX types for S2C_EFFECT
    public static final int EFFECT_CLEAR = 0;
    public static final int EFFECT_HAMMER = 1;
    public static final int EFFECT_FORGE = 2;
    public static final int EFFECT_FLIP_WAVE = 3;
    public static final int EFFECT_SPRITE_SPIN = 4;
    public static final int EFFECT_FLY_MONEY = 5;
    public static final int EFFECT_SLIDE_SPRITE = 6;

    // Render flags
    public static final int FLAG_KEEP_STATE = 1;
    public static final int FLAG_DIM_BG = 2;
    public static final int FLAG_OVERLAY_BG = 4;
    public static final int FLAG_RAW_DPAD = 8;
    public static final int FLAG_BLACKSMITH_BUSY = 16;

    // Raw D-pad action IDs sent to server when FLAG_RAW_DPAD is set
    public static final short ACT_KEY_LEFT = -10;
    public static final short ACT_KEY_RIGHT = -11;
    public static final short ACT_KEY_UP = -12;
    public static final short ACT_KEY_DOWN = -13;
    public static final short ACT_KEY_FIRE = -14;

    // Anchor modes
    public static final int ANCHOR_ABS = 0;
    public static final int ANCHOR_CENTER_X = 1;
    public static final int ANCHOR_PERCENT = 2;
    public static final int ANCHOR_FLOW = 3;

    // Primitive node types
    public static final int NODE_PANEL = 1;
    public static final int NODE_TEXT = 2;
    public static final int NODE_IMAGE = 3;
    public static final int NODE_BUTTON = 4;
    public static final int NODE_PROGRESS = 5;
    public static final int NODE_LIST_ROW = 6;
    public static final int NODE_INPUT_BTN = 7;
    public static final int NODE_SEPARATOR = 8;
    public static final int NODE_ARMY_MODAL = 9;
    public static final int NODE_ROUND_RECT = 10;
    public static final int NODE_SLOT_BOX = 11;
    public static final int NODE_ARROW = 12;
    public static final int NODE_CLIP_BEGIN = 13;
    public static final int NODE_CLIP_END = 14;
    public static final int NODE_WRAP_TEXT = 15;
    public static final int NODE_GAME_ICON = 16;
    public static final int NODE_AVATAR_BOX = 17;
    public static final int NODE_SPRITE_FRAME = 18;
    public static final int NODE_CHAR_SPRITE = 19;

    // Game icon kinds for NODE_GAME_ICON
    public static final int ICON_EQUIP_DBKEY = 0;
    public static final int ICON_EQUIP_DEF = 1;
    public static final int ICON_SPECIAL_ITEM = 2;
    public static final int ICON_FIGHT_ITEM = 3;
    public static final int ICON_CLAN_ITEM = 4;
    public static final int ICON_PET_UID = 5;
    public static final int ICON_AVATAR_GAME = 6;

    public static final int MAX_NODES = 512;

    public static final class UiNode {
        public int type;
        public int actionId;
        public int x, y, w, h;
        public int anchor;
        public int fontId;
        public int align;
        public int color1;
        public int color2;
        public int color3;
        public int color4;
        public int extra;
        public int extra2;
        public int extra3;
        public String text1;
        public String text2;
        public String text3;
        public int lx, ly, lw, lh;
    }

    public static final class UiDocument {
        public short screenId;
        public int flags;
        public int bgTopRgb;
        public int bgBottomRgb;
        public String headerTitle;
        public int headerTextRgb;
        public int headerBgRgb;
        public String leftLabel;
        public short leftActionId;
        public String centerLabel;
        public short centerActionId;
        public String rightLabel;
        public short rightActionId;
        public UiNode[] nodes;
    }

    private ServerUiHandler() {
    }

    public static void handleMessage(Message msg) {
        if (msg == null) return;
        try {
            DataInputStream in = msg.java_io_DataInputStream_a();
            if (in == null) return;
            if (in.readUnsignedShort() != MAGIC) return;
            if (in.readUnsignedByte() != VERSION) return;
            int sub = in.readUnsignedByte();

            if (sub == S2C_RENDER) {
                UiDocument doc = readDocument(in);
                if (doc != null) {
                    ServerUiScreen.onServerRender(doc);
                }
            } else if (sub == S2C_CLOSE) {
                short screenId = in.readShort();
                String toast = in.readUTF();
                ServerUiScreen.onServerClose(screenId, toast);
            } else if (sub == S2C_TOAST) {
                int rgb = in.readInt();
                String text = in.readUTF();
                ServerUiScreen.onServerToast(rgb, text);
            } else if (sub == S2C_OPEN_LOCAL) {
                String target = safeStr(in.readUTF());
                ServerUiScreen.onServerOpenLocal(target);
            } else if (sub == S2C_PROMPT_INPUT) {
                short screenId = in.readShort();
                short actionId = in.readShort();
                int maxLen = in.readUnsignedByte();
                String prompt = safeStr(in.readUTF());
                ServerUiScreen.onServerPromptInput(screenId, actionId, maxLen, prompt);
            } else if (sub == S2C_EFFECT) {
                int effType = in.readUnsignedByte();
                int tx = in.readShort();
                int ty = in.readShort();
                int ts = in.readShort();
                int ax = in.readShort();
                int ay = in.readShort();
                int as = in.readShort();
                int iconId = in.readShort();
                boolean ok = (in.readUnsignedByte() != 0);
                String banner = safeStr(in.readUTF());
                ServerUiScreen.onServerEffect(effType, tx, ty, ts, ax, ay, as, iconId, ok, banner);
            } else if (sub == S2C_POPUP_MENU) {
                short screenId = in.readShort();
                int align = in.readUnsignedByte();
                int cnt = in.readUnsignedByte();
                if (cnt > 32) cnt = 32;
                short[] actIds = new short[cnt];
                String[] labels = new String[cnt];
                for (int i = 0; i < cnt; ++i) {
                    actIds[i] = in.readShort();
                    labels[i] = safeStr(in.readUTF());
                }
                ServerUiScreen.onServerPopupMenu(screenId, align, actIds, labels);
            }
        } catch (Throwable ignored) {
        }
    }

    private static UiDocument readDocument(DataInputStream in) throws Exception {
        UiDocument doc = new UiDocument();
        doc.screenId = in.readShort();
        doc.flags = in.readUnsignedByte();
        doc.bgTopRgb = in.readInt();
        doc.bgBottomRgb = in.readInt();
        doc.headerTitle = safeStr(in.readUTF());
        doc.headerTextRgb = in.readInt();
        doc.headerBgRgb = in.readInt();

        doc.leftLabel = safeStr(in.readUTF());
        doc.leftActionId = in.readShort();
        doc.centerLabel = safeStr(in.readUTF());
        doc.centerActionId = in.readShort();
        doc.rightLabel = safeStr(in.readUTF());
        doc.rightActionId = in.readShort();

        int count = in.readUnsignedShort();
        if (count > MAX_NODES) {
            return null;
        }
        UiNode[] nodes = new UiNode[count];
        for (int i = 0; i < count; ++i) {
            UiNode n = new UiNode();
            n.type = in.readUnsignedByte();
            if (n.type == NODE_PANEL) {
                n.x = in.readShort();
                n.y = in.readShort();
                n.w = in.readShort();
                n.h = in.readShort();
                n.anchor = in.readUnsignedByte();
                n.color1 = in.readInt();
                n.color2 = in.readInt();
                n.extra = in.readUnsignedByte();
            } else if (n.type == NODE_TEXT) {
                n.x = in.readShort();
                n.y = in.readShort();
                n.w = in.readShort();
                n.anchor = in.readUnsignedByte();
                n.fontId = in.readUnsignedByte();
                n.align = in.readUnsignedByte();
                n.color1 = in.readInt();
                n.text1 = safeStr(in.readUTF());
            } else if (n.type == NODE_IMAGE) {
                n.x = in.readShort();
                n.y = in.readShort();
                n.anchor = in.readUnsignedByte();
                n.text1 = safeStr(in.readUTF());
            } else if (n.type == NODE_BUTTON) {
                n.actionId = in.readShort();
                n.x = in.readShort();
                n.y = in.readShort();
                n.w = in.readShort();
                n.h = in.readShort();
                n.anchor = in.readUnsignedByte();
                n.color1 = in.readInt();
                n.color2 = in.readInt();
                n.color3 = in.readInt();
                n.color4 = in.readInt();
                n.text1 = safeStr(in.readUTF());
            } else if (n.type == NODE_PROGRESS) {
                n.x = in.readShort();
                n.y = in.readShort();
                n.w = in.readShort();
                n.h = in.readShort();
                n.anchor = in.readUnsignedByte();
                n.color1 = in.readInt();
                n.color2 = in.readInt();
                n.color3 = in.readInt();
                n.extra = in.readUnsignedByte();
                n.text1 = safeStr(in.readUTF());
            } else if (n.type == NODE_LIST_ROW) {
                n.actionId = in.readShort();
                n.h = in.readUnsignedByte();
                n.color1 = in.readInt();
                n.color2 = in.readInt();
                n.color3 = in.readInt();
                n.text1 = safeStr(in.readUTF());
                n.text2 = safeStr(in.readUTF());
                n.text3 = safeStr(in.readUTF());
                n.anchor = ANCHOR_FLOW;
            } else if (n.type == NODE_INPUT_BTN) {
                n.actionId = in.readShort();
                n.x = in.readShort();
                n.y = in.readShort();
                n.w = in.readShort();
                n.h = in.readShort();
                n.anchor = in.readUnsignedByte();
                n.color1 = in.readInt();
                n.color2 = in.readInt();
                n.color3 = in.readInt();
                n.text1 = safeStr(in.readUTF());
                n.text2 = safeStr(in.readUTF());
                n.extra = in.readUnsignedByte();
            } else if (n.type == NODE_SEPARATOR) {
                n.x = in.readShort();
                n.y = in.readShort();
                n.w = in.readShort();
                n.anchor = in.readUnsignedByte();
                n.color1 = in.readInt();
            } else if (n.type == NODE_ARMY_MODAL) {
                n.y = in.readShort();
                n.w = in.readShort();
                n.h = in.readShort();
                n.text1 = safeStr(in.readUTF());
                n.anchor = ANCHOR_ABS;
            } else if (n.type == NODE_ROUND_RECT) {
                n.actionId = in.readShort();
                n.x = in.readShort();
                n.y = in.readShort();
                n.w = in.readShort();
                n.h = in.readShort();
                n.extra = in.readUnsignedByte();
                n.color1 = in.readInt();
                n.color2 = in.readInt();
                n.anchor = ANCHOR_ABS;
            } else if (n.type == NODE_SLOT_BOX) {
                n.actionId = in.readShort();
                n.x = in.readShort();
                n.y = in.readShort();
                n.w = in.readUnsignedByte();
                n.h = n.w;
                n.extra = in.readUnsignedByte();
                n.color1 = in.readInt();
                n.extra2 = in.readInt();
                n.text1 = safeStr(in.readUTF());
                n.text2 = safeStr(in.readUTF());
                n.anchor = ANCHOR_ABS;
            } else if (n.type == NODE_ARROW) {
                n.actionId = in.readShort();
                n.x = in.readShort();
                n.y = in.readShort();
                n.extra = in.readUnsignedByte();
                n.color1 = in.readInt();
                n.w = 20;
                n.h = 20;
                n.anchor = ANCHOR_ABS;
            } else if (n.type == NODE_CLIP_BEGIN) {
                n.x = in.readShort();
                n.y = in.readShort();
                n.w = in.readShort();
                n.h = in.readShort();
                n.anchor = ANCHOR_ABS;
            } else if (n.type == NODE_CLIP_END) {
                n.anchor = ANCHOR_ABS;
            } else if (n.type == NODE_WRAP_TEXT) {
                n.x = in.readShort();
                n.y = in.readShort();
                n.w = in.readShort();
                n.fontId = in.readUnsignedByte();
                n.extra = in.readUnsignedByte();
                n.extra2 = in.readUnsignedByte();
                n.text1 = safeStr(in.readUTF());
                n.anchor = ANCHOR_ABS;
            } else if (n.type == NODE_GAME_ICON) {
                n.actionId = in.readShort();
                n.x = in.readShort();
                n.y = in.readShort();
                n.w = in.readUnsignedByte();     // size (0 = icon only, >0 = slot box + icon)
                n.h = n.w;
                n.fontId = in.readUnsignedByte(); // iconKind (0..6)
                n.extra2 = in.readInt();          // iconId
                n.extra3 = in.readInt();          // aux (e.g. preview upgrade level / flag)
                n.extra = in.readUnsignedByte();  // selected (1/0)
                n.color1 = in.readInt();          // highlightRgb (-1 = none)
                n.text1 = safeStr(in.readUTF());  // badgeText
                n.text2 = safeStr(in.readUTF());  // placeholderText / clan name / avatar label
                n.anchor = ANCHOR_ABS;
            } else if (n.type == NODE_AVATAR_BOX) {
                n.extra = in.readUnsignedByte();  // subType: 0=bg, 1=container, 2=pillBox, 3=softbar, 4=avatarNum, 5=avatarBorder
                n.x = in.readShort();
                n.y = in.readShort();
                n.w = in.readShort();
                n.h = in.readShort();
                n.text1 = safeStr(in.readUTF());
                n.anchor = ANCHOR_ABS;
            } else if (n.type == NODE_SPRITE_FRAME) {
                n.actionId = in.readShort();
                n.x = in.readShort();
                n.y = in.readShort();
                n.w = in.readShort();
                n.h = in.readShort();
                n.extra = in.readUnsignedByte();  // frameIdx (255 = full image)
                n.extra2 = in.readUnsignedByte(); // flags (1=center, 2=bounce, 4=blinkWhite, 8=blinkCyan, 16=selBorder)
                n.text1 = safeStr(in.readUTF());  // remote image path
                n.text2 = safeStr(in.readUTF());  // optional centered overlay text
                n.anchor = ANCHOR_ABS;
            } else if (n.type == NODE_CHAR_SPRITE) {
                n.x = in.readShort();
                n.y = in.readShort();
                n.extra = in.readUnsignedByte();  // dir
                n.extra2 = in.readUnsignedByte(); // charId
                n.extra3 = in.readInt();          // userId
                n.text1 = safeStr(in.readUTF());  // equip CSV "e0,e1,e2,e3,e4"
                n.anchor = ANCHOR_ABS;
            } else {
                return null;
            }
            nodes[i] = n;
        }
        doc.nodes = nodes;
        return doc;
    }

    private static String safeStr(String s) {
        if (s == null) return "";
        if (s.length() > 512) return s.substring(0, 512);
        return s;
    }
}
