package tab.tab3;

import java.util.Vector;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Man hinh Chat da kenh (He thong, Kenh the gioi, Biet doi, Sanh chung, Tin nhan rieng)
 * theo bo cuc sidebar + khung tin nhan bong bong avatar + thanh nhap co nut '+' va 'Gui',
 * su dung khung border & bang mau chuan cua Mobi Army 2.
 */
public final class WorldChatScreen extends BaseScreen {
    private static WorldChatScreen instance;

    // Bang mau chuan Mobi Army 2 (dong bo voi BlacksmithScreen / TradeScreen / BaseScreen)
    private static final int COL_PANEL_DARK = 0x17395E;
    private static final int COL_PANEL_MID = 0x24496D;
    private static final int COL_PANEL_STEEL = 0x3F6C9B;
    private static final int COL_PANEL_BORDER = 0x6A95BD;
    private static final int COL_CHAT_BG = 0x153152;
    private static final int COL_TAB_ACTIVE = 0x102845;
    private static final int COL_TAB_IDLE = 0x2A537E;
    private static final int COL_BUBBLE_SELF = 0x275888;
    private static final int COL_BUBBLE_SELF_BORDER = 0x74A8D8;
    private static final int COL_BUBBLE_OTHER = 0x1E4268;
    private static final int COL_BUBBLE_OTHER_BORDER = 0x5280AC;
    private static final int COL_BUBBLE_SYS = 0x223E5C;
    private static final int COL_INPUT_BG = 0x0F253E;
    private static final int COL_SELECT = 0xFFD889;
    private static final int COL_BADGE_RED = 0xE53935;
    private static final int COL_LOC_GREEN = 0x69F0AE;
    private static final int COL_ITEM_GOLD = 0xFFD54F;
    private static final int COL_VOICE_CYAN = 0x4FC3F7;

    private static final String[] TAB_LABELS = new String[]{
        "H\u1ec7 th\u1ed1ng",
        "Th\u1ebf gi\u1edbi",
        "Bi\u1ec7t \u0111\u1ed9i",
        "S\u1ea3nh chung",
        "Nh\u1eafn ri\u00eang"
    };

    private static final String[] TAB_TITLES = new String[]{
        "H\u1ec7 th\u1ed1ng",
        "K\u00eanh th\u1ebf gi\u1edbi",
        "Chat Bi\u1ec7t \u0111\u1ed9i",
        "S\u1ea3nh chung",
        "Tin nh\u1eafn ri\u00eang"
    };

    private static final String[] EMOJI_CODES = new String[]{
        ":)", ":D", "<3", ":(", ":o", ":*", ">_<", ":p"
    };
    private static final String[] EMOJI_LABELS = new String[]{
        ":) C\u01b0\u1eddi",
        ":D Vui v\u1ebb",
        "<3 Y\u00eau th\u00edch",
        ":( Bu\u1ed3n",
        ":o Ng\u1ea1c nhi\u00ean",
        ":* H\u00f4n gi\u00f3",
        ">_< T\u1ee9c gi\u1eadn",
        ":p Tr\u00eau ch\u1ecdc"
    };

    private BaseScreen prevScreen;
    private int activeChannel = WorldChatHandler.CH_WORLD;
    private String draftText = "";
    private String pmTargetName = "";
    private static final EquipSlotSet[] DEFAULT_CHAR_EQUIPS = new EquipSlotSet[11];
    private static final java.util.Hashtable AVATAR_CACHE = new java.util.Hashtable();

    private Vector cachedMsgs = new Vector();
    private int[] msgTopY = new int[0];
    private int[] msgHeight = new int[0];
    private int contentTotalH = 0;

    private int scrollY = 0;
    private int targetScrollY = 0;
    private int maxScrollY = 0;
    private boolean dragging = false;
    private int dragStartY = 0;
    private int dragBaseScroll = 0;
    private boolean autoScrollPending = true;

    // Bo cuc dong theo kich thuoc man hinh
    private int frameTiles;
    private int boxX, boxY, boxW, boxH;
    private int sideX, sideY, sideW, sideH;
    private int tabH;
    private int envBtnX, envBtnY, envBtnW, envBtnH;
    private int chatX, chatY, chatW, chatH;
    private int barX, barY, barW, barH;
    private int micX, micY, micW, micH;
    private int inputX, inputY, inputW, inputH;
    private int plusX, plusY, plusW, plusH;
    private int sendX, sendY, sendW, sendH;
    private int animTick = 0;

    private WorldChatScreen() {
    }

    public static WorldChatScreen getInstance() {
        if (instance == null) {
            instance = new WorldChatScreen();
        }
        return instance;
    }

    public static boolean isOpen() {
        return instance != null && GameCanvas.var_game_BaseScreen_a == instance;
    }

    public static boolean isOpenOnChannel(int ch) {
        return isOpen() && instance.activeChannel == ch;
    }

    public static void resetSession() {
        if (instance != null) {
            instance.cachedMsgs.removeAllElements();
            instance.draftText = "";
            instance.pmTargetName = "";
            instance.scrollY = 0;
            instance.targetScrollY = 0;
            instance.prevScreen = null;
        }
        AVATAR_CACHE.clear();
    }

    public static void open(BaseScreen parent) {
        open(parent, WorldChatHandler.CH_WORLD);
    }

    public static void open(BaseScreen parent, int channel) {
        WorldChatScreen scr = getInstance();
        BaseScreen cur = (parent != null) ? parent : GameCanvas.var_game_BaseScreen_a;
        if (cur != null && cur != scr) {
            scr.prevScreen = cur;
        } else if (scr.prevScreen == null) {
            scr.prevScreen = MenuScreen.var_game_MenuScreen_a;
        }
        if (scr.prevScreen == MenuScreen.var_game_MenuScreen_a && MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.var_boolean_b = true;
        }
        scr.activeChannel = clamp(channel, 0, WorldChatHandler.CHANNEL_COUNT - 1);
        WorldChatHandler.markChannelRead(scr.activeChannel);
        WorldChatHandler.forceSync();
        scr.reloadChannelMessages(true);
        scr.rebuildCommands();
        GameCanvas.d();
        scr.b_();
    }

    public static void onChannelUpdated(int ch) {
        if (instance == null || !isOpen()) {
            return;
        }
        if (instance.activeChannel == ch) {
            boolean nearBottom = (instance.maxScrollY - instance.scrollY) <= 28;
            WorldChatHandler.markChannelRead(ch);
            instance.reloadChannelMessages(nearBottom);
        }
    }

    public void closeScreen() {
        VoiceChatManager.cancelRecording();
        VoiceChatManager.stopPlayback();
        GameCanvas.d();
        BaseScreen back = (this.prevScreen != null) ? this.prevScreen : MenuScreen.var_game_MenuScreen_a;
        if (back == MenuScreen.var_game_MenuScreen_a && MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.var_boolean_b = false;
        }
        if (back != null) {
            back.b_();
        }
    }

    private void switchChannel(int ch) {
        ch = clamp(ch, 0, WorldChatHandler.CHANNEL_COUNT - 1);
        this.activeChannel = ch;
        WorldChatHandler.markChannelRead(ch);
        this.reloadChannelMessages(true);
        this.rebuildCommands();
    }

    private void reloadChannelMessages(boolean scrollToBottom) {
        this.cachedMsgs = WorldChatHandler.getChannelSnapshot(this.activeChannel);
        if (scrollToBottom) {
            this.autoScrollPending = true;
        }
    }

    private void rebuildCommands() {
        this.f = new GameCommand("\u0110\u1ed5i k\u00eanh", new IActionListener() {
            public void a() {
                switchChannel((activeChannel + 1) % WorldChatHandler.CHANNEL_COUNT);
            }
        });
        this.g = new GameCommand(this.activeChannel == WorldChatHandler.CH_SYSTEM ? "M\u1edbi nh\u1ea5t" : "Nh\u1eafn", new IActionListener() {
            public void a() {
                if (activeChannel == WorldChatHandler.CH_SYSTEM) {
                    autoScrollPending = true;
                } else if (draftText.length() > 0) {
                    sendDraftMessage();
                } else {
                    openDraftInput();
                }
            }
        });
        this.h = new GameCommand("\u0110\u00f3ng", new IActionListener() {
            public void a() {
                closeScreen();
            }
        });
    }

    // ------------------------------------------------------------------
    // Nhap tin nhan, gui tin, nut '+' (Emoji / Khoe do / Vi tri / PM)
    // ------------------------------------------------------------------

    private void openDraftInput() {
        if (this.activeChannel == WorldChatHandler.CH_SYSTEM) {
            GameCanvas.void_a("K\u00eanh H\u1ec7 th\u1ed1ng ch\u1ec9 hi\u1ec3n th\u1ecb th\u00f4ng b\u00e1o t\u1eeb m\u00e1y ch\u1ee7.");
            return;
        }
        if (this.activeChannel == WorldChatHandler.CH_PRIVATE && this.pmTargetName.length() == 0) {
            openPmTargetPicker(true);
            return;
        }
        String prompt = (this.activeChannel == WorldChatHandler.CH_PRIVATE)
                ? ("Nh\u1eafn ri\u00eang t\u1edbi " + this.pmTargetName + ":")
                : ("Nh\u1eadp tin nh\u1eafn (" + TAB_TITLES[this.activeChannel] + "):");
        GameCanvas.var_game_InputScreen_a.a(prompt, new IActionListener() {
            public void a() {
                String txt = GameCanvas.var_game_InputScreen_a.a.java_lang_String_a();
                GameCanvas.d();
                if (txt != null) {
                    draftText = txt.trim();
                    if (draftText.length() > 0) {
                        sendDraftMessage();
                    }
                }
            }
        }, new IActionListener() {
            public void a() {
                String txt = GameCanvas.var_game_InputScreen_a.a.java_lang_String_a();
                if (txt != null) {
                    draftText = txt.trim();
                }
                GameCanvas.d();
            }
        }, 0);
        GameCanvas.var_game_InputScreen_a.a.a(this.draftText);
        GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_InputScreen_a;
    }

    private void sendDraftMessage() {
        if (this.activeChannel == WorldChatHandler.CH_SYSTEM) {
            return;
        }
        String txt = (this.draftText != null) ? this.draftText.trim() : "";
        if (txt.length() == 0) {
            openDraftInput();
            return;
        }
        if (this.activeChannel == WorldChatHandler.CH_PRIVATE) {
            if (this.pmTargetName.length() == 0) {
                openPmTargetPicker(true);
                return;
            }
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendWorldChatPm(this.pmTargetName, txt);
        } else if (this.activeChannel == WorldChatHandler.CH_PUBLIC) {
            // Dong bo luon bong bong chat tren dau trong sanh chung + kenh public
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendTownChat(txt);
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendWorldChatText((byte) this.activeChannel, WorldChatHandler.TYPE_TEXT, txt);
        } else {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendWorldChatText((byte) this.activeChannel, WorldChatHandler.TYPE_TEXT, txt);
        }
        this.draftText = "";
        this.autoScrollPending = true;
    }

    private void openPmTargetPicker(final boolean thenOpenMsgInput) {
        GameCanvas.var_game_InputScreen_a.a("Nh\u1eadp t\u00ean ng\u01b0\u1eddi nh\u1eadn:", new IActionListener() {
            public void a() {
                String name = GameCanvas.var_game_InputScreen_a.a.java_lang_String_a();
                GameCanvas.d();
                if (name != null && name.trim().length() > 0) {
                    pmTargetName = name.trim();
                    if (thenOpenMsgInput) {
                        openDraftInput();
                    }
                }
            }
        }, new IActionListener() {
            public void a() {
                GameCanvas.d();
            }
        }, 0);
        GameCanvas.var_game_InputScreen_a.a.a(this.pmTargetName);
        GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_InputScreen_a;
    }

    private void openAttachMenu() {
        if (this.activeChannel == WorldChatHandler.CH_SYSTEM) {
            GameCanvas.void_a("K\u00eanh H\u1ec7 th\u1ed1ng ch\u1ec9 xem th\u00f4ng b\u00e1o.");
            return;
        }
        Vector cmds = new Vector();
        cmds.addElement(new GameCommand("Ghi \u00e2m tho\u1ea1i (Voice)", new IActionListener() {
            public void a() {
                toggleVoiceRecording();
            }
        }));
        cmds.addElement(new GameCommand("Bi\u1ec3u c\u1ea3m (Emoji)", new IActionListener() {
            public void a() {
                openEmojiMenu();
            }
        }));
        if (this.activeChannel != WorldChatHandler.CH_PRIVATE) {
            cmds.addElement(new GameCommand("Khoe trang b\u1ecb", new IActionListener() {
                public void a() {
                    openItemShareMenu();
                }
            }));
            cmds.addElement(new GameCommand("G\u1eedi v\u1ecb tr\u00ed hi\u1ec7n t\u1ea1i", new IActionListener() {
                public void a() {
                    sendCurrentLocation();
                }
            }));
        } else {
            cmds.addElement(new GameCommand("Ch\u1ecdn ng\u01b0\u1eddi nh\u1eadn", new IActionListener() {
                public void a() {
                    openPmTargetPicker(false);
                }
            }));
        }
        GameCanvas.var_game_GameHelper10_a.a(cmds, 0);
    }

    private void openEmojiMenu() {
        Vector cmds = new Vector();
        for (int i = 0; i < EMOJI_CODES.length; ++i) {
            final String code = EMOJI_CODES[i];
            cmds.addElement(new GameCommand(EMOJI_LABELS[i], new IActionListener() {
                public void a() {
                    if (draftText.length() > 0) {
                        draftText = draftText + " " + code;
                    } else {
                        draftText = code;
                    }
                    sendDraftMessage();
                }
            }));
        }
        GameCanvas.var_game_GameHelper10_a.a(cmds, 0);
    }

    private void openItemShareMenu() {
        Vector all = EquipScreen.var_java_util_Vector_a;
        if (all == null || all.size() == 0) {
            GameCanvas.void_a("H\u00e0nh trang ch\u01b0a c\u00f3 trang b\u1ecb \u0111\u1ec3 khoe.");
            return;
        }
        Vector cmds = new Vector();
        int shown = 0;
        for (int i = 0; i < all.size() && shown < 14; ++i) {
            final ItemTemplate it = (ItemTemplate) all.elementAt(i);
            if (it == null) continue;
            if (it.var_boolean_d && it.var_int_b <= 0) continue;
            String label = (it.var_java_lang_String_a != null ? it.var_java_lang_String_a : "V\u1eadt ph\u1ea9m");
            if (!it.var_boolean_d && it.h > 0) {
                label = label + " +" + it.h;
            }
            cmds.addElement(new GameCommand(label, new IActionListener() {
                public void a() {
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendWorldChatItem((byte) activeChannel, it);
                    autoScrollPending = true;
                }
            }));
            ++shown;
        }
        if (cmds.size() == 0) {
            GameCanvas.void_a("Kh\u00f4ng c\u00f3 v\u1eadt ph\u1ea9m \u0111\u1ec3 khoe.");
            return;
        }
        GameCanvas.var_game_GameHelper10_a.a(cmds, 0);
    }

    private void sendCurrentLocation() {
        String locTag = TownMapView.getInstance().getCurrentLocationTag();
        String msg = locTag + " ta \u0111ang \u1edf \u0111\u00e2y!";
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendWorldChatText(
                (byte) this.activeChannel, WorldChatHandler.TYPE_LOCATION, msg);
        this.autoScrollPending = true;
    }

    private void toggleVoiceRecording() {
        if (VoiceChatManager.isRecording()) {
            VoiceChatManager.stopRecordingAndSend();
            return;
        }
        if (this.activeChannel == WorldChatHandler.CH_SYSTEM) {
            GameCanvas.void_a("K\u00eanh H\u1ec7 th\u1ed1ng kh\u00f4ng h\u1ed7 tr\u1ee3 g\u1eedi tho\u1ea1i.");
            return;
        }
        if (this.activeChannel == WorldChatHandler.CH_PRIVATE && this.pmTargetName.length() == 0) {
            openPmTargetPicker(false);
            return;
        }
        final byte targetChannel = (byte) this.activeChannel;
        final String targetPm = (this.activeChannel == WorldChatHandler.CH_PRIVATE) ? this.pmTargetName : "";
        VoiceChatManager.startRecording(new VoiceChatManager.RecordCallback() {
            public void onVoiceRecorded(byte[] encodedData, int durationSec) {
                if (encodedData != null && encodedData.length > 0) {
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendWorldChatVoice(
                            targetChannel, targetPm, (byte) durationSec, encodedData);
                    autoScrollPending = true;
                }
            }

            public void onVoiceRecordError(String message) {
                if (message != null && message.length() > 0) {
                    GameCanvas.void_a(message);
                }
            }
        });
    }

    private void onMessageTapped(final WorldChatHandler.ChatMessage m) {
        if (m == null) {
            return;
        }
        if (m.msgType == WorldChatHandler.TYPE_VOICE) {
            WorldChatHandler.playOrFetchVoice(m.voiceId, m.voiceDurationSec);
            return;
        }
        if (m.msgType == WorldChatHandler.TYPE_ITEM) {
            String title = "<" + m.itemName + (m.upgradeLevel > 0 ? (" +" + m.upgradeLevel) : "") + ">";
            String body = (m.itemDesc != null && m.itemDesc.length() > 0) ? (title + "\n" + m.itemDesc) : title;
            GameCanvas.void_a(body);
            return;
        }
        int myId = (TerrainMidlet.myInfo != null) ? TerrainMidlet.myInfo.var_int_a : -1;
        if (m.senderId > 0 && m.senderId != myId && m.senderName != null && m.senderName.length() > 0) {
            String cleanName = m.senderName;
            int arrowIdx = cleanName.indexOf(" -> ");
            if (arrowIdx > 0) {
                cleanName = cleanName.substring(0, arrowIdx);
            }
            final String target = cleanName;
            Vector cmds = new Vector();
            cmds.addElement(new GameCommand("Nh\u1eafn ri\u00eang " + target, new IActionListener() {
                public void a() {
                    pmTargetName = target;
                    switchChannel(WorldChatHandler.CH_PRIVATE);
                    openDraftInput();
                }
            }));
            GameCanvas.var_game_GameHelper10_a.a(cmds, 0);
        }
    }

    // ------------------------------------------------------------------
    // Cap nhat & Tinh bo cuc dong
    // ------------------------------------------------------------------

    public final void c() {
        if (this.prevScreen != null) {
            this.prevScreen.c();
        }
        ++this.animTick;
        VoiceChatManager.tick();
        if (this.scrollY != this.targetScrollY) {
            int diff = this.targetScrollY - this.scrollY;
            if (Math.abs(diff) <= 2) {
                this.scrollY = this.targetScrollY;
            } else {
                this.scrollY += diff / 3;
            }
        }
    }

    private void computeLayout() {
        int sw = GameCanvas.var_int_b;
        int sh = GameCanvas.var_int_c;
        int softH = BaseScreen.var_int_r;
        int availH = sh - softH;

        int maxW = Math.min(sw - 6, 376);
        this.frameTiles = clamp((maxW - 56) / 32, 5, 10);
        this.boxW = (this.frameTiles << 5) + 56;
        this.boxH = clamp(availH - 6, 186, 268);
        this.boxX = sw / 2 - this.boxW / 2;
        this.boxY = Math.max(3, (availH - this.boxH) / 2);

        int innerX = this.boxX + 7;
        int innerY = this.boxY + 22;
        int innerW = this.boxW - 14;
        int innerH = this.boxH - 29;

        // Thanh nhap o duoi cung ben trong khung Army
        this.barH = 22;
        this.barX = innerX;
        this.barY = innerY + innerH - this.barH;
        this.barW = innerW;

        this.sendW = 36;
        this.plusW = 22;
        this.micW = 22;
        this.sendX = this.barX + this.barW - this.sendW;
        this.sendY = this.barY + 1;
        this.sendH = this.barH - 2;

        this.plusX = this.sendX - this.plusW - 3;
        this.plusY = this.barY + 1;
        this.plusH = this.barH - 2;

        this.micX = this.barX;
        this.micY = this.barY + 1;
        this.micH = this.barH - 2;

        this.inputX = this.micX + this.micW + 3;
        this.inputY = this.barY + 1;
        this.inputW = Math.max(36, this.plusX - this.inputX - 3);
        this.inputH = this.barH - 2;

        // Khu vuc tren: Sidebar kenh ben trai + Khung chat ben phai
        int bodyH = this.barY - innerY - 3;
        this.sideW = clamp(innerW * 28 / 100, 66, 86);
        this.sideX = innerX;
        this.sideY = innerY;
        this.sideH = bodyH;
        this.tabH = clamp((bodyH - 26) / WorldChatHandler.CHANNEL_COUNT, 18, 26);

        this.envBtnW = 24;
        this.envBtnH = 18;
        this.envBtnX = this.sideX + (this.sideW - this.envBtnW) / 2;
        this.envBtnY = this.sideY + this.sideH - this.envBtnH - 3;

        this.chatX = this.sideX + this.sideW + 4;
        this.chatY = innerY;
        this.chatW = innerX + innerW - this.chatX;
        this.chatH = bodyH;
    }

    private void layoutMessages() {
        int n = this.cachedMsgs.size();
        if (this.msgTopY.length != n) {
            this.msgTopY = new int[n];
            this.msgHeight = new int[n];
        }
        int avSize = 28;
        int maxBubbleW = Math.max(60, this.chatW - avSize - 24);
        int curY = 5;
        for (int i = 0; i < n; ++i) {
            WorldChatHandler.ChatMessage m = (WorldChatHandler.ChatMessage) this.cachedMsgs.elementAt(i);
            this.msgTopY[i] = curY;
            int h = measureMessageHeight(m, maxBubbleW, avSize);
            this.msgHeight[i] = h;
            curY += h + 6;
        }
        this.contentTotalH = curY + 4;
        this.maxScrollY = Math.max(0, this.contentTotalH - (this.chatH - 4));
        if (this.autoScrollPending) {
            this.scrollY = this.maxScrollY;
            this.targetScrollY = this.maxScrollY;
            this.autoScrollPending = false;
        } else {
            this.scrollY = clamp(this.scrollY, 0, this.maxScrollY);
            this.targetScrollY = clamp(this.targetScrollY, 0, this.maxScrollY);
        }
    }

    private int measureMessageHeight(WorldChatHandler.ChatMessage m, int maxBubbleW, int avSize) {
        if (m.channel == WorldChatHandler.CH_SYSTEM) {
            String[] lines = FontRenderer.c.a(m.text, Math.max(50, this.chatW - 18));
            return Math.max(22, lines.length * 13 + 10);
        }
        int bubbleInnerH;
        if (m.msgType == WorldChatHandler.TYPE_VOICE) {
            bubbleInnerH = 22;
        } else if (m.msgType == WorldChatHandler.TYPE_ITEM) {
            String lbl = "<" + m.itemName + (m.upgradeLevel > 0 ? (" +" + m.upgradeLevel) : "") + ">";
            String[] lines = FontRenderer.e.a(lbl, Math.max(40, maxBubbleW - 26));
            bubbleInnerH = Math.max(20, lines.length * 13 + 6);
        } else if (hasOnlyEmojiTokens(m.text)) {
            int cnt = countEmojiTokens(m.text);
            int perRow = Math.max(1, (maxBubbleW - 10) / 14);
            int rows = (cnt + perRow - 1) / perRow;
            bubbleInnerH = rows * 14 + 6;
        } else {
            String[] lines = FontRenderer.e.a(m.text, Math.max(40, maxBubbleW - 12));
            bubbleInnerH = lines.length * 13 + 7;
        }
        int totalH = 13 + bubbleInnerH; // 13px dong ten nguoi gui + bong bong
        return Math.max(avSize + 4, totalH);
    }

    // ------------------------------------------------------------------
    // Ve giao dien Chat (border Mobi Army 2)
    // ------------------------------------------------------------------

    public final void a(Graphics g) {
        if (this.prevScreen != null) {
            this.prevScreen.a(g);
        }
        g.translate(-g.getTranslateX(), -g.getTranslateY());
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);

        this.computeLayout();
        this.layoutMessages();

        // 1. Khung vien chuan cua Mobi Army 2
        BaseScreen.a(g, this.boxY, this.frameTiles, this.boxH, TAB_TITLES[this.activeChannel]);

        // 2. Sidebar kenh ben trai
        paintSidebar(g);

        // 3. Khung noi dung chat ben phai
        paintChatFeed(g);

        // 4. Thanh nhap tin nhan + nut '+' + nut 'Gui' o day
        paintInputBar(g);

        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
        super.a(g);
    }

    private void paintSidebar(Graphics g) {
        g.setColor(COL_PANEL_DARK);
        g.fillRoundRect(this.sideX, this.sideY, this.sideW, this.sideH, 4, 4);
        g.setColor(COL_PANEL_BORDER);
        g.drawRoundRect(this.sideX, this.sideY, this.sideW - 1, this.sideH - 1, 4, 4);

        for (int i = 0; i < WorldChatHandler.CHANNEL_COUNT; ++i) {
            int ty = this.sideY + 2 + i * this.tabH;
            boolean active = (i == this.activeChannel);
            g.setColor(active ? COL_TAB_ACTIVE : COL_TAB_IDLE);
            g.fillRect(this.sideX + 2, ty, this.sideW - 4, this.tabH - 1);
            g.setColor(COL_PANEL_DARK);
            g.drawLine(this.sideX + 2, ty + this.tabH - 1, this.sideX + this.sideW - 3, ty + this.tabH - 1);

            if (active) {
                g.setColor(COL_SELECT);
                g.fillRect(this.sideX + 2, ty, 3, this.tabH - 1);
                g.drawRect(this.sideX + 2, ty, this.sideW - 5, this.tabH - 2);
            }

            FontRenderer fnt = active ? FontRenderer.b : FontRenderer.e;
            String lbl = trimToWidth(TAB_LABELS[i], this.sideW - 10, fnt);
            fnt.a(g, lbl, this.sideX + this.sideW / 2 + (active ? 1 : 0), ty + (this.tabH - 12) / 2, 2);

            int unread = WorldChatHandler.getUnread(i);
            if (unread > 0) {
                paintUnreadBadge(g, this.sideX + this.sideW - 7, ty + 6, unread);
            }
        }

        // Bieu tuong thu + badge tong tin chua doc o goc duoi sidebar (giong anh mau)
        paintEnvelopeIcon(g, this.envBtnX, this.envBtnY, this.envBtnW, this.envBtnH, WorldChatHandler.getTotalUnread());
    }

    private void paintChatFeed(Graphics g) {
        int x = this.chatX, y = this.chatY, w = this.chatW, h = this.chatH;
        g.setColor(COL_CHAT_BG);
        g.fillRoundRect(x, y, w, h, 5, 5);
        g.setColor(COL_PANEL_BORDER);
        g.drawRoundRect(x, y, w - 1, h - 1, 5, 5);

        // Hoa van goc kieu Army 2
        drawCornerAccent(g, x + 2, y + 2, 1, 1);
        drawCornerAccent(g, x + w - 3, y + 2, -1, 1);
        drawCornerAccent(g, x + 2, y + h - 3, 1, -1);
        drawCornerAccent(g, x + w - 3, y + h - 3, -1, -1);

        g.setClip(x + 2, y + 2, w - 4, h - 4);

        if (this.cachedMsgs.size() == 0) {
            String empty = (this.activeChannel == WorldChatHandler.CH_CLAN)
                    ? "Ch\u01b0a c\u00f3 tin nh\u1eafn bi\u1ec7t \u0111\u1ed9i."
                    : (this.activeChannel == WorldChatHandler.CH_PRIVATE
                        ? "Ch\u01b0a c\u00f3 tin nh\u1eafn ri\u00eang."
                        : "Ch\u01b0a c\u00f3 tin nh\u1eafn n\u00e0o.");
            FontRenderer.e.a(g, empty, x + w / 2, y + h / 2 - 6, 2);
            g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
            return;
        }

        int myId = (TerrainMidlet.myInfo != null) ? TerrainMidlet.myInfo.var_int_a : -1;
        int avSize = 28;
        int maxBubbleW = Math.max(60, w - avSize - 24);

        for (int i = 0; i < this.cachedMsgs.size(); ++i) {
            int my = y + this.msgTopY[i] - this.scrollY;
            int mh = this.msgHeight[i];
            if (my + mh < y || my > y + h) {
                continue;
            }
            WorldChatHandler.ChatMessage m = (WorldChatHandler.ChatMessage) this.cachedMsgs.elementAt(i);
            if (m.channel == WorldChatHandler.CH_SYSTEM) {
                paintSystemBubble(g, m, x + 5, my, w - 10, mh);
            } else {
                boolean isSelf = (m.senderId == myId && myId > 0);
                paintPlayerBubble(g, m, isSelf, x + 4, my, w - 11, mh, avSize, maxBubbleW);
            }
        }

        // Thanh cuon gon ben mep phai
        if (this.maxScrollY > 0) {
            int trackH = h - 8;
            int thumbH = Math.max(14, (trackH * h) / Math.max(h, this.contentTotalH));
            int thumbY = y + 4 + ((trackH - thumbH) * this.scrollY) / this.maxScrollY;
            g.setColor(COL_PANEL_STEEL);
            g.fillRect(x + w - 4, thumbY, 2, thumbH);
        }

        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
    }

    private void paintSystemBubble(Graphics g, WorldChatHandler.ChatMessage m, int bx, int by, int bw, int bh) {
        g.setColor(COL_BUBBLE_SYS);
        g.fillRoundRect(bx, by, bw, bh, 5, 5);
        g.setColor(COL_SELECT);
        g.drawRoundRect(bx, by, bw - 1, bh - 1, 5, 5);
        String[] lines = FontRenderer.c.a(m.text, Math.max(40, bw - 10));
        int ty = by + 4;
        for (int i = 0; i < lines.length; ++i) {
            FontRenderer.c.a(g, lines[i], bx + 5, ty, 0);
            ty += 13;
        }
    }

    private void paintPlayerBubble(Graphics g, WorldChatHandler.ChatMessage m, boolean isSelf,
                                   int areaX, int areaY, int areaW, int areaH, int avSize, int maxBubbleW) {
        int avX = isSelf ? (areaX + areaW - avSize) : areaX;
        int avY = areaY + 2;
        paintAvatarBadge(g, avX, avY, avSize, m.senderId, m.senderCharId, m.senderLevel, isSelf);

        String name = (m.senderName != null && m.senderName.length() > 0) ? m.senderName : "Ng\u01b0\u1eddi ch\u01a1i";
        FontRenderer nameFont = isSelf ? FontRenderer.c : FontRenderer.b;
        int nameX = isSelf ? (avX - 4) : (avX + avSize + 4);
        nameFont.a(g, trimToWidth(name, maxBubbleW, nameFont), nameX, areaY, isSelf ? 1 : 0);

        int bubbleY = areaY + 13;
        int bubbleW;
        int bubbleH;

        if (m.msgType == WorldChatHandler.TYPE_VOICE) {
            int dur = m.voiceDurationSec > 0 ? m.voiceDurationSec : 1;
            boolean playing = VoiceChatManager.isPlaying(m.voiceId);
            boolean fetching = WorldChatHandler.isFetchingVoice(m.voiceId);
            String durLabel = fetching ? "..." : (dur + "\"");
            bubbleW = clamp(48 + dur * 4, 52, Math.min(maxBubbleW, 108));
            bubbleH = 22;
            int bubbleX = isSelf ? (avX - 4 - bubbleW) : (avX + avSize + 4);
            drawBubbleBox(g, bubbleX, bubbleY, bubbleW, bubbleH, isSelf);
            if (playing) {
                g.setColor(COL_SELECT);
                g.drawRoundRect(bubbleX, bubbleY, bubbleW - 1, bubbleH - 1, 6, 6);
            }
            // Ve thoi luong "3"" + bieu tuong song am "((" giong anh mau
            FontRenderer durFont = playing ? FontRenderer.c : FontRenderer.b;
            if (isSelf) {
                durFont.a(g, durLabel, bubbleX + 8, bubbleY + 5, 0);
                paintVoiceWaves(g, bubbleX + bubbleW - 15, bubbleY + bubbleH / 2, true, playing);
            } else {
                paintVoiceWaves(g, bubbleX + 14, bubbleY + bubbleH / 2, false, playing);
                durFont.a(g, durLabel, bubbleX + 26, bubbleY + 5, 0);
            }
        } else if (m.msgType == WorldChatHandler.TYPE_ITEM) {
            String lbl = "<" + m.itemName + (m.upgradeLevel > 0 ? (" +" + m.upgradeLevel) : "") + ">";
            String[] lines = FontRenderer.e.a(lbl, Math.max(40, maxBubbleW - 26));
            int tw = 0;
            for (int i = 0; i < lines.length; ++i) {
                int lw = FontRenderer.e.a(lines[i]);
                if (lw > tw) tw = lw;
            }
            bubbleW = Math.min(maxBubbleW, tw + 28);
            bubbleH = Math.max(20, lines.length * 13 + 6);
            int bubbleX = isSelf ? (avX - 4 - bubbleW) : (avX + avSize + 4);
            drawBubbleBox(g, bubbleX, bubbleY, bubbleW, bubbleH, isSelf);

            // Ve icon trang bi / vat pham
            paintSharedItemIcon(g, m, bubbleX + 4, bubbleY + (bubbleH - 16) / 2);
            int ty = bubbleY + 3;
            for (int i = 0; i < lines.length; ++i) {
                FontRenderer.c.a(g, lines[i], bubbleX + 23, ty, 0);
                ty += 13;
            }
        } else if (hasOnlyEmojiTokens(m.text)) {
            int[] tokens = parseEmojiTokens(m.text);
            int perRow = Math.max(1, (maxBubbleW - 10) / 14);
            int cols = Math.min(tokens.length, perRow);
            int rows = (tokens.length + perRow - 1) / perRow;
            bubbleW = Math.min(maxBubbleW, cols * 14 + 8);
            bubbleH = rows * 14 + 6;
            int bubbleX = isSelf ? (avX - 4 - bubbleW) : (avX + avSize + 4);
            drawBubbleBox(g, bubbleX, bubbleY, bubbleW, bubbleH, isSelf);

            for (int k = 0; k < tokens.length; ++k) {
                int ex = bubbleX + 5 + (k % perRow) * 14;
                int ey = bubbleY + 4 + (k / perRow) * 14;
                paintPixelEmoji(g, ex, ey, tokens[k]);
            }
        } else {
            String[] lines = FontRenderer.e.a(m.text, Math.max(40, maxBubbleW - 12));
            int tw = 16;
            for (int i = 0; i < lines.length; ++i) {
                int lw = FontRenderer.e.a(lines[i]);
                if (lw > tw) tw = lw;
            }
            bubbleW = Math.min(maxBubbleW, tw + 12);
            bubbleH = lines.length * 13 + 7;
            int bubbleX = isSelf ? (avX - 4 - bubbleW) : (avX + avSize + 4);
            drawBubbleBox(g, bubbleX, bubbleY, bubbleW, bubbleH, isSelf);

            int ty = bubbleY + 3;
            FontRenderer textFont = (m.msgType == WorldChatHandler.TYPE_LOCATION) ? FontRenderer.c : FontRenderer.e;
            for (int i = 0; i < lines.length; ++i) {
                if (m.msgType == WorldChatHandler.TYPE_LOCATION && lines[i].indexOf('<') >= 0) {
                    // Highlight phan toa do xanh la giong anh mau
                    g.setColor(COL_LOC_GREEN);
                }
                textFont.a(g, lines[i], bubbleX + 6, ty, 0);
                ty += 13;
            }
        }
    }

    private void drawBubbleBox(Graphics g, int x, int y, int w, int h, boolean isSelf) {
        g.setColor(isSelf ? COL_BUBBLE_SELF : COL_BUBBLE_OTHER);
        g.fillRoundRect(x, y, w, h, 6, 6);
        g.setColor(isSelf ? COL_BUBBLE_SELF_BORDER : COL_BUBBLE_OTHER_BORDER);
        g.drawRoundRect(x, y, w - 1, h - 1, 6, 6);
    }

    private static EquipSlotSet resolveAvatarEquip(int senderId, int charId, boolean isSelf) {
        if (isSelf && TerrainMidlet.myInfo != null) {
            PlayerAccountInfo info = TerrainMidlet.myInfo;
            EquipSlotSet resolved = TerrainMidlet.resolveDisplayEquip(info);
            if (resolved != null) {
                return resolved;
            }
        }
        if (senderId > 0) {
            EquipSlotSet live = TownMapView.getInstance().findRemotePlayerEquip(senderId);
            if (live != null) {
                return live;
            }
        }
        if (charId >= 0 && charId < DEFAULT_CHAR_EQUIPS.length) {
            if (DEFAULT_CHAR_EQUIPS[charId] == null
                    && EquipSlotSet.var_java_util_Vector_a != null
                    && EquipSlotSet.var_java_util_Vector_a.size() > 0) {
                try {
                    short[][] arr = new short[][]{
                        {(short) charId, 0, 0},
                        {(short) charId, 1, 0},
                        {(short) charId, 2, 0},
                        {(short) charId, 3, 0},
                        {(short) charId, 4, 0}
                    };
                    EquipSlotSet set = new EquipSlotSet(arr);
                    if (set.var_game_ItemTemplate_arr_a != null && set.var_game_ItemTemplate_arr_a[0] != null) {
                        DEFAULT_CHAR_EQUIPS[charId] = set;
                    }
                } catch (Throwable ignored) {
                }
            }
            return DEFAULT_CHAR_EQUIPS[charId];
        }
        return null;
    }

    private static String buildAvatarCacheKey(int charId, EquipSlotSet eq, int faceDir) {
        StringBuffer sb = new StringBuffer();
        sb.append(charId).append('_').append(faceDir);
        if (eq != null && eq.var_game_ItemTemplate_arr_a != null) {
            for (int i = 0; i < 5; ++i) {
                ItemTemplate it = eq.var_game_ItemTemplate_arr_a[i];
                sb.append('_');
                if (it != null) {
                    sb.append(it.var_byte_b).append(':').append(it.var_short_a);
                } else {
                    sb.append('-');
                }
            }
        }
        return sb.toString();
    }

    private static void blitRegion(int[] dst, int dstW, int dstH, Image img,
                                   int srcX, int srcY, int rw, int rh,
                                   int drawX, int drawY, boolean flipX) {
        if (img == null || rw <= 0 || rh <= 0) {
            return;
        }
        int iw = img.getWidth();
        int ih = img.getHeight();
        if (srcX < 0 || srcY < 0 || srcX + rw > iw || srcY + rh > ih) {
            return;
        }
        int[] tmp = new int[rw * rh];
        try {
            img.getRGB(tmp, 0, rw, srcX, srcY, rw, rh);
        } catch (Throwable t) {
            return;
        }
        for (int row = 0; row < rh; ++row) {
            int ty = drawY + row;
            if (ty < 0 || ty >= dstH) continue;
            for (int col = 0; col < rw; ++col) {
                int sc = flipX ? (rw - 1 - col) : col;
                int p = tmp[row * rw + sc];
                int a = (p >>> 24) & 0xFF;
                if (a < 64) continue;
                int tx = drawX + col;
                if (tx < 0 || tx >= dstW) continue;
                dst[ty * dstW + tx] = p;
            }
        }
    }

    private static void blitEquipPart(int[] dst, int dstW, int dstH, ItemTemplate part, int ox, int oy, int dir) {
        if (part == null || part.var_short_arr_a == null || part.var_byte_arr_a == null) {
            return;
        }
        int cid = part.var_byte_b;
        if (EquipSlotSet.var_javax_microedition_lcdui_Image_arr_a == null
                || cid < 0 || cid >= EquipSlotSet.var_javax_microedition_lcdui_Image_arr_a.length) {
            return;
        }
        Image atlas = EquipSlotSet.var_javax_microedition_lcdui_Image_arr_a[cid];
        if (atlas == null) {
            return;
        }
        int n5 = 24, n6 = 24;
        if (cid == 3) { n5 = 30; n6 = 32; }
        else if (cid == 6) { n5 = 29; n6 = 24; }
        else if (cid == 7) { n5 = 32; n6 = 32; }

        int sx = part.var_short_arr_a[0];
        int sy = part.var_short_arr_b[0];
        int rw = part.var_byte_arr_a[0] & 0xFF;
        int rh = part.var_byte_arr_b[0] & 0xFF;
        int offX = part.var_byte_arr_c[0];
        int offY = part.var_byte_arr_d[0];
        int dy = oy - n6 + offY + 40;
        if (dir == 0) {
            int dx = ox - n5 / 2 + offX + 18;
            blitRegion(dst, dstW, dstH, atlas, sx, sy, rw, rh, dx, dy, false);
        } else {
            int rightEdge = ox + n5 / 2 - (offX + 18);
            int dx = rightEdge - rw;
            blitRegion(dst, dstW, dstH, atlas, sx, sy, rw, rh, dx, dy, true);
        }
    }

    private static Image getScaledAvatarImage(int charId, EquipSlotSet eq, int faceDir, int maxBox) {
        String key = buildAvatarCacheKey(charId, eq, faceDir);
        Object cached = AVATAR_CACHE.get(key);
        if (cached instanceof Image) {
            return (Image) cached;
        }
        if (PlayerEntity.var_javax_microedition_lcdui_Image_arr_a == null
                || charId < 0 || charId >= PlayerEntity.var_javax_microedition_lcdui_Image_arr_a.length) {
            return null;
        }
        int bodyChar = charId;
        if (eq != null && eq.var_game_ItemTemplate_arr_a != null && eq.var_game_ItemTemplate_arr_a[0] != null) {
            int bc = eq.var_game_ItemTemplate_arr_a[0].var_byte_b;
            if (bc >= 0 && bc < PlayerEntity.var_javax_microedition_lcdui_Image_arr_a.length) {
                bodyChar = bc;
            }
        }
        Image bodyImg = PlayerEntity.var_javax_microedition_lcdui_Image_arr_a[bodyChar];
        if (bodyImg == null) {
            return null;
        }

        // Ve ghep nhan vat day du trang bi vao buffer 72x72
        final int BW = 72;
        final int BH = 72;
        final int ox = 36;
        final int oy = 52;
        int[] buf = new int[BW * BH];

        if (eq != null && eq.var_game_ItemTemplate_arr_a != null) {
            blitEquipPart(buf, BW, BH, eq.var_game_ItemTemplate_arr_a[0], ox, oy, faceDir);
            blitEquipPart(buf, BW, BH, eq.var_game_ItemTemplate_arr_a[4], ox, oy, faceDir);
        }
        int bodyW = bodyImg.getWidth();
        int bodyH = bodyImg.getHeight() / 10;
        if (bodyH <= 0) bodyH = bodyImg.getHeight();
        blitRegion(buf, BW, BH, bodyImg, 0, 0, bodyW, bodyH, ox - bodyW / 2, oy - bodyH, faceDir == 2);
        if (eq != null && eq.var_game_ItemTemplate_arr_a != null) {
            blitEquipPart(buf, BW, BH, eq.var_game_ItemTemplate_arr_a[1], ox, oy, faceDir);
            blitEquipPart(buf, BW, BH, eq.var_game_ItemTemplate_arr_a[2], ox, oy, faceDir);
            blitEquipPart(buf, BW, BH, eq.var_game_ItemTemplate_arr_a[3], ox, oy, faceDir);
        }

        // Tim khung bao sat cua toan bo nhan vat (mu/toc/canh/giap/giay)
        int minX = BW, maxX = -1, minY = BH, maxY = -1;
        for (int y = 0; y < BH; ++y) {
            int row = y * BW;
            for (int x = 0; x < BW; ++x) {
                if (((buf[row + x] >>> 24) & 0xFF) >= 64) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < minX || maxY < minY) {
            return null;
        }

        int cropW = maxX - minX + 1;
        int cropH = maxY - minY + 1;
        int dstW, dstH;
        if (cropW <= maxBox && cropH <= maxBox) {
            dstW = cropW;
            dstH = cropH;
        } else if (cropW >= cropH) {
            dstW = maxBox;
            dstH = Math.max(1, (cropH * maxBox + cropW / 2) / cropW);
        } else {
            dstH = maxBox;
            dstW = Math.max(1, (cropW * maxBox + cropH / 2) / cropH);
        }

        // Thu nho sac net bang area-averaging co nguong alpha ro rang
        int[] out = new int[dstW * dstH];
        for (int dy = 0; dy < dstH; ++dy) {
            int sy0 = minY + (dy * cropH) / dstH;
            int sy1 = minY + ((dy + 1) * cropH) / dstH;
            if (sy1 <= sy0) sy1 = sy0 + 1;
            if (sy1 > maxY + 1) sy1 = maxY + 1;
            for (int dx = 0; dx < dstW; ++dx) {
                int sx0 = minX + (dx * cropW) / dstW;
                int sx1 = minX + ((dx + 1) * cropW) / dstW;
                if (sx1 <= sx0) sx1 = sx0 + 1;
                if (sx1 > maxX + 1) sx1 = maxX + 1;

                int sumR = 0, sumG = 0, sumB = 0, hitCnt = 0, totCnt = 0;
                for (int sy = sy0; sy < sy1; ++sy) {
                    int row = sy * BW;
                    for (int sx = sx0; sx < sx1; ++sx) {
                        ++totCnt;
                        int p = buf[row + sx];
                        if (((p >>> 24) & 0xFF) >= 64) {
                            sumR += (p >> 16) & 0xFF;
                            sumG += (p >> 8) & 0xFF;
                            sumB += p & 0xFF;
                            ++hitCnt;
                        }
                    }
                }
                if (hitCnt > 0 && hitCnt * 10 >= totCnt * 4) {
                    int r = sumR / hitCnt;
                    int gr = sumG / hitCnt;
                    int b = sumB / hitCnt;
                    out[dy * dstW + dx] = (0xFF << 24) | (r << 16) | (gr << 8) | b;
                }
            }
        }

        Image result = Image.createRGBImage(out, dstW, dstH, true);
        if (result != null) {
            if (AVATAR_CACHE.size() > 48) {
                AVATAR_CACHE.clear();
            }
            AVATAR_CACHE.put(key, result);
        }
        return result;
    }

    private void paintAvatarBadge(Graphics g, int x, int y, int size, int senderId, byte charId, int level, boolean isSelf) {
        // Vong tron avatar phoi mau thep/vang Army 2 hien thi tron ven nhan vat thu nho gon ben trong
        g.setColor(0x0E223A);
        g.fillArc(x, y, size, size, 0, 360);

        int safeChar = (isSelf && TerrainMidlet.myInfo != null)
                ? clamp(TerrainMidlet.myInfo.var_byte_a, 0, 10)
                : clamp(charId, 0, 10);
        EquipSlotSet eq = resolveAvatarEquip(senderId, safeChar, isSelf);
        int faceDir = isSelf ? 0 : 2;
        Image mini = getScaledAvatarImage(safeChar, eq, faceDir, size - 6);
        if (mini != null) {
            g.drawImage(mini, x + size / 2, y + size / 2, 3);
        }

        g.setColor(isSelf ? COL_SELECT : COL_PANEL_BORDER);
        g.drawArc(x, y, size - 1, size - 1, 0, 360);

        // Nhan cap do nho gon o goc duoi phai avatar
        if (level > 0) {
            String lvTxt = String.valueOf(level);
            int lw = FontRenderer.h.a(lvTxt) + 4;
            int lx = x + size - lw + 2;
            int ly = y + size - 8;
            g.setColor(0x0B1A2C);
            g.fillRoundRect(lx, ly, lw, 9, 3, 3);
            g.setColor(COL_SELECT);
            g.drawRoundRect(lx, ly, lw - 1, 8, 3, 3);
            FontRenderer.h.a(g, lvTxt, lx + 2, ly + 1, 0);
        }
    }

    private void paintSharedItemIcon(Graphics g, WorldChatHandler.ChatMessage m, int ix, int iy) {
        if (m.itemKind == 0) {
            if (EquipScreen.var_javax_microedition_lcdui_Image_arr_a != null
                    && EquipScreen.var_javax_microedition_lcdui_Image_arr_a.length > 0
                    && EquipScreen.var_javax_microedition_lcdui_Image_arr_a[0] != null) {
                int w = EquipScreen.var_javax_microedition_lcdui_Image_arr_a[0].getWidth();
                int pos = m.itemIconId * w;
                int slice = pos / 1024;
                int sy = pos % 1024;
                if (slice >= 0 && slice < EquipScreen.var_javax_microedition_lcdui_Image_arr_a.length
                        && EquipScreen.var_javax_microedition_lcdui_Image_arr_a[slice] != null) {
                    DataUtils.a(g, EquipScreen.var_javax_microedition_lcdui_Image_arr_a[slice], 0, sy, 16, 16, 0, ix, iy, 0);
                    return;
                }
            }
        } else if (GameHelper37.boolean_a(m.itemIconId)) {
            Image img = GameHelper37.javax_microedition_lcdui_Image_a(m.itemIconId);
            if (img != null) {
                g.drawImage(img, ix + 8, iy + 8, 3);
                return;
            }
        }
        // Fallback khung vang nho
        g.setColor(COL_ITEM_GOLD);
        g.drawRect(ix + 1, iy + 1, 14, 14);
    }

    private void paintVoiceWaves(Graphics g, int cx, int cy, boolean faceLeft, boolean playing) {
        int activeArcs = playing ? (1 + ((this.animTick / 4) % 3)) : 3;
        int colActive = playing ? COL_SELECT : COL_VOICE_CYAN;
        int colDim = 0x3D6A94;
        // Cham loa goc
        g.setColor(colActive);
        g.fillRect(cx - 1, cy - 1, 2, 2);
        // 3 cung song am
        int startAngle = faceLeft ? 135 : -45;
        for (int k = 1; k <= 3; ++k) {
            int r = k * 3 + 1;
            g.setColor(k <= activeArcs ? colActive : colDim);
            g.drawArc(cx - r, cy - r, r * 2, r * 2, startAngle, 90);
        }
    }

    private void paintMicButton(Graphics g, boolean isRec) {
        boolean pulse = isRec && ((this.animTick / 6) % 2 == 0);
        g.setColor(isRec ? (pulse ? COL_BADGE_RED : 0xB71C1C) : COL_PANEL_STEEL);
        g.fillRoundRect(this.micX, this.micY, this.micW, this.micH, 10, 10);
        g.setColor(isRec ? 0xFFFFFF : COL_SELECT);
        g.drawRoundRect(this.micX, this.micY, this.micW - 1, this.micH - 1, 10, 10);

        int cx = this.micX + this.micW / 2;
        int cy = this.micY + this.micH / 2;
        if (isRec) {
            // Hinh vuong dung/gui khi dang ghi am
            g.setColor(0xFFFFFF);
            g.fillRect(cx - 3, cy - 3, 7, 7);
        } else {
            // Bieu tuong Micro pixel gon dep
            g.setColor(0xFFFFFF);
            g.fillRoundRect(cx - 2, cy - 6, 5, 8, 3, 3);
            g.drawArc(cx - 4, cy - 4, 8, 8, 180, 180);
            g.drawLine(cx, cy + 4, cx, cy + 6);
            g.drawLine(cx - 3, cy + 6, cx + 3, cy + 6);
        }
    }

    private void paintInputBar(Graphics g) {
        boolean isRec = VoiceChatManager.isRecording();

        // 1. Nut Micro ben trai thanh nhap (giong anh mau)
        paintMicButton(g, isRec);

        // 2. O nhap tin nhan (hoac thanh trang thai dang ghi am)
        g.setColor(isRec ? 0x2B1622 : COL_INPUT_BG);
        g.fillRoundRect(this.inputX, this.inputY, this.inputW, this.inputH, 4, 4);
        g.setColor(isRec ? COL_BADGE_RED : COL_PANEL_BORDER);
        g.drawRoundRect(this.inputX, this.inputY, this.inputW - 1, this.inputH - 1, 4, 4);

        if (isRec) {
            int sec = VoiceChatManager.getRecordingElapsedSec();
            int level = VoiceChatManager.getRecordingLevel();
            // Cham do nhap nhay
            if ((this.animTick / 5) % 2 == 0) {
                g.setColor(COL_BADGE_RED);
                g.fillArc(this.inputX + 5, this.inputY + this.inputH / 2 - 3, 6, 6, 0, 360);
            }
            String recTxt = sec + "\" / " + VoiceChatManager.MAX_DURATION_SEC + "\"";
            FontRenderer.c.a(g, recTxt, this.inputX + 14, this.inputY + (this.inputH - 12) / 2, 0);

            // Cac cot song am dong theo muc am thanh mic
            int waveStartX = this.inputX + 14 + FontRenderer.c.a(recTxt) + 6;
            int waveMaxX = this.inputX + this.inputW - 5;
            int barIdx = 0;
            for (int wx = waveStartX; wx + 2 <= waveMaxX && barIdx < 12; wx += 4, ++barIdx) {
                int wave = (level + ((this.animTick * 7 + barIdx * 23) % 35)) % 100;
                int bh = 3 + (wave * (this.inputH - 8)) / 100;
                if (bh > this.inputH - 6) bh = this.inputH - 6;
                int by = this.inputY + (this.inputH - bh) / 2;
                g.setColor(COL_VOICE_CYAN);
                g.fillRect(wx, by, 2, bh);
            }
        } else {
            String display;
            FontRenderer fnt;
            if (this.activeChannel == WorldChatHandler.CH_SYSTEM) {
                display = "Ch\u1ec9 xem th\u00f4ng b\u00e1o h\u1ec7 th\u1ed1ng";
                fnt = FontRenderer.e;
            } else if (this.draftText.length() > 0) {
                display = this.draftText;
                fnt = FontRenderer.e;
            } else if (this.activeChannel == WorldChatHandler.CH_PRIVATE) {
                display = (this.pmTargetName.length() > 0)
                        ? ("T\u1edbi " + this.pmTargetName + "...")
                        : "Ch\u1ea1m \u0111\u1ec3 ch\u1ecdn ng\u01b0\u1eddi nh\u1eadn...";
                fnt = FontRenderer.e;
            } else {
                display = "Ch\u1ea1m \u0111\u1ec3 nh\u1eadp tin nh\u1eafn...";
                fnt = FontRenderer.e;
            }
            fnt.a(g, trimToWidth(display, this.inputW - 8, fnt), this.inputX + 5, this.inputY + (this.inputH - 12) / 2, 0);
        }

        // 3. Nut '+' (hoac 'X' huy ghi am khi dang ghi)
        g.setColor(isRec ? 0x7A2020 : COL_PANEL_STEEL);
        g.fillRoundRect(this.plusX, this.plusY, this.plusW, this.plusH, 4, 4);
        g.setColor(isRec ? 0xFF8A80 : COL_SELECT);
        g.drawRoundRect(this.plusX, this.plusY, this.plusW - 1, this.plusH - 1, 4, 4);
        int pcx = this.plusX + this.plusW / 2;
        int pcy = this.plusY + this.plusH / 2;
        g.setColor(0xFFFFFF);
        if (isRec) {
            g.drawLine(pcx - 3, pcy - 3, pcx + 3, pcy + 3);
            g.drawLine(pcx + 3, pcy - 3, pcx - 3, pcy + 3);
        } else {
            g.fillRect(pcx - 4, pcy - 1, 9, 2);
            g.fillRect(pcx - 1, pcy - 4, 2, 9);
        }

        // 4. Nut 'Gui'
        g.setColor(isRec ? 0x1E6B42 : COL_PANEL_MID);
        g.fillRoundRect(this.sendX, this.sendY, this.sendW, this.sendH, 4, 4);
        g.setColor(COL_SELECT);
        g.drawRoundRect(this.sendX, this.sendY, this.sendW - 1, this.sendH - 1, 4, 4);
        FontRenderer.b.a(g, "G\u1eedi", this.sendX + this.sendW / 2, this.sendY + (this.sendH - 12) / 2, 2);
    }

    private static void drawCornerAccent(Graphics g, int cx, int cy, int dx, int dy) {
        g.setColor(COL_SELECT);
        g.fillRect(cx, cy, 4 * dx > 0 ? 4 : 1, 1);
        if (dx < 0) g.fillRect(cx - 3, cy, 4, 1);
        g.fillRect(cx, dy > 0 ? cy : cy - 3, 1, 4);
    }

    private static void paintUnreadBadge(Graphics g, int cx, int cy, int count) {
        String s = count > 9 ? "9+" : String.valueOf(count);
        int r = 5;
        g.setColor(COL_BADGE_RED);
        g.fillArc(cx - r, cy - r, r * 2, r * 2, 0, 360);
        g.setColor(0xFFFFFF);
        g.drawArc(cx - r, cy - r, r * 2 - 1, r * 2 - 1, 0, 360);
        FontRenderer.h.a(g, s, cx, cy - 4, 2);
    }

    private static void paintEnvelopeIcon(Graphics g, int x, int y, int w, int h, int unread) {
        g.setColor(0xE8D8B8);
        g.fillRoundRect(x, y + 3, w, h - 3, 3, 3);
        g.setColor(0x6D4C2D);
        g.drawRoundRect(x, y + 3, w - 1, h - 4, 3, 3);
        g.drawLine(x + 1, y + 4, x + w / 2, y + h / 2 + 2);
        g.drawLine(x + w - 2, y + 4, x + w / 2, y + h / 2 + 2);
        // Con dau sap do o giua
        g.setColor(0xC62828);
        g.fillArc(x + w / 2 - 3, y + h / 2, 6, 6, 0, 360);
        if (unread > 0) {
            paintUnreadBadge(g, x + w - 2, y + 4, unread);
        }
    }

    /** Ve 8 bieu cam pixel-art 12x12 sinh dong giong anh mau. */
    private static void paintPixelEmoji(Graphics g, int x, int y, int idx) {
        // Mat tron vang co vien nau
        g.setColor(0xFFD54F);
        g.fillArc(x, y, 12, 12, 0, 360);
        g.setColor(0x5D4037);
        g.drawArc(x, y, 11, 11, 0, 360);
        switch (idx) {
            case 0: // :)
                g.setColor(0x212121);
                g.fillRect(x + 3, y + 4, 2, 2);
                g.fillRect(x + 7, y + 4, 2, 2);
                g.drawLine(x + 4, y + 8, x + 7, y + 8);
                break;
            case 1: // :D
                g.setColor(0x212121);
                g.fillRect(x + 3, y + 3, 2, 2);
                g.fillRect(x + 7, y + 3, 2, 2);
                g.setColor(0xFFFFFF);
                g.fillRect(x + 3, y + 7, 6, 3);
                g.setColor(0x5D4037);
                g.drawRect(x + 3, y + 7, 5, 2);
                break;
            case 2: // <3 mat trai tim do
                g.setColor(0xE53935);
                g.fillRect(x + 2, y + 3, 3, 3);
                g.fillRect(x + 7, y + 3, 3, 3);
                g.setColor(0x5D4037);
                g.drawLine(x + 4, y + 8, x + 7, y + 8);
                break;
            case 3: // :(
                g.setColor(0x212121);
                g.fillRect(x + 3, y + 4, 2, 2);
                g.fillRect(x + 7, y + 4, 2, 2);
                g.setColor(0x4FC3F7);
                g.fillRect(x + 2, y + 6, 2, 3);
                g.setColor(0x5D4037);
                g.drawLine(x + 4, y + 9, x + 7, y + 9);
                break;
            case 4: // :o
                g.setColor(0x212121);
                g.fillRect(x + 3, y + 3, 2, 2);
                g.fillRect(x + 7, y + 3, 2, 2);
                g.fillArc(x + 4, y + 7, 4, 4, 0, 360);
                break;
            case 5: // :*
                g.setColor(0x212121);
                g.fillRect(x + 3, y + 4, 2, 2);
                g.drawLine(x + 7, y + 5, x + 9, y + 5);
                g.setColor(0xE53935);
                g.fillRect(x + 5, y + 8, 2, 2);
                break;
            case 6: // >_<
                g.setColor(0xFF7043);
                g.fillArc(x + 1, y + 1, 10, 10, 0, 360);
                g.setColor(0x212121);
                g.drawLine(x + 2, y + 4, x + 4, y + 5);
                g.drawLine(x + 9, y + 4, x + 7, y + 5);
                g.drawLine(x + 4, y + 8, x + 7, y + 8);
                break;
            default: // :p
                g.setColor(0x212121);
                g.fillRect(x + 3, y + 4, 2, 2);
                g.drawLine(x + 7, y + 5, x + 9, y + 5);
                g.setColor(0xF06292);
                g.fillRect(x + 5, y + 8, 3, 3);
                break;
        }
    }

    // ------------------------------------------------------------------
    // Xu ly Phim & Cham man hinh
    // ------------------------------------------------------------------

    public final void void_b() {
        super.void_b();
        this.computeLayout();

        // Phim len / xuong cuon danh sach tin nhan
        if (GameCanvas.var_boolean_arr_a[2]) {
            GameCanvas.var_boolean_arr_a[2] = false;
            this.targetScrollY = clamp(this.targetScrollY - 26, 0, this.maxScrollY);
        }
        if (GameCanvas.var_boolean_arr_a[8]) {
            GameCanvas.var_boolean_arr_a[8] = false;
            this.targetScrollY = clamp(this.targetScrollY + 26, 0, this.maxScrollY);
        }
        // Phim trai / phai chuyen kenh
        if (GameCanvas.var_boolean_arr_a[4]) {
            GameCanvas.var_boolean_arr_a[4] = false;
            switchChannel((this.activeChannel + WorldChatHandler.CHANNEL_COUNT - 1) % WorldChatHandler.CHANNEL_COUNT);
        }
        if (GameCanvas.var_boolean_arr_a[6]) {
            GameCanvas.var_boolean_arr_a[6] = false;
            switchChannel((this.activeChannel + 1) % WorldChatHandler.CHANNEL_COUNT);
        }

        // Keo cuon khung tin nhan
        if (GameCanvas.var_boolean_b && hit(GameCanvas.f, GameCanvas.g, this.chatX, this.chatY, this.chatW, this.chatH)) {
            if (!this.dragging) {
                this.dragging = true;
                this.dragStartY = GameCanvas.g;
                this.dragBaseScroll = this.scrollY;
            }
            this.targetScrollY = clamp(this.dragBaseScroll + (this.dragStartY - GameCanvas.g), 0, this.maxScrollY);
        }

        // Xu ly cham / click
        if (GameCanvas.var_boolean_c) {
            boolean wasDrag = this.dragging && Math.abs(GameCanvas.g - this.dragStartY) >= 10;
            this.dragging = false;
            int px = GameCanvas.f;
            int py = GameCanvas.g;
            if (py >= GameCanvas.var_int_c - BaseScreen.var_int_r) {
                return;
            }

            // 1. Cham tab kenh ben trai
            if (hit(px, py, this.sideX, this.sideY, this.sideW, this.sideH)) {
                for (int i = 0; i < WorldChatHandler.CHANNEL_COUNT; ++i) {
                    int ty = this.sideY + 2 + i * this.tabH;
                    if (py >= ty && py < ty + this.tabH) {
                        switchChannel(i);
                        return;
                    }
                }
                if (hit(px, py, this.envBtnX - 4, this.envBtnY - 4, this.envBtnW + 8, this.envBtnH + 8)) {
                    // Nhay toi kenh co tin chua doc, mac dinh Nhap rieng
                    for (int i = 0; i < WorldChatHandler.CHANNEL_COUNT; ++i) {
                        if (WorldChatHandler.getUnread(i) > 0) {
                            switchChannel(i);
                            return;
                        }
                    }
                    switchChannel(WorldChatHandler.CH_PRIVATE);
                }
                return;
            }

            // 2. Cham nut Micro (bat/dung & gui ghi am thoai)
            if (hit(px, py, this.micX - 2, this.micY - 2, this.micW + 4, this.micH + 4)) {
                toggleVoiceRecording();
                return;
            }

            // 3. Cham o nhap tin nhan
            if (hit(px, py, this.inputX, this.inputY, this.inputW, this.inputH)) {
                if (VoiceChatManager.isRecording()) {
                    VoiceChatManager.stopRecordingAndSend();
                } else {
                    openDraftInput();
                }
                return;
            }

            // 4. Cham nut '+' (hoac nut 'X' huy ghi am)
            if (hit(px, py, this.plusX, this.plusY, this.plusW, this.plusH)) {
                if (VoiceChatManager.isRecording()) {
                    VoiceChatManager.cancelRecording();
                } else {
                    openAttachMenu();
                }
                return;
            }

            // 5. Cham nut 'Gui'
            if (hit(px, py, this.sendX, this.sendY, this.sendW, this.sendH)) {
                if (VoiceChatManager.isRecording()) {
                    VoiceChatManager.stopRecordingAndSend();
                } else {
                    sendDraftMessage();
                }
                return;
            }

            // 5. Cham vao 1 tin nhan trong khung chat
            if (!wasDrag && hit(px, py, this.chatX, this.chatY, this.chatW, this.chatH)) {
                int relY = py - this.chatY + this.scrollY;
                for (int i = 0; i < this.cachedMsgs.size(); ++i) {
                    if (relY >= this.msgTopY[i] && relY <= this.msgTopY[i] + this.msgHeight[i]) {
                        onMessageTapped((WorldChatHandler.ChatMessage) this.cachedMsgs.elementAt(i));
                        return;
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Tien ich
    // ------------------------------------------------------------------

    private static int findEmojiIndex(String token) {
        for (int i = 0; i < EMOJI_CODES.length; ++i) {
            if (EMOJI_CODES[i].equals(token)) {
                return i;
            }
        }
        return -1;
    }

    private static boolean hasOnlyEmojiTokens(String text) {
        if (text == null || text.trim().length() == 0) {
            return false;
        }
        int[] toks = parseEmojiTokens(text);
        return toks != null && toks.length > 0;
    }

    private static int countEmojiTokens(String text) {
        int[] toks = parseEmojiTokens(text);
        return toks != null ? toks.length : 0;
    }

    private static int[] parseEmojiTokens(String text) {
        if (text == null) return null;
        String s = text.trim();
        if (s.length() == 0) return null;
        Vector found = new Vector();
        int i = 0, len = s.length();
        while (i < len) {
            while (i < len && s.charAt(i) == ' ') ++i;
            if (i >= len) break;
            int j = i;
            while (j < len && s.charAt(j) != ' ') ++j;
            String tok = s.substring(i, j);
            int idx = findEmojiIndex(tok);
            if (idx < 0) {
                return null;
            }
            found.addElement(Integer.valueOf(idx));
            i = j;
        }
        if (found.size() == 0) return null;
        int[] res = new int[found.size()];
        for (int k = 0; k < found.size(); ++k) {
            res[k] = ((Integer) found.elementAt(k)).intValue();
        }
        return res;
    }

    private static String trimToWidth(String text, int maxW, FontRenderer font) {
        if (text == null) return "";
        if (font.a(text) <= maxW) return text;
        String s = text;
        while (s.length() > 1 && font.a(s + "..") > maxW) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "..";
    }

    private static boolean hit(int px, int py, int x, int y, int w, int h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    private static int clamp(int val, int min, int max) {
        if (val < min) return min;
        if (val > max) return max;
        return val;
    }
}
