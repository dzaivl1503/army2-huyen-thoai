/*
 * Decompiled with CFR 0.152.
 */
package tab.tab2;


final class ActionListener257
implements IActionListener {
    ActionListener257() {
    }

    public final void a() {
        if (ArenaDuelHandler.isSpectating) {
            ArenaDuelHandler.exitSpectate(true);
            return;
        }
        if (BattleScreen.var_boolean_f) {
            ConnectionWatchdog.game_ConnectionWatchdog_a().d((byte)1);
            BattleScreen.var_boolean_f = false;
            return;
        }
        if (BattleScreen.var_byte_b >= 0 && BattleManager.var_game_PlayerEntity_arr_a != null
                && BattleScreen.var_byte_b < BattleManager.var_game_PlayerEntity_arr_a.length
                && BattleManager.var_game_PlayerEntity_arr_a[BattleScreen.var_byte_b] != null
                && BattleManager.var_game_PlayerEntity_arr_a[BattleScreen.var_byte_b].var_byte_f == 5) {
            GameCanvas.b(StringUtils.ba(), new ActionListener163());
            return;
        }
        GameCanvas.b(StringUtils.aZ(), new ActionListener121());
    }
}

