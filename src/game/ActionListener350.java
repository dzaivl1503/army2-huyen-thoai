package game;

import game.AuraData;
import game.ConnectionWatchdog;
import game.IActionListener;
import game.TerrainMidlet;

final class ActionListener350
implements IActionListener {
    public final void a() {
        if (TerrainMidlet.myInfo == null) {
            return;
        }
        AuraData.Info info = AuraData.lookup(TerrainMidlet.myInfo.var_int_a, TerrainMidlet.myInfo.var_byte_a);
        if (info == null || info.tier <= 0) {
            return;
        }
        int next = info.level + 1;
        if (next > 8) {
            next = 0;
        }
        ConnectionWatchdog.game_ConnectionWatchdog_a().changeAuraColor((byte)(next + 1));
    }
}
