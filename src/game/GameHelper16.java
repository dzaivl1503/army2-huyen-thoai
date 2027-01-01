/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  javax.microedition.lcdui.Graphics
 */
package game;

import game.BattleManager;
import game.CharacterSelectScreen;
import game.DataUtils;
import game.GameCanvas;
import game.GameHelper34;
import game.ShopScreen;
import javax.microedition.lcdui.Graphics;

public final class GameHelper16 {
    public static byte var_byte_a;
    public static int var_int_a;
    public static int b;
    public static int c;
    public static int d;
    public static int e;
    private int lI1IIIIIl1Il;
    private int lllI11Il1;
    private int lIlllIIl;
    private ShopScreen lIl1Il11l;
    private int lIl1llll11 = 0;
    public static int f;
    public static int g;
    private int l1111IIlIll = 20;

    public GameHelper16() {
        d = 0;
        e = 0;
        var_int_a = 0;
    }

    public final void a(int n) {
        var_byte_a = 1;
        this.lIlllIIl = n;
    }

    public final void snapToPlayer(int n) {
        var_byte_a = 1;
        this.lIlllIIl = n;
        if (n >= 0 && BattleManager.var_game_PlayerEntity_arr_a != null
                && n < BattleManager.var_game_PlayerEntity_arr_a.length
                && BattleManager.var_game_PlayerEntity_arr_a[n] != null) {
            int tx = BattleManager.var_game_PlayerEntity_arr_a[n].var_int_g - GameCanvas.var_int_b / 2;
            int ty = BattleManager.var_game_PlayerEntity_arr_a[n].var_int_h - GameCanvas.var_int_c / 2 - 12;
            int maxX = GameHelper34.var_int_a - GameCanvas.var_int_b;
            int maxY = GameHelper34.var_int_b - GameCanvas.var_int_c;
            if (tx < 0) tx = 0;
            if (maxX > 0 && tx > maxX) tx = maxX;
            if (ty < -1000) ty = -1000;
            if (ty > maxY) ty = maxY;
            b = tx;
            c = ty;
            d = tx;
            e = ty;
        }
    }

    public final void a(ShopScreen shopScreen) {
        var_byte_a = (byte)2;
        this.lIl1Il11l = shopScreen;
    }

    public final void b(ShopScreen shopScreen) {
        var_byte_a = (byte)7;
        this.lIl1Il11l = shopScreen;
    }

    public final void c(ShopScreen shopScreen) {
        var_byte_a = (byte)6;
        this.lIl1Il11l = shopScreen;
    }

    public final void d(ShopScreen shopScreen) {
        var_byte_a = (byte)8;
        this.lIl1Il11l = shopScreen;
    }

    public final void a(int n, int n2) {
        var_byte_a = (byte)4;
        this.lI1IIIIIl1Il = n - GameCanvas.var_int_b / 2;
        this.lllI11Il1 = n2 - GameCanvas.var_int_c / 2;
    }

    public final void a() {
        int n;
        d = b;
        e = c;
        int n2 = 0;
        switch (var_byte_a) {
            case 0: {
                b += f;
                if (f != 0) {
                    f = 0;
                }
                c += g;
                if (g == 0) break;
                g = 0;
                break;
            }
            case 1: {
                if (this.lIlllIIl < 0 || BattleManager.var_game_PlayerEntity_arr_a == null
                        || this.lIlllIIl >= BattleManager.var_game_PlayerEntity_arr_a.length
                        || BattleManager.var_game_PlayerEntity_arr_a[this.lIlllIIl] == null) break;
                if (BattleManager.var_game_PlayerEntity_arr_a[this.lIlllIIl].var_int_t == 0) {
                    n2 = BattleManager.var_game_PlayerEntity_arr_a[this.lIlllIIl].var_int_g - 40 - GameCanvas.var_int_b / 2;
                } else if (BattleManager.var_game_PlayerEntity_arr_a[this.lIlllIIl].var_int_t == 2) {
                    n2 = BattleManager.var_game_PlayerEntity_arr_a[this.lIlllIIl].var_int_g + 40 - GameCanvas.var_int_b / 2;
                }
                n = BattleManager.var_game_PlayerEntity_arr_a[this.lIlllIIl].var_int_h - GameCanvas.var_int_c / 2 - 12;
                GameHelper16.I11I1I1Il1ll(n2, n, 3);
                break;
            }
            case 2: {
                ShopScreen followBull = this.lIl1Il11l;
                if (followBull == null || followBull.var_short_arr_a == null || followBull.var_short_arr_b == null
                        || followBull.var_short_arr_a.length == 0 || followBull.var_short_arr_b.length == 0) break;
                int fIdx = followBull.d;
                if (fIdx < 0) fIdx = 0;
                if (fIdx >= followBull.var_short_arr_a.length) fIdx = followBull.var_short_arr_a.length - 1;
                if (fIdx >= followBull.var_short_arr_b.length) fIdx = followBull.var_short_arr_b.length - 1;
                if (followBull.var_byte_a == 37 && (followBull.c == -90 || followBull.c == 270) && followBull.var_short_arr_b[fIdx] <= -300) break;
                n2 = followBull.var_short_arr_a[fIdx] - GameCanvas.var_int_b / 2;
                n = followBull.var_short_arr_b[fIdx] - GameCanvas.var_int_c / 2;
                if (followBull.var_byte_a != 37) {
                    GameHelper16.I11I1I1Il1ll(n2, n, 2);
                    break;
                }
                GameHelper16.I11I1I1Il1ll(n2, n, 1);
                break;
            }
            case 3: {
                n2 = CharacterSelectScreen.d - GameCanvas.var_int_b / 4;
                n = CharacterSelectScreen.e - GameCanvas.var_int_c / 2;
                GameHelper16.I11I1I1Il1ll(n2, n, 2);
                break;
            }
            case 4: {
                n2 = this.lI1IIIIIl1Il;
                n = this.lllI11Il1;
                GameHelper16.I11I1I1Il1ll(n2, n, 2);
                break;
            }
            case 5: {
                n2 = this.lI1IIIIIl1Il;
                n = this.lllI11Il1;
                GameHelper16.I11I1I1Il1ll(n2, n, 3);
                break;
            }
            case 6: {
                ShopScreen followBull6 = this.lIl1Il11l;
                if (followBull6 == null || followBull6.var_short_arr_a == null || followBull6.var_short_arr_b == null
                        || followBull6.var_short_arr_a.length == 0) break;
                int fIdx6 = Math.max(0, Math.min(followBull6.d, Math.min(followBull6.var_short_arr_a.length, followBull6.var_short_arr_b.length) - 1));
                n2 = followBull6.var_short_arr_a[fIdx6] - GameCanvas.var_int_b / 2;
                n = followBull6.var_short_arr_b[fIdx6] - GameCanvas.var_int_c / 3;
                GameHelper16.I11I1I1Il1ll(n2, n, 1);
                break;
            }
            case 7: {
                ShopScreen followBull7 = this.lIl1Il11l;
                if (followBull7 == null || followBull7.var_short_arr_a == null || followBull7.var_short_arr_b == null
                        || followBull7.var_short_arr_a.length == 0) break;
                int fIdx7 = Math.max(0, Math.min(followBull7.d, Math.min(followBull7.var_short_arr_a.length, followBull7.var_short_arr_b.length) - 1));
                n2 = followBull7.var_short_arr_a[fIdx7] - GameCanvas.var_int_b / 2;
                n = followBull7.var_short_arr_b[fIdx7] - GameCanvas.var_int_c / 3;
                GameHelper16.I11I1I1Il1ll(n2, n, 1);
                break;
            }
            case 8: {
                ShopScreen followBull8 = this.lIl1Il11l;
                PlayerEntity pe8 = BattleManager.game_PlayerEntity_a();
                if (followBull8 == null || pe8 == null || followBull8.var_short_arr_b == null || followBull8.var_short_arr_b.length == 0) break;
                int fIdx8 = Math.max(0, Math.min(followBull8.d, followBull8.var_short_arr_b.length - 1));
                n2 = pe8.var_int_g - GameCanvas.var_int_b / 2;
                n = followBull8.var_short_arr_b[fIdx8] - GameCanvas.var_int_c / 2;
                GameHelper16.I11I1I1Il1ll(n2, n, 2);
            }
        }
        if (var_int_a != 0) {
            if (var_int_a == 1) {
                b += DataUtils.b(-5, 5);
                c += DataUtils.b(-5, 5);
            } else if (var_int_a == 2) {
                b += DataUtils.b(-20, 20);
                c += DataUtils.b(-20, 20);
            } else if (var_int_a == 3) {
                c = GameCanvas.var_int_a % 3 == 0 ? (c += this.l1111IIlIll) : (c -= this.l1111IIlIll);
                if (this.lIl1llll11 % 2 == 0) {
                    --this.l1111IIlIll;
                }
                if (this.l1111IIlIll < 0) {
                    this.l1111IIlIll = 0;
                }
            }
            ++this.lIl1llll11;
            if (this.lIl1llll11 > (var_int_a == 3 ? 30 : 10)) {
                this.l1111IIlIll = 20;
                var_int_a = 0;
                this.lIl1llll11 = 0;
            }
        }
        if (var_byte_a != 5) {
            n2 = GameHelper34.var_int_b;
            n = GameHelper34.var_int_a;
            if (c < -1000) {
                c = -1000;
            }
            if (c > n2 - GameCanvas.var_int_c) {
                e = c = n2 - GameCanvas.var_int_c;
            }
            if (b < 0) {
                b = 0;
            }
            if (b > n - GameCanvas.var_int_b) {
                b = n - GameCanvas.var_int_b;
            }
        }
    }

    private static void I11I1I1Il1ll(int n, int n2, int n3) {
        if (b != n) {
            n = b - n;
            b -= n >> n3;
        }
        if (c != n2) {
            n = c - n2;
            c -= n >> n3;
        }
    }

    public static void a(Graphics graphics) {
        graphics.translate(-b, -c);
    }

    static {
        var_int_a = 0;
        b = 0;
        c = 0;
        d = 0;
        e = 0;
    }
}

