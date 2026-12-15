package tab.tab2;

/**
 * Thong tin mot nguoi choi hien dien trong ban do sanh chung (Town Map).
 */
public final class TownPlayer {
    public int userId;
    public String username = "";
    public byte charId;
    public int level = 1;
    public short clanId;
    public short[] equips = new short[]{-1, -1, -1, -1, -1};
    public EquipSlotSet equipSlotSet;
    public byte auraTier;
    public byte auraLevel;

    // Vi tri hien thi (noi suy muot) va vi tri dich tu server
    public int x;
    public int y;
    public int targetX;
    public int targetY;
    public int dir; // 0 = trai, 2 = phai
    public boolean moving;
    public int animTick;

    // Toa do Pet di theo muot phia sau nhan vat trong sanh chung
    public int petX;
    public int petY;
    public boolean petInited;

    // Bong bong chat tren dau
    public String chatText;
    public long chatExpireAt;

    public void rebuildEquipSet() {
        try {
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

    public void syncAura() {
        if (this.auraTier > 0) {
            AuraData.put(this.userId, this.charId, this.auraTier, this.auraLevel);
        } else {
            AuraData.put(this.userId, this.charId, (byte)0, (byte)0);
        }
    }

    public void updateInterpolation() {
        int dx = this.targetX - this.x;
        int dy = this.targetY - this.y;
        int distSq = dx * dx + dy * dy;
        if (distSq > 22500) {
            // Qua xa (>150px) thi dich chuyen thang
            this.x = this.targetX;
            this.y = this.targetY;
            this.moving = false;
            return;
        }
        if (dx != 0 || dy != 0) {
            int speed = 4;
            if (Math.abs(dx) <= speed) {
                this.x = this.targetX;
            } else {
                this.x += dx > 0 ? speed : -speed;
            }
            if (Math.abs(dy) <= speed) {
                this.y = this.targetY;
            } else {
                this.y += dy > 0 ? speed : -speed;
            }
            if (dx > 0) {
                this.dir = 2;
            } else if (dx < 0) {
                this.dir = 0;
            }
            this.moving = true;
            ++this.animTick;
        } else {
            this.moving = false;
            ++this.animTick;
        }
        int ptX = PetSprite.followTargetX(this.x, this.dir, 22);
        int ptY = this.y + 2;
        if (!this.petInited) {
            this.petX = ptX;
            this.petY = ptY;
            this.petInited = true;
        } else {
            this.petX = PetSprite.stepFollow(this.petX, ptX, 140);
            this.petY = PetSprite.stepFollow(this.petY, ptY, 140);
        }
    }

    public int getDrawFrame() {
        if (this.moving) {
            return (this.animTick / 3) % 2 == 0 ? 4 : 5;
        }
        return 0;
    }

    public void setChat(String text) {
        this.chatText = text;
        this.chatExpireAt = System.currentTimeMillis() + 5500L;
    }

    public boolean hasActiveChat(long now) {
        return this.chatText != null && this.chatText.length() > 0 && now < this.chatExpireAt;
    }
}
