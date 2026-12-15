package game;

import game.ConnectionWatchdog;
import game.GameCanvas;
import game.IActionListener;

final class ActionListener351
implements IActionListener {
    public final void a() {
        if (GameCanvas.var_game_InputScreen_a == null) {
            return;
        }
        String name = GameCanvas.var_game_InputScreen_a.a.java_lang_String_a();
        if (name == null || name.length() == 0) {
            return;
        }
        ConnectionWatchdog.game_ConnectionWatchdog_a().setIngameName(name.trim());
        GameCanvas.d();
    }
}
