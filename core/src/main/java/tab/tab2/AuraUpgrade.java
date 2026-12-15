package tab.tab2;

import javax.microedition.lcdui.Image;

/**
 * Quy doi level -> trang mau p va to tim trang p4.
 * Bang palette dung nguyen van, khong suy dien:
 * lv 0 -> p0; lv 1-3 -> p1; lv 4 -> p6; lv 5-7 -> p2; lv 8 -> p7;
 * lv 9-11 -> p3; lv 12-14 -> p4; lv 15-16 -> p5.
 */
public final class AuraUpgrade {

    private AuraUpgrade() {
    }

    /** Tra ve so trang p (0-7, rieng p8 khong dung trong bang nay). */
    public static int palette(int level) {
        if (level <= 0) {
            return 0;
        }
        if (level <= 3) {
            return 1;
        }
        if (level == 4) {
            return 6;
        }
        if (level <= 7) {
            return 2;
        }
        if (level == 8) {
            return 7;
        }
        if (level <= 11) {
            return 3;
        }
        if (level <= 14) {
            return 4;
        }
        return 5;
    }

    /**
     * To tim trang p4 trong bo nho (khong sua file PNG goc).
     * Giu nguyen alpha: max = max(R,G,B); R' = 206*max/255; G' = 0; B' = max.
     * Tra ve null neu khong tao duoc anh moi.
     */
    public static Image tintPurple(Image source) {
        if (source == null) {
            return null;
        }
        int width = source.getWidth();
        int height = source.getHeight();
        if (width <= 0 || height <= 0) {
            return null;
        }

        try {
            int[] pixels = new int[width * height];
            source.getRGB(pixels, 0, width, 0, 0, width, height);

            for (int i = 0; i < pixels.length; i++) {
                int argb = pixels[i];
                int alpha = (argb >>> 24) & 0xFF;
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                int max = r > g ? r : g;
                if (b > max) {
                    max = b;
                }
                int newR = (206 * max) / 255;
                pixels[i] = (alpha << 24) | (newR << 16) | max;
            }

            return Image.createRGBImage(pixels, width, height, true);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
