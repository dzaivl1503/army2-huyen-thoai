package tab.tab5;

import java.util.Calendar;
import java.util.Vector;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Ban do Sanh Chung di chuyen kieu Army 3 cho Mobi Army 2.
 * - Background parallax 4 lop + gach duong pho + vat trang tri lay tu Army 3.
 * - Nguoi choi tu do di chuyen (ban phim / cham dat), nhin thay nhau thoi gian thuc, chat bong bong.
 * - 8 NPC phan chia theo tung nhom chuc nang ro rang.
 */
public final class TownMapView {
    public static final int WORLD_W = 1440;
    public static final int WORLD_H = 360;
    public static final int TILE_SIZE = 24;
    public static final int GROUND_TOP_Y = 240;
    public static final int WALK_MIN_X = 28;
    public static final int WALK_MAX_X = 1412;
    public static final int WALK_MIN_Y = 254;
    public static final int WALK_MAX_Y = 326;
    private static final int MOVE_SPEED = 4;
    private static final int INTERACT_DIST = 64;
    private static final long MOVE_SYNC_INTERVAL_MS = 100L;

    private static TownMapView instance;

    // Tai nguyen hinh anh sanh chung: stream ma hoa tu server (chong trom trong APK/JAR, chi giu trong RAM)
    private static final int ENV_ASSET_COUNT = 10;
    private static final int MAX_NPC_SPRITES = 22;
    private static final int MAX_ASSET_COUNT = ENV_ASSET_COUNT + MAX_NPC_SPRITES;
    private static final int ASSET_RAIN_ID = 9;
    private static final int ASSET_XOR_SALT = 0xBA17906D;
    private static final long ASSET_RETRY_MS = 4500L;
    private static final Object ASSET_LOCK = new Object();
    private static int loadedPackHash;
    private static int loadedAssetMask;
    private static int requiredAssetMask;
    private static long lastAssetReqMs;

    private static volatile Image imgBg0;
    private static volatile Image imgBg1;
    private static volatile Image imgBg2;
    private static volatile Image imgBg3;
    private static volatile Image imgTile;
    private static volatile Image imgVine;
    private static volatile Image imgPillar;
    private static volatile Image imgBush;
    private static volatile Image imgPalm;
    private static volatile Image imgRain;
    private static final Image[] imgNpcs = new Image[MAX_NPC_SPRITES];

    // Chu ky Ngay / Dem tu dong theo gio client (18:00 - 06:00: nen toi, 06:00 - 18:00: nen sang)
    private static long lastNightCheckMs = 0L;
    private static boolean cachedNightMode = false;
    private static Image nightTintSky;
    private static Image nightTintGround;
    private static final int[] NIGHT_SKY_BANDS = new int[]{
        0x070D22, 0x0C1736, 0x11214A, 0x182C5C, 0x20396E, 0x29467E
    };
    // Toa do sao (x % 320, y % 130) cho bau troi dem lap lanh
    private static final int[][] NIGHT_STARS = new int[][]{
        {14, 12}, {38, 28}, {64, 9}, {88, 36}, {112, 18}, {136, 44}, {158, 14},
        {182, 32}, {206, 11}, {228, 40}, {252, 20}, {278, 34}, {302, 15}, {24, 58},
        {54, 72}, {78, 52}, {104, 68}, {128, 82}, {150, 56}, {174, 74}, {198, 60},
        {222, 84}, {246, 54}, {270, 70}, {294, 58}, {44, 96}, {166, 98}, {262, 92}
    };
    private static final int NPC_FRAME_W = 36;
    private static final int NPC_FRAME_H = 44;
    private static final int RAIN_CELL_W = 16;
    private static final int RAIN_CELL_H = 24;
    private static final int MAX_RAIN_COUNT = 120;
    private static final int SPLASH_COUNT = 24;

    // Trang thai nguoi choi ban than
    private int myX = 560;
    private int myY = 292;
    private int myDir = 2; // 0 = trai, 2 = phai
    private boolean myMoving;
    private int myAnimTick;
    private int myPetX = 538;
    private int myPetY = 294;
    private boolean myPetInited;
    private String myChatText;
    private long myChatExpireAt;

    // Di chuyen theo diem cham (tap-to-walk)
    private boolean hasMoveGoal;
    private int moveGoalX;
    private int moveGoalY;
    private TownNpc pendingNpc;
    private TownPlayer pendingPlayer;
    private TownNpc.Portal pendingPortal;
    private long portalCooldownUntil;
    private boolean waitingMapChange;

    // Dong bo mang & map hien tai (load dong tu server)
    private int currentMapId = -1;
    private String currentMapName = "Sảnh chính";
    private int worldW = WORLD_W;
    private int currentZoneId = 0;
    private int totalZones = 5;
    private boolean enteredServer;
    private int lastSentX = -1;
    private int lastSentY = -1;
    private int lastSentDir = -1;
    private boolean lastSentMoving;
    private long lastMoveSendAt;

    // Camera
    private int camX = 360;
    private int camY = 0;
    private int viewTick;

    // Hieu ung mua roi 3 lop + vong nuoc ban tren mat gach (bat/tat & tai sprite tu server)
    private boolean rainEnabled;
    private int activeRainCount = 88;
    private boolean rainInited;
    private int rainSpanW = 480;
    private int rainSeed = 1337;
    private final int[] rainX = new int[MAX_RAIN_COUNT];
    private final int[] rainY = new int[MAX_RAIN_COUNT];
    private final byte[] rainLayer = new byte[MAX_RAIN_COUNT];
    private final int[] rainGroundY = new int[MAX_RAIN_COUNT];
    private final int[] splashX = new int[SPLASH_COUNT];
    private final int[] splashY = new int[SPLASH_COUNT];
    private final byte[] splashAge = new byte[SPLASH_COUNT];
    private int splashCursor;

    // Danh sach NPC, cong dich chuyen & menu (tai dong tu server qua S2C_TOWN_NPCS) + nguoi choi khac
    private volatile TownNpc.Portal[] portals = new TownNpc.Portal[0];
    private volatile TownNpc[] npcs = new TownNpc[0];
    private volatile TownNpc.MenuItem[] mainMenuItems = new TownNpc.MenuItem[0];
    private final Vector remotePlayers = new Vector();
    private final Object playersLock = new Object();
    private final Vector requestedClanIcons = new Vector();

    // NPC/Player dang chon (ho tro nut Chuyen muc tieu)
    private static final int TARGET_SWITCH_RANGE = 240;
    private static final int TARGET_KEEP_RANGE = 300;
    private TownNpc nearestNpc;
    private TownPlayer nearestPlayer;
    private boolean manualTargetLock;

    // Vi tri nut doi khu duoi xu luong
    private int btnZoneX, btnZoneY, btnZoneW, btnZoneH;

    // Danh sach vat trang tri tinh (x, y, type: 0=palm, 1=bush, 2=pillar, 3=vine)
    private static final int[][] PROPS = new int[][]{
        {75, 246, 0}, {195, 248, 1}, {245, 246, 2}, {395, 248, 0},
        {425, 250, 1}, {565, 246, 2}, {590, 248, 1}, {735, 246, 0},
        {775, 250, 1}, {905, 246, 2}, {1075, 246, 0}, {1105, 250, 1},
        {1235, 246, 2}, {1375, 246, 0},
        // Foreground bushes o mep duoi duong
        {110, 342, 1}, {520, 342, 1}, {930, 342, 1}, {1270, 342, 1}
    };

    private TownMapView() {
        // Danh sach NPC, vi tri va menu duoc tai dong tu server khi vao sanh (S2C_TOWN_NPCS)
        this.npcs = new TownNpc[0];
        this.mainMenuItems = new TownNpc.MenuItem[0];
    }

    public static TownMapView getInstance() {
        if (instance == null) {
            instance = new TownMapView();
        }
        return instance;
    }

    public static void resetSession() {
        clearTownAssets();
        TradeScreen.resetSession();
        BlacksmithScreen.resetSession();
        EquipConvertScreen.resetSession();
        PetConvertScreen.resetSession();
        ArenaDuelHandler.resetSession();
        FlipCardScreen.resetSession();
        WorldChatHandler.resetSession();
        PetScreen.resetSession();
        if (instance != null) {
            instance.myPetInited = false;
            instance.clearPlayers();
            instance.requestedClanIcons.removeAllElements();
            instance.enteredServer = false;
            instance.portals = new TownNpc.Portal[0];
            instance.npcs = new TownNpc[0];
            instance.mainMenuItems = new TownNpc.MenuItem[0];
            instance.currentMapId = -1;
            instance.currentMapName = "Sảnh chính";
            instance.worldW = WORLD_W;
            instance.hasMoveGoal = false;
            instance.pendingNpc = null;
            instance.pendingPlayer = null;
            instance.pendingPortal = null;
            instance.waitingMapChange = false;
            instance.portalCooldownUntil = 0L;
            instance.manualTargetLock = false;
            instance.nearestNpc = null;
            instance.nearestPlayer = null;
            instance.myChatText = null;
            instance.rainEnabled = false;
            instance.rainInited = false;
        }
    }

    private static void clearTownAssets() {
        synchronized (ASSET_LOCK) {
            loadedPackHash = 0;
            loadedAssetMask = 0;
            requiredAssetMask = 0;
            lastAssetReqMs = 0L;
            imgBg0 = null;
            imgBg1 = null;
            imgBg2 = null;
            imgBg3 = null;
            imgTile = null;
            imgVine = null;
            imgPillar = null;
            imgBush = null;
            imgPalm = null;
            imgRain = null;
            for (int i = 0; i < imgNpcs.length; ++i) {
                imgNpcs[i] = null;
            }
        }
    }

    private static void ensureAssets() {
        // Tai nguyen sanh duoc stream ma hoa tu server qua S2C_TOWN_CONFIG / S2C_TOWN_ASSET
    }

    public void onTownConfig(int packHash, boolean rainOn, int rainDensity, int assetCount) {
        int clampedDensity = clamp(rainDensity, 16, MAX_RAIN_COUNT);
        this.rainEnabled = rainOn;
        if (clampedDensity != this.activeRainCount) {
            this.activeRainCount = clampedDensity;
            this.rainInited = false;
        }
        int count = clamp(assetCount, 1, MAX_ASSET_COUNT);
        int reqMask = (count >= 32) ? -1 : ((1 << count) - 1);
        if (!rainOn) {
            reqMask &= ~(1 << ASSET_RAIN_ID);
        }
        int missing;
        synchronized (ASSET_LOCK) {
            if (packHash != loadedPackHash) {
                clearTownAssets();
                loadedPackHash = packHash;
            }
            requiredAssetMask = reqMask;
            missing = requiredAssetMask & ~loadedAssetMask;
            if (missing != 0) {
                lastAssetReqMs = System.currentTimeMillis();
            }
        }
        if (missing != 0) {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendTownRequestAssets(missing);
        }
    }

    public void onTownAssetReceived(int assetId, int nonce, byte[] data) {
        if (assetId < 0 || assetId >= MAX_ASSET_COUNT || data == null || data.length == 0) {
            return;
        }
        Image img = null;
        try {
            // Giai ma truc tiep trong RAM bang dong XOR + nonce ngau nhien tu server
            int state = nonce ^ ASSET_XOR_SALT ^ (assetId * 0x9E3779B9);
            for (int i = 0; i < data.length; ++i) {
                state = state * 1664525 + 1013904223;
                int k = ((state >>> 16) ^ (state >>> 24)) & 0xFF;
                data[i] = (byte)((data[i] & 0xFF) ^ k);
            }
            img = Image.createImage(data, 0, data.length);
        } catch (Throwable t) {
            img = null;
        } finally {
            // Xoa sach byte PNG khoi RAM ngay lap tuc
            for (int i = 0; i < data.length; ++i) {
                data[i] = 0;
            }
        }
        if (img == null) {
            return;
        }
        synchronized (ASSET_LOCK) {
            switch (assetId) {
                case 0: imgBg0 = img; break;
                case 1: imgBg1 = img; break;
                case 2: imgBg2 = img; break;
                case 3: imgBg3 = img; break;
                case 4: imgTile = img; break;
                case 5: imgVine = img; break;
                case 6: imgPillar = img; break;
                case 7: imgBush = img; break;
                case 8: imgPalm = img; break;
                case 9: imgRain = img; break;
                default: {
                    int npcIdx = assetId - ENV_ASSET_COUNT;
                    if (npcIdx >= 0 && npcIdx < imgNpcs.length) {
                        imgNpcs[npcIdx] = img;
                    }
                    break;
                }
            }
            loadedAssetMask |= (1 << assetId);
        }
    }

    private void retryMissingAssetsIfNeeded() {
        int missing = 0;
        long now = System.currentTimeMillis();
        synchronized (ASSET_LOCK) {
            if (loadedPackHash != 0 && requiredAssetMask != 0) {
                int m = requiredAssetMask & ~loadedAssetMask;
                if (m != 0 && now - lastAssetReqMs >= ASSET_RETRY_MS) {
                    lastAssetReqMs = now;
                    missing = m;
                }
            }
        }
        if (missing != 0) {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendTownRequestAssets(missing);
        }
    }

    public void onShow() {
        ensureAssets();
        this.hasMoveGoal = false;
        this.pendingNpc = null;
        this.pendingPlayer = null;
        this.pendingPortal = null;
        this.waitingMapChange = false;
        this.manualTargetLock = false;
        this.myMoving = false;
        this.centerCameraImmediate();
        byte reqZone = this.enteredServer ? (byte)this.currentZoneId : (byte)-1;
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendTownEnter(reqZone);
        WorldChatHandler.requestSyncIfNeeded();
        if (this.enteredServer) {
            this.sendMoveNow(false);
        }
    }

    private int getWalkMaxX() {
        int max = this.worldW - WALK_MIN_X;
        return max > WALK_MIN_X + 20 ? max : (WALK_MIN_X + 20);
    }

    public void clearPlayers() {
        synchronized (this.playersLock) {
            this.remotePlayers.removeAllElements();
        }
    }

    // ------------------------------------------------------------------
    // Callbacks nhan goi tin tu server (TownLobbyHandler)
    // ------------------------------------------------------------------

    public void onTownMapData(int mapId, String mapName, int mapWorldW,
                              TownNpc.Portal[] serverPortals, TownNpc[] serverNpcs, TownNpc.MenuItem[] serverMainMenu) {
        boolean mapChanged = (this.currentMapId != mapId);
        this.currentMapId = mapId;
        this.currentMapName = (mapName != null && mapName.length() > 0) ? mapName : "Sảnh chính";
        this.worldW = clamp(mapWorldW > 0 ? mapWorldW : WORLD_W, 360, 2880);
        this.portals = (serverPortals != null) ? serverPortals : new TownNpc.Portal[0];
        this.npcs = (serverNpcs != null) ? serverNpcs : new TownNpc[0];
        this.mainMenuItems = (serverMainMenu != null) ? serverMainMenu : new TownNpc.MenuItem[0];
        this.pendingNpc = null;
        this.pendingPortal = null;
        this.nearestNpc = null;
        this.manualTargetLock = false;
        if (mapChanged || this.waitingMapChange) {
            this.enteredServer = false;
            this.hasMoveGoal = false;
            this.myMoving = false;
            this.waitingMapChange = false;
            this.portalCooldownUntil = System.currentTimeMillis() + 1000L;
        }
    }

    public void onDynamicNpcMenu(int npcId, int align, TownNpc.MenuItem[] items) {
        if (items == null || items.length == 0) {
            return;
        }
        final MenuScreen menu = MenuScreen.var_game_MenuScreen_a;
        if (menu == null) {
            return;
        }
        Vector cmds = buildMenuCommands(menu, npcId, items);
        if (cmds.size() > 0) {
            GameCanvas.var_game_GameHelper10_a.a(cmds, align);
        }
    }

    public void onFullSync(int zoneId, int totalZones, int spawnX, int spawnY, Vector list) {
        this.currentZoneId = zoneId;
        this.totalZones = totalZones > 0 ? totalZones : 5;
        this.waitingMapChange = false;
        if (!this.enteredServer) {
            this.myX = clamp(spawnX, WALK_MIN_X, this.getWalkMaxX());
            this.myY = clamp(spawnY, WALK_MIN_Y, WALK_MAX_Y);
            this.enteredServer = true;
            this.portalCooldownUntil = System.currentTimeMillis() + 900L;
            this.centerCameraImmediate();
        }
        int myId = TerrainMidlet.myInfo != null ? TerrainMidlet.myInfo.var_int_a : -1;
        synchronized (this.playersLock) {
            this.remotePlayers.removeAllElements();
            for (int i = 0; i < list.size(); ++i) {
                TownPlayer p = (TownPlayer)list.elementAt(i);
                if (p != null && p.userId != myId) {
                    this.remotePlayers.addElement(p);
                }
            }
        }
        this.lastSentX = this.myX;
        this.lastSentY = this.myY;
        this.lastSentDir = this.myDir;
        this.lastSentMoving = false;
    }

    public void onPlayerJoin(TownPlayer p) {
        if (p == null) {
            return;
        }
        int myId = TerrainMidlet.myInfo != null ? TerrainMidlet.myInfo.var_int_a : -1;
        if (p.userId == myId) {
            return;
        }
        synchronized (this.playersLock) {
            for (int i = 0; i < this.remotePlayers.size(); ++i) {
                TownPlayer cur = (TownPlayer)this.remotePlayers.elementAt(i);
                if (cur.userId == p.userId) {
                    this.remotePlayers.setElementAt(p, i);
                    return;
                }
            }
            this.remotePlayers.addElement(p);
        }
    }

    public void onPlayerUpdate(TownPlayer p) {
        if (p == null) {
            return;
        }
        int myId = TerrainMidlet.myInfo != null ? TerrainMidlet.myInfo.var_int_a : -1;
        if (p.userId == myId) {
            return;
        }
        synchronized (this.playersLock) {
            for (int i = 0; i < this.remotePlayers.size(); ++i) {
                TownPlayer cur = (TownPlayer)this.remotePlayers.elementAt(i);
                if (cur.userId == p.userId) {
                    p.x = cur.x;
                    p.y = cur.y;
                    p.chatText = cur.chatText;
                    p.chatExpireAt = cur.chatExpireAt;
                    this.remotePlayers.setElementAt(p, i);
                    return;
                }
            }
            this.remotePlayers.addElement(p);
        }
    }

    public void onPlayerMove(int userId, int x, int y, int dir, boolean moving) {
        int myId = TerrainMidlet.myInfo != null ? TerrainMidlet.myInfo.var_int_a : -1;
        if (userId == myId) {
            return;
        }
        synchronized (this.playersLock) {
            for (int i = 0; i < this.remotePlayers.size(); ++i) {
                TownPlayer cur = (TownPlayer)this.remotePlayers.elementAt(i);
                if (cur.userId == userId) {
                    cur.targetX = clamp(x, WALK_MIN_X, this.getWalkMaxX());
                    cur.targetY = clamp(y, WALK_MIN_Y, WALK_MAX_Y);
                    cur.dir = (dir == 2) ? 2 : 0;
                    cur.moving = moving;
                    return;
                }
            }
        }
    }

    public void onPlayerLeave(int userId) {
        synchronized (this.playersLock) {
            for (int i = 0; i < this.remotePlayers.size(); ++i) {
                TownPlayer cur = (TownPlayer)this.remotePlayers.elementAt(i);
                if (cur.userId == userId) {
                    this.remotePlayers.removeElementAt(i);
                    return;
                }
            }
        }
    }

    public String getCurrentLocationTag() {
        return "<" + this.currentMapName + " - Khu " + (this.currentZoneId + 1) + ": " + this.myX + ", " + this.myY + ">";
    }

    public EquipSlotSet findRemotePlayerEquip(int userId) {
        synchronized (this.playersLock) {
            for (int i = 0; i < this.remotePlayers.size(); ++i) {
                TownPlayer cur = (TownPlayer)this.remotePlayers.elementAt(i);
                if (cur != null && cur.userId == userId) {
                    return cur.equipSlotSet;
                }
            }
        }
        return null;
    }

    public void onPlayerChat(int userId, String text) {
        if (text == null || text.length() == 0) {
            return;
        }
        int myId = TerrainMidlet.myInfo != null ? TerrainMidlet.myInfo.var_int_a : -1;
        if (userId == myId) {
            this.myChatText = text;
            this.myChatExpireAt = System.currentTimeMillis() + 5500L;
            if (TerrainMidlet.myInfo != null) {
                WorldChatHandler.pushLocalPublicMessage(
                        myId,
                        TerrainMidlet.myInfo.var_java_lang_String_a,
                        TerrainMidlet.myInfo.var_byte_a,
                        TerrainMidlet.myInfo.var_int_b,
                        TerrainMidlet.myInfo.var_short_b,
                        text);
            }
            return;
        }
        synchronized (this.playersLock) {
            for (int i = 0; i < this.remotePlayers.size(); ++i) {
                TownPlayer cur = (TownPlayer)this.remotePlayers.elementAt(i);
                if (cur.userId == userId) {
                    cur.setChat(text);
                    WorldChatHandler.pushLocalPublicMessage(
                            cur.userId,
                            cur.username,
                            (byte) cur.charId,
                            cur.level,
                            cur.clanId,
                            text);
                    return;
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Cap nhat logic moi tick
    // ------------------------------------------------------------------

    public void update(MenuScreen menu) {
        ++this.viewTick;
        ensureAssets();

        // Chuan bi trang bi mac dinh cho NPC ngay khi data trang bi da tai xong
        TownNpc[] npcList = this.npcs;
        for (int i = 0; i < npcList.length; ++i) {
            npcList[i].ensureDefaultEquip();
        }

        // Noi suy vi tri nguoi choi khac
        synchronized (this.playersLock) {
            for (int i = 0; i < this.remotePlayers.size(); ++i) {
                TownPlayer p = (TownPlayer)this.remotePlayers.elementAt(i);
                p.updateInterpolation();
            }
        }

        // Chi cho phep dieu khien nhan vat khi MenuScreen (sanh) dang la man hinh chinh va khong co popup/shop de len
        int dx = 0;
        int dy = 0;
        boolean isActiveScreen = (GameCanvas.var_game_BaseScreen_a == menu);
        boolean canControl = isActiveScreen
            && GameCanvas.var_game_GameHelper21_a == null
            && !GameCanvas.var_game_GameHelper10_a.var_boolean_a
            && !GameCanvas.var_game_PopupMenu_a.var_boolean_a;

        if (!canControl) {
            this.hasMoveGoal = false;
            this.pendingNpc = null;
            this.pendingPlayer = null;
            this.pendingPortal = null;
            this.myMoving = false;
            ++this.myAnimTick;
        } else {
            if (GameCanvas.var_boolean_arr_b[4]) {
                dx -= MOVE_SPEED;
            }
            if (GameCanvas.var_boolean_arr_b[6]) {
                dx += MOVE_SPEED;
            }
            if (GameCanvas.var_boolean_arr_b[2]) {
                dy -= MOVE_SPEED - 1;
            }
            if (GameCanvas.var_boolean_arr_b[8]) {
                dy += MOVE_SPEED - 1;
            }

            int walkMaxX = this.getWalkMaxX();
            if (dx != 0 || dy != 0) {
                this.hasMoveGoal = false;
                this.pendingNpc = null;
                this.pendingPlayer = null;
                this.pendingPortal = null;
                this.myX = clamp(this.myX + dx, WALK_MIN_X, walkMaxX);
                this.myY = clamp(this.myY + dy, WALK_MIN_Y, WALK_MAX_Y);
                if (dx > 0) {
                    this.myDir = 2;
                } else if (dx < 0) {
                    this.myDir = 0;
                }
                this.myMoving = true;
                ++this.myAnimTick;
            } else if (this.hasMoveGoal) {
                int gdx = this.moveGoalX - this.myX;
                int gdy = this.moveGoalY - this.myY;
                if (Math.abs(gdx) <= MOVE_SPEED && Math.abs(gdy) <= MOVE_SPEED) {
                    this.myX = this.moveGoalX;
                    this.myY = this.moveGoalY;
                    this.hasMoveGoal = false;
                    this.myMoving = false;
                    if (this.pendingPortal != null) {
                        TownNpc.Portal targetPortal = this.pendingPortal;
                        this.pendingPortal = null;
                        this.triggerPortal(targetPortal);
                    } else if (this.pendingNpc != null) {
                        TownNpc target = this.pendingNpc;
                        this.pendingNpc = null;
                        this.openNpcMenu(menu, target);
                    } else if (this.pendingPlayer != null) {
                        TownPlayer targetP = this.pendingPlayer;
                        this.pendingPlayer = null;
                        this.openPlayerMenu(menu, targetP);
                    }
                } else {
                    int stepX = Math.abs(gdx) <= MOVE_SPEED ? gdx : (gdx > 0 ? MOVE_SPEED : -MOVE_SPEED);
                    int stepY = Math.abs(gdy) <= (MOVE_SPEED - 1) ? gdy : (gdy > 0 ? (MOVE_SPEED - 1) : -(MOVE_SPEED - 1));
                    this.myX = clamp(this.myX + stepX, WALK_MIN_X, walkMaxX);
                    this.myY = clamp(this.myY + stepY, WALK_MIN_Y, WALK_MAX_Y);
                    if (stepX > 0) {
                        this.myDir = 2;
                    } else if (stepX < 0) {
                        this.myDir = 0;
                    }
                    this.myMoving = true;
                    ++this.myAnimTick;
                }
            } else {
                this.myMoving = false;
                ++this.myAnimTick;
            }

            // Kiem tra di vao loi chuyen map (portal)
            if (this.myMoving) {
                this.checkPortalCollision();
            }
        }

        // Cap nhat toa do Pet cua ban than di theo muot trong Sanh chung
        int selfPetTargetX = PetSprite.followTargetX(this.myX, this.myDir, 22);
        int selfPetTargetY = this.myY + 2;
        if (!this.myPetInited) {
            this.myPetX = selfPetTargetX;
            this.myPetY = selfPetTargetY;
            this.myPetInited = true;
        } else {
            this.myPetX = PetSprite.stepFollow(this.myPetX, selfPetTargetX, 150);
            this.myPetY = PetSprite.stepFollow(this.myPetY, selfPetTargetY, 150);
        }

        // Cap nhat NPC & nguoi choi gan nhat
        this.updateNearestTargets();

        // Cap nhat camera muot
        int prevCamX = this.camX;
        this.updateCamera();

        // Cap nhat hieu ung mua roi 3 lop & vong nuoc ban tren nen gach (chi khi server bat mua & da tai xong rain.png)
        if (this.rainEnabled && imgRain != null) {
            this.updateRain(GameCanvas.var_int_b, this.camX - prevCamX);
        }

        // Tu dong xin lai asset con thieu neu rot goi tin
        this.retryMissingAssetsIfNeeded();

        // Gui toa do len server dinh ky khi dang di chuyen hoac vua dung lai
        this.syncMoveIfNeeded();
    }

    private void updateNearestTargets() {
        if (this.manualTargetLock) {
            int keepSq = TARGET_KEEP_RANGE * TARGET_KEEP_RANGE;
            if (this.nearestNpc != null) {
                int dx = this.nearestNpc.x - this.myX;
                int dy = this.nearestNpc.y - this.myY;
                if (dx * dx + dy * dy <= keepSq) {
                    this.nearestPlayer = null;
                    return;
                }
            } else if (this.nearestPlayer != null) {
                TownPlayer found = null;
                synchronized (this.playersLock) {
                    for (int i = 0; i < this.remotePlayers.size(); ++i) {
                        TownPlayer p = (TownPlayer)this.remotePlayers.elementAt(i);
                        if (p.userId == this.nearestPlayer.userId) {
                            found = p;
                            break;
                        }
                    }
                }
                if (found != null) {
                    int dx = found.x - this.myX;
                    int dy = found.y - this.myY;
                    if (dx * dx + dy * dy <= keepSq) {
                        this.nearestPlayer = found;
                        return;
                    }
                }
            }
            this.manualTargetLock = false;
        }

        TownNpc[] npcList = this.npcs;
        TownNpc bestNpc = null;
        int bestNpcDistSq = INTERACT_DIST * INTERACT_DIST;
        for (int i = 0; i < npcList.length; ++i) {
            TownNpc npc = npcList[i];
            int dx = npc.x - this.myX;
            int dy = npc.y - this.myY;
            int d2 = dx * dx + dy * dy;
            if (d2 <= bestNpcDistSq) {
                bestNpcDistSq = d2;
                bestNpc = npc;
            }
        }
        this.nearestNpc = bestNpc;

        TownPlayer bestP = null;
        int bestPDistSq = 48 * 48;
        synchronized (this.playersLock) {
            for (int i = 0; i < this.remotePlayers.size(); ++i) {
                TownPlayer p = (TownPlayer)this.remotePlayers.elementAt(i);
                int dx = p.x - this.myX;
                int dy = p.y - this.myY;
                int d2 = dx * dx + dy * dy;
                if (d2 <= bestPDistSq) {
                    bestPDistSq = d2;
                    bestP = p;
                }
            }
        }
        this.nearestPlayer = bestP;
    }

    private void cycleTarget() {
        Vector list = new Vector();
        int rangeSq = TARGET_SWITCH_RANGE * TARGET_SWITCH_RANGE;

        // 1. Uu tien gom NPC & nguoi choi trong tam gan (TARGET_SWITCH_RANGE)
        TownNpc[] npcList = this.npcs;
        for (int i = 0; i < npcList.length; ++i) {
            TownNpc npc = npcList[i];
            int dx = npc.x - this.myX;
            int dy = npc.y - this.myY;
            if (dx * dx + dy * dy <= rangeSq) {
                list.addElement(npc);
            }
        }
        synchronized (this.playersLock) {
            for (int i = 0; i < this.remotePlayers.size(); ++i) {
                TownPlayer p = (TownPlayer)this.remotePlayers.elementAt(i);
                int dx = p.x - this.myX;
                int dy = p.y - this.myY;
                if (dx * dx + dy * dy <= rangeSq) {
                    list.addElement(p);
                }
            }
        }

        // Neu quanh day it hon 2 muc tieu -> lay toan bo NPC & nguoi choi trong khu
        if (list.size() < 2) {
            list.removeAllElements();
            for (int i = 0; i < npcList.length; ++i) {
                list.addElement(npcList[i]);
            }
            synchronized (this.playersLock) {
                for (int i = 0; i < this.remotePlayers.size(); ++i) {
                    list.addElement(this.remotePlayers.elementAt(i));
                }
            }
        }

        int n = list.size();
        if (n == 0) {
            this.manualTargetLock = false;
            this.nearestNpc = null;
            this.nearestPlayer = null;
            return;
        }

        // Sap xep theo khoang cach tang dan (insertion sort)
        Object[] arr = new Object[n];
        int[] dists = new int[n];
        for (int i = 0; i < n; ++i) {
            Object o = list.elementAt(i);
            arr[i] = o;
            int tx = (o instanceof TownNpc) ? ((TownNpc)o).x : ((TownPlayer)o).x;
            int ty = (o instanceof TownNpc) ? ((TownNpc)o).y : ((TownPlayer)o).y;
            int dx = tx - this.myX;
            int dy = ty - this.myY;
            dists[i] = dx * dx + dy * dy;
        }
        for (int i = 1; i < n; ++i) {
            Object keyObj = arr[i];
            int keyD = dists[i];
            int j = i - 1;
            while (j >= 0 && dists[j] > keyD) {
                arr[j + 1] = arr[j];
                dists[j + 1] = dists[j];
                --j;
            }
            arr[j + 1] = keyObj;
            dists[j + 1] = keyD;
        }

        // Tim vi tri muc tieu hien tai de chuyen sang muc tieu ke tiep
        int curIdx = -1;
        for (int i = 0; i < n; ++i) {
            Object o = arr[i];
            if (this.nearestNpc != null && o == this.nearestNpc) {
                curIdx = i;
                break;
            }
            if (this.nearestNpc == null && this.nearestPlayer != null && o instanceof TownPlayer
                    && ((TownPlayer)o).userId == this.nearestPlayer.userId) {
                curIdx = i;
                break;
            }
        }

        Object next = arr[(curIdx + 1) % n];
        this.manualTargetLock = true;
        if (next instanceof TownNpc) {
            TownNpc npc = (TownNpc)next;
            this.nearestNpc = npc;
            this.nearestPlayer = null;
            if (npc.x > this.myX) {
                this.myDir = 2;
            } else if (npc.x < this.myX) {
                this.myDir = 0;
            }
        } else {
            TownPlayer rp = (TownPlayer)next;
            this.nearestNpc = null;
            this.nearestPlayer = rp;
            if (rp.x > this.myX) {
                this.myDir = 2;
            } else if (rp.x < this.myX) {
                this.myDir = 0;
            }
        }
    }

    private void checkPortalCollision() {
        long now = System.currentTimeMillis();
        if (this.waitingMapChange || now < this.portalCooldownUntil) {
            return;
        }
        TownNpc.Portal[] list = this.portals;
        if (list == null || list.length == 0) {
            return;
        }
        for (int i = 0; i < list.length; ++i) {
            TownNpc.Portal p = list[i];
            if (p == null) {
                continue;
            }
            if (Math.abs(this.myX - p.x) <= 24 && Math.abs(this.myY - p.y) <= 38) {
                this.triggerPortal(p);
                return;
            }
        }
    }

    private void triggerPortal(TownNpc.Portal portal) {
        if (portal == null || this.waitingMapChange) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < this.portalCooldownUntil) {
            return;
        }
        this.waitingMapChange = true;
        this.portalCooldownUntil = now + 1200L;
        this.hasMoveGoal = false;
        this.pendingNpc = null;
        this.pendingPlayer = null;
        this.pendingPortal = null;
        this.myMoving = false;
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendTownChangeMap((byte)portal.targetMapId, (byte)portal.id);
    }

    private void centerCameraImmediate() {
        int sw = GameCanvas.var_int_b;
        int sh = GameCanvas.var_int_c;
        int maxCamX = this.worldW - sw;
        if (maxCamX < 0) {
            this.camX = maxCamX / 2;
        } else {
            this.camX = clamp(this.myX - sw / 2, 0, maxCamX);
        }
        int barH = BaseScreen.var_int_r;
        this.camY = WORLD_H - (sh - barH);
    }

    private void updateCamera() {
        int sw = GameCanvas.var_int_b;
        int sh = GameCanvas.var_int_c;
        int barH = BaseScreen.var_int_r;
        this.camY = WORLD_H - (sh - barH);

        int maxCamX = this.worldW - sw;
        if (maxCamX < 0) {
            this.camX = maxCamX / 2;
            return;
        }
        int desiredX = clamp(this.myX - sw / 2, 0, maxCamX);
        int diff = desiredX - this.camX;
        if (Math.abs(diff) <= 2) {
            this.camX = desiredX;
        } else {
            this.camX += diff / 5;
        }
    }

    private void syncMoveIfNeeded() {
        long now = System.currentTimeMillis();
        boolean posChanged = this.myX != this.lastSentX || this.myY != this.lastSentY || this.myDir != this.lastSentDir;
        boolean stoppedNow = this.lastSentMoving && !this.myMoving;
        if (stoppedNow || (posChanged && now - this.lastMoveSendAt >= MOVE_SYNC_INTERVAL_MS)) {
            this.sendMoveNow(this.myMoving);
        }
    }

    private void sendMoveNow(boolean moving) {
        this.lastSentX = this.myX;
        this.lastSentY = this.myY;
        this.lastSentDir = this.myDir;
        this.lastSentMoving = moving;
        this.lastMoveSendAt = System.currentTimeMillis();
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendTownMove(
            (short)this.myX, (short)this.myY, (byte)this.myDir, (byte)(moving ? 1 : 0));
    }

    // ------------------------------------------------------------------
    // Xu ly Input (Phim + Cham man hinh)
    // ------------------------------------------------------------------

    public void handleInput(MenuScreen menu) {
        // Phim Enter / 5 / Center softkey -> tuong tac muc tieu dang chon (tu di bo lai gan neu o xa)
        if (GameCanvas.var_boolean_arr_a[5] || BaseScreen.boolean_a((byte)2)) {
            GameCanvas.var_boolean_arr_a[5] = false;
            if (this.nearestNpc != null) {
                int dx = this.nearestNpc.x - this.myX;
                int dy = this.nearestNpc.y - this.myY;
                if (dx * dx + dy * dy <= INTERACT_DIST * INTERACT_DIST) {
                    this.openNpcMenu(menu, this.nearestNpc);
                } else {
                    this.moveGoalX = clamp(this.nearestNpc.x, WALK_MIN_X, this.getWalkMaxX());
                    this.moveGoalY = clamp(this.nearestNpc.y + 22, WALK_MIN_Y, WALK_MAX_Y);
                    this.hasMoveGoal = true;
                    this.pendingNpc = this.nearestNpc;
                    this.pendingPlayer = null;
                    this.pendingPortal = null;
                }
            } else if (this.nearestPlayer != null) {
                int dx = this.nearestPlayer.x - this.myX;
                int dy = this.nearestPlayer.y - this.myY;
                if (dx * dx + dy * dy <= INTERACT_DIST * INTERACT_DIST) {
                    this.openPlayerMenu(menu, this.nearestPlayer);
                } else {
                    this.moveGoalX = clamp(this.nearestPlayer.x, WALK_MIN_X, this.getWalkMaxX());
                    this.moveGoalY = clamp(this.nearestPlayer.y, WALK_MIN_Y, WALK_MAX_Y);
                    this.hasMoveGoal = true;
                    this.pendingNpc = null;
                    this.pendingPlayer = this.nearestPlayer;
                    this.pendingPortal = null;
                }
            }
            BaseScreen.m();
            return;
        }

        // Phim mem trai -> Menu sanh
        if ((GameCanvas.var_boolean_arr_a[12] || BaseScreen.boolean_a((byte)0)) && !GameCanvas.var_boolean_arr_b[5]) {
            GameCanvas.var_boolean_arr_a[12] = false;
            this.openTownMainMenu(menu);
            BaseScreen.m();
            return;
        }

        // Phim mem phai -> Chuyen muc tieu (NPC / nguoi choi)
        if (GameCanvas.var_boolean_arr_a[13] || (BaseScreen.boolean_a((byte)1) && !GameCanvas.var_boolean_arr_b[5])) {
            GameCanvas.var_boolean_arr_a[13] = false;
            this.cycleTarget();
            BaseScreen.m();
            return;
        }

        // Phim # (11) -> mo nhanh khung chat kenh the gioi / biet doi
        if (GameCanvas.var_boolean_arr_a[11]) {
            GameCanvas.var_boolean_arr_a[11] = false;
            WorldChatScreen.open(menu);
            BaseScreen.m();
            return;
        }

        // Xu ly cham / click chuot
        if (GameCanvas.var_boolean_c) {
            int px = GameCanvas.f;
            int py = GameCanvas.g;
            int barTop = GameCanvas.var_int_c - BaseScreen.var_int_r;
            if (py < barTop) {
                // 1. Cham chu Khu duoi xu luong -> doi khu sanh
                if (this.btnZoneW > 0 && hit(px, py, this.btnZoneX, this.btnZoneY, this.btnZoneW, this.btnZoneH)) {
                    this.openZoneSwitchMenu();
                    return;
                }

                // Chuyen doi toa do man hinh -> toa do the gioi
                int wx = px + this.camX;
                int wy = py + this.camY;

                // 2. Kiem tra cham trung cong dich chuyen (Vao / Ra)
                int walkMaxX = this.getWalkMaxX();
                TownNpc.Portal[] portalList = this.portals;
                for (int i = 0; i < portalList.length; ++i) {
                    TownNpc.Portal p = portalList[i];
                    if (p != null && wx >= p.x - 32 && wx <= p.x + 32 && wy >= p.y - 68 && wy <= p.y + 18) {
                        if (Math.abs(this.myX - p.x) <= 36 && Math.abs(this.myY - p.y) <= 44) {
                            this.triggerPortal(p);
                        } else {
                            this.moveGoalX = clamp(p.x, WALK_MIN_X, walkMaxX);
                            this.moveGoalY = clamp(p.y, WALK_MIN_Y, WALK_MAX_Y);
                            this.hasMoveGoal = true;
                            this.pendingPortal = p;
                            this.pendingNpc = null;
                            this.pendingPlayer = null;
                        }
                        return;
                    }
                }

                // 2b. Kiem tra cham trung NPC
                TownNpc[] npcList = this.npcs;
                for (int i = 0; i < npcList.length; ++i) {
                    TownNpc npc = npcList[i];
                    if (wx >= npc.x - 28 && wx <= npc.x + 28 && wy >= npc.y - 62 && wy <= npc.y + 12) {
                        int dx = npc.x - this.myX;
                        int dy = npc.y - this.myY;
                        if (dx * dx + dy * dy <= INTERACT_DIST * INTERACT_DIST) {
                            this.hasMoveGoal = false;
                            this.pendingNpc = null;
                            this.pendingPortal = null;
                            this.openNpcMenu(menu, npc);
                        } else {
                            this.moveGoalX = clamp(npc.x, WALK_MIN_X, walkMaxX);
                            this.moveGoalY = clamp(npc.y + 22, WALK_MIN_Y, WALK_MAX_Y);
                            this.hasMoveGoal = true;
                            this.pendingNpc = npc;
                            this.pendingPortal = null;
                            this.pendingPlayer = null;
                        }
                        return;
                    }
                }

                // 3. Kiem tra cham trung nguoi choi khac
                TownPlayer tappedPlayer = null;
                synchronized (this.playersLock) {
                    for (int i = 0; i < this.remotePlayers.size(); ++i) {
                        TownPlayer rp = (TownPlayer)this.remotePlayers.elementAt(i);
                        if (wx >= rp.x - 20 && wx <= rp.x + 20 && wy >= rp.y - 44 && wy <= rp.y + 8) {
                            tappedPlayer = rp;
                            break;
                        }
                    }
                }
                if (tappedPlayer != null) {
                    this.openPlayerMenu(menu, tappedPlayer);
                    return;
                }

                // 4. Cham mat dat -> tu dong di bo toi vi tri do
                this.moveGoalX = clamp(wx, WALK_MIN_X, walkMaxX);
                this.moveGoalY = clamp(wy, WALK_MIN_Y, WALK_MAX_Y);
                this.hasMoveGoal = true;
                this.pendingNpc = null;
                this.pendingPlayer = null;
                this.pendingPortal = null;
            }
        }
    }

    // ------------------------------------------------------------------
    // Chu ky Ngay / Dem tu dong theo gio may client (18h - 6h toi, 6h - 18h sang)
    // ------------------------------------------------------------------

    public static boolean isNightTime() {
        long now = System.currentTimeMillis();
        if (now - lastNightCheckMs >= 5000L || lastNightCheckMs == 0L) {
            lastNightCheckMs = now;
            try {
                int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
                cachedNightMode = (hour >= 18 || hour < 6);
            } catch (Throwable t) {
                cachedNightMode = false;
            }
        }
        return cachedNightMode;
    }

    private static Image ensureTintTile(boolean sky) {
        if (sky) {
            if (nightTintSky == null) {
                nightTintSky = createSolidAlphaTile(32, 32, 0x7A060E26);
            }
            return nightTintSky;
        }
        if (nightTintGround == null) {
            nightTintGround = createSolidAlphaTile(32, 32, 0x54050B1E);
        }
        return nightTintGround;
    }

    private static Image createSolidAlphaTile(int w, int h, int argb) {
        try {
            int[] rgb = new int[w * h];
            for (int i = 0; i < rgb.length; ++i) {
                rgb[i] = argb;
            }
            return Image.createRGBImage(rgb, w, h, true);
        } catch (Throwable t) {
            return null;
        }
    }

    public static void paintNightSkyTint(Graphics g, int x, int y, int w, int h) {
        fillAlphaTile(g, ensureTintTile(true), x, y, w, h);
    }

    public static void paintNightGroundTint(Graphics g, int x, int y, int w, int h) {
        fillAlphaTile(g, ensureTintTile(false), x, y, w, h);
    }

    private static void fillAlphaTile(Graphics g, Image tile, int x, int y, int w, int h) {
        if (tile == null || w <= 0 || h <= 0) {
            return;
        }
        int oldCx = g.getClipX();
        int oldCy = g.getClipY();
        int oldCw = g.getClipWidth();
        int oldCh = g.getClipHeight();
        int tw = tile.getWidth();
        int th = tile.getHeight();
        if (tw <= 0 || th <= 0) {
            return;
        }
        // Giao vung ve voi clip hien tai
        int cx1 = Math.max(oldCx, x);
        int cy1 = Math.max(oldCy, y);
        int cx2 = Math.min(oldCx + oldCw, x + w);
        int cy2 = Math.min(oldCy + oldCh, y + h);
        if (cx2 > cx1 && cy2 > cy1) {
            g.setClip(cx1, cy1, cx2 - cx1, cy2 - cy1);
            for (int ty = y; ty < y + h; ty += th) {
                for (int tx = x; tx < x + w; tx += tw) {
                    g.drawImage(tile, tx, ty, 0);
                }
            }
            g.setClip(oldCx, oldCy, oldCw, oldCh);
        }
    }

    /**
     * Ve bau troi dem gradient + sao lap lanh + mat trang khuyet phat sang.
     */
    public static void paintNightSkyBackdrop(Graphics g, int sw, int skyH, int camOffsetX, int tick) {
        if (skyH <= 0) {
            return;
        }
        int bands = NIGHT_SKY_BANDS.length;
        int bandH = Math.max(1, (skyH + bands - 1) / bands);
        for (int b = 0; b < bands; ++b) {
            int by = b * bandH;
            int bh = (b == bands - 1) ? Math.max(1, skyH - by) : bandH;
            g.setColor(NIGHT_SKY_BANDS[b]);
            g.fillRect(0, by, sw, bh);
        }

        // Sao lap lanh tren bau troi dem
        int starMaxY = Math.max(40, skyH - 28);
        int starShift = (camOffsetX / 16) % 320;
        for (int i = 0; i < NIGHT_STARS.length; ++i) {
            int baseX = NIGHT_STARS[i][0] - starShift;
            if (baseX < 0) baseX += 320;
            int sy = NIGHT_STARS[i][1];
            if (sy >= starMaxY) continue;

            int phase = (tick + i * 11) % 36;
            boolean bright = (phase < 24);
            int col = (i % 5 == 0) ? 0xFFF59D : ((i % 3 == 0) ? 0xB3E5FC : 0xFFFFFF);
            if (!bright) {
                col = 0x5C78A8;
            }
            g.setColor(col);
            for (int sx = baseX; sx < sw; sx += 320) {
                if (i % 6 == 0 && bright) {
                    // Ngoi sao sang 4 canh
                    g.fillRect(sx - 1, sy, 3, 1);
                    g.fillRect(sx, sy - 1, 1, 3);
                } else {
                    g.fillRect(sx, sy, (i % 4 == 0 && bright) ? 2 : 1, 1);
                }
            }
        }

        // Mat trang khuyet vang nhe + hao quang o goc tren phai
        int mx = Math.max(44, sw - 54);
        int my = Math.min(34, Math.max(20, skyH / 5));
        g.setColor(0x16274E);
        g.fillArc(mx - 17, my - 17, 34, 34, 0, 360);
        g.setColor(0x243C6E);
        g.fillArc(mx - 13, my - 13, 26, 26, 0, 360);
        g.setColor(0xFFF6C8);
        g.fillArc(mx - 9, my - 9, 18, 18, 0, 360);
        // Cat khuyet tao hinh trang luoi liem mem mai
        g.setColor(0x0E1B3E);
        g.fillArc(mx - 4, my - 11, 16, 16, 0, 360);
    }

    // ------------------------------------------------------------------
    // Ve ban do, NPC, nguoi choi, bong bong chat & HUD
    // ------------------------------------------------------------------

    public void paint(Graphics g, MenuScreen menu) {
        ensureAssets();
        int sw = GameCanvas.var_int_b;
        int sh = GameCanvas.var_int_c;
        int barH = BaseScreen.var_int_r;
        int playH = sh - barH;

        g.translate(-g.getTranslateX(), -g.getTranslateY());
        g.setClip(0, 0, sw, playH);

        // 1. Bau troi & nen parallax 4 lop tu Army 3
        this.paintParallaxSky(g, sw, playH);

        // 2. The gioi ban do (ap dung camera)
        g.translate(-this.camX, -this.camY);

        // 2a. Duong pho lat gach Army 3 (t0.png)
        this.paintGroundTiles(g, sw);

        // 2a-2. Lop mua xa & vong nuoc ban tren mat gach (duoi chan NPC)
        this.paintRainBackAndSplashes(g, sw);

        // 2b. Vat trang tri nen (hang sau, y < WALK_MIN_Y)
        this.paintPropsLayer(g, false);

        // 2b-1. Phu man dem diu len mat duong gach & cay nen khi troi toi (giu NPC & nguoi choi sang ro)
        if (isNightTime()) {
            paintNightGroundTint(g, this.camX, GROUND_TOP_Y - 6, sw + 4, WORLD_H - GROUND_TOP_Y + 24);
        }

        // 2b-2. Cong chuyen map (chu "Vao"/"Ra" + mui ten)
        this.paintPortals(g);

        // 2c. Diem dich tap-to-walk tren mat duong
        if (this.hasMoveGoal) {
            int pulse = 5 + (this.viewTick % 10) / 2;
            drawPixelOvalOutline(g, this.moveGoalX, this.moveGoalY, pulse, Math.max(3, pulse / 2), 0x00E5FF);
            g.setColor(0xFFFFFF);
            g.fillRect(this.moveGoalX - 1, this.moveGoalY - 1, 3, 3);
        }

        // 2e. Sap xep Y-sorting tat ca thuc the (NPC + Ban than + Nguoi choi khac)
        this.paintEntitiesYSorted(g);

        // 2f. Vat trang tri tien canh (bui cay mep duoi)
        this.paintPropsLayer(g, true);

        // 2f-2. Lop mua trung canh & tien canh (truoc nhan vat, duoi bong bong chat & HUD)
        this.paintRainFront(g, sw);

        // 2g. Bong bong chat (ve tren cung trong khong gian the gioi de khong bi che)
        this.paintChatBubbles(g);

        g.translate(this.camX, this.camY);

        // 3. Chi ve HUD & thanh lenh khi Sanh dang la man hinh chinh (khong de len Shop/Trang bi)
        g.setClip(0, 0, sw, sh);
        if (GameCanvas.var_game_BaseScreen_a == menu) {
            this.paintTopHud(g, sw);
            this.paintBottomBar(g, sw, sh);
        }
    }

    private void paintParallaxSky(Graphics g, int sw, int playH) {
        int groundScreenY = GROUND_TOP_Y - this.camY;
        int skyTotalH = Math.max(playH, groundScreenY + 20);
        boolean night = isNightTime();

        if (night) {
            // Bau troi dem (18:00 - 06:00): gradient xanh dem + sao lap lanh + mat trang
            paintNightSkyBackdrop(g, sw, skyTotalH, this.camX, this.viewTick);
        } else {
            // Bau troi ban ngay (06:00 - 18:00): xanh sang Army 3
            g.setColor(0x52B4E8);
            g.fillRect(0, 0, sw, skyTotalH);

            // Lop may troi (b03)
            if (imgBg3 != null) {
                int bw = imgBg3.getWidth();
                int bh = imgBg3.getHeight();
                int y = Math.max(0, groundScreenY - 165);
                int shift = -((this.camX / 8 + (this.viewTick / 8)) % bw);
                if (shift > 0) shift -= bw;
                g.setColor(0x4CB0E5);
                g.fillRect(0, 0, sw, y + 2);
                for (int x = shift; x < sw; x += bw) {
                    g.drawImage(imgBg3, x, y, 0);
                }
                g.setColor(0xC8F0FA);
                if (groundScreenY > y + bh) {
                    g.fillRect(0, y + bh, sw, groundScreenY - (y + bh) + 2);
                }
            }
        }

        int sceneryTopY = groundScreenY;

        // Lop nui xa (b02)
        if (imgBg2 != null) {
            int bw = imgBg2.getWidth();
            int bh = imgBg2.getHeight();
            int y = groundScreenY - bh - 34;
            if (y < sceneryTopY) sceneryTopY = y;
            int shift = -((this.camX * 15 / 100) % bw);
            if (shift > 0) shift -= bw;
            for (int x = shift; x < sw; x += bw) {
                g.drawImage(imgBg2, x, y, 0);
            }
        }

        // Lop rung cay trung canh (b01)
        if (imgBg1 != null) {
            int bw = imgBg1.getWidth();
            int bh = imgBg1.getHeight();
            int y = groundScreenY - bh - 12;
            if (y < sceneryTopY) sceneryTopY = y;
            int shift = -((this.camX * 35 / 100) % bw);
            if (shift > 0) shift -= bw;
            for (int x = shift; x < sw; x += bw) {
                g.drawImage(imgBg1, x, y, 0);
            }
        }

        // Lop da / bui gan (b00)
        if (imgBg0 != null) {
            int bw = imgBg0.getWidth();
            int bh = imgBg0.getHeight();
            int y = groundScreenY - bh + 18;
            if (y < sceneryTopY) sceneryTopY = y;
            int shift = -((this.camX * 55 / 100) % bw);
            if (shift > 0) shift -= bw;
            for (int x = shift; x < sw; x += bw) {
                g.drawImage(imgBg0, x, y, 0);
            }
        }

        // Ban dem: phu man xanh dem len nui & rung cay de khop bau troi sao
        if (night && groundScreenY > sceneryTopY) {
            paintNightSkyTint(g, 0, Math.max(0, sceneryTopY), sw, groundScreenY - Math.max(0, sceneryTopY) + 20);
        }
    }

    private void paintGroundTiles(Graphics g, int sw) {
        int curWorldW = this.worldW;
        int totalCols = Math.max(1, curWorldW / TILE_SIZE);
        int startCol = (this.camX / TILE_SIZE) - 1;
        int endCol = ((this.camX + sw) / TILE_SIZE) + 1;
        if (this.camX >= 0 && startCol < 0) {
            startCol = 0;
        }
        if (this.camX + sw <= curWorldW && endCol > totalCols - 1) {
            endCol = totalCols - 1;
        }

        // Vien chuyen tiep co -> le da
        g.setColor(0x0E4A4B);
        g.fillRect(startCol * TILE_SIZE, GROUND_TOP_Y - 1, (endCol - startCol + 1) * TILE_SIZE, 1);

        if (imgTile != null) {
            boolean richTiles = imgTile.getHeight() >= TILE_SIZE * 16;
            for (int row = 0; row < 5; ++row) {
                int ty = GROUND_TOP_Y + row * TILE_SIZE;
                for (int col = startCol; col <= endCol; ++col) {
                    int tx = col * TILE_SIZE;
                    int absCol = col < 0 ? -col : col;
                    int tileIdx;
                    if (richTiles) {
                        if (row == 0) {
                            int m = absCol % 3;
                            tileIdx = (m == 0) ? 5 : ((m == 1) ? 6 : 7);
                        } else if (row == 1) {
                            if (col == 0) {
                                tileIdx = 0;
                            } else if (col == totalCols - 1) {
                                tileIdx = 2;
                            } else {
                                int m = absCol % 3;
                                tileIdx = (m == 0) ? 1 : ((m == 1) ? 8 : 9);
                            }
                        } else if (row == 2) {
                            if (col == 0) {
                                tileIdx = 0;
                            } else if (col == totalCols - 1) {
                                tileIdx = 2;
                            } else {
                                int m = absCol % 3;
                                tileIdx = (m == 0) ? 10 : ((m == 1) ? 11 : 12);
                            }
                        } else if (row == 3) {
                            tileIdx = (absCol % 2 == 0) ? 13 : 14;
                        } else {
                            int m = absCol % 3;
                            tileIdx = (m == 0) ? 3 : ((m == 1) ? 4 : 15);
                        }
                    } else if (row < 4) {
                        if (col == 0) {
                            tileIdx = 0;
                        } else if (col == totalCols - 1) {
                            tileIdx = 2;
                        } else {
                            tileIdx = 1;
                        }
                    } else {
                        tileIdx = (absCol % 2 == 0) ? 3 : 4;
                    }
                    DataUtils.a(g, imgTile, 0, tileIdx * TILE_SIZE, TILE_SIZE, TILE_SIZE, 0, tx, ty, 20);
                }
            }
        } else {
            g.setColor(0xB9BEB4);
            g.fillRect(startCol * TILE_SIZE, GROUND_TOP_Y, (endCol - startCol + 1) * TILE_SIZE, 96);
            g.setColor(0x4B6570);
            g.fillRect(startCol * TILE_SIZE, GROUND_TOP_Y + 96, (endCol - startCol + 1) * TILE_SIZE, 32);
        }
    }

    private int nextRainRand(int bound) {
        this.rainSeed = this.rainSeed * 1103515245 + 12345;
        int v = (this.rainSeed >>> 16) & 0x7FFF;
        return bound > 0 ? (v % bound) : 0;
    }

    private void initRain(int sw) {
        this.rainSpanW = Math.max(320, sw) + 100;
        this.rainInited = true;
        int topY = this.camY - 24;
        int count = clamp(this.activeRainCount, 16, MAX_RAIN_COUNT);
        int farEnd = count / 3;
        int midEnd = (count * 3) / 4;
        for (int i = 0; i < count; ++i) {
            byte ly = (byte)((i < farEnd) ? 0 : ((i < midEnd) ? 1 : 2));
            this.rainLayer[i] = ly;
            this.rainX[i] = this.nextRainRand(this.rainSpanW);
            int gy = GROUND_TOP_Y + 10 + this.nextRainRand(82);
            this.rainGroundY[i] = gy;
            int rangeY = Math.max(40, gy - topY);
            this.rainY[i] = topY + this.nextRainRand(rangeY);
        }
        for (int i = 0; i < SPLASH_COUNT; ++i) {
            this.splashAge[i] = -1;
        }
        this.splashCursor = 0;
    }

    private void updateRain(int sw, int dCamX) {
        if (!this.rainInited) {
            this.initRain(sw);
            return;
        }
        int targetSpan = Math.max(320, sw) + 100;
        if (Math.abs(targetSpan - this.rainSpanW) > 64) {
            this.rainSpanW = targetSpan;
        }
        int spanW = this.rainSpanW;
        int count = clamp(this.activeRainCount, 16, MAX_RAIN_COUNT);

        for (int i = 0; i < SPLASH_COUNT; ++i) {
            if (this.splashAge[i] >= 0) {
                ++this.splashAge[i];
                if (this.splashAge[i] >= 6) {
                    this.splashAge[i] = -1;
                }
            }
        }

        for (int i = 0; i < count; ++i) {
            int ly = this.rainLayer[i];
            int vx = (ly == 0) ? -2 : ((ly == 1) ? -3 : -4);
            int vy = (ly == 0) ? 7 : ((ly == 1) ? 11 : 15);
            int parallax = (ly == 0) ? 65 : ((ly == 1) ? 90 : 110);
            int nx = this.rainX[i] + vx - (dCamX * parallax) / 100;
            nx %= spanW;
            if (nx < 0) {
                nx += spanW;
            }
            this.rainX[i] = nx;
            this.rainY[i] += vy;

            if (this.rainY[i] >= this.rainGroundY[i]) {
                if (ly > 0) {
                    int wx = this.camX - 40 + nx;
                    if (wx >= 12 && wx <= this.worldW - 12) {
                        this.splashX[this.splashCursor] = wx;
                        this.splashY[this.splashCursor] = this.rainGroundY[i];
                        this.splashAge[this.splashCursor] = 0;
                        this.splashCursor = (this.splashCursor + 1) % SPLASH_COUNT;
                    }
                }
                this.rainX[i] = this.nextRainRand(spanW);
                this.rainY[i] = this.camY - 12 - this.nextRainRand(36);
                this.rainGroundY[i] = GROUND_TOP_Y + 10 + this.nextRainRand(82);
            }
        }
    }

    private void paintRainBackAndSplashes(Graphics g, int sw) {
        Image rainImg = imgRain;
        if (!this.rainEnabled || rainImg == null || rainImg.getHeight() < RAIN_CELL_H * 6) {
            return;
        }
        if (!this.rainInited) {
            this.initRain(sw);
        }
        int count = clamp(this.activeRainCount, 16, MAX_RAIN_COUNT);
        int minX = this.camX - 24;
        int maxX = this.camX + sw + 24;

        // 1. Lop mua xa (sau NPC & cay coi)
        for (int i = 0; i < count; ++i) {
            if (this.rainLayer[i] != 0) {
                continue;
            }
            int wx = this.camX - 40 + this.rainX[i];
            if (wx < minX || wx > maxX) {
                continue;
            }
            DataUtils.a(g, rainImg, 0, 0, RAIN_CELL_W, RAIN_CELL_H, 0, wx - 8, this.rainY[i] - 22, 20);
        }

        // 2. Vong nuoc mua ban len mat gach quang truong
        for (int i = 0; i < SPLASH_COUNT; ++i) {
            int age = this.splashAge[i];
            if (age < 0) {
                continue;
            }
            int wx = this.splashX[i];
            if (wx < minX || wx > maxX) {
                continue;
            }
            int sFrame = age >> 1;
            if (sFrame > 2) {
                continue;
            }
            DataUtils.a(g, rainImg, 0, (3 + sFrame) * RAIN_CELL_H, RAIN_CELL_W, RAIN_CELL_H, 0, wx - 8, this.splashY[i] - 14, 20);
        }
    }

    private void paintRainFront(Graphics g, int sw) {
        Image rainImg = imgRain;
        if (!this.rainEnabled || rainImg == null || rainImg.getHeight() < RAIN_CELL_H * 6) {
            return;
        }
        if (!this.rainInited) {
            this.initRain(sw);
        }
        int count = clamp(this.activeRainCount, 16, MAX_RAIN_COUNT);
        int minX = this.camX - 24;
        int maxX = this.camX + sw + 24;

        for (int i = 0; i < count; ++i) {
            int ly = this.rainLayer[i];
            if (ly == 0) {
                continue;
            }
            int wx = this.camX - 40 + this.rainX[i];
            if (wx < minX || wx > maxX) {
                continue;
            }
            DataUtils.a(g, rainImg, 0, ly * RAIN_CELL_H, RAIN_CELL_W, RAIN_CELL_H, 0, wx - 8, this.rainY[i] - 22, 20);
        }
    }

    private void paintPropsLayer(Graphics g, boolean foreground) {
        TownNpc.Portal[] portalList = this.portals;
        for (int i = 0; i < PROPS.length; ++i) {
            int px = PROPS[i][0];
            int py = PROPS[i][1];
            int type = PROPS[i][2];
            if (px < 24 || px > this.worldW - 24) {
                continue;
            }
            boolean isFg = py >= 330;
            if (isFg != foreground) {
                continue;
            }
            if (px < this.camX - 100 || px > this.camX + GameCanvas.var_int_b + 100) {
                continue;
            }
            // Khong ve cay/cot de len cong dich chuyen
            boolean nearPortal = false;
            if (portalList != null) {
                for (int k = 0; k < portalList.length; ++k) {
                    if (portalList[k] != null && Math.abs(px - portalList[k].x) < 48) {
                        nearPortal = true;
                        break;
                    }
                }
            }
            if (nearPortal) {
                continue;
            }
            Image img = null;
            if (type == 0) img = imgPalm;
            else if (type == 1) img = imgBush;
            else if (type == 2) img = imgPillar;
            else if (type == 3) img = imgVine;
            if (img != null) {
                g.drawImage(img, px, py, Graphics.HCENTER | Graphics.BOTTOM);
            }
        }
    }

    private void paintPortals(Graphics g) {
        TownNpc.Portal[] list = this.portals;
        if (list == null || list.length == 0) {
            return;
        }
        int sw = GameCanvas.var_int_b;
        int bounce = (this.viewTick / 4) % 5;
        for (int i = 0; i < list.length; ++i) {
            TownNpc.Portal p = list[i];
            if (p == null) {
                continue;
            }
            if (p.x < this.camX - 70 || p.x > this.camX + sw + 70) {
                continue;
            }
            // Vong sang tren mat gach danh dau loi di
            int pulse = 13 + (this.viewTick % 16) / 4;
            drawPixelOvalOutline(g, p.x, p.y, pulse, 6, 0xFFD54F);
            drawPixelOvalOutline(g, p.x, p.y, Math.max(7, pulse - 4), 4, 0xFFF59D);

            // Mui ten chi huong loi di (dir=1 -> phai, dir=0 -> trai)
            boolean pointRight = (p.dir == 1);
            int ax = p.x + (pointRight ? bounce : -bounce);
            int ay = p.y - 24;
            drawHorizontalArrow(g, ax, ay, pointRight, 0xFFD54F, 0x3E2723);

            // Chu "Vao" / "Ra" phia tren mui ten
            String lbl = (p.label != null && p.label.length() > 0) ? p.label : "Vào";
            FontRenderer.b.a(g, lbl, p.x, ay - 22, 2);
        }
    }

    private static void drawHorizontalArrow(Graphics g, int cx, int cy, boolean right, int fillColor, int borderColor) {
        int dir = right ? 1 : -1;
        // Vien toi ben ngoai de mui ten noi bat tren moi nen
        g.setColor(borderColor);
        if (right) {
            g.fillRect(cx - 8, cy - 3, 9, 7);
        } else {
            g.fillRect(cx, cy - 3, 9, 7);
        }
        for (int col = 0; col <= 7; ++col) {
            int halfH = 7 - col;
            int px = cx + dir * col;
            g.fillRect(px, cy - halfH, 1, halfH * 2 + 1);
        }
        // Than & dau mui ten mau vang sang
        g.setColor(fillColor);
        if (right) {
            g.fillRect(cx - 7, cy - 2, 8, 5);
        } else {
            g.fillRect(cx, cy - 2, 8, 5);
        }
        for (int col = 1; col <= 6; ++col) {
            int halfH = 6 - col;
            int px = cx + dir * col;
            g.fillRect(px, cy - halfH, 1, halfH * 2 + 1);
        }
    }

    private void paintEntitiesYSorted(Graphics g) {
        // Gom tat ca thuc the vao mang tam va sap xep tang dan theo Y (insertion sort)
        // type: 0 = NPC, 1 = Local player, 2 = Remote player
        Vector items = new Vector();
        TownNpc[] npcList = this.npcs;
        for (int i = 0; i < npcList.length; ++i) {
            items.addElement(npcList[i]);
        }
        items.addElement("SELF");
        synchronized (this.playersLock) {
            for (int i = 0; i < this.remotePlayers.size(); ++i) {
                items.addElement(this.remotePlayers.elementAt(i));
            }
        }

        int n = items.size();
        Object[] arr = new Object[n];
        int[] ys = new int[n];
        for (int i = 0; i < n; ++i) {
            Object o = items.elementAt(i);
            arr[i] = o;
            if (o instanceof TownNpc) {
                ys[i] = ((TownNpc)o).y;
            } else if (o instanceof TownPlayer) {
                ys[i] = ((TownPlayer)o).y;
            } else {
                ys[i] = this.myY;
            }
        }

        // Insertion sort theo Y
        for (int i = 1; i < n; ++i) {
            Object keyObj = arr[i];
            int keyY = ys[i];
            int j = i - 1;
            while (j >= 0 && ys[j] > keyY) {
                arr[j + 1] = arr[j];
                ys[j + 1] = ys[j];
                --j;
            }
            arr[j + 1] = keyObj;
            ys[j + 1] = keyY;
        }

        int sw = GameCanvas.var_int_b;
        for (int i = 0; i < n; ++i) {
            Object o = arr[i];
            if (o instanceof TownNpc) {
                TownNpc npc = (TownNpc)o;
                if (npc.x >= this.camX - 60 && npc.x <= this.camX + sw + 60) {
                    this.paintNpc(g, npc);
                }
            } else if (o instanceof TownPlayer) {
                TownPlayer rp = (TownPlayer)o;
                if (rp.x >= this.camX - 60 && rp.x <= this.camX + sw + 60) {
                    this.paintRemotePlayer(g, rp);
                }
            } else {
                this.paintSelfPlayer(g);
            }
        }
    }

    private void paintShadow(Graphics g, int x, int y, boolean highlight) {
        if (highlight) {
            int pulse = 13 + (this.viewTick % 12) / 4;
            drawPixelOvalOutline(g, x, y, pulse, 6, 0xFFD54F);
        }
        g.setColor(0x2A2016);
        g.fillRect(x - 7, y - 4, 14, 1);
        g.fillRect(x - 10, y - 3, 20, 2);
        g.fillRect(x - 11, y - 1, 22, 2);
        g.fillRect(x - 10, y + 1, 20, 2);
        g.fillRect(x - 7, y + 3, 14, 1);
    }

    private static void drawPixelOvalOutline(Graphics g, int cx, int cy, int rx, int ry, int color) {
        g.setColor(color);
        int topW = Math.max(4, rx);
        g.fillRect(cx - topW / 2, cy - ry, topW, 1);
        g.fillRect(cx - topW / 2, cy + ry, topW, 1);
        g.drawLine(cx - rx, cy, cx - topW / 2, cy - ry);
        g.drawLine(cx + rx, cy, cx + topW / 2, cy - ry);
        g.drawLine(cx - rx, cy, cx - topW / 2, cy + ry);
        g.drawLine(cx + rx, cy, cx + topW / 2, cy + ry);
    }

    private static void drawDownArrow(Graphics g, int cx, int topY, int halfW, int color) {
        g.setColor(color);
        for (int row = 0; row <= halfW; ++row) {
            int w = (halfW - row) * 2 + 1;
            g.fillRect(cx - (halfW - row), topY + row, w, 1);
        }
    }

    private void paintNpc(Graphics g, TownNpc npc) {
        boolean isNear = (npc == this.nearestNpc);
        this.paintShadow(g, npc.x, npc.y, isNear);

        int cycle = (this.viewTick + npc.id * 7) % 36;
        int frame = cycle < 20 ? 0 : 1;
        Image sprite = (npc.spriteId >= 0 && npc.spriteId < imgNpcs.length) ? imgNpcs[npc.spriteId] : null;
        if (sprite != null) {
            int fh = sprite.getHeight() >= NPC_FRAME_H * 2 ? NPC_FRAME_H : sprite.getHeight();
            int sy = (sprite.getHeight() >= NPC_FRAME_H * 2) ? (frame * NPC_FRAME_H) : 0;
            DataUtils.a(g, sprite, 0, sy, sprite.getWidth(), fh, 0, npc.x, npc.y + 2, 33);
            if (npc.spriteId == 8 && frame == 1) {
                paintBlacksmithSparks(g, npc.x - 8, npc.y - 11, cycle - 20);
            }
        } else if (PlayerEntity.var_javax_microedition_lcdui_Image_arr_a != null
                && npc.charId >= 0
                && npc.charId < PlayerEntity.var_javax_microedition_lcdui_Image_arr_a.length
                && PlayerEntity.var_javax_microedition_lcdui_Image_arr_a[npc.charId] != null) {
            PlayerEntity.a(g, -100 - npc.id, npc.charId, frame, npc.x, npc.y, npc.dir, npc.equipSlotSet);
        }

        // Ten NPC o tren dau (khong ve hop)
        int nameY = npc.y - NPC_FRAME_H - 12;
        if (isNear) {
            FontRenderer.b.a(g, npc.name, npc.x, nameY, 2);
            int bounce = (this.viewTick / 3) % 4;
            drawDownArrow(g, npc.x, nameY - 9 - bounce, 5, 0xFFD54F);
        } else {
            FontRenderer.e.a(g, npc.name, npc.x, nameY, 2);
        }
    }

    private static void paintBlacksmithSparks(Graphics g, int cx, int cy, int age) {
        if (age < 0 || age > 14) {
            return;
        }
        // 7 tia lua bay vong cung tu diem dap bua tren de sat
        int[] vx = new int[]{-18, -12, -5, 4, 12, -16, 8};
        int[] vy = new int[]{-22, -28, -30, -26, -18, -12, -14};
        for (int i = 0; i < vx.length; ++i) {
            int t = age - (i % 3);
            if (t < 0 || t > 11) {
                continue;
            }
            int sx = cx + (vx[i] * t) / 7;
            int sy = cy + (vy[i] * t) / 7 + (t * t) / 4;
            int col = (t <= 2) ? 0xFFFFFF : (t <= 5 ? 0xFFF176 : (t <= 8 ? 0xFF9100 : 0xFF3D00));
            int sz = (t <= 4) ? 2 : 1;
            g.setColor(col);
            g.fillRect(sx, sy, sz, sz);
        }
    }

    private void paintSelfPlayer(Graphics g) {
        PlayerAccountInfo info = TerrainMidlet.myInfo;
        if (info == null) {
            return;
        }
        this.paintShadow(g, this.myX, this.myY, false);

        PetData.VisualInfo myPet = PetData.lookup(info.var_int_a);
        if (myPet != null && myPet.templateId >= 0) {
            boolean petMoving = this.myMoving
                    || Math.abs(this.myPetX - PetSprite.followTargetX(this.myX, this.myDir, 22)) > 2
                    || Math.abs(this.myPetY - (this.myY + 2)) > 2;
            PetSprite.paintPet(g, myPet.templateId, myPet.petType, myPet.level, myPet.equipCount, myPet.evoStage,
                    this.myPetX, this.myPetY, this.myDir, this.viewTick, true, true, petMoving);
        }

        EquipSlotSet eq = TerrainMidlet.resolveDisplayEquip(info);
        int frame = this.myMoving ? ((this.myAnimTick / 3) % 2 == 0 ? 4 : 5) : 0;
        PlayerEntity.a(g, info.var_int_a, info.var_byte_a, frame, this.myX, this.myY, this.myDir, eq);

        // Ten (+ icon clan ben canh) o tren cung, quan ham o ben duoi ten & tren dinh dau
        int nameY = this.myY - 56;
        int rankY = this.myY - 41;
        this.paintOverheadNameAndRank(g, this.myX, nameY, rankY, info.var_java_lang_String_a, info.var_short_b, info.g, FontRenderer.b);

        // Mui ten xanh nho tren ten danh dau ban than
        int bob = (this.viewTick / 5) % 3;
        drawDownArrow(g, this.myX, nameY - 7 - bob, 3, 0x00E676);
    }

    private void paintRemotePlayer(Graphics g, TownPlayer rp) {
        boolean isNear = (rp == this.nearestPlayer && this.nearestNpc == null);
        this.paintShadow(g, rp.x, rp.y, isNear);

        PetData.VisualInfo rpPet = PetData.lookup(rp.userId);
        if (rpPet != null && rpPet.templateId >= 0) {
            int ptx = rp.petInited ? rp.petX : PetSprite.followTargetX(rp.x, rp.dir, 22);
            int pty = rp.petInited ? rp.petY : (rp.y + 2);
            boolean rpPetMoving = rp.moving
                    || Math.abs(ptx - PetSprite.followTargetX(rp.x, rp.dir, 22)) > 2
                    || Math.abs(pty - (rp.y + 2)) > 2;
            PetSprite.paintPet(g, rpPet.templateId, rpPet.petType, rpPet.level, rpPet.equipCount, rpPet.evoStage,
                    ptx, pty, rp.dir, this.viewTick + (rp.userId & 7), true, true, rpPetMoving);
        }

        int frame = rp.getDrawFrame();
        PlayerEntity.a(g, rp.userId, rp.charId, frame, rp.x, rp.y, rp.dir, rp.equipSlotSet);

        // Ten (+ icon clan ben canh) o tren cung, quan ham o ben duoi ten & tren dinh dau
        int nameY = rp.y - 56;
        int rankY = rp.y - 41;
        int rankIdx = computeRankIndex(rp.level);
        this.paintOverheadNameAndRank(g, rp.x, nameY, rankY, rp.username, rp.clanId, rankIdx, isNear ? FontRenderer.b : FontRenderer.e);
        if (isNear) {
            int bounce = (this.viewTick / 3) % 4;
            drawDownArrow(g, rp.x, nameY - 9 - bounce, 4, 0xFFD54F);
        }
    }

    private Image getOrRequestClanIcon(short clanId) {
        if (clanId <= 0 || GameCanvas.var_game_GameHelper08_a == null) {
            return null;
        }
        if (GameCanvas.var_game_GameHelper08_a.boolean_a(clanId)) {
            return GameCanvas.var_game_GameHelper08_a.javax_microedition_lcdui_Image_a(clanId);
        }
        String key = String.valueOf(clanId);
        for (int i = 0; i < this.requestedClanIcons.size(); ++i) {
            if (key.equals(this.requestedClanIcons.elementAt(i))) {
                return null;
            }
        }
        this.requestedClanIcons.addElement(key);
        ConnectionWatchdog.game_ConnectionWatchdog_a().a(clanId);
        return null;
    }

    private static int computeRankIndex(int level) {
        if (PlayerAccountInfo.var_int_arr_d == null) {
            return 0;
        }
        for (int i = 0; i < PlayerAccountInfo.var_int_arr_d.length; ++i) {
            if (level < PlayerAccountInfo.var_int_arr_d[i]) {
                continue;
            }
            return i;
        }
        return 0;
    }

    private void paintOverheadNameAndRank(Graphics g, int cx, int nameY, int rankY, String name, short clanId, int rankIdx, FontRenderer font) {
        if (name == null) {
            name = "";
        }
        // Hang tren: [Icon Clan] Ten nhan vat
        Image clanImg = this.getOrRequestClanIcon(clanId);
        int clanW = (clanImg != null) ? (clanImg.getWidth() + 3) : 0;
        int nameW = font.a(name);
        int totalW = clanW + nameW;
        int x = cx - totalW / 2;

        if (clanImg != null) {
            int cy = nameY + (13 - clanImg.getHeight()) / 2;
            g.drawImage(clanImg, x, cy, 20);
            x += clanW;
        }
        font.a(g, name, x, nameY, 0);

        // Hang duoi ten, tren dinh dau: Icon Quan Ham
        BoardScreen.a(g, rankIdx, cx, rankY, 17);
    }

    private void paintChatBubbles(Graphics g) {
        long now = System.currentTimeMillis();
        if (this.myChatText != null && this.myChatText.length() > 0 && now < this.myChatExpireAt) {
            this.drawSpeechBubble(g, this.myX, this.myY - 64, this.myChatText);
        }
        synchronized (this.playersLock) {
            for (int i = 0; i < this.remotePlayers.size(); ++i) {
                TownPlayer rp = (TownPlayer)this.remotePlayers.elementAt(i);
                if (rp.hasActiveChat(now)) {
                    this.drawSpeechBubble(g, rp.x, rp.y - 64, rp.chatText);
                }
            }
        }
    }

    private void drawSpeechBubble(Graphics g, int cx, int bottomY, String text) {
        String[] lines = FontRenderer.a.a(text, 110);
        int maxW = 28;
        for (int i = 0; i < lines.length; ++i) {
            int w = FontRenderer.a.a(lines[i]);
            if (w > maxW) maxW = w;
        }
        int bw = maxW + 10;
        int lineH = 13;
        int bh = lines.length * lineH + 6;
        int bx = cx - bw / 2;
        int by = bottomY - bh - 5;

        g.setColor(0xFFFFFF);
        g.fillRect(bx, by, bw, bh);
        g.setColor(0x263238);
        g.drawRect(bx, by, bw, bh);
        // Duoi bong bong
        drawDownArrow(g, cx, by + bh, 4, 0xFFFFFF);
        g.setColor(0x263238);
        g.drawLine(cx - 4, by + bh, cx, by + bh + 4);
        g.drawLine(cx + 4, by + bh, cx, by + bh + 4);

        int ty = by + 3;
        for (int i = 0; i < lines.length; ++i) {
            FontRenderer.a.a(g, lines[i], cx, ty, 2);
            ty += lineH;
        }
    }

    private void paintTopHud(Graphics g, int sw) {
        int hudY = 4 + GameCanvas.iosHudShift();
        PlayerAccountInfo info = TerrainMidlet.myInfo;

        // 1. Ten + Xu Luong + Xu Luong Khoa + Khu ben goc tren trai
        if (info != null) {
            String title = info.var_java_lang_String_a + " (Lv." + info.var_int_b + ")";
            FontRenderer.e.a(g, title, 6, hudY, 0);
            String money = "Xu: " + DataUtils.a(info.var_long_c) + " - L\u01b0\u1ee3ng: " + DataUtils.a(info.e);
            FontRenderer.b.a(g, money, 6, hudY + 13, 0);
            String lockedMoney = "Kh\u00f3a: " + DataUtils.a(info.xuKhoa) + " xu - " + DataUtils.a(info.luongKhoa) + " l\u01b0\u1ee3ng";
            FontRenderer.c.a(g, lockedMoney, 6, hudY + 26, 0);
        }

        // 2. Hien thi Khu ngay ben duoi xu luong (cham de doi khu)
        int onlineCount;
        synchronized (this.playersLock) {
            onlineCount = this.remotePlayers.size() + 1;
        }
        String zoneLabel = this.currentMapName + " - Khu " + (this.currentZoneId + 1) + " (" + onlineCount + ")";
        this.btnZoneX = 6;
        this.btnZoneY = hudY + 40;
        this.btnZoneW = FontRenderer.e.a(zoneLabel) + 8;
        this.btnZoneH = 16;
        FontRenderer.e.a(g, zoneLabel, this.btnZoneX, this.btnZoneY, 0);

        // Thong bao len cap diem neu co
        if (info != null && info.var_short_a != 0) {
            BaseScreen.b(g);
        }
    }

    private void paintBottomBar(Graphics g, int sw, int sh) {
        BaseScreen.c(g);
        int pad = GameCanvas.var_boolean_d ? 12 : 3;
        if (GameCanvas.var_game_GameHelper21_a == null && !GameCanvas.var_game_GameHelper10_a.var_boolean_a) {
            FontRenderer.a.a(g, "Menu", 5, sh - FontRenderer.a.a() - pad, 0);
            String centerLabel = "";
            if (this.nearestNpc != null) {
                centerLabel = (this.nearestNpc.roleTag != null && this.nearestNpc.roleTag.length() > 0)
                    ? this.nearestNpc.roleTag : "Giao dịch";
            } else if (this.nearestPlayer != null) {
                centerLabel = "Tương tác";
            }
            if (centerLabel.length() > 0) {
                FontRenderer.a.a(g, centerLabel, sw / 2, sh - BaseScreen.var_int_r / 2 - 8, 2);
            }
            String rightLabel;
            if (this.nearestNpc != null && this.nearestNpc.name != null && this.nearestNpc.name.length() > 0) {
                rightLabel = this.nearestNpc.name;
            } else if (this.nearestPlayer != null && this.nearestPlayer.username != null && this.nearestPlayer.username.length() > 0) {
                rightLabel = this.nearestPlayer.username;
            } else {
                rightLabel = (sw >= 320) ? "Chuyển mục tiêu" : "Đổi mục tiêu";
            }
            int maxRightW = sw / 2 - 36;
            if (maxRightW > 30 && FontRenderer.a.a(rightLabel) > maxRightW) {
                while (rightLabel.length() > 1 && FontRenderer.a.a(rightLabel + "..") > maxRightW) {
                    rightLabel = rightLabel.substring(0, rightLabel.length() - 1);
                }
                rightLabel = rightLabel + "..";
            }
            FontRenderer.a.a(g, rightLabel, sw - 5, sh - FontRenderer.a.a() - pad, 1);
        }
    }

    // ------------------------------------------------------------------
    // Cac Menu Tuong Tac (NPC / Nguoi choi / Chuyen khu / Chat / Menu chinh)
    // ------------------------------------------------------------------

    public void openNpcMenu(final MenuScreen menu, final TownNpc npc) {
        if (npc == null) {
            return;
        }
        TownNpc.MenuItem[] items = npc.menuItems;
        if (items == null || items.length == 0) {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendTownNpcAction((short)npc.id, (short)-1, "open", "");
            return;
        }
        if (isUnifiedShopNpc(items)) {
            UnifiedShopScreen.open(menu, UnifiedShopScreen.TAB_ITEM);
            return;
        }
        Vector cmds = buildMenuCommands(menu, npc.id, items);
        if (cmds.size() > 0) {
            GameCanvas.var_game_GameHelper10_a.a(cmds, 2);
        }
    }

    private static boolean isUnifiedShopNpc(TownNpc.MenuItem[] items) {
        boolean hasFight = false;
        boolean hasEquip = false;
        for (int i = 0; i < items.length; ++i) {
            if (items[i] == null || items[i].action == null) continue;
            if ("shop_fight_items".equals(items[i].action)) hasFight = true;
            if ("shop_equip".equals(items[i].action)) hasEquip = true;
        }
        return hasFight && hasEquip;
    }

    private Vector buildMenuCommands(final MenuScreen menu, final int npcId, final TownNpc.MenuItem[] items) {
        Vector cmds = new Vector();
        if (items == null) {
            return cmds;
        }
        for (int i = 0; i < items.length; ++i) {
            final TownNpc.MenuItem item = items[i];
            if (item == null || item.label == null || item.label.length() == 0) {
                continue;
            }
            final int menuIdx = i;
            cmds.addElement(new GameCommand(item.label, new IActionListener() {
                public void a() {
                    executeMenuAction(menu, npcId, menuIdx, item);
                }
            }));
        }
        return cmds;
    }

    private void executeMenuAction(MenuScreen menu, int npcId, int menuIndex, TownNpc.MenuItem item) {
        if (item == null) {
            return;
        }
        String action = item.action != null ? item.action : "";
        String param = item.param != null ? item.param : "";
        if ("training".equals(action)) {
            if (menu != null) menu.actionTraining();
        } else if ("mission".equals(action)) {
            if (menu != null) menu.actionMission();
        } else if ("room_list".equals(action)) {
            if (menu != null) menu.actionRoomList();
        } else if ("quick_play_menu".equals(action)) {
            if (menu != null) openQuickPlayMenu(menu);
        } else if ("quick_play".equals(action)) {
            if (menu != null) menu.actionQuickPlay((byte)parseIntSafe(param, -1));
        } else if ("choose_character".equals(action)) {
            if (menu != null) menu.actionChooseCharacter();
        } else if ("equipment".equals(action)) {
            if (menu != null) menu.actionEquipment();
        } else if ("pet_system".equals(action)) {
            PetScreen.requestOpen(menu);
        } else if ("upgrade_stats".equals(action)) {
            if (menu != null) menu.actionUpgradeStats();
        } else if ("self_profile".equals(action)) {
            if (menu != null) menu.actionSelfProfile();
        } else if ("shop_fight_items".equals(action)) {
            UnifiedShopScreen.open(menu, UnifiedShopScreen.TAB_ITEM);
        } else if ("shop_equip".equals(action)) {
            UnifiedShopScreen.open(menu, UnifiedShopScreen.TAB_EQUIP);
        } else if ("shop_special".equals(action)) {
            UnifiedShopScreen.open(menu, UnifiedShopScreen.TAB_GEM);
        } else if ("shop_clan".equals(action) || "formula".equals(action)) {
            UnifiedShopScreen.open(menu, UnifiedShopScreen.TAB_CLAN);
        } else if ("lucky_draw".equals(action)) {
            if (menu != null) menu.actionLuckyDraw();
        } else if ("lucky_wheel".equals(action)) {
            if (menu != null) menu.actionLuckyWheel();
        } else if ("tai_xiu".equals(action)) {
            if (menu != null) menu.actionTaiXiu();
        } else if ("phom".equals(action)) {
            if (menu != null) menu.actionPhom();
        } else if ("my_clan".equals(action)) {
            if (menu != null) menu.actionMyClan();
        } else if ("top_clan".equals(action)) {
            if (menu != null) menu.actionTopClan();
        } else if ("ranking_menu".equals(action)) {
            if (menu != null) openRankingMenu(menu);
        } else if ("ranking".equals(action)) {
            if (menu != null) menu.actionRanking((byte)parseIntSafe(param, 0));
        } else if ("friends".equals(action)) {
            if (menu != null) menu.actionFriends();
        } else if ("messages".equals(action)) {
            if (menu != null) menu.actionMessages();
        } else if ("gift_topup".equals(action)) {
            if (menu != null) menu.actionGiftAndTopup();
        } else if ("settings".equals(action)) {
            if (menu != null) menu.actionSettings();
        } else if ("change_password".equals(action)) {
            if (menu != null) menu.actionChangePassword();
        } else if ("switch_zone".equals(action)) {
            openZoneSwitchMenu();
        } else if ("chat".equals(action)) {
            openChatInput();
        } else if ("world_chat".equals(action)) {
            WorldChatScreen.open(menu);
        } else if ("logout".equals(action)) {
            if (menu != null) menu.actionLogout();
        } else if ("arena_challenge".equals(action)) {
            ArenaDuelHandler.openChallengeDialog();
        } else if ("arena_watch".equals(action)) {
            ArenaDuelHandler.requestMatchList();
        } else if ("flip_card".equals(action)) {
            FlipCardScreen.requestOpen();
        } else if ("blacksmith_upgrade".equals(action)) {
            BlacksmithScreen.openUpgrade(menu);
        } else if ("blacksmith_punch".equals(action)) {
            BlacksmithScreen.openPunch(menu);
        } else if ("blacksmith_transfer".equals(action)) {
            BlacksmithScreen.openTransfer(menu);
        } else if ("blacksmith_refine".equals(action)) {
            BlacksmithScreen.openRefine(menu);
        } else if ("blacksmith_convert".equals(action)) {
            EquipConvertScreen.openFromBlacksmith(menu);
        } else if ("blacksmith_convert_pet".equals(action)) {
            PetConvertScreen.openFromBlacksmith(menu);
        } else if ("blacksmith_craft".equals(action)) {
            FormulaCraftScreen.openFromBlacksmith(menu);
        } else if ("battle_pass".equals(action) || "phuc_loi".equals(action)) {
            ServerUiScreen.requestOpen(menu, "battle_pass");
        } else if ("notice".equals(action)) {
            if (param.length() > 0) {
                GameCanvas.void_a(param);
            }
        } else {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendTownNpcAction((short)npcId, (short)menuIndex, action, param);
        }
    }

    private static int parseIntSafe(String s, int def) {
        if (s == null || s.length() == 0) {
            return def;
        }
        try {
            return Integer.parseInt(s.trim());
        } catch (Throwable t) {
            return def;
        }
    }

    private void openQuickPlayMenu(final MenuScreen menu) {
        String[] modes = MenuScreen.var_java_lang_String_arr_arr_a[6];
        if (modes == null || modes.length == 0) {
            modes = new String[]{"Ngẫu nhiên", "Khu vực trống", "1 vs 1", "2 vs 2", "3 vs 3", "4 vs 4", "Đấu trùm"};
        }
        Vector cmds = new Vector();
        for (int i = 0; i < modes.length; ++i) {
            final byte modeParam = (byte)(i - 1);
            cmds.addElement(new GameCommand(toSentenceCase(modes[i]), new IActionListener() {
                public void a() {
                    menu.actionQuickPlay(modeParam);
                }
            }));
        }
        GameCanvas.var_game_GameHelper10_a.a(cmds, 2);
    }

    private void openRankingMenu(final MenuScreen menu) {
        String[] boards = MenuScreen.var_java_lang_String_arr_arr_a[7];
        if (boards == null || boards.length == 0) {
            GameCanvas.void_a("Chưa có dữ liệu bảng xếp hạng.");
            return;
        }
        Vector cmds = new Vector();
        for (int i = 0; i < boards.length; ++i) {
            final byte boardIdx = (byte)i;
            cmds.addElement(new GameCommand(toSentenceCase(boards[i]), new IActionListener() {
                public void a() {
                    menu.actionRanking(boardIdx);
                }
            }));
        }
        GameCanvas.var_game_GameHelper10_a.a(cmds, 2);
    }

    private void openPlayerMenu(final MenuScreen menu, final TownPlayer target) {
        if (target == null) {
            return;
        }
        Vector cmds = new Vector();
        cmds.addElement(new GameCommand("Xem thông tin: " + target.username, new IActionListener() {
            public void a() {
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendInspectPlayerEquip(target.userId);
                GameCanvas.void_a(StringUtils.ds());
            }
        }));
        cmds.addElement(new GameCommand("Giao d\u1ecbch", new IActionListener() {
            public void a() {
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeInvite(target.userId);
            }
        }));
        cmds.addElement(new GameCommand("Kết bạn", new IActionListener() {
            public void a() {
                ConnectionWatchdog.game_ConnectionWatchdog_a().d(target.userId);
                GameCanvas.b(StringUtils.ds());
            }
        }));
        cmds.addElement(new GameCommand("Nhắn tin riêng", new IActionListener() {
            public void a() {
                GameCanvas.var_game_InputScreen_a.a("Nhắn cho " + target.username + ":", new IActionListener() {
                    public void a() {
                        String txt = GameCanvas.var_game_InputScreen_a.a.java_lang_String_a();
                        GameCanvas.d();
                        if (txt != null && txt.trim().length() > 0) {
                            ConnectionWatchdog.game_ConnectionWatchdog_a().a(target.userId, txt.trim());
                        }
                    }
                }, new IActionListener() {
                    public void a() {
                        GameCanvas.d();
                    }
                }, 0);
                GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_InputScreen_a;
            }
        }));
        GameCanvas.var_game_GameHelper10_a.a(cmds, 2);
    }

    private void openZoneSwitchMenu() {
        Vector cmds = new Vector();
        for (int i = 0; i < this.totalZones; ++i) {
            final byte zoneIdx = (byte)i;
            String label = "Khu sảnh " + (i + 1) + (i == this.currentZoneId ? " (đang ở)" : "");
            cmds.addElement(new GameCommand(label, new IActionListener() {
                public void a() {
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendTownSwitchZone(zoneIdx);
                }
            }));
        }
        GameCanvas.var_game_GameHelper10_a.a(cmds, 2);
    }

    private void openTownMainMenu(final MenuScreen menu) {
        TownNpc.MenuItem[] items = this.mainMenuItems;
        Vector cmds = buildMenuCommands(menu, -1, items);
        if (cmds.size() == 0) {
            // Fallback an toan khi chua kip nhan goi tin menu tu server
            cmds.addElement(new GameCommand("Đăng xuất", new IActionListener() {
                public void a() {
                    if (menu != null) {
                        menu.actionLogout();
                    }
                }
            }));
        }
        GameCanvas.var_game_GameHelper10_a.a(cmds, 0);
    }

    private static final String VI_UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ\u00c1\u00c0\u1ea2\u00c3\u1ea0\u0102\u1eae\u1eb0\u1eb2\u1eb4\u1eb6\u00c2\u1ea4\u1ea6\u1ea8\u1eaa\u1eac\u00c9\u00c8\u1eba\u1ebc\u1eb8\u00ca\u1ebe\u1ec0\u1ec2\u1ec4\u1ec6\u00cd\u00cc\u1ec8\u0128\u1eca\u00d3\u00d2\u1ece\u00d5\u1ecc\u00d4\u1ed0\u1ed2\u1ed4\u1ed6\u1ed8\u01a0\u1eda\u1edc\u1ede\u1ee0\u1ee2\u00da\u00d9\u1ee6\u0168\u1ee4\u01af\u1ee8\u1eea\u1eec\u1eee\u1ef0\u00dd\u1ef2\u1ef6\u1ef8\u1ef4\u0110";
    private static final String VI_LOWER = "abcdefghijklmnopqrstuvwxyz\u00e1\u00e0\u1ea3\u00e3\u1ea1\u0103\u1eaf\u1eb1\u1eb3\u1eb5\u1eb7\u00e2\u1ea5\u1ea7\u1ea9\u1eab\u1ead\u00e9\u00e8\u1ebb\u1ebd\u1eb9\u00ea\u1ebf\u1ec1\u1ec3\u1ec5\u1ec7\u00ed\u00ec\u1ec9\u0129\u1ecb\u00f3\u00f2\u1ecf\u00f5\u1ecd\u00f4\u1ed1\u1ed3\u1ed5\u1ed7\u1ed9\u01a1\u1edb\u1edd\u1edf\u1ee1\u1ee3\u00fa\u00f9\u1ee7\u0169\u1ee5\u01b0\u1ee9\u1eeb\u1eed\u1eef\u1ef1\u00fd\u1ef3\u1ef7\u1ef9\u1ef5\u0111";

    private static String toSentenceCase(String src) {
        if (src == null) {
            return "";
        }
        String s = src.trim();
        if (s.length() == 0) {
            return "";
        }
        StringBuffer sb = new StringBuffer(s.length());
        boolean firstLetter = true;
        for (int i = 0; i < s.length(); ++i) {
            char ch = s.charAt(i);
            int uIdx = VI_UPPER.indexOf(ch);
            int lIdx = VI_LOWER.indexOf(ch);
            if (uIdx >= 0 || lIdx >= 0) {
                int idx = (uIdx >= 0) ? uIdx : lIdx;
                if (firstLetter) {
                    // FontRenderer.a chi co chu hoa khong dau A-Z va Đ (index <= 25 hoac cuoi cung)
                    if (idx <= 25 || idx == VI_UPPER.length() - 1) {
                        sb.append(VI_UPPER.charAt(idx));
                    } else {
                        sb.append(VI_LOWER.charAt(idx));
                    }
                    firstLetter = false;
                } else {
                    sb.append(VI_LOWER.charAt(idx));
                }
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    public void openChatInput() {
        GameCanvas.var_game_InputScreen_a.a("Nhập nội dung chat sảnh:", new IActionListener() {
            public void a() {
                String txt = GameCanvas.var_game_InputScreen_a.a.java_lang_String_a();
                GameCanvas.d();
                if (txt != null && txt.trim().length() > 0) {
                    String clean = txt.trim();
                    if (clean.length() > 120) {
                        clean = clean.substring(0, 120);
                    }
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendTownChat(clean);
                }
            }
        }, new IActionListener() {
            public void a() {
                GameCanvas.d();
            }
        }, 0);
        GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_InputScreen_a;
    }

    private static boolean hit(int px, int py, int x, int y, int w, int h) {
        return px >= x && px <= x + w && py >= y && py <= y + h;
    }

    private static int clamp(int val, int min, int max) {
        if (val < min) return min;
        if (val > max) return max;
        return val;
    }
}
