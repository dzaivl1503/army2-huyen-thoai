package tab.tab6;

import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Bo ve la bai va UI Phong/Ban/Ban choi chuan Avatar (lay nguyen goc tu MediumPaint.java + normal/card + normal/on).
 * Toan bo anh duoc dong bo tu res_protected/phom/ qua RemoteImageManager (chay muot tren J2ME, PC, Android, iOS).
 */
public final class PhomCardRenderer {

    // Bang anh xa gia tri bai Phom (0=A, 1=2, 2=3..12=K) sang thu tu frame cua Avatar (0=3..10=K, 11=A, 12=2)
    private static final int[] CARD_MAPPING = new int[]{
        11, 12, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10
    };

    // Bang toa do bieu tuong chat & hinh J/Q/K goc tu Avatar MediumPaint.cardIconInfo
    private static final byte[][] CARD_ICON_INFO = new byte[][]{
        {4, 6, 17, 0, 27, 14, 0, 27, 36},
        {4, 6, 17, 0, 17, 13, 0, 37, 13},
        {4, 6, 17, 0, 17, 13, 0, 37, 13, 0, 27, 36},
        {4, 6, 17, 0, 17, 13, 0, 37, 13, 0, 17, 36, 0, 37, 36},
        {4, 6, 17, 0, 17, 13, 0, 37, 13, 0, 17, 36, 0, 37, 36, 0, 27, 30},
        {4, 6, 17, 0, 17, 13, 0, 37, 13, 0, 17, 28, 0, 37, 28},
        {4, 6, 17, 0, 17, 13, 0, 37, 13, 0, 17, 28, 0, 37, 28, 0, 27, 36},
        {4, 6, 17, 0, 17, 13, 0, 37, 13, 0, 17, 28, 0, 37, 28, 0, 27, 20},
        {4, 6, 17, 8, 27, 36},
        {4, 6, 17, 9, 27, 36},
        {4, 6, 17, 10, 27, 36},
        {4, 6, 17, 0, 27, 36},
        {4, 6, 17, 0, 27, 14}
    };

    // Mau goc Avatar MediumPaint
    public static final int COLOR_SELECT = 35217;    // 0x008991
    public static final int COLOR_BOLD = 32382;      // 0x007E7E
    public static final int COLOR_NORMAL = 23135;    // 0x005A5F
    public static final int COLOR_LIGHT = 14414578;  // 0xDBF2F2
    public static final int COLOR_PHOM_1 = 0x073AF8; // 473848
    public static final int COLOR_PHOM_2 = 0x07E4F8; // 517368
    public static final int COLOR_PHOM_3 = 0x07F81E; // 522270

    public static final int FULL_W = 54;
    public static final int FULL_H = 72;
    public static final int SMALL_W = 26;
    public static final int SMALL_H = 32;

    // Bo sprite la bai Avatar
    private static Image[] cardIcons; // c0..c11
    private static Image imgRankBlack; // f.png (8x117, 13 frame 8x9)
    private static Image imgRankRed;   // g.png (8x117, 13 frame 8x9)
    private static Image imgCardFull;  // cb.png (55x73)
    private static Image imgCardHalf;  // cb1.png (14x73)
    private static Image imgCardSmall; // cb2.png (26x32)
    private static Image imgBackFull;  // card_back.png (54x72)
    private static Image imgBackSmall; // card_back_s.png (26x32)

    // Bo sprite OnGame Avatar (Phong, Ban, Ban choi)
    public static Image imgBg;
    public static Image imgDoor;
    public static Image imgStat;
    public static Image imgBan4;
    public static Image imgSelectBan;
    public static Image imgKhungSoBan;
    public static Image imgNumPlayer;
    public static Image imgPlay;
    public static Image imgLock;
    public static Image imgOwner;
    public static Image imgReady;
    public static Image imgStar;
    public static Image imgArrowUp;
    public static Image imgArrowLR;
    public static Image imgBtn;
    public static Image imgBarMoney;
    public static Image imgRound;
    public static Image imgSelectGame;
    public static Image imgIconGame;
    public static Image imgBan5;
    public static Image imgBcChip;
    public static Image imgBcChipSmall;
    public static Image imgBcAnimals;
    public static Image imgBcAnimalsSmall;
    public static Image imgBcDice;
    public static Image imgBcPointer;
    private static Image imgFontNumber;
    private static Image imgFontBorder;
    private static Image imgFontRed;
    private static Image imgFontYellow;
    private static Image imgFontBig;
    private static Image[] imgPopup;

    // Metrics font bitmap goc tu Avatar (resources/normal/font/*)
    private static final String AVT_NUM_CHARS = "0123456789$+-";
    private static final byte[] AVT_NUM_W = new byte[]{13, 10, 13, 13, 13, 12, 12, 13, 12, 12, 11, 10, 9};

    private static final String AVT_BORDER_CHARS = " 0123456789.,:!?()+*$#/-%abcdefghijklmnopqrstuvwxyz\u00e1\u00e0\u1ea3\u00e3\u1ea1\u0103\u1eaf\u1eb1\u1eb3\u1eb5\u1eb7\u00e2\u1ea5\u1ea7\u1ea9\u1eab\u1ead\u00e9\u00e8\u1ebb\u1ebd\u1eb9\u00ea\u1ebf\u1ec1\u1ec3\u1ec5\u1ec7\u00ed\u00ec\u1ec9\u0129\u1ecb\u00f3\u00f2\u1ecf\u00f5\u1ecd\u00f4\u1ed1\u1ed3\u1ed5\u1ed7\u1ed9\u01a1\u1edb\u1edd\u1edf\u1ee1\u1ee3\u00fa\u00f9\u1ee7\u0169\u1ee5\u01b0\u1ee9\u1eeb\u1eed\u1eef\u1ef1\u00fd\u1ef3\u1ef7\u1ef9\u1ef5\u0111ABCDEFGHIJKLMNOPQRSTUVWXYZ\u0110~";
    private static final byte[] AVT_BORDER_W = new byte[]{7, 6, 5, 6, 6, 7, 6, 6, 6, 6, 6, 3, 3, 3, 4, 5, 4, 4, 6, 5, 8, 8, 6, 6, 10, 6, 7, 5, 7, 6, 4, 7, 7, 3, 4, 6, 3, 9, 7, 7, 7, 7, 5, 5, 4, 7, 6, 9, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 7, 6, 6, 7, 6, 7, 6, 6, 6, 6, 6, 6, 6, 6, 7, 6, 7, 6, 6, 3, 3, 3, 5, 3, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 8, 8, 8, 8, 8, 8, 6, 6, 6, 6, 7, 8, 7, 7, 7, 7, 6, 6, 7, 7, 3, 5, 7, 6, 10, 8, 7, 7, 7, 7, 7, 7, 7, 7, 9, 7, 7, 8, 8, 6};

    private static final String AVT_BIG_CHARS = " 0123456789.,:!?()-'/ABCDEFGHIJKLMNOPQRSTUVWXYZ\u00c1\u00c0\u1ea2\u00c3\u1ea0\u0102\u1eae\u1eb0\u1eb2\u1eb4\u1eb6\u00c2\u1ea4\u1ea6\u1ea8\u1eaa\u1eac\u00c9\u00c8\u1eba\u1ebc\u1eb8\u00ca\u1ebe\u1ec0\u1ec2\u1ec4\u1ec6\u00cd\u00cc\u1ec8\u0128\u1eca\u00d3\u00d2\u1ece\u00d5\u1ecc\u00d4\u1ed0\u1ed2\u1ed4\u1ed6\u1ed8\u01a0\u1eda\u1edc\u1ede\u1ee0\u1ee2\u00da\u00d9\u1ee6\u0168\u1ee4\u01af\u1ee8\u1eea\u1eec\u1eee\u1ef0\u00dd\u1ef2\u1ef6\u1ef8\u1ef4\u0110";
    private static final byte[] AVT_BIG_W = new byte[]{6, 9, 5, 9, 9, 9, 8, 9, 9, 9, 9, 6, 3, 3, 4, 9, 4, 4, 5, 3, 6, 9, 9, 9, 9, 7, 7, 9, 9, 4, 7, 8, 7, 12, 10, 9, 9, 10, 9, 9, 8, 9, 9, 12, 10, 10, 8, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 7, 7, 7, 7, 7, 7, 7, 8, 8, 9, 7, 5, 5, 4, 6, 4, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 11, 11, 11, 11, 11, 11, 9, 9, 9, 9, 9, 11, 11, 11, 11, 11, 11, 10, 10, 10, 10, 10, 9};

    private static final String AVT_SMALL_CHARS = "0123456789+-%$:abcdefghijklmnopqrstuvwxyz.";
    private static final byte[] AVT_SMALL_W = new byte[]{4, 2, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 6, 4, 2, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 6, 5, 4, 4, 4, 4, 4, 4, 4, 4, 6, 4, 4, 4, 2};

    private static final String VI_LOWER = "\u00e1\u00e0\u1ea3\u00e3\u1ea1\u0103\u1eaf\u1eb1\u1eb3\u1eb5\u1eb7\u00e2\u1ea5\u1ea7\u1ea9\u1eab\u1ead\u00e9\u00e8\u1ebb\u1ebd\u1eb9\u00ea\u1ebf\u1ec1\u1ec3\u1ec5\u1ec7\u00ed\u00ec\u1ec9\u0129\u1ecb\u00f3\u00f2\u1ecf\u00f5\u1ecd\u00f4\u1ed1\u1ed3\u1ed5\u1ed7\u1ed9\u01a1\u1edb\u1edd\u1edf\u1ee1\u1ee3\u00fa\u00f9\u1ee7\u0169\u1ee5\u01b0\u1ee9\u1eeb\u1eed\u1eef\u1ef1\u00fd\u1ef3\u1ef7\u1ef9\u1ef5\u0111";
    private static final String VI_UPPER = "\u00c1\u00c0\u1ea2\u00c3\u1ea0\u0102\u1eae\u1eb0\u1eb2\u1eb4\u1eb6\u00c2\u1ea4\u1ea6\u1ea8\u1eaa\u1eac\u00c9\u00c8\u1eba\u1ebc\u1eb8\u00ca\u1ebe\u1ec0\u1ec2\u1ec4\u1ec6\u00cd\u00cc\u1ec8\u0128\u1eca\u00d3\u00d2\u1ece\u00d5\u1ecc\u00d4\u1ed0\u1ed2\u1ed4\u1ed6\u1ed8\u01a0\u1eda\u1edc\u1ede\u1ee0\u1ee2\u00da\u00d9\u1ee6\u0168\u1ee4\u01af\u1ee8\u1eea\u1eec\u1eee\u1ef0\u00dd\u1ef2\u1ef6\u1ef8\u1ef4\u0110";

    private static boolean loaded = false;

    private PhomCardRenderer() {
    }

    public static void ensureAssets() {
        if (loaded && imgCardFull != null && imgBg != null && imgFontNumber != null && imgArrowUp != null
                && imgBarMoney != null && imgIconGame != null && imgBtn != null
                && imgBcChip != null && imgBcAnimals != null && imgBcDice != null) {
            return;
        }
        try {
            if (cardIcons == null) {
                cardIcons = new Image[12];
            }
            for (int i = 0; i < 12; ++i) {
                if (cardIcons[i] == null) {
                    cardIcons[i] = loadImg("/phom/c" + i + ".png");
                }
            }
            if (imgRankBlack == null) imgRankBlack = loadImg("/phom/f.png");
            if (imgRankRed == null) imgRankRed = loadImg("/phom/g.png");
            if (imgCardFull == null) imgCardFull = loadImg("/phom/cb.png");
            if (imgCardHalf == null) imgCardHalf = loadImg("/phom/cb1.png");
            if (imgCardSmall == null) imgCardSmall = loadImg("/phom/cb2.png");
            if (imgBackFull == null) imgBackFull = loadImg("/phom/card_back.png");
            if (imgBackSmall == null) imgBackSmall = loadImg("/phom/card_back_s.png");

            if (imgBg == null) imgBg = loadImg("/phom/bg.png");
            if (imgDoor == null) imgDoor = loadImg("/phom/door.png");
            if (imgStat == null) imgStat = loadImg("/phom/stat.png");
            if (imgBan4 == null) imgBan4 = loadImg("/phom/ban4.png");
            if (imgSelectBan == null) imgSelectBan = loadImg("/phom/selectban.png");
            if (imgKhungSoBan == null) imgKhungSoBan = loadImg("/phom/khungsoban.png");
            if (imgNumPlayer == null) imgNumPlayer = loadImg("/phom/numplayer.png");
            if (imgPlay == null) imgPlay = loadImg("/phom/play.png");
            if (imgLock == null) imgLock = loadImg("/phom/lock.png");
            if (imgOwner == null) imgOwner = loadImg("/phom/owner.png");
            if (imgReady == null) imgReady = loadImg("/phom/ready.png");
            if (imgStar == null) imgStar = loadImg("/phom/star.png");
            if (imgArrowUp == null) imgArrowUp = loadImg("/phom/arrow_up.png");
            if (imgArrowLR == null) imgArrowLR = loadImg("/phom/arrow_lr.png");
            if (imgBtn == null) imgBtn = loadImg("/phom/btn.png");
            if (imgBarMoney == null) imgBarMoney = loadImg("/phom/bar_money.png");
            if (imgRound == null) imgRound = loadImg("/phom/round.png");
            if (imgSelectGame == null) imgSelectGame = loadImg("/phom/select_game.png");
            if (imgIconGame == null) imgIconGame = loadImg("/phom/icon_game.png");
            if (imgBan5 == null) imgBan5 = loadImg("/phom/ban5.png");
            if (imgBcChip == null) imgBcChip = loadImg("/phom/bc_chip.png");
            if (imgBcChipSmall == null) imgBcChipSmall = loadImg("/phom/bc_chip_s.png");
            if (imgBcAnimals == null) imgBcAnimals = loadImg("/phom/bc_animals.png");
            if (imgBcAnimalsSmall == null) imgBcAnimalsSmall = loadImg("/phom/bc_animals_s.png");
            if (imgBcDice == null) imgBcDice = loadImg("/phom/bc_dice.png");
            if (imgBcPointer == null) imgBcPointer = loadImg("/phom/bc_pointer.png");
            if (imgFontNumber == null) imgFontNumber = loadImg("/phom/f_number.png");
            if (imgFontBorder == null) imgFontBorder = loadImg("/phom/f_border.png");
            if (imgFontRed == null) imgFontRed = loadImg("/phom/f_red.png");
            if (imgFontYellow == null) imgFontYellow = loadImg("/phom/f_yellow.png");
            if (imgFontBig == null) imgFontBig = loadImg("/phom/f_big.png");

            if (imgPopup == null) {
                imgPopup = new Image[8];
            }
            for (int i = 0; i < 8; ++i) {
                if (imgPopup[i] == null) {
                    imgPopup[i] = loadImg("/phom/p" + i + ".png");
                }
            }
            loaded = true;
        } catch (Throwable ignored) {
        }
    }

    private static Image loadImg(String path) {
        try {
            return RemoteImageManager.getImage(path);
        } catch (Throwable t) {
            return null;
        }
    }

    public static int getValue(byte cardId) {
        return (cardId & 0xFF) / 4;
    }

    public static int getSuit(byte cardId) {
        return (cardId & 0xFF) % 4;
    }

    public static boolean isRed(byte cardId) {
        int s = getSuit(cardId);
        return s == 2 || s == 3;
    }

    // ==================== VE NEN & KHUNG AVATAR ONGAME ====================

    /** Lat nen xanh casino Avatar bg.on (50x71) phu kin man hinh. */
    public static void paintAvatarBg(Graphics g, int w, int h) {
        ensureAssets();
        if (imgBg != null) {
            int bw = imgBg.getWidth();
            int bh = imgBg.getHeight();
            if (bw <= 0) bw = 50;
            if (bh <= 0) bh = 71;
            for (int x = 0; x < w; x += bw) {
                for (int y = 0; y < h; y += bh) {
                    g.drawImage(imgBg, x, y, 0);
                }
            }
        } else {
            g.setColor(0x0F5132);
            g.fillRect(0, 0, w, h);
        }
    }

    /** Ve khung hop tieu de 9-slice chuan Avatar (MediumPaint.drawContainer). */
    public static void drawAvatarContainer(Graphics g, int x, int y, int w, int h) {
        ensureAssets();
        if (imgPopup != null && imgPopup[0] != null && imgPopup[7] != null) {
            int pw = imgPopup[0].getWidth();
            int ph = imgPopup[0].getHeight();
            g.drawImage(imgPopup[0], x, y, 0);
            for (int i = 1; i < w / pw - 1; ++i) {
                g.drawImage(imgPopup[1], x + pw * i, y, 0);
            }
            g.drawImage(imgPopup[1], x + w - (pw << 1), y, 0);
            g.drawImage(imgPopup[2], x + w - pw, y, 0);

            if (h / ph > 2) {
                for (int i = 1; i < h / ph; ++i) {
                    g.drawImage(imgPopup[3], x, y + ph * i, 0);
                    g.drawImage(imgPopup[4], x + w - pw, y + ph * i, 0);
                }
                g.drawImage(imgPopup[3], x, y + h - (ph << 1), 0);
                g.drawImage(imgPopup[4], x + w - pw, y + h - (ph << 1), 0);
            } else if (h > (ph << 1) - 20) {
                g.drawImage(imgPopup[3], x, y + h / 2 - ph / 2, 0);
                g.drawImage(imgPopup[4], x + w - pw, y + h / 2 - ph / 2, 0);
            }

            g.drawImage(imgPopup[5], x, y + h - ph, 0);
            for (int i = 1; i < w / pw - 1; ++i) {
                g.drawImage(imgPopup[6], x + pw * i, y + h - ph, 0);
            }
            g.drawImage(imgPopup[6], x + w - (pw << 1), y + h - ph, 0);
            g.drawImage(imgPopup[7], x + w - pw, y + h - ph, 0);

            g.setColor(COLOR_NORMAL);
            g.fillRect(x + 10, y + 10, Math.max(0, w - 20), Math.max(0, h - 20));
        } else {
            g.setColor(COLOR_NORMAL);
            g.fillRect(x, y, w, h);
            g.setColor(COLOR_LIGHT);
            g.drawRect(x, y, w, h);
        }
    }

    /** Ve cua phong (imgDoor.on, frame 45x44) tai tam (cx, cy). */
    public static void drawDoor(Graphics g, int cx, int cy) {
        ensureAssets();
        if (imgDoor != null) {
            int fh = Math.min(44, imgDoor.getHeight());
            DataUtils.a(g, imgDoor, 0, 0, imgDoor.getWidth(), fh, 0, cx, cy, 3);
        }
    }

    /** Ve cham trang thai phong (stat.on, 3 frame 11x11: 0=do, 1=vang, 2=xanh) tai tam (cx, cy). */
    public static void drawRoomStat(Graphics g, int freeLevel, int cx, int cy) {
        ensureAssets();
        int frame = freeLevel < 0 ? 0 : (freeLevel > 2 ? 2 : freeLevel);
        if (imgStat != null && imgStat.getHeight() >= 33) {
            DataUtils.a(g, imgStat, 0, frame * 11, 11, 11, 0, cx, cy, 3);
        } else {
            g.setColor(frame == 2 ? 0x2ECC71 : (frame == 1 ? 0xF1C40F : 0xE74C3C));
            g.fillRect(cx - 5, cy - 5, 10, 10);
        }
    }

    /** Ve ban 6 ghe Avatar (ban5.png, 6 frame 60x46 tuong ung 0..5+ nguoi) cho Lieng. */
    public static void drawBan5(Graphics g, int nPlayer, int cx, int cy) {
        ensureAssets();
        int frame = nPlayer < 0 ? 0 : (nPlayer > 5 ? 5 : nPlayer);
        if (imgBan5 != null && imgBan5.getHeight() >= 276) {
            DataUtils.a(g, imgBan5, 0, frame * 46, 60, 46, 0, cx, cy, 3);
        } else {
            drawBan4(g, Math.min(4, frame), cx, cy);
        }
    }

    /** Ve icon game bai Avatar 40x40 (iconGame0.on) + khung sang chon (select.on) giong OnScreen.java. */
    public static void drawGameIcon(Graphics g, int frameIdx, int cx, int cy, boolean selected) {
        ensureAssets();
        int f = frameIdx < 0 ? 0 : (frameIdx > 5 ? 5 : frameIdx);
        if (imgIconGame != null && imgIconGame.getHeight() >= 240) {
            DataUtils.a(g, imgIconGame, 0, f * 40, 40, 40, 0, cx, cy, 3);
        } else {
            g.setColor(COLOR_NORMAL);
            g.fillRect(cx - 20, cy - 20, 40, 40);
        }
        if (selected) {
            if (imgSelectGame != null) {
                g.drawImage(imgSelectGame, cx, cy, 3);
            } else {
                drawRoundedHighlight(g, cx - 21, cy - 21, 42, 42, 4, 0xFFEA00);
            }
        }
    }

    /** Ve khung bo goc ngoc luc bao chuan MediumPaint.drawBox (dung barMoney.png 10x40 goc Avatar). */
    public static void drawAvatarPillBox(Graphics g, int x, int y, int w, int h) {
        ensureAssets();
        if (w < 20) w = 20;
        if (h < 20) h = 20;
        if (imgBarMoney != null && imgBarMoney.getHeight() >= 40) {
            DataUtils.a(g, imgBarMoney, 0, 0, 10, 10, 0, x, y, 20);
            DataUtils.a(g, imgBarMoney, 0, 10, 10, 10, 0, x + w - 10, y, 20);
            DataUtils.a(g, imgBarMoney, 0, 20, 10, 10, 0, x, y + h - 10, 20);
            DataUtils.a(g, imgBarMoney, 0, 30, 10, 10, 0, x + w - 10, y + h - 10, 20);
            g.setColor(0x007373);
            g.fillRect(x + 10, y + 1, w - 20, h - 2);
            g.fillRect(x + 1, y + 10, 9, h - 20);
            g.fillRect(x + w - 10, y + 10, 9, h - 20);
            g.setColor(0xFFFFFF);
            g.fillRect(x + 10, y, w - 20, 1);
            g.fillRect(x + 10, y + h - 1, w - 20, 1);
            g.fillRect(x, y + 10, 1, h - 20);
            g.fillRect(x + w - 1, y + 10, 1, h - 20);
        } else {
            g.setColor(0x007373);
            g.fillRect(x + 2, y + 2, w - 4, h - 4);
            drawRoundedHighlight(g, x, y, w, h, 4, 0xDBF2F2);
        }
    }

    /**
     * Ve nut bam phong cach game Avatar that (bo tron, hieu ung noi 3D ngoc luc bao / vang chuan casino,
     * khong phai hinh chu nhat mau phang).
     */
    public static void drawAvatarGameButton(Graphics g, int x, int y, int w, int h, String label, boolean highlight, boolean disabled) {
        ensureAssets();
        int topEdge = disabled ? 0x3D5252 : (highlight ? 0x38B2AC : 0x1D8A8A);
        int midTop  = disabled ? 0x263838 : (highlight ? 0x0F766E : 0x0A5E5E);
        int midBot  = disabled ? 0x1E2C2C : (highlight ? 0x0A524D : 0x064444);
        int border  = disabled ? 0x526B6B : (highlight ? 0xFDE047 : 0x99E6E6);
        int r = 4;

        // Do bong nhe ben duoi nut
        g.setColor(0x032626);
        g.fillRect(x + 2, y + h, w - 4, 2);

        // Nen noi 2 tong mau (nua tren sang hon, nua duoi dam hon -> cam giac nut game that)
        int halfH = h / 2;
        g.setColor(midTop);
        g.fillRect(x + 2, y + 2, w - 4, Math.max(1, halfH - 1));
        g.setColor(midBot);
        g.fillRect(x + 2, y + halfH + 1, w - 4, Math.max(1, h - halfH - 3));
        // Vien sang 1px ben trong mep tren tao khoi 3D
        g.setColor(topEdge);
        g.fillRect(x + r, y + 2, w - r * 2, 1);

        // 4 goc bo tron tu sprite round.png (neu co) hoac vien bo tron min
        drawRoundedHighlight(g, x, y, w - 1, h - 1, r, border);
        drawRoundedHighlight(g, x + 1, y + 1, w - 3, h - 3, r - 1, topEdge);

        int ty = y + (h - 14) / 2;
        drawAvatarBorder(g, label, x + w / 2, ty);
    }

    /** Ve ban 4 ghe Avatar (imgBan4.on, 5 frame 60x46 tuong ung 0..4 nguoi ngoi) tai tam (cx, cy). */
    public static void drawBan4(Graphics g, int nPlayer, int cx, int cy) {
        ensureAssets();
        int frame = nPlayer < 0 ? 0 : (nPlayer > 4 ? 4 : nPlayer);
        if (imgBan4 != null && imgBan4.getHeight() >= 230) {
            DataUtils.a(g, imgBan4, 0, frame * 46, 60, 46, 0, cx, cy, 3);
        } else {
            g.setColor(0x1E6044);
            g.fillRect(cx - 28, cy - 20, 56, 40);
            g.setColor(0xD4AF37);
            g.drawRect(cx - 28, cy - 20, 56, 40);
        }
    }

    // ==================== VE 52 LA BAI CHUAN AVATAR (MEDIUMPAINT) ====================

    public static void paintBackFull(Graphics g, int cx, int cy) {
        ensureAssets();
        if (imgBackFull != null) {
            g.drawImage(imgBackFull, cx - 27, cy - 36, 0);
        } else {
            g.setColor(0x1D4C8A);
            g.fillRect(cx - 27, cy - 36, 54, 72);
            g.setColor(0xE6B84C);
            g.drawRect(cx - 25, cy - 34, 50, 68);
        }
    }

    public static void paintBackSmall(Graphics g, int cx, int cy) {
        ensureAssets();
        if (imgBackSmall != null) {
            g.drawImage(imgBackSmall, cx - 13, cy - 16, 0);
        } else {
            g.setColor(0x1D4C8A);
            g.fillRect(cx - 13, cy - 16, 26, 32);
            g.setColor(0xE6B84C);
            g.drawRect(cx - 12, cy - 15, 24, 30);
        }
    }

    /** Ve nua trai la bai 54x72 (cb1.png) khi xep chong san sat nhau giong PBoardScr. */
    public static void paintHalf(Graphics g, byte cardId, int cx, int cy) {
        ensureAssets();
        if (cardId < 0 || cardId >= 52) {
            paintBackFull(g, cx, cy);
            return;
        }
        if (imgCardHalf != null) {
            g.drawImage(imgCardHalf, cx - 27, cy - 36, 0);
        } else if (imgCardFull != null) {
            g.drawImage(imgCardFull, cx - 27, cy - 36, 0);
        }
        paintTopLeftCorner(g, cardId, cx, cy);
    }

    /** Ve la bai 54x72 voi mat cb.png + chi goc tren trai (khi bai xep gan nhau). */
    public static void paintHalfBackFull(Graphics g, byte cardId, int cx, int cy) {
        ensureAssets();
        if (cardId < 0 || cardId >= 52) {
            paintBackFull(g, cx, cy);
            return;
        }
        if (imgCardFull != null) {
            g.drawImage(imgCardFull, cx - 27, cy - 36, 0);
        }
        paintTopLeftCorner(g, cardId, cx, cy);
    }

    /** Ve tron ven 1 la bai 54x72 chuan Avatar (MediumPaint.paintFull). */
    public static void paintFull(Graphics g, byte cardId, int cx, int cy) {
        ensureAssets();
        if (cardId < 0 || cardId >= 52) {
            paintBackFull(g, cx, cy);
            return;
        }
        if (imgCardFull != null) {
            g.drawImage(imgCardFull, cx - 27, cy - 36, 0);
        } else {
            g.setColor(0xFFFFFF);
            g.fillRect(cx - 27, cy - 36, 54, 72);
            g.setColor(0x333333);
            g.drawRect(cx - 27, cy - 36, 54, 72);
        }

        int val = getValue(cardId);
        int suit = getSuit(cardId);
        int mapped = (val >= 0 && val < 13) ? CARD_MAPPING[val] : 0;
        byte[] info = CARD_ICON_INFO[mapped];
        int idx = 0;
        while (idx + 2 < info.length) {
            int iconId = info[idx++];
            if (iconId == 0 || iconId == 4) {
                iconId += suit;
            }
            if (suit == 0 && mapped == 11 && iconId == 0) {
                iconId = 11; // At Bich lon (c11.png)
            }
            int ox = info[idx++];
            int oy = info[idx++];
            Image ic = (cardIcons != null && iconId >= 0 && iconId < cardIcons.length) ? cardIcons[iconId] : null;
            if (ic != null) {
                g.drawImage(ic, cx - 27 + ox, cy - 36 + oy, 3);
                if (oy < 30) {
                    // Lat nguoc nua duoi la bai (transform 1 = TRANS_MIRROR_ROT180)
                    DataUtils.a(g, ic, 0, 0, ic.getWidth(), ic.getHeight(), 1, cx + 27 - ox, cy + 36 - oy, 3);
                }
            }
        }

        Image rankImg = isRed(cardId) ? imgRankRed : imgRankBlack;
        if (rankImg != null && rankImg.getHeight() >= 117) {
            DataUtils.a(g, rankImg, 0, mapped * 9, 8, 9, 0, cx - 27 + 5, cy - 36 + 7, 3);
            DataUtils.a(g, rankImg, 0, mapped * 9, 8, 9, 3, cx + 27 - 5, cy + 36 - 7, 3);
        }
    }

    /** Ve la bai mini 26x32 chuan Avatar (MediumPaint.paintSmall). */
    public static void paintSmall(Graphics g, byte cardId, int cx, int cy, boolean horizontalSuit) {
        ensureAssets();
        if (cardId < 0 || cardId >= 52) {
            paintBackSmall(g, cx, cy);
            return;
        }
        if (imgCardSmall != null) {
            g.drawImage(imgCardSmall, cx - 13, cy - 16, 0);
        } else {
            g.setColor(0xFFFFFF);
            g.fillRect(cx - 13, cy - 16, 26, 32);
            g.setColor(0x333333);
            g.drawRect(cx - 13, cy - 16, 26, 32);
        }

        int val = getValue(cardId);
        int suit = getSuit(cardId);
        int mapped = (val >= 0 && val < 13) ? CARD_MAPPING[val] : 0;
        Image rankImg = isRed(cardId) ? imgRankRed : imgRankBlack;
        if (rankImg != null && rankImg.getHeight() >= 117) {
            DataUtils.a(g, rankImg, 0, mapped * 9, 8, 9, 0, cx - 13 + 6, cy - 16 + 7, 3);
        }
        if (cardIcons != null) {
            Image smallSuit = cardIcons[suit + 4];
            Image bigSuit = cardIcons[suit];
            if (smallSuit != null) {
                if (horizontalSuit) {
                    g.drawImage(smallSuit, cx - 13 + 13, cy - 16 + 7, 3);
                } else {
                    g.drawImage(smallSuit, cx - 13 + 6, cy - 16 + 17, 3);
                }
            }
            if (bigSuit != null) {
                g.drawImage(bigSuit, cx - 13 + 17, cy - 16 + 17, 3);
            }
        }
    }

    private static void paintTopLeftCorner(Graphics g, byte cardId, int cx, int cy) {
        int val = getValue(cardId);
        int suit = getSuit(cardId);
        int mapped = (val >= 0 && val < 13) ? CARD_MAPPING[val] : 0;
        byte[] info = CARD_ICON_INFO[mapped];
        if (info.length >= 3 && cardIcons != null) {
            int iconId = info[0];
            if (iconId == 0 || iconId == 4) {
                iconId += suit;
            }
            if (suit == 0 && mapped == 11 && iconId == 0) {
                iconId = 11;
            }
            Image ic = (iconId >= 0 && iconId < cardIcons.length) ? cardIcons[iconId] : null;
            if (ic != null) {
                g.drawImage(ic, cx - 27 + info[1], cy - 36 + info[2], 3);
            }
        }
        Image rankImg = isRed(cardId) ? imgRankRed : imgRankBlack;
        if (rankImg != null && rankImg.getHeight() >= 117) {
            DataUtils.a(g, rankImg, 0, mapped * 9, 8, 9, 0, cx - 27 + 5, cy - 36 + 7, 3);
        }
    }

    /**
     * Vach mau nhom phom, dau hieu bai da an & vien bo goc khi nhac la bai (khong loi goc vuong).
     */
    public static void paintPhomBadge(Graphics g, int phomColor, boolean eaten, boolean lifted, int cx, int cy, boolean small, int animTick) {
        int hw = small ? 13 : 27;
        int hh = small ? 16 : 36;
        int lx = cx - hw;
        int ty = cy - hh;
        int w = hw * 2;
        int h = hh * 2;

        if (phomColor != 0) {
            g.setColor(phomColor);
            if (small) {
                g.fillRect(lx + 2, ty + 12, 6, 2);
            } else {
                g.fillRect(lx + 2, ty + 22, 8, 3);
            }
        }
        if (eaten) {
            drawRoundedHighlight(g, lx + 1, ty + 1, w - 2, h - 2, 3, 0xF59E0B);
            if (!small) {
                g.setColor(0xF59E0B);
                g.fillRect(lx + 2, ty + 27, 8, 3);
            }
        }
        if (lifted) {
            drawRoundedHighlight(g, lx, ty, w, h, small ? 2 : 4, 0xFFEA00);
        }
    }

    /**
     * Ve mui ten vang chuan Avatar (up.png 13x11) chi xuong la bai dang chon;
     * khi dang nhac la bai len de di chuyen/sap xep thi hien them cap mui ten trai/phai (ar2.png).
     */
    public static void paintSelectArrow(Graphics g, int cx, int tipY, boolean lifted, int animTick) {
        ensureAssets();
        int bob = ((animTick / 4) % 2 == 0) ? 0 : 2;
        int ay = tipY - bob;
        if (imgArrowUp != null) {
            // up.png: 13x11, anchor 33 = BOTTOM|HCENTER giong PBoardScr.paintMain
            g.drawImage(imgArrowUp, cx, ay, 33);
        } else {
            g.setColor(0x5C3A00);
            g.fillRect(cx - 5, ay - 8, 11, 2);
            g.setColor(0xFFEA00);
            g.fillRect(cx - 4, ay - 7, 9, 2);
            g.fillRect(cx - 3, ay - 5, 7, 2);
            g.fillRect(cx - 2, ay - 3, 5, 2);
            g.fillRect(cx - 1, ay - 1, 3, 1);
        }
        if (lifted && (animTick % 10 < 7)) {
            int sideY = ay - 6;
            if (imgArrowLR != null && imgArrowLR.getHeight() >= 6) {
                int aw = imgArrowLR.getWidth();
                int ah = Math.min(6, imgArrowLR.getHeight());
                // Mui ten trai (frame 0) va mui ten phai (transform 2 = TRANS_MIRROR)
                DataUtils.a(g, imgArrowLR, 0, 0, aw, ah, 0, cx - 14, sideY, 3);
                DataUtils.a(g, imgArrowLR, 0, 0, aw, ah, 2, cx + 14, sideY, 3);
            } else {
                g.setColor(0xFFEA00);
                g.drawLine(cx - 11, sideY - 3, cx - 15, sideY);
                g.drawLine(cx - 15, sideY, cx - 11, sideY + 3);
                g.drawLine(cx + 11, sideY - 3, cx + 15, sideY);
                g.drawLine(cx + 15, sideY, cx + 11, sideY + 3);
            }
        }
    }

    // ==================== FONT BAY GOC CHUAN AVATAR (KHONG HOP NEN) ====================

    /** Ve so tien bay (+10000 / -40000) bang font number (f_number.png) goc cua Avatar. */
    public static void drawAvatarNumber(Graphics g, String text, int cx, int y) {
        ensureAssets();
        if (text == null || text.length() == 0) return;
        if (imgFontNumber == null) {
            FontRenderer.e.a(g, text, cx, y, 2);
            return;
        }
        drawBitmapFontCentered(g, imgFontNumber, AVT_NUM_CHARS, AVT_NUM_W, text, cx, y, false);
    }

    /** Ve chu su kien lon (AN CHOT! X4, U!, CHAY!, HA PHOM!) bang font big (f_big.png) goc cua Avatar. */
    public static void drawAvatarBig(Graphics g, String text, int cx, int y) {
        ensureAssets();
        if (text == null || text.length() == 0) return;
        String up = toUpperVi(text);
        if (imgFontBig == null) {
            FontRenderer.f.a(g, up, cx, y, 2);
            return;
        }
        drawBitmapFontCentered(g, imgFontBig, AVT_BIG_CHARS, AVT_BIG_W, up, cx, y, true);
    }

    /** Chuan hoa nhan su kien / bo bai sang chu thuong co dau dep mat cho font nho Avatar (khong bi "8 ĐiểM"). */
    public static String prettyLabel(String s) {
        if (s == null || s.length() == 0) return "";
        String out = replaceAll(s, "ĐIỂM", "điểm");
        out = replaceAll(out, "SÁP", "Sáp");
        out = replaceAll(out, "LIÊNG", "Liêng");
        out = replaceAll(out, "ẢNH", "Ảnh");
        out = replaceAll(out, "ĂN CHỐT! x4", "Ăn chốt x4");
        out = replaceAll(out, "ĂN CHỐT!", "Ăn chốt");
        out = replaceAll(out, "ĂN BÀI!", "Ăn bài");
        out = replaceAll(out, "ĂN BÀI", "Ăn bài");
        out = replaceAll(out, "HẠ PHỎM!", "Hạ phỏm");
        out = replaceAll(out, "GỬI BÀI!", "Gửi bài");
        out = replaceAll(out, "CHIA BÀI!", "Chia bài");
        out = replaceAll(out, "TẤT TAY!", "Tất tay");
        out = replaceAll(out, "ÚP BÀI", "Úp bài");
        out = replaceAll(out, "THẮNG TRẮNG!", "Thắng trắng");
        out = replaceAll(out, "Ù ĐỀN!", "Ù đền");
        out = replaceAll(out, "Ù TRÒN!", "Ù tròn");
        out = replaceAll(out, "CHÁY!", "Cháy");
        out = replaceAll(out, "TỐ!", "Tố");
        out = replaceAll(out, "THEO", "Theo");
        out = replaceAll(out, "XEM", "Xem");
        return out;
    }

    private static String replaceAll(String src, String from, String to) {
        int idx = src.indexOf(from);
        if (idx < 0) return src;
        StringBuffer sb = new StringBuffer();
        int start = 0;
        while (idx >= 0) {
            sb.append(src.substring(start, idx)).append(to);
            start = idx + from.length();
            idx = src.indexOf(from, start);
        }
        sb.append(src.substring(start));
        return sb.toString();
    }

    /** Ve chu vien trang/den nho (f_border.png) goc cua Avatar cho thong bao ngan tren ban. */
    public static void drawAvatarBorder(Graphics g, String text, int cx, int y) {
        ensureAssets();
        if (text == null || text.length() == 0) return;
        String clean = prettyLabel(text);
        if (imgFontBorder == null) {
            FontRenderer.e.a(g, clean, cx, y, 2);
            return;
        }
        drawBitmapFontCentered(g, imgFontBorder, AVT_BORDER_CHARS, AVT_BORDER_W, clean, cx, y, true);
    }

    /** Ve chu vang nho (f_yellow.png) hoac do nho (f_red.png) goc cua Avatar. */
    public static void drawAvatarSmall(Graphics g, String text, int cx, int y, boolean red) {
        ensureAssets();
        if (text == null || text.length() == 0) return;
        Image img = red ? imgFontRed : imgFontYellow;
        if (img == null) {
            FontRenderer.e.a(g, text, cx, y, 2);
            return;
        }
        drawBitmapFontCentered(g, img, AVT_SMALL_CHARS, AVT_SMALL_W, text.toLowerCase(), cx, y, false);
    }

    private static int resolveBitmapCharIndex(String chars, char ch) {
        int idx = chars.indexOf(ch);
        if (idx >= 0) return idx;
        int viUp = VI_UPPER.indexOf(ch);
        if (viUp >= 0) {
            idx = chars.indexOf(VI_LOWER.charAt(viUp));
            if (idx >= 0) return idx;
        }
        int viLo = VI_LOWER.indexOf(ch);
        if (viLo >= 0) {
            idx = chars.indexOf(VI_UPPER.charAt(viLo));
            if (idx >= 0) return idx;
        }
        char lo = Character.toLowerCase(ch);
        if (lo != ch) {
            idx = chars.indexOf(lo);
            if (idx >= 0) return idx;
        }
        char up = Character.toUpperCase(ch);
        if (up != ch) {
            idx = chars.indexOf(up);
            if (idx >= 0) return idx;
        }
        return -1;
    }

    private static void drawBitmapFontCentered(Graphics g, Image img, String chars, byte[] widths, String text, int cx, int y, boolean hasSpace) {
        int glyphCount = chars.length();
        if (glyphCount <= 0) return;
        int imgW = img.getWidth();
        int imgH = img.getHeight();
        int cellH = imgH / glyphCount;
        if (cellH <= 0) return;

        int totalW = 0;
        int spaceW = hasSpace ? (widths[0] >> 1) : 4;
        for (int i = 0; i < text.length(); ++i) {
            char ch = text.charAt(i);
            if (ch == ' ') {
                totalW += spaceW;
            } else {
                int idx = resolveBitmapCharIndex(chars, ch);
                if (idx >= 0 && idx < widths.length) {
                    totalW += widths[idx];
                } else if (ch == '.') {
                    totalW += 4;
                }
            }
        }
        int x = cx - (totalW >> 1);
        for (int i = 0; i < text.length(); ++i) {
            char ch = text.charAt(i);
            if (ch == ' ') {
                x += spaceW;
                continue;
            }
            int idx = resolveBitmapCharIndex(chars, ch);
            if (idx >= 0 && idx < widths.length) {
                int sy = idx * cellH;
                if (sy + cellH <= imgH) {
                    DataUtils.a(g, img, 0, sy, imgW, cellH, 0, x, y, 20);
                }
                x += widths[idx];
            } else if (ch == '.') {
                g.setColor(0x5C3A00);
                g.fillRect(x, y + cellH - 4, 3, 3);
                g.setColor(0xFFEA00);
                g.fillRect(x + 1, y + cellH - 3, 1, 1);
                x += 4;
            }
        }
    }

    private static String toUpperVi(String s) {
        StringBuffer sb = new StringBuffer(s.length());
        for (int i = 0; i < s.length(); ++i) {
            char c = s.charAt(i);
            int vi = VI_LOWER.indexOf(c);
            if (vi >= 0) {
                sb.append(VI_UPPER.charAt(vi));
            } else if (c >= 'a' && c <= 'z') {
                sb.append((char)(c - 32));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Ve vien chu nhat cat 4 goc bo tron (radius r) de om sat mep la bai Avatar. */
    private static void drawRoundedHighlight(Graphics g, int x, int y, int w, int h, int r, int color) {
        g.setColor(color);
        // 4 canh thang (bo qua r px o moi goc)
        g.fillRect(x + r, y, w - r * 2 + 1, 1);
        g.fillRect(x + r, y + h, w - r * 2 + 1, 1);
        g.fillRect(x, y + r, 1, h - r * 2 + 1);
        g.fillRect(x + w, y + r, 1, h - r * 2 + 1);
        // 4 duong cheo goc bo tron
        for (int i = 1; i < r; ++i) {
            int j = r - i;
            g.fillRect(x + i, y + j, 1, 1);
            g.fillRect(x + w - i, y + j, 1, 1);
            g.fillRect(x + i, y + h - j, 1, 1);
            g.fillRect(x + w - i, y + h - j, 1, 1);
        }
    }
}
