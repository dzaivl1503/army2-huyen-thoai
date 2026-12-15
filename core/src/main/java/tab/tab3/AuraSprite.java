package tab.tab3;

import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Ve 1 lop aura cua 1 frame.
 *
 * Geometry: 64 entry x 6 short = (srcX, srcY, width, height, offsetX, offsetY).
 * Entry index = (frame * 2 + layer) * 6.
 * Neo ve la CHAN nhan vat (chanX, chanY), anchor TOP|LEFT.
 */
public final class AuraSprite {

    private static final int FRAME_COUNT = 32;

    private AuraSprite() {
    }

    /**
     * @param graphics Graphics cua game
     * @param chanX    X chan nhan vat (diem dung tren mat dat)
     * @param chanY    Y chan nhan vat
     * @param tier     5/6/7 (ngoai pham vi: khong ve)
     * @param level    0-16
     * @param layer    0 = sau lung, 1 = truoc mat
     * @param tick     currentTimeMillis() / 42, tinh 1 lan cho ca 2 lop
     */
    public static void paint(Graphics graphics, int chanX, int chanY,
                             int tier, int level, int layer, long tick) {
        if (graphics == null || layer < 0 || layer > 1) {
            return;
        }
        short[] geometry = geometryFor(tier);
        if (geometry == null) {
            return;
        }

        int frame = (int) ((tick >> 1) & 0x1F);
        if (frame < 0 || frame >= FRAME_COUNT) {
            return;
        }
        int base = (frame * 2 + layer) * 6;
        if (base < 0 || base + 5 >= geometry.length) {
            return;
        }

        int srcX = geometry[base];
        int srcY = geometry[base + 1];
        int width = geometry[base + 2];
        int height = geometry[base + 3];
        if (width <= 0 || height <= 0) {
            return;
        }

        int drawX = chanX + geometry[base + 4];
        int drawY = chanY + geometry[base + 5];

        int k = tier - 4;
        int p = level;
        if (p < 0) {
            p = 0;
        } else if (p > 8) {
            p = 8;
        }
        Image atlas = AuraAtlas.getPage(k, p);
        if (atlas == null) {
            return;
        }

        graphics.drawRegion(atlas, srcX, srcY, width, height, 0,
                drawX, drawY, Graphics.TOP | Graphics.LEFT);
    }



    private static short[] geometryFor(int tier) {
        switch (tier) {
            case 5:
                return AuraGeometry.TIER5_K1;
            case 6:
                return AuraGeometry.TIER6_K2;
            case 7:
                return AuraGeometry.TIER7_K3;
            default:
                return null;
        }
    }
}
