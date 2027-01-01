/*
 * Decompiled with CFR 0.152.
 */
package game;

import game.DataUtils;
import game.GameCanvas;
import game.ModAutoForm;
import game.SettingChoiceItem;

final class SettingSpeedItem
extends SettingChoiceItem {
    SettingSpeedItem(ModAutoForm modAutoForm, String string, int n, int n2) {
        super(string, n, n2);
    }

    public final void a() {
        if (GameCanvas.serverSpeedLocked) {
            this.a = GameCanvas.serverSpeedLevel - 1;
            GameCanvas.l = this.a;
            GameCanvas.a();
            return;
        }
        GameCanvas.l = this.a;
        GameCanvas.a();
        DataUtils.a("speed", this.a);
    }
}

