/*
 * Decompiled with CFR 0.152.
 */
package game;

import game.ActionListener281;
import game.ActionListener282;
import game.GameCanvas;
import game.IActionListener;

final class ActionListener280
implements IActionListener {
    ActionListener280() {
    }

    public final void a() {
        if (GameCanvas.serverSpeedLocked) {
            GameCanvas.void_a("T\u1ed1c \u0111\u1ed9 game (" + GameCanvas.serverSpeedLevel + ") \u0111ang \u0111\u1ed3ng b\u1ed9 t\u1eeb Server!");
            return;
        }
        GameCanvas.var_game_GameHelper49_a.a("T\u1ed1c \u0111\u1ed9 game (1-15)", GameCanvas.l + 1, new ActionListener282(), new ActionListener281());
        GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_GameHelper49_a;
    }
}

