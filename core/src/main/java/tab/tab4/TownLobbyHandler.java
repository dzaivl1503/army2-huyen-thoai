package tab.tab4;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.Vector;

/**
 * Bo xu ly goi tin Ban Do Sanh Chung kieu Army 3 (CMD = -87).
 */
public final class TownLobbyHandler {
    public static final int CMD_TOWN = -87;
    public static final int MAGIC = 21591; // 0x5457 "TW"
    public static final int VERSION = 1;

    public static final int C2S_ENTER = 0;
    public static final int C2S_MOVE = 1;
    public static final int C2S_CHAT = 2;
    public static final int C2S_LEAVE = 3;
    public static final int C2S_SWITCH_ZONE = 4;
    public static final int C2S_REQ_ASSETS = 5;
    public static final int C2S_NPC_ACTION = 6;
    public static final int C2S_CHANGE_MAP = 7;

    public static final int S2C_FULL_SYNC = 0;
    public static final int S2C_PLAYER_JOIN = 1;
    public static final int S2C_PLAYER_MOVE = 2;
    public static final int S2C_PLAYER_LEAVE = 3;
    public static final int S2C_PLAYER_CHAT = 4;
    public static final int S2C_PLAYER_UPDATE = 5;
    public static final int S2C_TOWN_CONFIG = 6;
    public static final int S2C_TOWN_ASSET = 7;
    public static final int S2C_TOWN_NPCS = 8;
    public static final int S2C_NPC_MENU = 9;

    private TownLobbyHandler() {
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
            TownMapView view = TownMapView.getInstance();
            if (view == null) {
                return;
            }
            switch (sub) {
                case S2C_FULL_SYNC: {
                    int zoneId = in.readUnsignedByte();
                    int totalZones = in.readUnsignedByte();
                    int spawnX = in.readShort();
                    int spawnY = in.readShort();
                    int count = in.readUnsignedShort();
                    Vector list = new Vector();
                    for (int i = 0; i < count; ++i) {
                        list.addElement(readPlayer(in));
                    }
                    view.onFullSync(zoneId, totalZones, spawnX, spawnY, list);
                    return;
                }
                case S2C_PLAYER_JOIN: {
                    TownPlayer p = readPlayer(in);
                    view.onPlayerJoin(p);
                    return;
                }
                case S2C_PLAYER_MOVE: {
                    int userId = in.readInt();
                    int x = in.readShort();
                    int y = in.readShort();
                    int dir = in.readByte();
                    boolean moving = in.readByte() != 0;
                    view.onPlayerMove(userId, x, y, dir, moving);
                    return;
                }
                case S2C_PLAYER_LEAVE: {
                    int userId = in.readInt();
                    view.onPlayerLeave(userId);
                    return;
                }
                case S2C_PLAYER_CHAT: {
                    int userId = in.readInt();
                    String text = in.readUTF();
                    view.onPlayerChat(userId, text);
                    return;
                }
                case S2C_PLAYER_UPDATE: {
                    TownPlayer p = readPlayer(in);
                    view.onPlayerUpdate(p);
                    return;
                }
                case S2C_TOWN_CONFIG: {
                    int packHash = in.readInt();
                    boolean rainEnabled = in.readByte() != 0;
                    int rainDensity = in.readUnsignedByte();
                    int assetCount = in.readUnsignedByte();
                    view.onTownConfig(packHash, rainEnabled, rainDensity, assetCount);
                    return;
                }
                case S2C_TOWN_ASSET: {
                    int assetId = in.readUnsignedByte();
                    int nonce = in.readInt();
                    int len = in.readInt();
                    if (len > 0 && len <= 262144) {
                        byte[] buf = new byte[len];
                        in.readFully(buf);
                        view.onTownAssetReceived(assetId, nonce, buf);
                    }
                    return;
                }
                case S2C_TOWN_NPCS: {
                    int mapId = in.readByte();
                    String mapName = in.readUTF();
                    int worldW = in.readShort();
                    int portalCount = in.readUnsignedShort();
                    if (portalCount > 64) {
                        return;
                    }
                    TownNpc.Portal[] portals = new TownNpc.Portal[portalCount];
                    for (int i = 0; i < portalCount; ++i) {
                        int pid = in.readByte();
                        String plabel = in.readUTF();
                        int px = in.readShort();
                        int py = in.readShort();
                        int pdir = in.readByte();
                        int targetMapId = in.readByte();
                        portals[i] = new TownNpc.Portal(pid, plabel, px, py, pdir, targetMapId);
                    }
                    int npcCount = in.readUnsignedShort();
                    if (npcCount > 256) {
                        return;
                    }
                    TownNpc[] npcs = new TownNpc[npcCount];
                    for (int i = 0; i < npcCount; ++i) {
                        int id = in.readShort();
                        String name = in.readUTF();
                        String roleTag = in.readUTF();
                        String hint = in.readUTF();
                        int x = in.readShort();
                        int y = in.readShort();
                        int dir = in.readByte();
                        int spriteId = in.readByte();
                        byte charId = in.readByte();
                        TownNpc.MenuItem[] menuItems = readMenuItems(in);
                        npcs[i] = new TownNpc(id, name, roleTag, hint, x, y, dir, spriteId, charId, menuItems);
                    }
                    TownNpc.MenuItem[] mainMenu = readMenuItems(in);
                    view.onTownMapData(mapId, mapName, worldW, portals, npcs, mainMenu);
                    return;
                }
                case S2C_NPC_MENU: {
                    int npcId = in.readShort();
                    int align = in.readByte();
                    TownNpc.MenuItem[] items = readMenuItems(in);
                    view.onDynamicNpcMenu(npcId, align, items);
                    return;
                }
            }
        } catch (Throwable t) {
            // Bo qua goi tin loi, khong crash client
        }
    }

    private static TownPlayer readPlayer(DataInputStream in) throws IOException {
        TownPlayer p = new TownPlayer();
        p.userId = in.readInt();
        p.username = in.readUTF();
        p.charId = in.readByte();
        p.level = in.readInt();
        p.clanId = in.readShort();
        for (int i = 0; i < 5; ++i) {
            p.equips[i] = in.readShort();
        }
        p.auraTier = in.readByte();
        p.auraLevel = in.readByte();
        p.x = in.readShort();
        p.y = in.readShort();
        p.targetX = p.x;
        p.targetY = p.y;
        p.dir = in.readByte();
        p.moving = in.readByte() != 0;
        p.rebuildEquipSet();
        p.syncAura();
        return p;
    }

    private static TownNpc.MenuItem[] readMenuItems(DataInputStream in) throws IOException {
        int count = in.readUnsignedShort();
        if (count > 128) {
            throw new IOException("Too many town menu items: " + count);
        }
        TownNpc.MenuItem[] arr = new TownNpc.MenuItem[count];
        for (int i = 0; i < count; ++i) {
            String label = in.readUTF();
            String action = in.readUTF();
            String param = in.readUTF();
            arr[i] = new TownNpc.MenuItem(label, action, param);
        }
        return arr;
    }
}
