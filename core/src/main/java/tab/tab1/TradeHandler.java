package tab.tab1;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.Vector;

/**
 * Bo xu ly goi tin Giao Dich kieu NSO (CMD = -85).
 */
public final class TradeHandler {
    public static final int CMD_TRADE = -85;
    public static final int MAGIC = 21586; // 0x5452 "TR"
    public static final int VERSION = 1;

    public static final int C2S_INVITE = 0;
    public static final int C2S_ACCEPT = 1;
    public static final int C2S_DECLINE = 2;
    public static final int C2S_UPDATE_OFFER = 3;
    public static final int C2S_LOCK = 4;
    public static final int C2S_CONFIRM = 5;
    public static final int C2S_CANCEL = 6;
    public static final int C2S_SET_STEP = 7;
    public static final int C2S_SET_BLACKSMITH_BUSY = 8;

    public static final int S2C_INVITE = 0;
    public static final int S2C_OPEN = 1;
    public static final int S2C_STATE = 2;
    public static final int S2C_CLOSED = 3;
    public static final int S2C_NOTICE = 4;

    public static final byte KIND_EQUIP = 0;
    public static final byte KIND_SPECIAL = 1;

    public static final class TradeSlotItem {
        public byte kind; // 0 = equip, 1 = special
        public int idOrKey;
        public int quantity;
        public ItemTemplate item;
    }

    private TradeHandler() {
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
            int sub = in.readUnsignedByte();
            switch (sub) {
                case S2C_INVITE: {
                    final int fromUserId = in.readInt();
                    final String fromName = in.readUTF();
                    if (BlacksmithScreen.isOpen() || FormulaCraftScreen.isOpen() || EquipConvertScreen.isOpen() || PetConvertScreen.isOpen()) {
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeDecline(fromUserId);
                        return;
                    }
                    IActionListener acceptAction = new IActionListener() {
                        public void a() {
                            GameCanvas.d();
                            ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeAccept(fromUserId);
                        }
                    };
                    IActionListener declineAction = new IActionListener() {
                        public void a() {
                            GameCanvas.d();
                            ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeDecline(fromUserId);
                        }
                    };
                    GameCanvas.var_game_GameHelper20_a.a(
                        "Ng\u01b0\u1eddi ch\u01a1i " + fromName + " mu\u1ed1n giao d\u1ecbch v\u1edbi b\u1ea1n. \u0110\u1ed3ng \u00fd?",
                        new GameCommand("\u0110\u1ed3ng \u00fd", acceptAction),
                        new GameCommand("", acceptAction),
                        new GameCommand("T\u1eeb ch\u1ed1i", declineAction));
                    GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_GameHelper20_a;
                    return;
                }
                case S2C_OPEN: {
                    int tradeId = in.readInt();
                    int partnerId = in.readInt();
                    String partnerName = in.readUTF();
                    int lockDelayMs = in.readInt();
                    int inUseCount = in.readUnsignedShort();
                    int[] inUseKeys = new int[inUseCount];
                    for (int i = 0; i < inUseCount; ++i) {
                        inUseKeys[i] = in.readInt();
                    }
                    TradeScreen.openFromServer(tradeId, partnerId, partnerName, lockDelayMs, inUseKeys);
                    return;
                }
                case S2C_STATE: {
                    int tradeId = in.readInt();
                    int myStep = in.readUnsignedByte();
                    long myXu = in.readLong();
                    Vector myItems = readOfferItems(in);
                    int partnerStep = in.readUnsignedByte();
                    long partnerXu = in.readLong();
                    Vector partnerItems = readOfferItems(in);
                    int lockRemainMs = in.readInt();
                    int confirmRemainMs = in.readInt();
                    TradeScreen.onStateUpdate(tradeId, myStep, myXu, myItems,
                        partnerStep, partnerXu, partnerItems, lockRemainMs, confirmRemainMs);
                    return;
                }
                case S2C_CLOSED: {
                    int tradeId = in.readInt();
                    boolean success = in.readByte() != 0;
                    String text = in.readUTF();
                    TradeScreen.onClosed(tradeId, success, text);
                    return;
                }
                case S2C_NOTICE: {
                    String text = in.readUTF();
                    if (text != null && text.length() > 0) {
                        GameCanvas.void_a(text);
                    }
                    return;
                }
            }
        } catch (Throwable t) {
            // Bo qua goi tin loi, khong crash client
        }
    }

    private static Vector readOfferItems(DataInputStream in) throws IOException {
        int count = in.readUnsignedByte();
        Vector list = new Vector();
        for (int i = 0; i < count; ++i) {
            TradeSlotItem slot = new TradeSlotItem();
            slot.kind = in.readByte();
            slot.idOrKey = in.readInt();
            slot.quantity = in.readInt();
            if (slot.kind == KIND_EQUIP) {
                byte charId = in.readByte();
                byte equipType = in.readByte();
                short equipIndex = in.readShort();
                String name = in.readUTF();
                int statCount = in.readUnsignedByte();
                int[] statVals = new int[statCount];
                for (int s = 0; s < statCount; ++s) {
                    statVals[s] = in.readInt();
                }
                byte remDays = in.readByte();
                byte emptySlots = in.readByte();
                byte isDisguise = in.readByte();
                int vipLevel = in.readUnsignedByte();
                byte upgradeLevel = in.readByte();
                boolean isPermanent = in.readBoolean();
                int numHoles = in.readUnsignedByte();
                int[] gemSlots = new int[numHoles];
                for (int h = 0; h < numHoles; ++h) {
                    gemSlots[h] = in.readInt();
                }
                ItemTemplate tpl = EquipSlotSet.b(charId, equipType, equipIndex);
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
                    item.var_short_a = equipIndex;
                    item.var_byte_a = equipType;
                }
                item.var_byte_b = charId;
                item.var_int_a = slot.idOrKey;
                item.var_java_lang_String_a = name;
                item.var_byte_e = remDays;
                item.var_byte_c = emptySlots;
                item.var_byte_d = isDisguise;
                item.var_int_g = vipLevel;
                item.h = upgradeLevel;
                item.var_boolean_e = isPermanent || remDays < 0;
                item.var_java_lang_String_c = "";
                item.var_int_arr_c = gemSlots;
                item.var_boolean_d = false;
                item.var_int_b = 1;
                item.void_b();
                item.a(statVals);
                slot.item = item;
            } else {
                String name = in.readUTF();
                String detail = in.readUTF();
                ItemTemplate item = new ItemTemplate();
                item.var_boolean_d = true;
                item.var_short_a = (short) slot.idOrKey;
                item.var_short_b = (short) slot.idOrKey;
                item.var_java_lang_String_a = name;
                item.var_java_lang_String_b = detail;
                item.var_int_b = slot.quantity;
                if (GameHelper37.boolean_a(item.var_short_a)) {
                    item.var_javax_microedition_lcdui_Image_a = GameHelper37.javax_microedition_lcdui_Image_a(item.var_short_a);
                } else {
                    ConnectionWatchdog.game_ConnectionWatchdog_a().a((byte) 0, item.var_short_a, (byte) -1);
                }
                slot.item = item;
            }
            list.addElement(slot);
        }
        return list;
    }
}
