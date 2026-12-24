package tab.tab4;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Hashtable;
import java.util.Vector;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Bo thuc thi Server-Driven UI & Display List v3 tong quat cho J2ME, PC, Android va iOS.
 * Khong chua bo cuc hay logic tinh nang cung: toan bo giao dien Tho ren, Cua hang, Giai tri,
 * Hub Tien ich va Bang Admin deu do server day lenh ve qua CMD -75.
 */
public final class ServerUiScreen
extends BaseScreen {

    public static ServerUiScreen instance;
    public static final String MENU_TITLE = "TIỆN ÍCH";

    private static final int HEADER_H = 30;
    private static final int FOOTER_H = 26;
    private static final int MAX_IMG_CACHE = 24;

    private static final int COL_SLOT_BG = 0x153152;
    private static final int COL_SLOT_LINE = 0x5584B0;
    private static final int COL_SLOT_STAR = 0x284D76;
    private static final int COL_SELECT = 16767817;
    private static final int COL_PANEL_DARK = 1521982;
    private static final int COL_IN_USE = 0x00E676;

    private static final int[] SPARK_COLORS = new int[]{
        0xFFFFFF, 16768329, 0xFF9900, 0xFF6600, 0xFF3300, 0xFF0000
    };
    private static final int[] SUCCESS_BURST_COLORS = new int[]{
        0xFFFFFF, 0xFFF59D, 0xFFD54F, 0x00E5FF, 0x69F0AE
    };
    private static final int[] FAIL_BURST_COLORS = new int[]{
        0xFF8A80, 0xFF5252, 0xD32F2F, 0x90A4AE, 0x546E7A
    };
    private static final int[] DIR16_X = new int[]{
        100, 92, 71, 38, 0, -38, -71, -92, -100, -92, -71, -38, 0, 38, 71, 92
    };
    private static final int[] DIR16_Y = new int[]{
        0, 38, 71, 92, 100, 92, 71, 38, 0, -38, -71, -92, -100, -92, -71, -38
    };

    private static BaseScreen pendingBack;

    private ServerUiHandler.UiDocument doc;
    private ServerUiHandler.UiDocument pendingEffectDoc;
    private int[] focusIndices = new int[0];
    private int focusPos = 0;

    private boolean effActive = false;
    private int effType = 0;
    private int effPhase = 0; // 0 = forge/hammer, 1 = burst
    private int effTick = 0;
    private int effTx, effTy, effTs;
    private int effAx, effAy, effAs;
    private int effIconId = -1;
    private boolean effSuccess = false;
    private String effBanner = "";

    // Continuous FlipCard reveal wave + sparkle/blink highlight
    private boolean flipFxActive = false;
    private int flipFxTick = 0;
    private int flipGx, flipGy, flipCell, flipGap, flipPicked, flipPermMask;

    // Generic 3-sprite spinner VFX (e.g. 3 rolling dice)
    private static final int[][] SPIN_SEQ = new int[][]{
        {6, 0, 7, 1, 6, 2, 7, 3},
        {6, 5, 7, 4, 6, 3, 7, 2},
        {7, 4, 6, 1, 7, 3, 6, 5}
    };
    private boolean spinFxActive = false;
    private boolean spinFxStopped = false;
    private int spinCx, spinTopY, spinStep, spinFw, spinFh;
    private String spinPath = "";
    private final int[] spinStopFrame = new int[3];
    private final int[] spinSeqIdx = new int[3];
    private final int[] spinCurFrame = new int[3];

    // Generic arcing/floating Avatar text pool (e.g. flying money)
    private static final int MAX_FLY_FX = 24;
    private final boolean[] flyActive = new boolean[MAX_FLY_FX];
    private final String[] flyText = new String[MAX_FLY_FX];
    private final int[] flyX = new int[MAX_FLY_FX];
    private final int[] flyY = new int[MAX_FLY_FX];
    private final int[] flySx = new int[MAX_FLY_FX];
    private final int[] flySy = new int[MAX_FLY_FX];
    private final int[] flyTx = new int[MAX_FLY_FX];
    private final int[] flyTy = new int[MAX_FLY_FX];
    private final boolean[] flyTravel = new boolean[MAX_FLY_FX];
    private final boolean[] flyNumStyle = new boolean[MAX_FLY_FX];
    private final int[] flyDur = new int[MAX_FLY_FX];
    private final int[] flyDelay = new int[MAX_FLY_FX];
    private final int[] flyState = new int[MAX_FLY_FX];
    private final int[] flyMaxState = new int[MAX_FLY_FX];

    // Generic gliding sprite frame pool (e.g. sliding chips)
    private static final int MAX_SLIDE_FX = 16;
    private final boolean[] slActive = new boolean[MAX_SLIDE_FX];
    private final int[] slX = new int[MAX_SLIDE_FX];
    private final int[] slY = new int[MAX_SLIDE_FX];
    private final int[] slTx = new int[MAX_SLIDE_FX];
    private final int[] slTy = new int[MAX_SLIDE_FX];
    private final int[] slW = new int[MAX_SLIDE_FX];
    private final int[] slH = new int[MAX_SLIDE_FX];
    private final int[] slFrame = new int[MAX_SLIDE_FX];
    private final String[] slPath = new String[MAX_SLIDE_FX];
    private final String[] slLabel = new String[MAX_SLIDE_FX];

    private final Hashtable charEquipCache = new Hashtable();

    private int scrollY = 0;
    private int maxScrollY = 0;
    private int contentH = 0;
    private int lastLayoutW = -1;
    private int lastLayoutH = -1;

    private boolean dragging = false;
    private int dragStartY = 0;
    private int dragStartScroll = 0;
    private boolean dragMoved = false;

    private int pendingInputActionId = 0;
    private short pendingInputScreenId = 0;
    private int uiTick = 0;

    private final Hashtable imgCache = new Hashtable();
    private final Hashtable requestedSpecIcons = new Hashtable();

    public ServerUiScreen() {
    }

    public static boolean isOpen() {
        return instance != null && GameCanvas.var_game_BaseScreen_a == instance;
    }

    public static boolean isBlacksmithOverlayOpen() {
        return isOpen() && instance.doc != null
                && ((instance.doc.flags & ServerUiHandler.FLAG_BLACKSMITH_BUSY) != 0);
    }

    public static boolean isScreenOpen(int screenId) {
        return isOpen() && instance.doc != null && instance.doc.screenId == screenId;
    }

    public static void requestOpen(BaseScreen back, String screenKey) {
        pendingBack = back;
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendServerUiOpen(screenKey);
    }

    public static void notifyInventoryChanged() {
        if (isOpen() && instance.doc != null) {
            int sid = instance.doc.screenId;
            if (((instance.doc.flags & ServerUiHandler.FLAG_BLACKSMITH_BUSY) != 0)
                    || (sid >= 300 && sid <= 699)) {
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendServerUiAction(instance.doc.screenId, (short) 103, "");
            }
        }
    }

    public static void onServerRender(ServerUiHandler.UiDocument doc) {
        if (doc == null) return;
        if (instance == null) {
            instance = new ServerUiScreen();
        }
        BaseScreen cur = GameCanvas.var_game_BaseScreen_a;
        boolean alreadyOpen = (cur == instance);
        if (!alreadyOpen) {
            if (pendingBack != null) {
                instance.b = pendingBack;
                pendingBack = null;
            } else if (cur != null && cur != instance) {
                instance.b = cur;
            } else if (MenuScreen.var_game_MenuScreen_a != null) {
                instance.b = MenuScreen.var_game_MenuScreen_a;
            }
            if (instance.b == MenuScreen.var_game_MenuScreen_a && MenuScreen.var_game_MenuScreen_a != null
                    && ((doc.flags & ServerUiHandler.FLAG_OVERLAY_BG) != 0)) {
                MenuScreen.var_game_MenuScreen_a.var_boolean_b = true;
            }
        }
        if (alreadyOpen && instance.effActive && instance.effPhase == 0
                && instance.doc != null && instance.doc.screenId == doc.screenId) {
            instance.pendingEffectDoc = doc;
            return;
        }
        instance.applyDocument(doc, alreadyOpen);
        if (!alreadyOpen) {
            instance.b_();
        }
    }

    public static void onServerEffect(int effType, int tx, int ty, int ts, int ax, int ay, int as,
                                      int iconId, boolean ok, String banner) {
        if (instance == null || GameCanvas.var_game_BaseScreen_a != instance) return;
        if (effType == ServerUiHandler.EFFECT_CLEAR) {
            instance.effActive = false;
            instance.flipFxActive = false;
            instance.spinFxActive = false;
            instance.clearGenericPools();
            return;
        }
        if (effType == ServerUiHandler.EFFECT_SPRITE_SPIN) {
            instance.spinFxActive = true;
            instance.spinCx = tx;
            instance.spinTopY = ty;
            instance.spinStep = ts > 0 ? ts : 54;
            instance.spinFw = ax > 0 ? ax : 54;
            instance.spinFh = ay > 0 ? ay : 50;
            instance.spinPath = banner != null ? banner : "";
            instance.spinStopFrame[0] = as & 0x0F;
            instance.spinStopFrame[1] = (as >> 4) & 0x0F;
            instance.spinStopFrame[2] = (as >> 8) & 0x0F;
            instance.spinFxStopped = (iconId != 0);
            for (int d = 0; d < 3; ++d) {
                if (instance.spinFxStopped) {
                    instance.spinCurFrame[d] = instance.spinStopFrame[d];
                } else {
                    instance.spinSeqIdx[d] = 0;
                    instance.spinCurFrame[d] = SPIN_SEQ[d][0];
                }
            }
            return;
        }
        if (effType == ServerUiHandler.EFFECT_FLY_MONEY) {
            instance.spawnFlyFx(banner != null ? banner : "", tx, ty, ax, ay,
                    ts >= 0 ? ts : 0, as > 0 ? as : 22, iconId > 0 ? iconId : 44, ok);
            return;
        }
        if (effType == ServerUiHandler.EFFECT_SLIDE_SPRITE) {
            int swp = as & 0xFF;
            int shp = (as >> 8) & 0xFF;
            String raw = banner != null ? banner : "";
            String path = raw;
            String lbl = "";
            int sep = raw.indexOf('|');
            if (sep >= 0) {
                path = raw.substring(0, sep);
                lbl = raw.substring(sep + 1);
            }
            instance.spawnSlideFx(tx, ty, ax, ay, swp > 0 ? swp : 23, shp > 0 ? shp : 23, ts, path, lbl);
            return;
        }
        if (effType == ServerUiHandler.EFFECT_FLIP_WAVE) {
            instance.flipFxActive = true;
            instance.flipFxTick = 0;
            instance.flipGx = tx;
            instance.flipGy = ty;
            instance.flipCell = ts > 0 ? ts : 28;
            instance.flipGap = ax >= 0 ? ax : 4;
            instance.flipPicked = (ay >= 0 && ay < 9) ? ay : 0;
            instance.flipPermMask = iconId;
            return;
        }
        instance.effActive = true;
        instance.effType = effType;
        instance.effPhase = 0;
        instance.effTick = 0;
        instance.effTx = tx;
        instance.effTy = ty;
        instance.effTs = ts > 0 ? ts : 24;
        instance.effAx = ax;
        instance.effAy = ay;
        instance.effAs = as > 0 ? as : 20;
        instance.effIconId = iconId;
        instance.effSuccess = ok;
        instance.effBanner = banner != null ? banner : "";
        instance.pendingEffectDoc = null;
        if (iconId > 0) {
            instance.ensureSpecialIconRequested(iconId);
        }
        instance.ensureSpecialIconRequested(145);
    }

    public static void onServerClose(short screenId, String toast) {
        if (instance != null && GameCanvas.var_game_BaseScreen_a == instance) {
            if (instance.doc == null || screenId == 0 || instance.doc.screenId == screenId) {
                instance.closeLocal(false);
            }
        }
        if (toast != null && toast.length() > 0) {
            GameCanvas.void_a(toast);
        }
    }

    public static void onServerToast(int rgb, String text) {
        if (text == null || text.length() == 0) return;
        if (instance != null && instance.effActive) {
            return;
        }
        TradeScreen.showBottomTicker(text);
    }

    public static void onServerOpenLocal(String target) {
        if (target == null || target.length() == 0) return;
        BaseScreen back = (instance != null && instance.b != null && instance.b != instance)
                ? instance.b
                : (MenuScreen.var_game_MenuScreen_a != null ? MenuScreen.var_game_MenuScreen_a : GameCanvas.var_game_BaseScreen_a);
        if ("phom".equals(target)) {
            PhomScreen.open(back);
        } else if ("lieng".equals(target)) {
            LiengScreen.open(back);
        } else if ("taixiu".equals(target)) {
            TaiXiuScreen.open(back);
        } else if ("lucky_wheel".equals(target)) {
            LuckyWheelScreen.open(back);
        }
    }

    public static void onServerPromptInput(short screenId, short actionId, int maxLen, String prompt) {
        if (instance == null) {
            instance = new ServerUiScreen();
        }
        instance.openInputDialog(screenId, actionId, maxLen > 0 ? maxLen : 32, prompt);
    }

    public static void onServerPopupMenu(final short screenId, int align, short[] actIds, String[] labels) {
        if (actIds == null || labels == null || actIds.length == 0) return;
        Vector items = new Vector();
        int n = Math.min(actIds.length, labels.length);
        for (int i = 0; i < n; ++i) {
            final short aid = actIds[i];
            String lbl = (labels[i] != null) ? labels[i] : "";
            items.addElement(new GameCommand(lbl, new IActionListener() {
                public final void a() {
                    if (aid == -1) {
                        if (instance != null) instance.closeLocal(true);
                    } else if (aid != 0) {
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendServerUiAction(screenId, aid, "");
                    }
                }
            }));
        }
        if (items.size() > 0 && GameCanvas.var_game_GameHelper10_a != null) {
            GameCanvas.var_game_GameHelper10_a.a(items, align);
        }
    }

    private void openInputDialog(short screenId, int actionId, int maxLen, String prompt) {
        this.pendingInputScreenId = screenId;
        this.pendingInputActionId = actionId;
        GameCanvas.var_game_InputScreen_a.a(prompt != null ? prompt : "", new IActionListener() {
            public final void a() { ServerUiScreen.this.submitPendingInput(); }
        }, new IActionListener() {
            public final void a() {
                ServerUiScreen.this.pendingInputActionId = 0;
                GameCanvas.d();
            }
        }, maxLen);
        GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_InputScreen_a;
    }

    private boolean isOverlayMode() {
        return this.doc != null && ((this.doc.flags & ServerUiHandler.FLAG_OVERLAY_BG) != 0);
    }

    private boolean isRawDpadMode() {
        return this.doc != null && ((this.doc.flags & ServerUiHandler.FLAG_RAW_DPAD) != 0);
    }

    private void applyDocument(ServerUiHandler.UiDocument newDoc, boolean alreadyOpen) {
        boolean keep = alreadyOpen && ((newDoc.flags & ServerUiHandler.FLAG_KEEP_STATE) != 0);
        int oldFocus = this.focusPos;
        int oldScroll = this.scrollY;

        this.doc = newDoc;
        this.rebuildFocusList();
        this.lastLayoutW = -1;
        this.lastLayoutH = -1;
        this.layoutIfNeeded(GameCanvas.var_int_b, GameCanvas.var_int_c);

        if (keep) {
            if (this.focusIndices.length > 0) {
                this.focusPos = clamp(oldFocus, 0, this.focusIndices.length - 1);
            } else {
                this.focusPos = 0;
            }
            this.scrollY = clamp(oldScroll, 0, this.maxScrollY);
        } else {
            this.focusPos = 0;
            this.scrollY = 0;
        }
        this.rebuildSoftkeys();
    }

    private void rebuildFocusList() {
        if (this.doc == null || this.doc.nodes == null) {
            this.focusIndices = new int[0];
            return;
        }
        int cnt = 0;
        for (int i = 0; i < this.doc.nodes.length; ++i) {
            if (isInteractive(this.doc.nodes[i])) {
                ++cnt;
            }
        }
        int[] out = new int[cnt];
        int p = 0;
        for (int i = 0; i < this.doc.nodes.length; ++i) {
            if (isInteractive(this.doc.nodes[i])) {
                out[p++] = i;
            }
        }
        this.focusIndices = out;
    }

    private static boolean isInteractive(ServerUiHandler.UiNode n) {
        if (n == null || n.actionId == 0) return false;
        return n.type == ServerUiHandler.NODE_BUTTON
                || n.type == ServerUiHandler.NODE_LIST_ROW
                || n.type == ServerUiHandler.NODE_INPUT_BTN
                || n.type == ServerUiHandler.NODE_SLOT_BOX
                || n.type == ServerUiHandler.NODE_GAME_ICON
                || n.type == ServerUiHandler.NODE_ARROW
                || n.type == ServerUiHandler.NODE_ROUND_RECT
                || n.type == ServerUiHandler.NODE_SPRITE_FRAME;
    }

    private void rebuildSoftkeys() {
        if (this.doc == null) {
            this.f = null;
            this.g = null;
            this.h = new GameCommand("Đóng", new IActionListener() {
                public final void a() { ServerUiScreen.this.closeLocal(true); }
            });
            return;
        }
        if (this.doc.leftLabel.length() > 0 && this.doc.leftActionId != 0) {
            final short act = this.doc.leftActionId;
            this.f = new GameCommand(this.doc.leftLabel, new IActionListener() {
                public final void a() { ServerUiScreen.this.triggerSoftkey(act); }
            });
        } else {
            this.f = null;
        }
        if (this.doc.centerLabel.length() > 0 && this.doc.centerActionId != 0) {
            final short act = this.doc.centerActionId;
            this.g = new GameCommand(this.doc.centerLabel, new IActionListener() {
                public final void a() { ServerUiScreen.this.triggerSoftkey(act); }
            });
        } else if (!this.isOverlayMode() && this.focusIndices.length > 0) {
            this.g = new GameCommand("Chọn", new IActionListener() {
                public final void a() { ServerUiScreen.this.activateFocusedNode(); }
            });
        } else {
            this.g = null;
        }
        if (this.doc.rightActionId == -2) {
            this.h = null;
        } else if (this.doc.rightLabel.length() > 0 && this.doc.rightActionId != 0) {
            final short act = this.doc.rightActionId;
            this.h = new GameCommand(this.doc.rightLabel, new IActionListener() {
                public final void a() { ServerUiScreen.this.triggerSoftkey(act); }
            });
        } else {
            this.h = new GameCommand("Đóng", new IActionListener() {
                public final void a() { ServerUiScreen.this.closeLocal(true); }
            });
        }
    }

    private void triggerSoftkey(short actionId) {
        if (actionId == -1) {
            this.closeLocal(true);
            return;
        }
        if (this.doc != null) {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendServerUiAction(this.doc.screenId, actionId, "");
        }
    }

    private void closeLocal(boolean notifyServer) {
        this.effActive = false;
        this.flipFxActive = false;
        this.spinFxActive = false;
        this.clearGenericPools();
        this.pendingEffectDoc = null;
        short sid = (this.doc != null) ? this.doc.screenId : 0;
        boolean wasBusy = this.doc != null && ((this.doc.flags & ServerUiHandler.FLAG_BLACKSMITH_BUSY) != 0);
        if (wasBusy) {
            ConnectionWatchdog cw = ConnectionWatchdog.game_ConnectionWatchdog_a();
            if (cw != null) cw.sendTradeBlacksmithBusy(false);
        }
        if (notifyServer && sid != 0) {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendServerUiClose(sid);
        }
        if (this.b == MenuScreen.var_game_MenuScreen_a && MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.var_boolean_b = false;
        }
        if (this.b != null && this.b != this) {
            this.b.b_();
        } else if (MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.b_();
        }
    }

    private void activateFocusedNode() {
        if (this.doc == null || this.focusIndices.length == 0) return;
        int idx = this.focusIndices[clamp(this.focusPos, 0, this.focusIndices.length - 1)];
        this.activateNode(this.doc.nodes[idx]);
    }

    private void activateNode(ServerUiHandler.UiNode n) {
        if (n == null || this.doc == null) return;
        if (n.actionId == -1) {
            this.closeLocal(true);
            return;
        }
        if (n.type == ServerUiHandler.NODE_INPUT_BTN) {
            int maxLen = n.extra > 0 ? n.extra : 64;
            String prompt = (n.text2 != null && n.text2.length() > 0) ? n.text2 : n.text1;
            this.openInputDialog(this.doc.screenId, n.actionId, maxLen, prompt);
            return;
        }
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendServerUiAction(this.doc.screenId, (short) n.actionId, "");
    }

    private void submitPendingInput() {
        String val = GameCanvas.var_game_InputScreen_a.a.java_lang_String_a();
        int act = this.pendingInputActionId;
        short sid = (this.pendingInputScreenId != 0) ? this.pendingInputScreenId : (this.doc != null ? this.doc.screenId : 0);
        this.pendingInputActionId = 0;
        this.pendingInputScreenId = 0;
        GameCanvas.d();
        if (val == null) val = "";
        if (sid != 0 && act != 0) {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendServerUiAction(sid, (short) act, val.trim());
        }
    }

    private void layoutIfNeeded(int w, int h) {
        if (this.doc == null || this.doc.nodes == null) return;
        if (w == this.lastLayoutW && h == this.lastLayoutH) return;
        this.lastLayoutW = w;
        this.lastLayoutH = h;

        if (this.isOverlayMode()) {
            for (int i = 0; i < this.doc.nodes.length; ++i) {
                ServerUiHandler.UiNode n = this.doc.nodes[i];
                if (n.type == ServerUiHandler.NODE_ARROW) {
                    n.lx = n.x - 10;
                    n.ly = n.y - 10;
                    n.lw = 20;
                    n.lh = 20;
                } else if (n.type == ServerUiHandler.NODE_GAME_ICON && n.fontId == ServerUiHandler.ICON_AVATAR_GAME) {
                    n.lx = n.x - 30;
                    n.ly = n.y - 26;
                    n.lw = 60;
                    n.lh = 68;
                } else if (n.type == ServerUiHandler.NODE_SPRITE_FRAME && ((n.extra2 & 1) != 0)) {
                    n.lx = n.x - n.w / 2;
                    n.ly = n.y - n.h / 2;
                    n.lw = n.w;
                    n.lh = n.h;
                } else {
                    n.lx = n.x;
                    n.ly = n.y;
                    n.lw = n.w;
                    n.lh = n.h;
                }
            }
            this.contentH = h;
            this.maxScrollY = 0;
            this.scrollY = 0;
            return;
        }

        int viewH = Math.max(40, h - HEADER_H - FOOTER_H);
        int pad = 8;
        int flowY = 8;
        int maxBottom = 0;

        for (int i = 0; i < this.doc.nodes.length; ++i) {
            ServerUiHandler.UiNode n = this.doc.nodes[i];
            int nx, ny, nw, nh;
            if (n.type == ServerUiHandler.NODE_LIST_ROW) {
                nx = pad;
                nw = Math.max(40, w - pad * 2);
                nh = Math.max(24, n.h);
                ny = flowY;
                flowY += nh + 5;
            } else if (n.anchor == ServerUiHandler.ANCHOR_FLOW) {
                int gap = Math.max(0, n.y);
                nw = (n.w <= 0) ? Math.max(40, w - pad * 2) : Math.min(n.w, w - pad * 2);
                nh = (n.h > 0) ? n.h : (n.type == ServerUiHandler.NODE_TEXT ? 16 : (n.type == ServerUiHandler.NODE_SEPARATOR ? 2 : 26));
                nx = (n.x == 0) ? (w - nw) / 2 : (pad + n.x);
                ny = flowY + gap;
                flowY = ny + nh + 5;
            } else if (n.anchor == ServerUiHandler.ANCHOR_PERCENT) {
                nx = (w * n.x) / 1000;
                ny = (viewH * n.y) / 1000;
                nw = (w * n.w) / 1000;
                nh = (viewH * n.h) / 1000;
            } else if (n.anchor == ServerUiHandler.ANCHOR_CENTER_X) {
                nw = (n.w <= 0) ? Math.max(40, w - pad * 2) : Math.min(n.w, w - 8);
                nh = n.h;
                nx = (w / 2) + n.x - (nw / 2);
                ny = n.y;
            } else {
                nx = n.x;
                ny = n.y;
                nw = (n.w <= 0) ? Math.max(40, w - nx - pad) : n.w;
                nh = n.h;
            }
            n.lx = nx;
            n.ly = ny;
            n.lw = nw;
            n.lh = nh;
            if (ny + nh > maxBottom) {
                maxBottom = ny + nh;
            }
        }
        this.contentH = maxBottom + 10;
        this.maxScrollY = Math.max(0, this.contentH - viewH);
        this.scrollY = clamp(this.scrollY, 0, this.maxScrollY);
    }

    private void ensureFocusVisible(int h) {
        if (this.doc == null || this.focusIndices.length == 0 || this.isOverlayMode()) return;
        int viewH = Math.max(40, h - HEADER_H - FOOTER_H);
        ServerUiHandler.UiNode n = this.doc.nodes[this.focusIndices[this.focusPos]];
        if (n.ly < this.scrollY + 4) {
            this.scrollY = Math.max(0, n.ly - 6);
        } else if (n.ly + n.lh > this.scrollY + viewH - 4) {
            this.scrollY = clamp(n.ly + n.lh - viewH + 8, 0, this.maxScrollY);
        }
    }

    public final void c() {
        ++this.uiTick;
        if (this.flipFxActive) {
            ++this.flipFxTick;
        }
        if (this.spinFxActive && !this.spinFxStopped && (this.uiTick % 2) == 0) {
            for (int d = 0; d < 3; ++d) {
                this.spinSeqIdx[d] = (this.spinSeqIdx[d] + 1) % SPIN_SEQ[d].length;
                this.spinCurFrame[d] = SPIN_SEQ[d][this.spinSeqIdx[d]];
            }
        }
        this.updateGenericPools();
        if (this.effActive) {
            ++this.effTick;
            int forgeTicks = (this.effType == ServerUiHandler.EFFECT_HAMMER) ? 33 : 26;
            if (this.effPhase == 0 && this.effTick >= forgeTicks) {
                this.effPhase = 1;
                this.effTick = 0;
                if (this.pendingEffectDoc != null) {
                    ServerUiHandler.UiDocument next = this.pendingEffectDoc;
                    this.pendingEffectDoc = null;
                    this.applyDocument(next, true);
                }
            } else if (this.effPhase == 1 && this.effTick >= 26) {
                this.effActive = false;
                this.effTick = 0;
                if (this.pendingEffectDoc != null) {
                    ServerUiHandler.UiDocument next = this.pendingEffectDoc;
                    this.pendingEffectDoc = null;
                    this.applyDocument(next, true);
                }
            }
        }
    }

    public final void void_b() {
        if (this.effActive || (this.flipFxActive && this.flipFxTick < 46)) {
            return;
        }
        if (GameCanvas.var_game_GameHelper21_a != null
                || (GameCanvas.var_game_GameHelper10_a != null && GameCanvas.var_game_GameHelper10_a.var_boolean_a)) {
            super.void_b();
            return;
        }
        super.void_b();
        this.layoutIfNeeded(GameCanvas.var_int_b, GameCanvas.var_int_c);

        if (this.isRawDpadMode() && this.doc != null) {
            if (GameCanvas.var_boolean_arr_a[4]) {
                GameCanvas.var_boolean_arr_a[4] = false;
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendServerUiAction(this.doc.screenId, ServerUiHandler.ACT_KEY_LEFT, "");
                return;
            }
            if (GameCanvas.var_boolean_arr_a[6]) {
                GameCanvas.var_boolean_arr_a[6] = false;
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendServerUiAction(this.doc.screenId, ServerUiHandler.ACT_KEY_RIGHT, "");
                return;
            }
            if (GameCanvas.var_boolean_arr_a[2]) {
                GameCanvas.var_boolean_arr_a[2] = false;
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendServerUiAction(this.doc.screenId, ServerUiHandler.ACT_KEY_UP, "");
                return;
            }
            if (GameCanvas.var_boolean_arr_a[8]) {
                GameCanvas.var_boolean_arr_a[8] = false;
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendServerUiAction(this.doc.screenId, ServerUiHandler.ACT_KEY_DOWN, "");
                return;
            }
            if (GameCanvas.var_boolean_arr_a[5]) {
                GameCanvas.var_boolean_arr_a[5] = false;
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendServerUiAction(this.doc.screenId, ServerUiHandler.ACT_KEY_FIRE, "");
                return;
            }
        } else {
            if (GameCanvas.var_boolean_arr_a[2] || GameCanvas.var_boolean_arr_a[4]) {
                GameCanvas.var_boolean_arr_a[2] = false;
                GameCanvas.var_boolean_arr_a[4] = false;
                if (this.focusIndices.length > 0) {
                    this.focusPos = (this.focusPos - 1 + this.focusIndices.length) % this.focusIndices.length;
                    this.ensureFocusVisible(GameCanvas.var_int_c);
                } else {
                    this.scrollY = clamp(this.scrollY - 24, 0, this.maxScrollY);
                }
            }
            if (GameCanvas.var_boolean_arr_a[8] || GameCanvas.var_boolean_arr_a[6]) {
                GameCanvas.var_boolean_arr_a[8] = false;
                GameCanvas.var_boolean_arr_a[6] = false;
                if (this.focusIndices.length > 0) {
                    this.focusPos = (this.focusPos + 1) % this.focusIndices.length;
                    this.ensureFocusVisible(GameCanvas.var_int_c);
                } else {
                    this.scrollY = clamp(this.scrollY + 24, 0, this.maxScrollY);
                }
            }
            if (GameCanvas.var_boolean_arr_a[5]) {
                GameCanvas.var_boolean_arr_a[5] = false;
                this.activateFocusedNode();
                return;
            }
        }

        if (this.isOverlayMode()) {
            if (GameCanvas.var_boolean_c && this.doc != null && this.doc.nodes != null) {
                int px = GameCanvas.f;
                int py = GameCanvas.g;
                if (py < GameCanvas.var_int_c - BaseScreen.var_int_r) {
                    for (int f = this.focusIndices.length - 1; f >= 0; --f) {
                        ServerUiHandler.UiNode n = this.doc.nodes[this.focusIndices[f]];
                        if (px >= n.lx && px <= n.lx + n.lw && py >= n.ly && py <= n.ly + n.lh) {
                            GameCanvas.var_boolean_c = false;
                            this.focusPos = f;
                            this.activateNode(n);
                            return;
                        }
                    }
                }
            }
            return;
        }

        int viewBottom = GameCanvas.var_int_c - FOOTER_H;
        if (GameCanvas.var_boolean_b) {
            if (!this.dragging && GameCanvas.g >= HEADER_H && GameCanvas.g < viewBottom) {
                this.dragging = true;
                this.dragStartY = GameCanvas.g;
                this.dragStartScroll = this.scrollY;
                this.dragMoved = false;
            } else if (this.dragging) {
                int dy = GameCanvas.g - this.dragStartY;
                if (Math.abs(dy) > 6) {
                    this.dragMoved = true;
                }
                if (this.dragMoved && this.maxScrollY > 0) {
                    this.scrollY = clamp(this.dragStartScroll - dy, 0, this.maxScrollY);
                }
            }
        } else if (this.dragging) {
            boolean wasDrag = this.dragMoved;
            this.dragging = false;
            this.dragMoved = false;
            if (wasDrag) {
                GameCanvas.var_boolean_c = false;
            }
        }

        if (GameCanvas.var_boolean_c && this.doc != null && this.doc.nodes != null) {
            int px = GameCanvas.f;
            int py = GameCanvas.g;
            if (py >= HEADER_H && py < viewBottom) {
                int cy = py - HEADER_H + this.scrollY;
                for (int f = 0; f < this.focusIndices.length; ++f) {
                    ServerUiHandler.UiNode n = this.doc.nodes[this.focusIndices[f]];
                    if (px >= n.lx && px <= n.lx + n.lw && cy >= n.ly && cy <= n.ly + n.lh) {
                        GameCanvas.var_boolean_c = false;
                        this.focusPos = f;
                        this.activateNode(n);
                        return;
                    }
                }
            }
        }
    }

    public final void a(Graphics g) {
        int w = GameCanvas.var_int_b;
        int h = GameCanvas.var_int_c;
        this.layoutIfNeeded(w, h);

        if (this.isOverlayMode()) {
            if (this.b != null && this.b != this) {
                this.b.a(g);
            }
            g.translate(-g.getTranslateX(), -g.getTranslateY());
            g.setClip(0, 0, w, h);

            if (this.doc != null && this.doc.nodes != null) {
                for (int i = 0; i < this.doc.nodes.length; ++i) {
                    ServerUiHandler.UiNode n = this.doc.nodes[i];
                    paintNode(g, n, n.lx, n.ly, n.lw, n.lh, false, w, h);
                }
            }

            g.setClip(0, 0, w, h);
            this.paintSlideFx(g);
            if (this.spinFxActive) {
                this.paintSpinFx(g);
            }
            this.paintFlyFx(g, w);
            if (this.flipFxActive) {
                paintFlipWaveOverlay(g);
            }
            if (this.effActive) {
                paintEffectOverlay(g, w, h);
            }
            super.a(g);
            return;
        }

        int bgTop = (this.doc != null) ? this.doc.bgTopRgb : 0x0E1B2A;
        int bgBot = (this.doc != null) ? this.doc.bgBottomRgb : 0x071019;
        paintVerticalGradient(g, 0, 0, w, h, bgTop, bgBot);

        int hdrBg = (this.doc != null) ? this.doc.headerBgRgb : 0x16324F;
        g.setColor(hdrBg);
        g.fillRect(0, 0, w, HEADER_H);
        g.setColor(0x3B7BBF);
        g.fillRect(0, HEADER_H - 1, w, 1);
        String title = (this.doc != null && this.doc.headerTitle.length() > 0) ? this.doc.headerTitle : MENU_TITLE;
        FontRenderer.f.a(g, fit(title, w - 16, FontRenderer.f), w / 2, (HEADER_H - FontRenderer.f.a()) / 2, 2);

        int viewH = Math.max(20, h - HEADER_H - FOOTER_H);
        g.setClip(0, HEADER_H, w, viewH);

        int focusedNodeIdx = (this.focusIndices.length > 0) ? this.focusIndices[clamp(this.focusPos, 0, this.focusIndices.length - 1)] : -1;
        if (this.doc != null && this.doc.nodes != null) {
            for (int i = 0; i < this.doc.nodes.length; ++i) {
                ServerUiHandler.UiNode n = this.doc.nodes[i];
                int sy = HEADER_H + n.ly - this.scrollY;
                if (sy + Math.max(n.lh, 32) < HEADER_H - 10 || sy > h - FOOTER_H + 10) {
                    continue;
                }
                paintNode(g, n, n.lx, sy, n.lw, n.lh, i == focusedNodeIdx, w, h);
            }
        }

        if (this.maxScrollY > 0 && this.contentH > 0) {
            int barH = Math.max(18, (viewH * viewH) / this.contentH);
            int barY = HEADER_H + ((viewH - barH) * this.scrollY) / this.maxScrollY;
            g.setColor(0x284A6E);
            g.fillRect(w - 4, HEADER_H + 2, 3, viewH - 4);
            g.setColor(0x7EC8FF);
            g.fillRect(w - 4, barY, 3, barH);
        }

        g.setClip(0, 0, w, h);

        g.setColor(0x13263B);
        g.fillRect(0, h - FOOTER_H, w, FOOTER_H);
        g.setColor(0x3B7BBF);
        g.fillRect(0, h - FOOTER_H, w, 1);
        super.a(g);
    }

    private static FontRenderer fontById(int id) {
        if (id == 1) return FontRenderer.f;
        if (id == 2) return FontRenderer.c;
        if (id == 3) return FontRenderer.b;
        if (id == 4) return FontRenderer.d;
        if (id == 5) return FontRenderer.h;
        return FontRenderer.e;
    }

    private static ItemTemplate findEquipByKey(int key) {
        if (key < 0 || EquipScreen.var_java_util_Vector_a == null) {
            return null;
        }
        Vector all = EquipScreen.var_java_util_Vector_a;
        for (int i = 0; i < all.size(); ++i) {
            ItemTemplate it = (ItemTemplate) all.elementAt(i);
            if (it != null && !it.var_boolean_d && it.var_int_a == key) {
                return it;
            }
        }
        return null;
    }

    private static ItemTemplate findSpecialById(int itemId) {
        if (itemId < 0 || EquipScreen.var_java_util_Vector_a == null) {
            return null;
        }
        Vector all = EquipScreen.var_java_util_Vector_a;
        for (int i = 0; i < all.size(); ++i) {
            ItemTemplate it = (ItemTemplate) all.elementAt(i);
            if (it != null && it.var_boolean_d && it.var_short_a == itemId) {
                return it;
            }
        }
        return null;
    }

    private void ensureSpecialIconRequested(int itemId) {
        if (itemId < 0 || GameHelper37.boolean_a(itemId)) return;
        Integer k = new Integer(itemId);
        if (this.requestedSpecIcons.containsKey(k)) return;
        this.requestedSpecIcons.put(k, Boolean.TRUE);
        try {
            ConnectionWatchdog.game_ConnectionWatchdog_a().a((byte) 0, (short) itemId, (byte) -1);
        } catch (Throwable ignored) {
        }
    }

    private static void drawSlotFrame(Graphics g, int x, int y, int size, boolean sel, int highlightRgb) {
        g.setColor(COL_SLOT_BG);
        g.fillRect(x, y, size, size);
        int cx = x + size / 2;
        int cy = y + size / 2;
        g.setColor(COL_SLOT_STAR);
        g.drawLine(cx - 4, cy, cx + 4, cy);
        g.drawLine(cx, cy - 4, cx, cy + 4);
        g.setColor(sel ? COL_SELECT : COL_SLOT_LINE);
        g.drawRect(x, y, size - 1, size - 1);
        if (sel && size > 4) {
            g.drawRect(x + 1, y + 1, size - 3, size - 3);
        }
        if (highlightRgb >= 0 && size > 5) {
            g.setColor(highlightRgb);
            g.drawRect(x + 1, y + 1, size - 3, size - 3);
        }
    }

    private static void drawArrow(Graphics g, int cx, int cy, boolean left, int color) {
        g.setColor(COL_PANEL_DARK);
        if (left) {
            for (int i = 0; i < 6; ++i) g.fillRect(cx - 5 + i, cy - i, 1, i * 2 + 1);
            g.fillRect(cx + 1, cy - 3, 5, 7);
        } else {
            for (int i = 0; i < 6; ++i) g.fillRect(cx + 5 - i, cy - i, 1, i * 2 + 1);
            g.fillRect(cx - 5, cy - 3, 5, 7);
        }
        g.setColor(color);
        if (left) {
            for (int i = 0; i < 5; ++i) g.fillRect(cx - 4 + i, cy - i, 1, i * 2 + 1);
            g.fillRect(cx + 1, cy - 2, 4, 5);
        } else {
            for (int i = 0; i < 5; ++i) g.fillRect(cx + 4 - i, cy - i, 1, i * 2 + 1);
            g.fillRect(cx - 4, cy - 2, 4, 5);
        }
    }

    private Image getHammerSprite(int prefId) {
        if (prefId > 0) {
            ItemTemplate ref = findSpecialById(prefId);
            if (ref != null && ref.var_javax_microedition_lcdui_Image_a != null) return ref.var_javax_microedition_lcdui_Image_a;
            if (GameHelper37.boolean_a(prefId)) return GameHelper37.javax_microedition_lcdui_Image_a(prefId);
        }
        if (GameHelper37.boolean_a(145)) return GameHelper37.javax_microedition_lcdui_Image_a(145);
        if (GameHelper37.boolean_a(146)) return GameHelper37.javax_microedition_lcdui_Image_a(146);
        return null;
    }

    private static void paintChasingSparks(Graphics g, int sx, int sy, int size, int tick) {
        if (size <= 2) return;
        int perim = size * 4;
        for (int i = 0; i < SPARK_COLORS.length; ++i) {
            int pos = (tick * 4 - i * 4) % perim;
            if (pos < 0) pos += perim;
            int px, py;
            if (pos < size) { px = sx + pos; py = sy; }
            else if (pos < size * 2) { px = sx + size; py = sy + (pos - size); }
            else if (pos < size * 3) { px = sx + size - (pos - size * 2); py = sy + size; }
            else { px = sx; py = sy + size - (pos - size * 3); }
            int sz = 4 - i / 2;
            g.setColor(SPARK_COLORS[i]);
            g.fillRect(px - sz / 2, py - sz / 2, sz, sz);
        }
        if (tick % 6 < 3) {
            g.setColor(0xFFFFFF);
            g.drawRect(sx, sy, size, size);
        }
    }

    private static void paintBlacksmithHammer(Graphics g, int ix, int iy, int pose) {
        int colOutline = 0x16100E, colWood = 0x986030, colWoodHi = 0xC88A4B;
        int colSteel = 0x96A2B2, colSteelHi = 0xE2ECF8, colSteelDk = 0x586270;
        if (pose == 0) {
            for (int k = 0; k < 11; ++k) {
                g.setColor(colOutline); g.fillRect(ix + 12 + k, iy - 4 - k, 4, 4);
            }
            for (int k = 0; k < 11; ++k) {
                g.setColor(k % 2 == 0 ? colWood : colWoodHi); g.fillRect(ix + 13 + k, iy - 3 - k, 2, 2);
            }
            int hx = ix + 11, hy = iy - 19;
            g.setColor(colOutline); g.fillRect(hx - 1, hy - 1, 13, 9);
            g.setColor(colSteel); g.fillRect(hx, hy, 11, 7);
            g.setColor(colSteelHi); g.fillRect(hx, hy, 11, 2);
            g.setColor(colSteelDk); g.fillRect(hx, hy + 5, 11, 2); g.fillRect(hx + 8, hy, 3, 7);
        } else if (pose == 1) {
            g.setColor(0xFFF59D); g.drawLine(ix + 10, iy - 16, ix + 2, iy - 8);
            g.setColor(0xFFB300); g.drawLine(ix + 13, iy - 14, ix + 5, iy - 6);
            for (int k = 0; k < 12; ++k) {
                g.setColor(colOutline); g.fillRect(ix + 8 + k, iy - 7 - k / 2, 4, 4);
            }
            for (int k = 0; k < 12; ++k) {
                g.setColor(k % 2 == 0 ? colWood : colWoodHi); g.fillRect(ix + 9 + k, iy - 6 - k / 2, 2, 2);
            }
            int hx = ix + 2, hy = iy - 13;
            g.setColor(colOutline); g.fillRect(hx - 1, hy - 1, 12, 9);
            g.setColor(colSteel); g.fillRect(hx, hy, 10, 7);
            g.setColor(colSteelHi); g.fillRect(hx, hy, 10, 2);
            g.setColor(colSteelDk); g.fillRect(hx, hy + 5, 10, 2);
        } else {
            g.setColor(colOutline); g.fillRect(ix + 4, iy - 5, 16, 5);
            g.setColor(colWood); g.fillRect(ix + 5, iy - 4, 14, 3);
            g.setColor(colWoodHi); g.fillRect(ix + 5, iy - 4, 14, 1);
            int hx = ix - 4, hy = iy - 9;
            g.setColor(colOutline); g.fillRect(hx - 1, hy - 1, 10, 12);
            g.setColor(colSteel); g.fillRect(hx, hy, 8, 10);
            g.setColor(colSteelHi); g.fillRect(hx, hy, 2, 10);
            g.setColor(colSteelDk); g.fillRect(hx + 6, hy, 2, 10); g.fillRect(hx, hy + 8, 8, 2);
        }
    }

    private void paintEffectOverlay(Graphics g, int sw, int sh) {
        int tx = this.effTx, ty = this.effTy, ts = this.effTs;
        int slotLeft = tx - ts / 2, slotTop = ty - ts / 2;

        if (this.effPhase == 0) {
            if (this.effType == ServerUiHandler.EFFECT_HAMMER) {
                int cyc = this.effTick % 11;
                int hammerOffX, hammerOffY, pose;
                if (cyc <= 4) { pose = 0; hammerOffX = 4 + cyc; hammerOffY = -4 - cyc * 2; }
                else if (cyc == 5) { pose = 1; hammerOffX = 5; hammerOffY = -7; }
                else if (cyc == 6) { pose = 1; hammerOffX = 3; hammerOffY = -3; }
                else if (cyc <= 8) { pose = 2; hammerOffX = 1; hammerOffY = 0; }
                else { pose = 1; hammerOffX = 2 + (cyc - 8) * 2; hammerOffY = -(cyc - 8) * 3; }

                if (cyc == 7 || cyc == 8) {
                    int r = ts / 2 + (cyc == 7 ? 1 : 4);
                    g.setColor(cyc == 7 ? 0xFFFFFF : COL_SELECT);
                    g.drawRect(tx - r, ty - r, r * 2, r * 2);
                    int sparkAge = cyc - 6;
                    for (int sp = 0; sp < 6; ++sp) {
                        int dIdx = (sp * 3 + this.effTick) % 16;
                        int dist = sparkAge * 7 + (sp % 2) * 3;
                        int sxp = tx + (DIR16_X[dIdx] * dist) / 100;
                        int syp = ty - 3 + (DIR16_Y[dIdx] * dist) / 100;
                        g.setColor(sp % 2 == 0 ? 0xFFFFFF : 0xFFD54F);
                        g.fillRect(sxp - 1, syp - 1, 3, 3);
                    }
                    int hs = this.effAs;
                    g.setColor(0xFFF59D);
                    g.drawRect(this.effAx - hs / 2, this.effAy - hs / 2, hs, hs);
                }

                Image hammerImg = getHammerSprite(this.effIconId);
                if (hammerImg != null) {
                    int hx = tx + 5 + hammerOffX;
                    int hy = ty - 3 + hammerOffY;
                    if (pose == 1) {
                        g.setColor(0xFFF59D);
                        g.drawLine(hx + 3, hy - 8, hx - 2, hy - 2);
                    }
                    g.drawImage(hammerImg, hx, hy, 3);
                } else {
                    paintBlacksmithHammer(g, tx + 2 + hammerOffX, ty - 2 + hammerOffY, pose);
                }
                paintChasingSparks(g, this.effAx - this.effAs / 2, this.effAy - this.effAs / 2, this.effAs, this.effTick);
            } else {
                // Pha 1 (0..10): tia nang luong bay cong Bezier tu nguon -> dich; Pha 2 (10..26): tu luc + 2 chuoi tia lua nguoc chieu
                if (this.effTick <= 11 && (this.effAx != tx || this.effAy != ty)) {
                    int step = this.effTick;
                    for (int k = 0; k < 3; ++k) {
                        int el = step - k * 2;
                        if (el < 0 || el > 9) continue;
                        int u = (el * 100) / 9;
                        int inv = 100 - u;
                        int midX = (this.effAx + tx) / 2;
                        int midY = Math.min(this.effAy, ty) - 18 - k * 6;
                        int px = (inv * inv * this.effAx + 2 * inv * u * midX + u * u * tx) / 10000;
                        int py = (inv * inv * this.effAy + 2 * inv * u * midY + u * u * ty) / 10000;
                        g.setColor(k == 0 ? 0xFFFFFF : (k == 1 ? 0xFFD54F : 0xFF9800));
                        g.fillRect(px - 3, py - 3, 6, 6);
                    }
                }
                int pulse = this.effTick % 8;
                int ringR = ts / 2 + 2 + pulse;
                g.setColor(0xFF9800);
                g.drawRect(tx - ringR, ty - ringR, ringR * 2, ringR * 2);
                if (pulse < 5) {
                    g.setColor(0xFFF59D);
                    g.drawRect(tx - ringR + 2, ty - ringR + 2, ringR * 2 - 4, ringR * 2 - 4);
                }
                paintChasingSparks(g, slotLeft, slotTop, ts, this.effTick);
                int perim = Math.max(4, ts * 4);
                for (int i = 0; i < SPARK_COLORS.length; ++i) {
                    int pos = (perim / 2 + this.effTick * 5 - i * 4) % perim;
                    if (pos < 0) pos += perim;
                    int sx2, sy2;
                    if (pos < ts) { sx2 = slotLeft + pos; sy2 = slotTop; }
                    else if (pos < ts * 2) { sx2 = slotLeft + ts; sy2 = slotTop + (pos - ts); }
                    else if (pos < ts * 3) { sx2 = slotLeft + ts - (pos - ts * 2); sy2 = slotTop + ts; }
                    else { sx2 = slotLeft; sy2 = slotTop + ts - (pos - ts * 3); }
                    int sz = 4 - i / 2;
                    g.setColor(SPARK_COLORS[i]);
                    g.fillRect(sx2 - sz / 2, sy2 - sz / 2, sz, sz);
                }
                for (int e = 0; e < 6; ++e) {
                    int age = (this.effTick + e * 4) % 16;
                    int ex = tx + ((e * 11 - 27) * (16 - age)) / 18;
                    int ey = ty - age * 2;
                    int sz = age < 8 ? 3 : 2;
                    g.setColor(age < 6 ? 0xFFFFFF : (age < 11 ? 0xFFD54F : 0xFF5722));
                    g.fillRect(ex - sz / 2, ey - sz / 2, sz, sz);
                }
            }
        } else {
            int bxCenter = (this.effType == ServerUiHandler.EFFECT_HAMMER) ? this.effAx : tx;
            int byCenter = (this.effType == ServerUiHandler.EFFECT_HAMMER) ? this.effAy : ty;
            int bSize = (this.effType == ServerUiHandler.EFFECT_HAMMER) ? this.effAs : ts;
            int bLeft = bxCenter - bSize / 2;
            int bTop = byCenter - bSize / 2;
            int t = this.effTick;

            if (t <= 3) {
                g.setColor(this.effSuccess ? 0xFFFFFF : 0xFF5252);
                g.fillRect(bLeft - 2, bTop - 2, bSize + 4, bSize + 4);
                if (this.effType == ServerUiHandler.EFFECT_HAMMER) {
                    g.fillRect(slotLeft - 1, slotTop - 1, ts + 2, ts + 2);
                }
            }
            if (this.effSuccess) {
                int r1 = 8 + t * 2;
                if (t < 18) { g.setColor(0xFFF59D); g.drawRect(bxCenter - r1, byCenter - r1, r1 * 2, r1 * 2); }
                if (t >= 3 && t < 22) { int r2 = 6 + (t - 3) * 2; g.setColor(0x00E5FF); g.drawRect(bxCenter - r2, byCenter - r2, r2 * 2, r2 * 2); }
                for (int i = 0; i < 16; ++i) {
                    int dist = (t * (24 + (i % 3) * 7)) / 14;
                    int px = bxCenter + (DIR16_X[i] * dist) / 100;
                    int py = byCenter + (DIR16_Y[i] * dist) / 100;
                    int sz = (t < 10) ? 4 : ((t < 20) ? 3 : 2);
                    g.setColor(SUCCESS_BURST_COLORS[(i + t) % SUCCESS_BURST_COLORS.length]);
                    g.fillRect(px - sz / 2, py - sz / 2, sz, sz);
                }
            } else {
                if (t < 14) { int r1 = 8 + t * 2; g.setColor(0xFF5252); g.drawRect(bxCenter - r1, byCenter - r1, r1 * 2, r1 * 2); }
                for (int i = 0; i < 12; ++i) {
                    int dirIdx = (i * 16) / 12;
                    int dist = (t * (16 + (i % 3) * 5)) / 14;
                    int px = bxCenter + (DIR16_X[dirIdx] * dist) / 100;
                    int py = byCenter + (DIR16_Y[dirIdx] * dist) / 100 + (t * t) / 28;
                    int sz = (t < 12) ? 4 : 2;
                    g.setColor(FAIL_BURST_COLORS[(i + t / 2) % FAIL_BURST_COLORS.length]);
                    g.fillRect(px - sz / 2, py - sz / 2, sz, sz);
                }
            }
            if (this.effBanner != null && this.effBanner.length() > 0) {
                int lift = Math.min(18, t);
                int by = Math.max(24, bTop - 6 - lift / 2);
                int bw = FontRenderer.b.a(this.effBanner) + 12;
                int bx = clamp(bxCenter, bw / 2 + 8, sw - bw / 2 - 8);
                g.setColor(COL_PANEL_DARK);
                g.fillRoundRect(bx - bw / 2, by - 2, bw, 16, 4, 4);
                g.setColor(this.effSuccess ? COL_IN_USE : 0xFF5252);
                g.drawRoundRect(bx - bw / 2, by - 2, bw - 1, 15, 4, 4);
                (this.effSuccess ? FontRenderer.c : FontRenderer.d).a(g, this.effBanner, bx, by, 2);
            }
        }
    }

    private void paintFlipWaveOverlay(Graphics g) {
        int step = this.flipCell + this.flipGap;
        for (int i = 0; i < 9; ++i) {
            int cx = this.flipGx + (i % 3) * step;
            int cy = this.flipGy + (i / 3) * step;
            boolean isPicked = (i == this.flipPicked);
            int order = isPicked ? -1 : ((i < this.flipPicked) ? i : (i - 1));
            int start = isPicked ? 0 : (26 + order * 2);
            boolean revealed = isPicked ? (this.flipFxTick >= 6) : (this.flipFxTick >= start + 2);
            int blinkAge = isPicked
                    ? (this.flipFxTick < 12 ? this.flipFxTick : -1)
                    : ((this.flipFxTick >= start && this.flipFxTick < start + 6) ? (this.flipFxTick - start) : -1);
            boolean blinkBright = (blinkAge >= 0) && ((blinkAge / 2) % 2 == 0);

            if (!revealed) {
                int pad = 3;
                int ix = cx + pad, iy = cy + pad, iw = this.flipCell - pad * 2, ih = this.flipCell - pad * 2;
                g.setColor(blinkBright ? (isPicked ? 0xFFF59D : 0xB3E5FC) : 0x0E243D);
                g.fillRect(cx + 1, cy + 1, this.flipCell - 2, this.flipCell - 2);
                g.setColor(blinkBright ? 0xFFE082 : 0x0E243D);
                g.fillRect(ix, iy, iw, ih);
                g.setColor(blinkBright ? 0xFFFFFF : 0x4B7AA8);
                g.drawRect(ix, iy, iw - 1, ih - 1);
                int mx = cx + this.flipCell / 2, my = cy + this.flipCell / 2;
                int r = Math.max(4, Math.min(7, this.flipCell / 5));
                g.setColor(blinkBright ? 0xFFFFFF : 0xFFD54F);
                g.fillRect(mx - 1, my - r, 3, r * 2 + 1);
                g.fillRect(mx - r, my - 1, r * 2 + 1, 3);
                g.setColor(0xFF8F00);
                g.fillRect(mx - 1, my - 1, 3, 3);
                g.setColor(blinkBright ? 0xFFFFFF : COL_SLOT_LINE);
                g.drawRect(cx, cy, this.flipCell - 1, this.flipCell - 1);
            } else {
                boolean isPerm = ((this.flipPermMask & (1 << i)) != 0);
                if (blinkAge >= 0) {
                    g.setColor(blinkBright ? 0xFFFFFF : 0xFFD54F);
                    g.drawRect(cx + 1, cy + 1, this.flipCell - 3, this.flipCell - 3);
                    g.drawRect(cx + 2, cy + 2, this.flipCell - 5, this.flipCell - 5);
                } else if (isPicked) {
                    g.setColor(((this.uiTick / 4) % 2 == 0) ? 0xFFD54F : 0xFFF59D);
                    g.drawRect(cx + 1, cy + 1, this.flipCell - 3, this.flipCell - 3);
                } else if (isPerm) {
                    g.setColor(((this.uiTick / 3) % 2 == 0) ? 0xFFAB00 : 0xFFF59D);
                    g.drawRect(cx + 1, cy + 1, this.flipCell - 3, this.flipCell - 3);
                }
                if (isPicked || isPerm) {
                    int phase = ((this.uiTick + i * 3) / 4) % 4;
                    int sx = (phase == 0 || phase == 3) ? (cx + 5) : (cx + this.flipCell - 6);
                    int sy = (phase == 0 || phase == 1) ? (cy + 5) : (cy + this.flipCell - 6);
                    g.setColor(0xFFFFFF);
                    g.fillRect(sx - 2, sy, 5, 1);
                    g.fillRect(sx, sy - 2, 1, 5);
                }
            }
        }
    }

    private void paintGameIconNode(Graphics g, ServerUiHandler.UiNode n, int sw, int sh) {
        int kind = n.fontId;
        int id = n.extra2;
        int aux = n.extra3;
        boolean sel = (n.extra != 0);

        if (kind == ServerUiHandler.ICON_AVATAR_GAME) {
            PhomCardRenderer.ensureAssets();
            PhomCardRenderer.drawGameIcon(g, id, n.x, n.y, sel);
            if (n.text2.length() > 0) {
                PhomCardRenderer.drawAvatarBorder(g, n.text2, n.x, n.y + 25);
            }
            return;
        }

        int size = n.w;
        int x = n.x;
        int y = n.y;
        if (size > 0) {
            drawSlotFrame(g, x, y, size, sel, n.color1);
        }
        int box = size > 0 ? size : 24;
        int ix = x + (box - 16) / 2;
        int iy = y + (box - 16) / 2;
        int cx = x + box / 2;
        int cy = y + box / 2;

        boolean drawn = false;
        if (kind == ServerUiHandler.ICON_EQUIP_DBKEY && id >= 0) {
            ItemTemplate it = findEquipByKey(id);
            if (it != null) {
                byte realLv = it.h;
                if (aux >= 0) it.h = (byte) aux;
                it.a(g, ix, iy);
                it.h = realLv;
                drawn = true;
            }
        } else if (kind == ServerUiHandler.ICON_EQUIP_DEF && id >= 0) {
            byte chId = (byte) ((id >>> 24) & 0xFF);
            byte eqType = (byte) ((id >>> 16) & 0xFF);
            short eqIdx = (short) (id & 0xFFFF);
            ItemTemplate tpl = EquipSlotSet.a(chId, eqType, eqIdx);
            if (tpl != null) {
                tpl.a(g, ix, iy);
                drawn = true;
            }
        } else if (kind == ServerUiHandler.ICON_SPECIAL_ITEM && id >= 0) {
            Image img = null;
            ItemTemplate bagRef = findSpecialById(id);
            if (bagRef != null && bagRef.var_javax_microedition_lcdui_Image_a != null) {
                img = bagRef.var_javax_microedition_lcdui_Image_a;
            } else if (GameHelper37.boolean_a(id)) {
                img = GameHelper37.javax_microedition_lcdui_Image_a(id);
            } else {
                ensureSpecialIconRequested(id);
            }
            if (img != null) {
                g.drawImage(img, cx, cy, 3);
                drawn = true;
            }
        } else if (kind == ServerUiHandler.ICON_FIGHT_ITEM && id >= 0) {
            GameHelper31.a(g, id, ix, iy);
            drawn = true;
        } else if (kind == ServerUiHandler.ICON_CLAN_ITEM && id >= 0) {
            Image img = ClanItemIconArt.getIcon(id, n.text2);
            if (img != null) {
                g.drawImage(img, cx, cy, 3);
                drawn = true;
            }
        } else if (kind == ServerUiHandler.ICON_PET_UID && id >= 0) {
            PetData.OwnedPet p = PetData.findOwnedPet(id);
            if (p != null) {
                PetData.PetTemplate tpl = PetData.findPetTemplate(p.templateId);
                int pType = tpl != null ? tpl.type : 0;
                int eqCnt = PetData.countSharedEquipped();
                g.setClip(x + 1, y + 1, Math.max(1, box - 2), Math.max(1, box - 2));
                PetSprite.paintPet(g, p.templateId, pType, p.level, eqCnt, Math.min(2, p.evoStage),
                        cx, y + box - 3, 2, this.uiTick + aux, false, false, false);
                g.setClip(0, 0, sw, sh);
                FontRenderer.c.a(g, p.evoStage + "*", x + 2, y + 1, 0);
                FontRenderer.b.a(g, "L" + p.level, x + box - 2, y + box - 11, 1);
                drawn = true;
            }
        }

        if (drawn) {
            if (n.text1.length() > 0 && kind != ServerUiHandler.ICON_PET_UID) {
                FontRenderer.c.a(g, n.text1, x + box - 2, y + box - 11, 1);
            }
        } else if (n.text2.length() > 0) {
            FontRenderer.e.a(g, n.text2, cx, y + (box - 10) / 2, 2);
        }
    }

    private void paintNode(Graphics g, ServerUiHandler.UiNode n, int x, int y, int w, int h, boolean focused, int sw, int sh) {
        if (n.type == ServerUiHandler.NODE_ARMY_MODAL) {
            BaseScreen.a(g, n.y, n.w, n.h, n.text1);
        } else if (n.type == ServerUiHandler.NODE_AVATAR_BOX) {
            PhomCardRenderer.ensureAssets();
            if (n.extra == 0) {
                PhomCardRenderer.paintAvatarBg(g, sw, sh);
            } else if (n.extra == 1) {
                PhomCardRenderer.drawAvatarContainer(g, x, y, w, h);
                if (n.text1.length() > 0) {
                    FontRenderer.f.a(g, n.text1, x + w / 2, y + (h - FontRenderer.f.a()) / 2, 2);
                }
            } else if (n.extra == 2) {
                PhomCardRenderer.drawAvatarPillBox(g, x, y, w, h);
                if (n.text1.length() > 0) {
                    FontRenderer.e.a(g, fit(n.text1, Math.max(20, w - 12), FontRenderer.e), x + w / 2, y + (h - FontRenderer.e.a()) / 2, 2);
                }
            } else if (n.extra == 3) {
                int tabH = h > 0 ? h : 26;
                g.setColor(PhomCardRenderer.COLOR_BOLD);
                g.fillRect(0, sh - tabH, sw, tabH);
                g.setColor(PhomCardRenderer.COLOR_LIGHT);
                g.fillRect(0, sh - tabH, sw, 1);
            } else if (n.extra == 4) {
                if (n.text1.length() > 0) {
                    PhomCardRenderer.drawAvatarNumber(g, n.text1, x, y);
                }
            } else if (n.extra == 5) {
                if (n.text1.length() > 0) {
                    PhomCardRenderer.drawAvatarBorder(g, n.text1, x, y);
                }
            }
        } else if (n.type == ServerUiHandler.NODE_SPRITE_FRAME) {
            paintSpriteFrameNode(g, n);
        } else if (n.type == ServerUiHandler.NODE_CHAR_SPRITE) {
            paintCharSpriteNode(g, n);
        } else if (n.type == ServerUiHandler.NODE_GAME_ICON) {
            paintGameIconNode(g, n, sw, sh);
        } else if (n.type == ServerUiHandler.NODE_ROUND_RECT) {
            int arc = n.extra;
            if (n.color1 >= 0) {
                g.setColor(n.color1);
                g.fillRoundRect(x, y, w, h, arc, arc);
            }
            if (n.color2 >= 0) {
                g.setColor(n.color2);
                g.drawRoundRect(x, y, w - 1, h - 1, arc, arc);
            }
        } else if (n.type == ServerUiHandler.NODE_SLOT_BOX) {
            int size = w;
            boolean sel = (n.extra != 0);
            drawSlotFrame(g, x, y, size, sel, n.color1);
            if (n.extra2 >= 0) {
                ItemTemplate it = findEquipByKey(n.extra2);
                if (it != null) {
                    it.a(g, x + (size - 16) / 2, y + (size - 16) / 2);
                }
                if (n.text1.length() > 0) {
                    FontRenderer.c.a(g, n.text1, x + size - 2, y + size - 11, 1);
                }
            } else if (n.text2.length() > 0) {
                FontRenderer.e.a(g, n.text2, x + size / 2, y + (size - 10) / 2, 2);
            }
        } else if (n.type == ServerUiHandler.NODE_ARROW) {
            drawArrow(g, n.x, n.y, n.extra == 0, n.color1);
        } else if (n.type == ServerUiHandler.NODE_CLIP_BEGIN) {
            g.setClip(x, y, w, h);
        } else if (n.type == ServerUiHandler.NODE_CLIP_END) {
            g.setClip(0, 0, sw, sh);
        } else if (n.type == ServerUiHandler.NODE_WRAP_TEXT) {
            FontRenderer f = fontById(n.fontId);
            String[] lines = f.a(n.text1, Math.max(20, w));
            int lh = n.extra > 0 ? n.extra : 12;
            int maxL = n.extra2 > 0 ? Math.min(lines.length, n.extra2) : lines.length;
            for (int i = 0; i < maxL; ++i) {
                f.a(g, lines[i], x, y + i * lh, 0);
            }
        } else if (n.type == ServerUiHandler.NODE_PANEL) {
            g.setColor(n.color1);
            g.fillRect(x, y, w, h);
            if (n.color2 >= 0) {
                g.setColor(n.color2);
                g.drawRect(x, y, w - 1, h - 1);
            }
        } else if (n.type == ServerUiHandler.NODE_TEXT) {
            FontRenderer f = fontById(n.fontId);
            int maxW = w > 0 ? w : Math.max(24, sw - x - 4);
            int tx = (n.align == 1) ? (x + (w > 0 ? w / 2 : 0)) : (n.align == 2 ? (x + w) : x);
            int anchor = (n.align == 1) ? 2 : (n.align == 2 ? 1 : 0);
            f.a(g, fit(n.text1, maxW, f), tx, y, anchor);
        } else if (n.type == ServerUiHandler.NODE_IMAGE) {
            Image img = loadCachedImage(n.text1);
            if (img != null) {
                g.drawImage(img, x, y, Graphics.TOP | Graphics.LEFT);
            }
        } else if (n.type == ServerUiHandler.NODE_BUTTON || n.type == ServerUiHandler.NODE_INPUT_BTN) {
            int bg = focused ? n.color3 : n.color1;
            int bd = focused ? 0xFFE066 : n.color2;
            g.setColor(bg);
            g.fillRect(x, y, w, h);
            g.setColor(bd);
            g.drawRect(x, y, w - 1, h - 1);
            if (focused && w > 4 && h > 4) {
                g.drawRect(x + 1, y + 1, w - 3, h - 3);
            }
            FontRenderer f = (h >= 28) ? FontRenderer.f : FontRenderer.e;
            f.a(g, fit(n.text1, Math.max(16, w - 10), f), x + w / 2, y + (h - f.a()) / 2, 2);
        } else if (n.type == ServerUiHandler.NODE_PROGRESS) {
            int pct = clamp(n.extra, 0, 100);
            g.setColor(n.color1);
            g.fillRect(x, y, w, h);
            int fw = ((w - 2) * pct) / 100;
            if (fw > 0) {
                g.setColor(n.color2);
                g.fillRect(x + 1, y + 1, fw, Math.max(1, h - 2));
            }
            g.setColor(n.color3);
            g.drawRect(x, y, w - 1, h - 1);
            if (n.text1.length() > 0) {
                FontRenderer.e.a(g, fit(n.text1, w - 8, FontRenderer.e), x + w / 2, y + (h - FontRenderer.e.a()) / 2, 2);
            }
        } else if (n.type == ServerUiHandler.NODE_LIST_ROW) {
            int bg = focused ? n.color2 : n.color1;
            g.setColor(bg);
            g.fillRect(x, y, w, h);
            g.setColor(focused ? 0xFFE066 : 0x2F5275);
            g.drawRect(x, y, w - 1, h - 1);
            int rightReserve = 8;
            if (n.text3.length() > 0) {
                int bw = FontRenderer.e.a(n.text3) + 10;
                int bh = 16;
                int bx = x + w - bw - 6;
                int by = y + (h - bh) / 2;
                g.setColor(n.color3);
                g.fillRect(bx, by, bw, bh);
                FontRenderer.e.a(g, n.text3, bx + bw / 2, by + (bh - FontRenderer.e.a()) / 2, 2);
                rightReserve = bw + 14;
            }
            int textMaxW = Math.max(30, w - 12 - rightReserve);
            if (n.text2.length() > 0) {
                FontRenderer.f.a(g, fit(n.text1, textMaxW, FontRenderer.f), x + 8, y + 4, 0);
                FontRenderer.e.a(g, fit(n.text2, textMaxW, FontRenderer.e), x + 8, y + h - FontRenderer.e.a() - 4, 0);
            } else {
                FontRenderer.f.a(g, fit(n.text1, textMaxW, FontRenderer.f), x + 8, y + (h - FontRenderer.f.a()) / 2, 0);
            }
        } else if (n.type == ServerUiHandler.NODE_SEPARATOR) {
            g.setColor(n.color1);
            g.fillRect(x, y, w, 1);
        }
    }

    private void clearGenericPools() {
        for (int i = 0; i < MAX_FLY_FX; ++i) this.flyActive[i] = false;
        for (int i = 0; i < MAX_SLIDE_FX; ++i) this.slActive[i] = false;
    }

    private void spawnFlyFx(String text, int sx, int sy, int tx, int ty, int delay, int dur, int maxState, boolean numStyle) {
        for (int i = 0; i < MAX_FLY_FX; ++i) {
            if (!this.flyActive[i]) {
                this.flyActive[i] = true;
                this.flyText[i] = text;
                this.flySx[i] = sx;
                this.flySy[i] = sy;
                this.flyTx[i] = tx;
                this.flyTy[i] = ty;
                this.flyX[i] = sx;
                this.flyY[i] = sy;
                this.flyTravel[i] = (sx != tx || sy != ty);
                this.flyNumStyle[i] = numStyle;
                this.flyDur[i] = Math.max(1, dur);
                this.flyDelay[i] = delay;
                this.flyState[i] = 0;
                this.flyMaxState[i] = Math.max(8, maxState);
                return;
            }
        }
    }

    private void spawnSlideFx(int sx, int sy, int tx, int ty, int w, int h, int frameIdx, String path, String label) {
        for (int i = 0; i < MAX_SLIDE_FX; ++i) {
            if (!this.slActive[i]) {
                this.slActive[i] = true;
                this.slX[i] = sx;
                this.slY[i] = sy;
                this.slTx[i] = tx;
                this.slTy[i] = ty;
                this.slW[i] = w;
                this.slH[i] = h;
                this.slFrame[i] = frameIdx;
                this.slPath[i] = path;
                this.slLabel[i] = label;
                return;
            }
        }
    }

    private void updateGenericPools() {
        for (int i = 0; i < MAX_SLIDE_FX; ++i) {
            if (!this.slActive[i]) continue;
            int dx = this.slTx[i] - this.slX[i];
            int dy = this.slTy[i] - this.slY[i];
            if (dx != 0) {
                int step = dx >> 1;
                this.slX[i] = (step == 0) ? this.slTx[i] : (this.slX[i] + step);
            }
            if (dy != 0) {
                int step = dy >> 1;
                this.slY[i] = (step == 0) ? this.slTy[i] : (this.slY[i] + step);
            }
            if (this.slX[i] == this.slTx[i] && this.slY[i] == this.slTy[i]) {
                this.slActive[i] = false;
            }
        }
        for (int i = 0; i < MAX_FLY_FX; ++i) {
            if (!this.flyActive[i]) continue;
            if (this.flyDelay[i] > 0) { --this.flyDelay[i]; continue; }
            ++this.flyState[i];
            if (this.flyState[i] > this.flyMaxState[i]) {
                this.flyActive[i] = false;
            } else if (this.flyTravel[i]) {
                int dur = this.flyDur[i];
                if (this.flyState[i] <= dur) {
                    int s = this.flyState[i];
                    int nx = this.flySx[i] + (this.flyTx[i] - this.flySx[i]) * s / dur;
                    int ny = this.flySy[i] + (this.flyTy[i] - this.flySy[i]) * s / dur;
                    ny -= (4 * s * (dur - s) * 26) / (dur * dur);
                    this.flyX[i] = nx;
                    this.flyY[i] = ny;
                } else {
                    --this.flyY[i];
                }
            } else if (this.flyState[i] < 3) {
                this.flyY[i] += 2;
            } else {
                --this.flyY[i];
            }
        }
    }

    private void paintSpinFx(Graphics g) {
        Image img = (this.spinPath != null && this.spinPath.length() > 0) ? RemoteImageManager.getImage(this.spinPath) : null;
        int startX = this.spinCx - this.spinStep;
        for (int d = 0; d < 3; ++d) {
            int dx = startX + d * this.spinStep;
            int f = this.spinCurFrame[d];
            if (f < 0 || f > 7) f = 0;
            if (img != null && img.getHeight() >= (f + 1) * this.spinFh) {
                DataUtils.a(g, img, 0, f * this.spinFh, this.spinFw, this.spinFh, 0, dx, this.spinTopY, 17);
            } else {
                g.setColor(0xFFF8E1);
                g.fillRect(dx - 20, this.spinTopY, 40, 40);
                g.setColor(0x5D4037);
                g.drawRect(dx - 20, this.spinTopY, 39, 39);
                FontRenderer.e.a(g, String.valueOf(f), dx, this.spinTopY + 14, 2);
            }
        }
    }

    private void paintSlideFx(Graphics g) {
        int lh = FontRenderer.e.a();
        for (int i = 0; i < MAX_SLIDE_FX; ++i) {
            if (!this.slActive[i]) continue;
            Image img = (this.slPath[i] != null && this.slPath[i].length() > 0) ? RemoteImageManager.getImage(this.slPath[i]) : null;
            int w = this.slW[i], h = this.slH[i], f = this.slFrame[i];
            if (img != null && f >= 0 && f < 255 && img.getHeight() >= (f + 1) * h) {
                DataUtils.a(g, img, 0, f * h, w, h, 0, this.slX[i], this.slY[i], 3);
            } else {
                g.setColor(0xFFD54F);
                g.fillRect(this.slX[i] - w / 2, this.slY[i] - h / 2, w, h);
            }
            if (this.slLabel[i] != null && this.slLabel[i].length() > 0) {
                FontRenderer.e.a(g, this.slLabel[i], this.slX[i], this.slY[i] - lh / 2, 2);
            }
        }
    }

    private void paintFlyFx(Graphics g, int sw) {
        PhomCardRenderer.ensureAssets();
        for (int i = 0; i < MAX_FLY_FX; ++i) {
            if (!this.flyActive[i] || this.flyDelay[i] > 0 || this.flyText[i] == null) continue;
            int fx = clamp(this.flyX[i], 32, sw - 32);
            if (this.flyNumStyle[i]) {
                PhomCardRenderer.drawAvatarNumber(g, this.flyText[i], fx, this.flyY[i]);
            } else {
                PhomCardRenderer.drawAvatarBorder(g, this.flyText[i], fx, this.flyY[i]);
            }
        }
    }

    private void paintSpriteFrameNode(Graphics g, ServerUiHandler.UiNode n) {
        boolean centered = ((n.extra2 & 1) != 0);
        boolean bounce = ((n.extra2 & 2) != 0);
        boolean blinkWhite = ((n.extra2 & 4) != 0);
        boolean blinkCyan = ((n.extra2 & 8) != 0);
        boolean selBorder = ((n.extra2 & 16) != 0);
        int dy = n.y + (bounce ? (this.uiTick % 4) : 0);
        int left = centered ? (n.x - n.w / 2) : n.x;
        int top = centered ? (dy - n.h / 2) : dy;

        if (blinkWhite && (this.uiTick % 20) > 10) {
            g.setColor(0xFFFFFF);
            g.fillRect(left - 2, top - 2, n.w + 4, n.h + 4);
        }
        if (blinkCyan && (this.uiTick % 20) > 10) {
            g.setColor(1112500);
            g.fillRect(left - 2, top - 2, n.w + 4, n.h + 4);
        }

        Image img = (n.text1 != null && n.text1.length() > 0) ? RemoteImageManager.getImage(n.text1) : null;
        int anchor = centered ? 3 : 0;
        if (img != null) {
            if (n.extra == 255) {
                g.drawImage(img, n.x, dy, anchor);
            } else if (n.w > 0 && n.h > 0 && img.getHeight() >= (n.extra + 1) * n.h) {
                DataUtils.a(g, img, 0, n.extra * n.h, n.w, n.h, 0, n.x, dy, anchor);
            }
        } else if (n.w > 0 && n.h > 0 && !bounce) {
            g.setColor(PhomCardRenderer.COLOR_NORMAL);
            g.fillRect(left, top, n.w, n.h);
            g.setColor(PhomCardRenderer.COLOR_LIGHT);
            g.drawRect(left, top, n.w - 1, n.h - 1);
        }
        if (selBorder && n.w > 0 && n.h > 0) {
            g.setColor(0xFFE066);
            g.drawRect(left - 1, top - 1, n.w + 1, n.h + 1);
        }
        if (n.text2 != null && n.text2.length() > 0) {
            int cx = left + n.w / 2;
            int cy = top + (n.h - FontRenderer.e.a()) / 2;
            FontRenderer.e.a(g, n.text2, cx, cy, 2);
        }
    }

    private void paintCharSpriteNode(Graphics g, ServerUiHandler.UiNode n) {
        try {
            int uid = n.extra3;
            byte cid = (byte) n.extra2;
            EquipSlotSet eq = null;
            if (TerrainMidlet.myInfo != null && uid == TerrainMidlet.myInfo.var_int_a) {
                eq = TerrainMidlet.resolveDisplayEquip(TerrainMidlet.myInfo);
                cid = TerrainMidlet.myInfo.var_byte_a;
            } else {
                String cacheKey = cid + ":" + (n.text1 != null ? n.text1 : "");
                Object cached = this.charEquipCache.get(cacheKey);
                if (cached instanceof EquipSlotSet) {
                    eq = (EquipSlotSet) cached;
                } else if (EquipSlotSet.var_java_util_Vector_a != null && EquipSlotSet.var_java_util_Vector_a.size() > 0) {
                    short[] eqIds = parseEquipCsv(n.text1);
                    short[][] arr = new short[][]{
                        {cid, 0, eqIds[0]}, {cid, 1, eqIds[1]}, {cid, 2, eqIds[2]},
                        {cid, 3, eqIds[3]}, {cid, 4, eqIds[4]}
                    };
                    EquipSlotSet built = new EquipSlotSet(arr);
                    if (built.var_game_ItemTemplate_arr_a != null && built.var_game_ItemTemplate_arr_a[0] != null) {
                        eq = built;
                        if (this.charEquipCache.size() > 32) this.charEquipCache.clear();
                        this.charEquipCache.put(cacheKey, eq);
                    }
                }
            }
            if (cid < 0 || PlayerEntity.var_javax_microedition_lcdui_Image_arr_a == null
                    || cid >= PlayerEntity.var_javax_microedition_lcdui_Image_arr_a.length) {
                cid = 0;
            }
            PlayerEntity.a(g, uid, cid, 0, n.x, n.y, n.extra, eq);
        } catch (Throwable ignored) {
        }
    }

    private static short[] parseEquipCsv(String csv) {
        short[] out = new short[]{-1, -1, -1, -1, -1};
        if (csv == null || csv.length() == 0) return out;
        int idx = 0, start = 0;
        for (int i = 0; i <= csv.length() && idx < 5; ++i) {
            if (i == csv.length() || csv.charAt(i) == ',') {
                try {
                    out[idx] = Short.parseShort(csv.substring(start, i).trim());
                } catch (Throwable ignored) {
                }
                ++idx;
                start = i + 1;
            }
        }
        return out;
    }

    private Image loadCachedImage(String key) {
        if (key == null || key.length() == 0) return null;
        Image cached = (Image) this.imgCache.get(key);
        if (cached != null) return cached;
        if (this.imgCache.size() >= MAX_IMG_CACHE) {
            this.imgCache.clear();
        }
        InputStream is = null;
        try {
            is = DataUtils.java_io_InputStream_a(key);
            if (is == null) return null;
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[2048];
            int r;
            while ((r = is.read(buf)) > 0) {
                baos.write(buf, 0, r);
            }
            byte[] data = baos.toByteArray();
            if (data.length > 0) {
                Image img = Image.createImage(data, 0, data.length);
                if (img != null) {
                    this.imgCache.put(key, img);
                }
                return img;
            }
        } catch (Throwable ignored) {
        } finally {
            if (is != null) {
                try { is.close(); } catch (Throwable ignored) {}
            }
        }
        return null;
    }

    private static void paintVerticalGradient(Graphics g, int x, int y, int w, int h, int topRgb, int botRgb) {
        int steps = 12;
        int r1 = (topRgb >> 16) & 0xFF, g1 = (topRgb >> 8) & 0xFF, b1 = topRgb & 0xFF;
        int r2 = (botRgb >> 16) & 0xFF, g2 = (botRgb >> 8) & 0xFF, b2 = botRgb & 0xFF;
        int sh = (h + steps - 1) / steps;
        for (int i = 0; i < steps; ++i) {
            int r = r1 + ((r2 - r1) * i) / (steps - 1);
            int gr = g1 + ((g2 - g1) * i) / (steps - 1);
            int b = b1 + ((b2 - b1) * i) / (steps - 1);
            g.setColor((r << 16) | (gr << 8) | b);
            g.fillRect(x, y + i * sh, w, sh + 1);
        }
    }

    private static String fit(String s, int maxW, FontRenderer font) {
        if (s == null) return "";
        if (font.a(s) <= maxW) return s;
        String out = s;
        while (out.length() > 1 && font.a(out + "..") > maxW) {
            out = out.substring(0, out.length() - 1);
        }
        return out + "..";
    }

    private static int clamp(int v, int lo, int hi) {
        if (v < lo) return lo;
        if (v > hi) return hi;
        return v;
    }

    static void injectMenuItems() {
        MenuScreen.var_java_lang_String_arr_a = insertAfterCardHub(MenuScreen.var_java_lang_String_arr_a);
        String[][] subs = MenuScreen.var_java_lang_String_arr_arr_a;
        if (subs == null || subs.length == 0) {
            return;
        }
        subs[0] = insertAfterCardHub(subs[0]);
    }

    private static String[] insertAfterCardHub(String[] labels) {
        if (labels == null || menuIndex(labels) >= 0) {
            return labels;
        }
        int at = CardGameHubScreen.menuIndex(labels);
        if (at < 0) at = TaiXiuScreen.menuIndex(labels);
        if (at < 0) return labels;
        String[] out = new String[labels.length + 1];
        System.arraycopy(labels, 0, out, 0, at + 1);
        out[at + 1] = MENU_TITLE;
        System.arraycopy(labels, at + 1, out, at + 2, labels.length - at - 1);
        return out;
    }

    static int menuIndex(String[] labels) {
        if (labels == null) return -1;
        for (int i = 0; i < labels.length; ++i) {
            if (MENU_TITLE.equals(labels[i])) return i;
        }
        return -1;
    }

    static boolean isMenuIndex(String[] labels, int idx) {
        return idx >= 0 && idx == menuIndex(labels);
    }
}
