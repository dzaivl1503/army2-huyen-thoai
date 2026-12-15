package game;

import game.ConnectionWatchdog;
import game.GameCanvas;
import game.IActionListener;

final class ActionListener352
implements IActionListener {
    public final void a() {
        if (GameCanvas.var_game_InputScreen_a == null) {
            return;
        }
        String pin = GameCanvas.var_game_InputScreen_a.a.java_lang_String_a();
        if (pin == null || pin.length() == 0) {
            return;
        }
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendSellPin(pin.trim());
        GameCanvas.d();
    }
}
