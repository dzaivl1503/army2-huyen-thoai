package tab.tab2;

final class ActionListenerHideDisguise
implements IActionListener {
    private final EquipScreen a;

    ActionListenerHideDisguise(EquipScreen equipScreen) {
        this.a = equipScreen;
    }

    public final void a() {
        TerrainMidlet.hideDisguise = !TerrainMidlet.hideDisguise;
        try {
            DataUtils.a("hideDisguise", TerrainMidlet.hideDisguise ? 1 : 0);
        }
        catch (Throwable ignored) {
        }
        if (TerrainMidlet.myInfo != null && EquipSlotSet.var_java_util_Vector_a != null) {
            TerrainMidlet.myInfo.b();
            int cid = TerrainMidlet.myInfo.var_byte_a;
            if (TerrainMidlet.isVip != null && cid >= 0 && cid < TerrainMidlet.isVip.length && TerrainMidlet.isVip[cid]) {
                TerrainMidlet.myInfo.c();
            }
        }
        if (ConnectionWatchdog.game_ConnectionWatchdog_a() != null) {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendHideDisguise(TerrainMidlet.hideDisguise);
        }
        if (this.a != null) {
            this.a.k();
        }
    }
}
