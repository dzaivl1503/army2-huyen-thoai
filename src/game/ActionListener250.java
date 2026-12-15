/*
 * Decompiled with CFR 0.152.
 */
package game;

import game.ActionListener295;
import game.GameCanvas;
import game.GameCommand;
import game.IActionListener;
import game.InventoryScreen;
import game.StringUtils;
import java.util.Vector;

final class ActionListener250
implements IActionListener {
    final InventoryScreen a;

    ActionListener250(InventoryScreen inventoryScreen) {
        this.a = inventoryScreen;
    }

    public final void a() {
        Vector<GameCommand> vector = new Vector<GameCommand>();
        vector.addElement(this.a.var_game_GameCommand_a);
        vector.addElement(new GameCommand(StringUtils.ax(), new ActionListener295(this)));
        GameCanvas.var_game_GameHelper10_a.a(vector, 0);
    }
}

