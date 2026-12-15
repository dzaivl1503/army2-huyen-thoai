package tab.tab5;

/**
 * Dai dien cho mot NPC chuc nang dung trong ban do sanh chung (Town Map).
 * Danh sach NPC, vi tri, hinh anh va menu duoc dong bo dong tu server.
 */
public final class TownNpc {
    public static final class Portal {
        public int id;
        public String label;
        public int x;
        public int y;
        public int dir; // 0 = trai (<-), 1 = phai (->)
        public int targetMapId;

        public Portal(int id, String label, int x, int y, int dir, int targetMapId) {
            this.id = id;
            this.label = label != null ? label : "Vào";
            this.x = x;
            this.y = y;
            this.dir = dir;
            this.targetMapId = targetMapId;
        }
    }

    public static final class MenuItem {
        public String label;
        public String action;
        public String param;

        public MenuItem(String label, String action, String param) {
            this.label = label != null ? label : "";
            this.action = action != null ? action : "";
            this.param = param != null ? param : "";
        }
    }

    public int id;
    public String name;
    public String roleTag;
    public String hint;
    public int x;
    public int y;
    public int dir;
    public int spriteId;
    public byte charId;
    public MenuItem[] menuItems;
    public EquipSlotSet equipSlotSet;
    private boolean equipTried;

    public TownNpc(int id, String name, String roleTag, String hint,
                   int x, int y, int dir, int spriteId, byte charId, MenuItem[] menuItems) {
        this.id = id;
        this.name = name != null ? name : "";
        this.roleTag = roleTag != null ? roleTag : "Giao dịch";
        this.hint = hint != null ? hint : "";
        this.x = x;
        this.y = y;
        this.dir = dir;
        this.spriteId = spriteId;
        this.charId = charId;
        this.menuItems = menuItems != null ? menuItems : new MenuItem[0];
    }

    public void ensureDefaultEquip() {
        if (this.equipTried) {
            return;
        }
        if (EquipSlotSet.var_java_util_Vector_a == null || EquipSlotSet.var_java_util_Vector_a.size() == 0) {
            return;
        }
        this.equipTried = true;
        try {
            short[][] arr = new short[][]{
                {this.charId, 0, 0},
                {this.charId, 1, 0},
                {this.charId, 2, 0},
                {this.charId, 3, 0},
                {this.charId, 4, 0}
            };
            EquipSlotSet set = new EquipSlotSet(arr);
            if (set.var_game_ItemTemplate_arr_a != null && set.var_game_ItemTemplate_arr_a[0] != null) {
                this.equipSlotSet = set;
            }
        } catch (Throwable t) {
            this.equipSlotSet = null;
        }
    }

    public int getIdleFrame(int tick) {
        // Nhip tho/nhun nhe nhang de NPC song dong
        return ((tick + this.id * 7) % 40) < 34 ? 0 : 1;
    }
}
