package tab.tab3;

import javax.microedition.lcdui.Image;

/**
 * Ve pixel-art 18x18 cho toan bo 14 Item Biet doi (7 loai x 2 cap bac):
 * - Cap I (ID 1..7):  x2 EXP, +5% May man, +5% Dong doi, +5% Phong thu, +5% POW, +5% HP, +5% Sat thuong.
 * - Cap II (ID 8..14): x3 EXP, +10% May man, +10% Dong doi, +10% Phong thu, +10% POW, +10% HP, +10% Sat thuong
 *   (co hao quang vang hoang kim + vien ngoc noi bat de phan biet ngay).
 * Su dung Image.createRGBImage(...) nen hien thi sac net dong nhat tren ca J2ME lan LibGDX (PC/Android/iOS).
 */
public final class ClanItemIconArt {
    public static final int ICON_SIZE = 18;
    private static final Image[] CACHE = new Image[14];

    private ClanItemIconArt() {
    }

    /** Tra ve icon pixel-art 18x18 ung voi item biet doi (theo ID 1..14 hoac tu khoa ten). */
    public static Image getIcon(int clanShopId, String name) {
        int idx = resolveIndex(clanShopId, name);
        if (CACHE[idx] == null) {
            CACHE[idx] = buildIcon(idx);
        }
        return CACHE[idx];
    }

    public static int resolveIndex(int clanShopId, String name) {
        if (clanShopId >= 1 && clanShopId <= 14) {
            return clanShopId - 1;
        }
        String low = (name != null) ? name.toLowerCase() : "";
        boolean tier2 = (low.indexOf("10%") >= 0 || low.indexOf("x3") >= 0 || low.indexOf("15%") >= 0 || low.indexOf("20%") >= 0);
        int base = 3; // mac dinh khien
        if (low.indexOf("xp") >= 0 || low.indexOf("kinh nghi") >= 0) {
            base = 0;
        } else if (low.indexOf("may m") >= 0 || low.indexOf("luck") >= 0) {
            base = 1;
        } else if (low.indexOf("\u0111\u1ed3ng \u0111\u1ed9i") >= 0 || low.indexOf("dong doi") >= 0 || low.indexOf("team") >= 0) {
            base = 2;
        } else if (low.indexOf("ph\u00f2ng th\u1ee7") >= 0 || low.indexOf("phong thu") >= 0 || low.indexOf("gi\u00e1p") >= 0 || low.indexOf("def") >= 0) {
            base = 3;
        } else if (low.indexOf("pow") >= 0) {
            base = 4;
        } else if (low.indexOf("m\u00e1u") >= 0 || low.indexOf("hp") >= 0) {
            base = 5;
        } else if (low.indexOf("s\u00e1t th\u01b0\u01a1ng") >= 0 || low.indexOf("sat thuong") >= 0 || low.indexOf("t\u1ea5n c\u00f4ng") >= 0 || low.indexOf("atk") >= 0) {
            base = 6;
        } else if (clanShopId > 0) {
            base = (clanShopId - 1) % 7;
            tier2 = ((clanShopId - 1) / 7) > 0;
        }
        return base + (tier2 ? 7 : 0);
    }

    private static Image buildIcon(int idx) {
        int kind = idx % 7;
        boolean tier2 = idx >= 7;
        String[] rows = getPattern(kind);
        int[] palette = getPalette(kind, tier2);
        int[] rgb = new int[ICON_SIZE * ICON_SIZE];

        // Hao quang nen nhe cho cap II (hoang kim ruc ro)
        if (tier2) {
            drawTier2Aura(rgb);
        }

        for (int y = 0; y < ICON_SIZE; ++y) {
            String row = rows[y];
            for (int x = 0; x < ICON_SIZE; ++x) {
                char c = row.charAt(x);
                int color = mapChar(c, palette);
                if (color != 0) {
                    rgb[y * ICON_SIZE + x] = color;
                }
            }
        }

        // Cham sao vang nho o goc tren trai cho item Cap II de nhan dien tuc thi
        if (tier2) {
            setPx(rgb, 2, 1, 0xFFFFF59D);
            setPx(rgb, 1, 2, 0xFFFFD54F);
            setPx(rgb, 2, 2, 0xFFFFFFFF);
            setPx(rgb, 3, 2, 0xFFFFD54F);
            setPx(rgb, 2, 3, 0xFFFFB300);
        }

        return Image.createRGBImage(rgb, ICON_SIZE, ICON_SIZE, true);
    }

    private static void drawTier2Aura(int[] rgb) {
        // Vong hao quang vang mem phia sau vat pham Cap II
        for (int y = 1; y < ICON_SIZE - 1; ++y) {
            for (int x = 1; x < ICON_SIZE - 1; ++x) {
                int dx = x * 2 - (ICON_SIZE - 1);
                int dy = y * 2 - (ICON_SIZE - 1);
                int d2 = dx * dx + dy * dy;
                if (d2 <= 185) {
                    int alpha = (d2 <= 95) ? 0x55 : 0x2B;
                    rgb[y * ICON_SIZE + x] = (alpha << 24) | 0xFFD54F;
                }
            }
        }
    }

    private static void setPx(int[] rgb, int x, int y, int col) {
        if (x >= 0 && x < ICON_SIZE && y >= 0 && y < ICON_SIZE) {
            rgb[y * ICON_SIZE + x] = col;
        }
    }

    private static int mapChar(char c, int[] p) {
        // p[0]=outline, p[1]=dark, p[2]=mid, p[3]=light, p[4]=highlight, p[5]=accent1, p[6]=accent2, p[7]=gold/trim
        switch (c) {
            case 'K': return p[0];
            case 'D': return p[1];
            case 'M': return p[2];
            case 'L': return p[3];
            case 'H': return p[4];
            case 'A': return p[5];
            case 'B': return p[6];
            case 'G': return p[7];
            case 'W': return 0xFFFFFFFF;
            default:  return 0;
        }
    }

    private static int[] getPalette(int kind, boolean tier2) {
        switch (kind) {
            case 0: // EXP: Sao / Binh tinh hoa (Cap I xanh lam, Cap II vang hoang kim)
                return tier2
                        ? new int[]{0xFF3E2200, 0xFFB86B00, 0xFFFFA000, 0xFFFFD54F, 0xFFFFF8E1, 0xFF00E5FF, 0xFF0091EA, 0xFFFFECB3}
                        : new int[]{0xFF0A2444, 0xFF1565C0, 0xFF29B6F6, 0xFF81D4FA, 0xFFE1F5FE, 0xFFFFD54F, 0xFFFF8F00, 0xFFE0F7FA};
            case 1: // May man: Co 4 la ngoc luc bao (Cap II co vien vang + nhu vang)
                return tier2
                        ? new int[]{0xFF1B3B0A, 0xFF1B8A2F, 0xFF00E676, 0xFF69F0AE, 0xFFE8FFF2, 0xFFFFD54F, 0xFFFF8F00, 0xFFFFF59D}
                        : new int[]{0xFF0D2E14, 0xFF2E7D32, 0xFF4CAF50, 0xFF81C784, 0xFFC8E6C9, 0xFF8BC34A, 0xFF33691E, 0xFFFFE082};
            case 2: // Dong doi: Co chien / Huy hieu doi (Cap I xanh quan doi, Cap II do hoang gia)
                return tier2
                        ? new int[]{0xFF3E1212, 0xFF9A1B1B, 0xFFE53935, 0xFFFF7043, 0xFFFFCCBC, 0xFFFFD54F, 0xFFFFA000, 0xFFFFF59D}
                        : new int[]{0xFF0E233A, 0xFF194B80, 0xFF2196F3, 0xFF64B5F6, 0xFFBBDEFB, 0xFFFFCA28, 0xFFB87A00, 0xFFE3F2FD};
            case 3: // Phong thu: Khien thep / Khien Hoang Kim Aegis
                return tier2
                        ? new int[]{0xFF3A2404, 0xFFA66B08, 0xFFE6A214, 0xFFFFD54F, 0xFFFFF8DC, 0xFF29B6F6, 0xFF0277BD, 0xFFFFFDE7}
                        : new int[]{0xFF152536, 0xFF455A64, 0xFF78909C, 0xFFB0BEC5, 0xFFECEFF1, 0xFF42A5F5, 0xFF1565C0, 0xFFFFD54F};
            case 4: // POW: Qua cau set lua nang luong (Cap I cam-vang, Cap II do-tim-vang sieu cap)
                return tier2
                        ? new int[]{0xFF3A0A1E, 0xFFC2185B, 0xFFFF3D00, 0xFFFFAB00, 0xFFFFFF8D, 0xFFFFEA00, 0xFFFF6D00, 0xFFFFFFFF}
                        : new int[]{0xFF3D1605, 0xFFBF360C, 0xFFFF6D00, 0xFFFFB74D, 0xFFFFF3E0, 0xFFFFEA00, 0xFFF57F17, 0xFFFFF59D};
            case 5: // HP: Trai tim / Binh mau ruby (Cap II trai tim canh vang)
                return tier2
                        ? new int[]{0xFF4A0614, 0xFFB71C1C, 0xFFFF1744, 0xFFFF6E7F, 0xFFFFD6DC, 0xFFFFD54F, 0xFFFFA000, 0xFFFFF8E1}
                        : new int[]{0xFF3F0B14, 0xFF9E1C28, 0xFFE53935, 0xFFEF5350, 0xFFFFCDD2, 0xFFCFD8DC, 0xFF78909C, 0xFFFFFFFF};
            default: // Sat thuong (ATK): Kiem chien sac ben (Cap I thep do, Cap II kiem lua vang)
                return tier2
                        ? new int[]{0xFF3A1204, 0xFFD84315, 0xFFFF9100, 0xFFFFD740, 0xFFFFFFE0, 0xFFFF1744, 0xFF880E4F, 0xFFFFF59D}
                        : new int[]{0xFF1B2430, 0xFF607D8B, 0xFFB0BEC5, 0xFFECEFF1, 0xFFFFFFFF, 0xFFE53935, 0xFF8E2424, 0xFFFFCA28};
        }
    }

    private static String[] getPattern(int kind) {
        switch (kind) {
            case 0: // EXP: Ngon sao 5 canh phat sang + vien ngoc trung tam
                return new String[]{
                    "........KK........",
                    ".......KHK........",
                    ".......KHLK.......",
                    "......KHLMLK......",
                    "......KLMMLK......",
                    ".KKKKKKLMMLKKKKKK.",
                    "KHHLLLLAMALLLLMMK.",
                    ".KLLMMAAAAAMMDDK..",
                    "..KLMMABBBAMMDDK..",
                    "...KMMABBBAMDDK...",
                    "....KMMAAAMDDK....",
                    "...KLMMMMMMMDDK...",
                    "...KLMMLKLMDDDK...",
                    "..KLMMK...KMDDDK..",
                    "..KMLK.....KDDDK..",
                    ".KMDK.......KDDK..",
                    ".KKK.........KKK..",
                    ".................."
                };
            case 1: // May man: Co 4 la ngoc luc bao + cuong cong
                return new String[]{
                    "..................",
                    "....KKKK..KKKK....",
                    "...KHLMLKKLMLDK...",
                    "..KHLMMMLKMMMDK...",
                    "..KHMMMMKKMMMMDK..",
                    "..KLMMMMKKMMMMDK..",
                    "...KMMMGKKGMMDK...",
                    ".KKKKKKGGGGKKKKKK.",
                    "KHLMMMGGWWGGMMMDK.",
                    "KHMMMMGGWWGGMMMMDK",
                    "KLMMMMGGAAGGMMMMDK",
                    ".KMMMMMGGGGMMMMDK.",
                    "..KKKKKKGAKKKKKK..",
                    "......KKGAK.......",
                    ".......KDAK.......",
                    "........KDAK......",
                    ".........KKK......",
                    ".................."
                };
            case 2: // Dong doi: La co chien quan doan tung bay + sao vang giua
                return new String[]{
                    "..KK..............",
                    ".KGGK.............",
                    ".KGGKKKKKKKKKKKK..",
                    "..KGKHHLLLLLLMMK..",
                    "..KGKHLMMGGMMMMDK.",
                    "..KGKLMGGGGGGMMDK.",
                    "..KGKLMMGGGGMMMDK.",
                    "..KGKLMMMGGMMMMDK.",
                    "..KGKLMMGGGGMMMDK.",
                    "..KGKLLMMMMMMMDK..",
                    "..KGKDDMMMMMMMMDK.",
                    "..KGKKKKKKKKKKKK..",
                    "..KGK.............",
                    "..KGK.............",
                    "..KGK.............",
                    ".KGGGK............",
                    ".KKKKK............",
                    ".................."
                };
            case 3: // Phong thu: Khien kien co co vien vang + ngoc giua
                return new String[]{
                    "..................",
                    "...KKKKKKKKKKKK...",
                    "..KGGHHHHHHHHGGK..",
                    ".KGKLLLLLLLLMMKGK.",
                    ".KGKLLMMAAAMMKKGK.",
                    ".KGKLMAAWWAAAMKGK.",
                    ".KGKLMAAWWAAAMKGK.",
                    ".KGKLMMABBBAMMKGK.",
                    ".KGKLMMAABBAAMKGK.",
                    "..KGKLMMAABAMKGK..",
                    "..KGKLMMMMMMMKGK..",
                    "...KGKLLMMMMKGK...",
                    "...KGKDDMMMMKGK...",
                    "....KGKDDDDKGK....",
                    ".....KGKDDKGK.....",
                    "......KGKKGK......",
                    ".......KKKK.......",
                    ".................."
                };
            case 4: // POW: Qua cau lua + tia set vang ruc
                return new String[]{
                    ".........KK.......",
                    "........KAK.......",
                    ".......KAAK..KK...",
                    "......KAAAK.KHK...",
                    "....KKAAWWK.KHLK..",
                    "...KHLLAAWK.KLMK..",
                    "..KHLLAAAAKKLMMK..",
                    ".KHLMMAAWWWAAAMDK.",
                    ".KHMMMAAWWWAAAMDK.",
                    ".KLMAAAAWWAAAAADK.",
                    ".KLMAAAWWWAAAMDDK.",
                    "..KMMAAWWAAAMDDK..",
                    "..KMMMAAAAAMMDDK..",
                    "...KMMAAAAMMDDK...",
                    "....KMMAAAMDDK....",
                    ".....KMMMMDDK.....",
                    "......KKKKKK......",
                    ".................."
                };
            case 5: // HP: Trai tim ruby bong dep + doi canh / vien vang
                return new String[]{
                    "..................",
                    "..................",
                    "..KKKK......KKKK..",
                    ".KHHLLK....KLLMMK.",
                    "KHHWWLLK..KLLMMMMK",
                    "KHWWHLLK..KLLMMMMK",
                    "KHLLLLLLKKLLMMMMDK",
                    "KLLLLLLLLLLMMMMDDK",
                    "KLLMMMMMMMMMMMDDDK",
                    ".KLMMMMMMMMMMDDDDK",
                    ".KMMMMMMMMMMMDDDDK",
                    "..KMMMMMMMMMDDDDK.",
                    "...KMMMMMMMDDDDK..",
                    "....KMMMMMDDDDK...",
                    ".....KMMMDDDDK....",
                    "......KMDDDDK.....",
                    ".......KDDDK......",
                    "........KKK......."
                };
            default: // Sat thuong (ATK): Thanh kiem chien cheo sac ben + chuoi vang ngoc
                return new String[]{
                    ".............KKKK.",
                    "............KHHWK.",
                    "...........KHHWLK.",
                    "..........KHHWLLK.",
                    ".........KHHWLLMK.",
                    "........KHHWLLMK..",
                    ".......KHHWLLMK...",
                    "......KHHWLLMK....",
                    "..KK.KHHWLLMK.....",
                    ".KGGKKHWLLMK......",
                    "..KGGGWLLMK.......",
                    "...KGGGGMK........",
                    "..KGAGGGGKK.......",
                    ".KGAAGGKGGGK......",
                    ".KGBAGK..KK.......",
                    ".KGGGK............",
                    "..KKK.............",
                    ".................."
                };
        }
    }
}
