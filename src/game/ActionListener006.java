/*
 * Decompiled with CFR 0.152.
 */
package game;

import game.BoardScreen;
import game.GameCanvas;
import game.GameCommand;
import game.GameHelper33;
import game.IActionListener;
import java.util.Vector;

final class ActionListener006
implements IActionListener {
    private GameHelper33 l11IIlII;

    ActionListener006(GameHelper33 gameHelper33) {
        this.l11IIlII = gameHelper33;
    }

    public final void a() {
        Vector<GameCommand> vector = new Vector<GameCommand>();
        boolean hasValidSelected = this.l11IIlII.var_java_util_Vector_a != null
                && this.l11IIlII.var_int_a >= 0
                && this.l11IIlII.var_int_a < this.l11IIlII.var_java_util_Vector_a.size()
                && ((PlayerAccountInfo)this.l11IIlII.var_java_util_Vector_a.elementAt(this.l11IIlII.var_int_a)).var_int_a > 0;
        if (this.l11IIlII.var_int_c == 2) {
            if (hasValidSelected) {
                vector.addElement(this.l11IIlII.inspectCmd);
                if (this.l11IIlII.b == BoardScreen.var_game_BoardScreen_a) {
                    vector.addElement(this.l11IIlII.e);
                }
                vector.addElement(this.l11IIlII.var_game_GameCommand_b);
            }
            vector.addElement(this.l11IIlII.var_game_GameCommand_a);
        } else {
            if (hasValidSelected) {
                vector.addElement(this.l11IIlII.inspectCmd);
            }
            vector.addElement(this.l11IIlII.var_game_GameCommand_c);
            vector.addElement(this.l11IIlII.d);
        }
        GameCanvas.var_game_GameHelper10_a.a(vector, 0);
    }
}

