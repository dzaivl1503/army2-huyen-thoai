/*
 * Lop ho tro ve chu / kich thuoc man hinh / xoa phim dang giu cho captcha.
 * Port tu LNative52 cua client tham chieu (ban J2ME goc dung lop native).
 * Chi doc du lieu san co cua client, khong sinh anh, khong cham diem.
 */
package tab.tab1;

import javax.microedition.lcdui.Graphics;

public final class LNative52 {

    /* font 0: chu thuong cua game, font 1: chu nho de ve so thu tu trong o */
    private static final int FONT_NORMAL = 0;
    private static final int FONT_SMALL = 1;

    private LNative52() {
    }

    private static FontRenderer a(int n) {
        return n == FONT_SMALL ? FontRenderer.b : FontRenderer.a;
    }

    /* Ve 1 dong chu. align: 0 = trai, 1 = phai, 2 = giua. */
    public static void text(Graphics graphics, String string, int n, int n2, int n3, int n4) {
        if (string == null || string.length() == 0) {
            return;
        }
        a(n4).a(graphics, string, n, n2, n3);
    }

    public static int textWidth(String string, int n) {
        if (string == null) {
            return 0;
        }
        return a(n).a(string);
    }

    public static int textHeight(int n) {
        return a(n).a();
    }

    public static int width() {
        return GameCanvas.var_int_b;
    }

    public static int height() {
        return GameCanvas.var_int_c;
    }

    /* Xoa trang thai phim dang giu de phim cu khong lot vao captcha. */
    public static void clearKeys() {
        BaseScreen.m();
    }

    public static void alert(String string) {
        if (GameCanvas.var_game_GameHelper20_a == null) {
            System.out.println("[captcha] " + string);
            return;
        }
        GameCanvas.c(string);
    }
}
