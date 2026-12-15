/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  javax.microedition.lcdui.Graphics
 *  javax.microedition.lcdui.Image
 */
package game;

import game.DataUtils;
import game.GameCanvas;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

public final class GameHelper29 {
    public int a;
    private int lI11l111I;
    private int I11III111II;
    private Image var_javax_microedition_lcdui_Image_I111lIllIlI;
    private Image[] var_javax_microedition_lcdui_Image_arr_I111lIllIlI;
    private boolean var_boolean_I111lIllIlI;

    public GameHelper29(Image image, int n, int n2) {
        this.var_javax_microedition_lcdui_Image_I111lIllIlI = image;
        this.lI11l111I = n;
        this.I11III111II = n2;
        this.a = (image != null && n2 > 0) ? (image.getHeight() / n2) : 0;
        this.var_boolean_I111lIllIlI = false;
    }

    public GameHelper29(Image image, int n) {
        this.var_javax_microedition_lcdui_Image_I111lIllIlI = image;
        if (image == null) {
            this.lI11l111I = 0;
            this.I11III111II = 0;
            this.a = 0;
            this.var_javax_microedition_lcdui_Image_arr_I111lIllIlI = new Image[0];
            this.var_boolean_I111lIllIlI = true;
            return;
        }
        this.lI11l111I = image.getWidth();
        this.I11III111II = image.getHeight();
        this.a = n;
        this.var_javax_microedition_lcdui_Image_arr_I111lIllIlI = new Image[this.a];
        this.var_boolean_I111lIllIlI = true;
        n = 360 / n;
        for (int i = 1; i < this.a; ++i) {
            int n2 = i * n;
            if (n2 == 0 || n2 == 90 || n2 == 180 || n2 == 270) continue;
            this.var_javax_microedition_lcdui_Image_arr_I111lIllIlI[i] = GameCanvas.a(image, i * n, null, -1, -1, false);
        }
    }

    public final void a(Graphics graphics, int n, int n2, int n3, int n4, int n5) {
        this.a(graphics, n, n2, n3, n4, n5, 0);
    }

    public final void a(Graphics graphics, int n, int n2, int n3, int n4, int n5, int trans) {
        if (this.var_javax_microedition_lcdui_Image_I111lIllIlI == null || graphics == null) {
            return;
        }
        int w = this.var_javax_microedition_lcdui_Image_I111lIllIlI.getWidth();
        int h = this.var_javax_microedition_lcdui_Image_I111lIllIlI.getHeight();
        if (w <= 0 || h < w) {
            return;
        }
        int srcY = (n4 * n5 + n) * w;
        if (srcY < 0 || srcY + w > h) {
            int maxGroups = Math.max(1, h / Math.max(1, n5 * w));
            int safeGroup = n4 >= 0 ? (n4 % maxGroups) : 0;
            int safeFrame = n >= 0 ? (n % Math.max(1, n5)) : 0;
            srcY = (safeGroup * n5 + safeFrame) * w;
            if (srcY + w > h) {
                srcY = 0;
            }
        }
        DataUtils.a(graphics, this.var_javax_microedition_lcdui_Image_I111lIllIlI, 0, srcY, w, w, trans, n2, n3, 3);
    }

    public final void a(int n, int n2, int n3, int n4, int n5, Graphics graphics) {
        if (this.var_javax_microedition_lcdui_Image_I111lIllIlI == null || graphics == null) {
            return;
        }
        if (!this.var_boolean_I111lIllIlI) {
            if (n >= 0 && n < this.a) {
                DataUtils.a(graphics, this.var_javax_microedition_lcdui_Image_I111lIllIlI, 0, n * this.I11III111II, this.lI11l111I, this.I11III111II, n4, n2, n3, n5);
                return;
            }
        } else if (n >= 0 && n < this.a) {
            int n6 = n * (360 / this.a);
            if (n6 == 0) {
                graphics.drawImage(this.var_javax_microedition_lcdui_Image_I111lIllIlI, n2, n3, 3);
                return;
            }
            if (n6 == 90) {
                DataUtils.a(graphics, this.var_javax_microedition_lcdui_Image_I111lIllIlI, 0, 0, this.lI11l111I, this.I11III111II, 5, n2, n3, n5);
                return;
            }
            if (n6 == 270) {
                DataUtils.a(graphics, this.var_javax_microedition_lcdui_Image_I111lIllIlI, 0, 0, this.lI11l111I, this.I11III111II, 6, n2, n3, n5);
                return;
            }
            if (n6 == 180) {
                DataUtils.a(graphics, this.var_javax_microedition_lcdui_Image_I111lIllIlI, 0, 0, this.lI11l111I, this.I11III111II, 3, n2, n3, n5);
                return;
            }
            DataUtils.a(graphics, this.var_javax_microedition_lcdui_Image_arr_I111lIllIlI[n], 0, 0, this.lI11l111I, this.I11III111II, n4, n2, n3, n5);
        }
    }
}

