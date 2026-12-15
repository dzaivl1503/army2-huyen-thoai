package tab.tab2;

import java.io.DataInputStream;
import javax.microedition.lcdui.Image;

/**
 * Bo xu ly goi tin Minigame Lat Hinh (Cmd = -83).
 */
public final class FlipCardHandler {
    public static final int CMD_FLIP_CARD = -83;

    public static final byte C2S_OPEN = 0;
    public static final byte C2S_FLIP = 1;
    public static final byte C2S_EXP_FLIP = 10;

    public static final byte S2C_OPEN = 0;
    public static final byte S2C_RESULT = 1;
    public static final byte S2C_ERROR = 2;
    public static final byte S2C_EXP_OPEN = 10;
    public static final byte S2C_EXP_UPDATE = 11;
    public static final byte S2C_EXP_REVEAL_ALL = 12;
    public static final byte S2C_GROUND_FIRES = 13;
    public static final byte S2C_DRAGON_ACTION = 14;

    public static final byte KIND_SPECIAL = 0;
    public static final byte KIND_DISGUISE = 1;
    public static final byte KIND_XU = 2;

    public static final int CARD_COUNT = 9;

    public static final class ExpCardInfo {
        public byte kind;
        public short itemId;
        public int amount;
        public boolean vip;
        public String name;
        public String detail;
        public String pickerName;
        public Image icon;
        public boolean iconRequested;
    }

    public static final class CardInfo {
        public byte kind;
        public short itemId;
        public short quantity;
        public byte charId;
        public byte equipType;
        public short equipIndex;
        public String name;
        public String detail;
        public byte uniformPct;
        public short expirationDays;
        public ItemTemplate item;
    }

    private FlipCardHandler() {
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
            byte sub = in.readByte();
            switch (sub) {
                case S2C_OPEN: {
                    int costLuong = in.readInt();
                    FlipCardScreen.openFromServer(costLuong);
                    return;
                }
                case S2C_RESULT: {
                    byte pickedIdx = in.readByte();
                    long remainLuong = in.readLong();
                    String summary = in.readUTF();
                    if (TerrainMidlet.myInfo != null) {
                        TerrainMidlet.myInfo.e = remainLuong;
                    }
                    CardInfo[] cards = new CardInfo[CARD_COUNT];
                    for (int i = 0; i < CARD_COUNT; ++i) {
                        CardInfo c = new CardInfo();
                        c.kind = in.readByte();
                        if (c.kind == KIND_DISGUISE) {
                            c.charId = in.readByte();
                            c.equipType = in.readByte();
                            c.equipIndex = in.readShort();
                            c.name = in.readUTF();
                            c.uniformPct = in.readByte();
                            c.expirationDays = in.readShort();
                            c.quantity = 1;
                            c.detail = "";
                            c.item = buildDisguiseItem(c);
                        } else {
                            c.itemId = in.readShort();
                            c.quantity = in.readShort();
                            c.name = in.readUTF();
                            c.detail = in.readUTF();
                            c.item = buildSpecialItem(c);
                        }
                        cards[i] = c;
                    }
                    FlipCardScreen.onFlipResult(pickedIdx, remainLuong, summary, cards);
                    return;
                }
                case S2C_ERROR: {
                    String err = in.readUTF();
                    if (ExpeditionFlipScreen.isActive()) {
                        ExpeditionFlipScreen.onError(err);
                    } else {
                        FlipCardScreen.onFlipError(err);
                    }
                    return;
                }
                case S2C_EXP_OPEN: {
                    int sessionId = in.readInt();
                    int cardCount = in.readByte() & 0xFF;
                    int durationSec = in.readByte() & 0xFF;
                    int freeLeft = in.readByte() & 0xFF;
                    int paidLeft = in.readByte() & 0xFF;
                    int paidCostXu = in.readInt();
                    String title = in.readUTF();
                    ExpeditionFlipScreen.openFromServer(sessionId, cardCount, durationSec, freeLeft, paidLeft, paidCostXu, title);
                    return;
                }
                case S2C_EXP_UPDATE: {
                    int sessionId = in.readInt();
                    int cardIdx = in.readByte() & 0xFF;
                    ExpCardInfo card = readExpCard(in);
                    int myFreeLeft = in.readByte() & 0xFF;
                    int myPaidLeft = in.readByte() & 0xFF;
                    String toast = in.readUTF();
                    ExpeditionFlipScreen.onCardFlipped(sessionId, cardIdx, card, myFreeLeft, myPaidLeft, toast);
                    return;
                }
                case S2C_EXP_REVEAL_ALL: {
                    int sessionId = in.readInt();
                    int count = in.readByte() & 0xFF;
                    ExpCardInfo[] all = new ExpCardInfo[count];
                    for (int i = 0; i < count; ++i) {
                        all[i] = readExpCard(in);
                    }
                    ExpeditionFlipScreen.onRevealAll(sessionId, all);
                    return;
                }
                case S2C_GROUND_FIRES: {
                    int count = in.readByte() & 0xFF;
                    short[] xs = new short[count];
                    short[] ys = new short[count];
                    short[] rs = new short[count];
                    byte[] ts = new byte[count];
                    for (int i = 0; i < count; ++i) {
                        xs[i] = in.readShort();
                        ys[i] = in.readShort();
                        rs[i] = in.readShort();
                        ts[i] = in.readByte();
                    }
                    BattleScreen.setGroundFires(xs, ys, rs, ts);
                    return;
                }
                case S2C_DRAGON_ACTION: {
                    byte bossIdx = in.readByte();
                    byte actionType = in.readByte();
                    byte facingDir = in.readByte();
                    short targetX = in.readShort();
                    short targetY = in.readShort();
                    PopupDialog.onDragonAction(bossIdx, actionType, facingDir, targetX, targetY);
                    return;
                }
            }
        } catch (Throwable t) {
            // Bo qua goi tin loi
        }
    }

    private static ExpCardInfo readExpCard(DataInputStream in) throws Exception {
        ExpCardInfo c = new ExpCardInfo();
        c.kind = in.readByte();
        c.itemId = in.readShort();
        c.amount = in.readInt();
        c.vip = in.readBoolean();
        c.name = in.readUTF();
        c.detail = in.readUTF();
        c.pickerName = in.readUTF();
        if (c.kind == KIND_SPECIAL) {
            if (GameHelper37.boolean_a(c.itemId)) {
                c.icon = GameHelper37.javax_microedition_lcdui_Image_a(c.itemId);
            } else {
                c.iconRequested = true;
                ConnectionWatchdog.game_ConnectionWatchdog_a().a((byte) 0, c.itemId, (byte) -1);
            }
        }
        return c;
    }

    private static ItemTemplate buildSpecialItem(CardInfo c) {
        ItemTemplate item = new ItemTemplate();
        item.var_boolean_d = true;
        item.var_short_a = c.itemId;
        item.var_short_b = c.itemId;
        item.var_java_lang_String_a = c.name != null ? c.name : "";
        item.var_java_lang_String_b = c.detail != null ? c.detail : "";
        item.var_int_b = c.quantity;
        if (GameHelper37.boolean_a(item.var_short_a)) {
            item.var_javax_microedition_lcdui_Image_a = GameHelper37.javax_microedition_lcdui_Image_a(item.var_short_a);
        } else {
            ConnectionWatchdog.game_ConnectionWatchdog_a().a((byte) 0, item.var_short_a, (byte) -1);
        }
        return item;
    }

    private static ItemTemplate buildDisguiseItem(CardInfo c) {
        ItemTemplate tpl = EquipSlotSet.b(c.charId, c.equipType, c.equipIndex);
        ItemTemplate item = new ItemTemplate();
        if (tpl != null) {
            item.var_short_a = tpl.var_short_a;
            item.var_short_arr_a = tpl.var_short_arr_a;
            item.var_short_arr_b = tpl.var_short_arr_b;
            item.var_byte_arr_a = tpl.var_byte_arr_a;
            item.var_byte_arr_b = tpl.var_byte_arr_b;
            item.var_byte_arr_c = tpl.var_byte_arr_c;
            item.var_byte_arr_d = tpl.var_byte_arr_d;
            item.var_short_b = tpl.var_short_b;
            item.var_byte_a = tpl.var_byte_a;
            item.var_byte_f = tpl.var_byte_f;
        } else {
            item.var_short_a = c.equipIndex;
            item.var_byte_a = c.equipType;
        }
        item.var_byte_b = c.charId;
        item.var_java_lang_String_a = c.name != null ? c.name : "Cải trang";
        item.var_byte_d = 1;
        item.var_boolean_d = false;
        item.var_boolean_e = (c.expirationDays < 0);
        item.var_byte_e = (byte) (c.expirationDays > 0 ? c.expirationDays : 0);
        item.var_int_b = 1;
        item.void_b();
        int pct = c.uniformPct;
        item.a(new int[]{0, pct, 0, pct, 0, pct, 0, pct, 0, pct});
        return item;
    }
}
