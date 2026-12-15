package tab.tab4;

import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Bo ve sprite Pixel-Art dong cho 8 loai Pet (4 he: Dame, Mau, Dong Doi, Thu)
 * va icon 3 o trang bi Pet (Vu khi / Giap / Phu hieu).
 * Su dung Image.createRGBImage co cache de chay muot tren ca J2ME lan LibGDX (PC/Android/iOS)
 * khong phu thuoc file PNG ngoai.
 */
public final class PetSprite {

    private static final int PET_COUNT = 8;
    private static final int EVO_STAGES = 4;
    private static final int EQUIP_COUNT = 3;
    private static final int SPRITE_W = 16;
    private static final int SPRITE_H = 16;

    // Anh PNG da ma hoa tai tu server qua RemoteImageManager (res_protected/pet/*.png, CMD -80)
    private static final Image[] petPngCache = new Image[PET_COUNT];
    private static final Image[][] petStagePngCache = new Image[PET_COUNT][EVO_STAGES];
    private static final Image[] equipPngCache = new Image[EQUIP_COUNT];

    // Cache hao quang tron mem (4 he x 3 nhip), hao quang Than Thu vang doi (4 he x 3 nhip), bong do elip mem, be dung preview
    private static final Image[][] auraRingCache = new Image[4][3];
    private static final Image[][] godAuraCache = new Image[4][3];
    private static final Image[] pedestalCache = new Image[4];
    private static Image shadowBabyImg;
    private static Image shadowSmallImg;
    private static Image shadowLargeImg;
    private static Image shadowGiantImg;

    // Fallback cache sprite [templateId][frame 0..1][dir 0=trai, 1=phai]
    private static final Image[][][] petCache = new Image[PET_COUNT][2][2];
    // Fallback cache icon trang bi [slot 0..2][rarity 0..2]
    private static final Image[][] equipIconCache = new Image[3][3];

    // 4 mau dai dien he: 0=Dame, 1=Mau, 2=DongDoi, 3=Thu
    private static final int[][] PET_PALETTES = new int[][]{
        // {bodyMain, bodyDark, belly/accent, eye/glow, wing/crest}
        {0xFFE64A19, 0xFF8C1D0B, 0xFFFFCA28, 0xFFFFFF8D, 0xFFFF7043}, // 0: Hoa Long Con (Dame)
        {0xFFD50000, 0xFF7F0000, 0xFFFFD54F, 0xFFFFFFFF, 0xFFFF9100}, // 1: Phuong Hoang Lua (Dame Legend)
        {0xFF2E7D32, 0xFF1B5E20, 0xFFA5D6A7, 0xFF69F0AE, 0xFF66BB6A}, // 2: Rua Ngoc Luc (Mau)
        {0xFF00BFA5, 0xFF00695C, 0xFFE0F2F1, 0xFFB9F6CA, 0xFFFFD54F}, // 3: Linh Loc Sinh Luc (Mau Legend)
        {0xFF29B6F6, 0xFF0277BD, 0xFFE1F5FE, 0xFFFFF59D, 0xFF81D4FA}, // 4: Tinh Linh Anh Sang (Dong Doi)
        {0xFFFFF8E1, 0xFFC5CAE9, 0xFFFFD54F, 0xFF40C4FF, 0xFFFFFFFF}, // 5: Thien Than Ho Menh (Dong Doi Legend)
        {0xFF8D6E63, 0xFF4E342E, 0xFFFFB300, 0xFFFFE082, 0xFFBCAAA4}, // 6: Golem Da Nho (Thu)
        {0xFFCFD8DC, 0xFF546E7A, 0xFFFFB300, 0xFF80D8FF, 0xFFFFD54F}  // 7: Ky Lan Thiet Giap (Thu Legend)
    };

    // Pixel art 16x16: '.'=transparent, 'O'=outline, 'M'=main, 'D'=dark, 'A'=accent/belly, 'E'=eye/glow, 'W'=wing/crest
    // 4 nhom hinh dang rieng biet theo he (2 frame vo canh/bay len xuong)
    private static final String[] SHAPE_DRAGON_F0 = new String[]{
        "....OO....OO....",
        "...OWWO..OWWO...",
        "..OWMOO..OOMWO..",
        "..OOOMMMMMMOO...",
        "...OMMMMMMMMO...",
        "..OMMEOMMMEMMO..",
        ".OWWMMMMMMMMMO..",
        "OWWWOMMAAAMMMO..",
        ".OO.OMMAAAMMDDO.",
        "....OMMMMMMDOOO.",
        "....ODMMMMDDOWO.",
        "....ODDOMMDO.OO.",
        ".....OO..OO.....",
        "................",
        "................",
        "................"
    };

    private static final String[] SHAPE_DRAGON_F1 = new String[]{
        "................",
        "....OO....OO....",
        "...OWWO..OWWO...",
        "...OOMMMMMMOO...",
        "..OWOMMMMMMMO...",
        ".OWWMEOMMMEMMO..",
        "OWWWMMMMMMMMMO..",
        ".OO.OMMAAAMMMO..",
        "....OMMAAAMMDDO.",
        "....OMMMMMMDOOO.",
        "....ODMMMMDDOWO.",
        "....ODDOMMDO.OO.",
        ".....OO..OO.....",
        "................",
        "................",
        "................"
    };

    private static final String[] SHAPE_TURTLE_F0 = new String[]{
        "................",
        ".....OOOOOO.....",
        "...OOWWWWWWO....",
        "..OWWMWWWMWWO...",
        ".OWMMMWWWMMMWO..",
        ".OMMMMEEEMMMMO..",
        ".ODDDDDDDDDDDOOO",
        "OOAAAAAAAAAAAMMO",
        "OMAAAAAAAAAAEMMO",
        ".OOAAAAAAAAMMMO.",
        "..ODDDMMMMDDDO..",
        "..OODO....ODOO..",
        "...OO......OO...",
        "................",
        "................",
        "................"
    };

    private static final String[] SHAPE_TURTLE_F1 = new String[]{
        ".....OOOOOO.....",
        "...OOWWWWWWO....",
        "..OWWMWWWMWWO...",
        ".OWMMMWWWMMMWO..",
        ".OMMMMEEEMMMMO..",
        ".ODDDDDDDDDDDOOO",
        "OOAAAAAAAAAAAMMO",
        "OMAAAAAAAAAAEMMO",
        ".OOAAAAAAAAMMMO.",
        "..ODDDMMMMDDDO..",
        "...OODO..ODOO...",
        "....OO....OO....",
        "................",
        "................",
        "................",
        "................"
    };

    private static final String[] SHAPE_FAIRY_F0 = new String[]{
        ".....OOOOOO.....",
        "....OEEEEEEO....",
        ".....OOOOOO.....",
        ".OOO.OAAAAO.OOO.",
        "OWWWOOMMMMOOWWWO",
        "OWWWMMEOOMEMWWWO",
        ".OWWMMMMMMMMWWO.",
        "..OOMMAAAMMMOO..",
        "...OMMAAAMMMO...",
        "...ODMMMMMMDO...",
        "....ODAMMMDO....",
        ".....ODDDDO.....",
        "......OEEO......",
        ".......OO.......",
        "................",
        "................"
    };

    private static final String[] SHAPE_FAIRY_F1 = new String[]{
        "....OOOOOOOO....",
        "...OEEEEEEEEO...",
        "....OOOOOOOO....",
        ".....OAAAAO.....",
        "..OOOOMMMMOOOO..",
        ".OWWMMEOOMEMWWO.",
        "OWWWMMMMMMMMWWWO",
        ".OOOMMAAAMMMOOO.",
        "...OMMAAAMMMO...",
        "...ODMMMMMMDO...",
        "....ODAMMMDO....",
        ".....ODDDDO.....",
        "......OEEO......",
        ".......OO.......",
        "................",
        "................"
    };

    private static final String[] SHAPE_GOLEM_F0 = new String[]{
        "......OOOO......",
        "....OOWWWWOO....",
        "...OWMMMMMMWO...",
        "..OMMMMMMMMMMO..",
        "..OMMEOMMMEMMO..",
        ".OOMMMMMMMMMMOO.",
        "OWDOMMMAAAMMMDW.",
        "OWDOMMAEEAMMMDW.",
        ".OODMMMAAAMMMDO.",
        "..ODDDDDDDDDDO..",
        "..ODMMDOODMMDO..",
        "..ODDDDOODDDDO..",
        "...OOOO..OOOO...",
        "................",
        "................",
        "................"
    };

    private static final String[] SHAPE_GOLEM_F1 = new String[]{
        "................",
        "......OOOO......",
        "....OOWWWWOO....",
        "...OWMMMMMMWO...",
        "..OMMMMMMMMMMO..",
        "..OMMEOMMMEMMO..",
        ".OOMMMMMMMMMMOO.",
        "OWDOMMMAAAMMMDW.",
        "OWDOMMAEEAMMMDW.",
        ".OODMMMAAAMMMDO.",
        "..ODDDDDDDDDDO..",
        "..ODMMDOODMMDO..",
        "...OOOO..OOOO...",
        "................",
        "................",
        "................"
    };

    private PetSprite() {
    }

    /** Nhan du lieu PNG tu server (kind: 0 = pet0..7, 1 = equip0..2, 2 = pet{id}_s{stage}). */
    public static void onPngAssetReceived(int kind, int id, byte[] pngBytes) {
        if (pngBytes == null || pngBytes.length == 0) {
            return;
        }
        try {
            Image img = Image.createImage(pngBytes, 0, pngBytes.length);
            if (img == null) return;
            if (kind == 0 && id >= 0 && id < PET_COUNT) {
                petPngCache[id] = img;
            } else if (kind == 1 && id >= 0 && id < EQUIP_COUNT) {
                equipPngCache[id] = img;
            } else if (kind == 2 && id >= 0 && id < PET_COUNT * EVO_STAGES) {
                petStagePngCache[id / EVO_STAGES][id % EVO_STAGES] = img;
            }
        } catch (Throwable ignored) {
        }
    }

    private static Image loadRemotePetImage(String path) {
        try {
            Image img = RemoteImageManager.getImage(path);
            if (img != null && RemoteImageManager.isReady(path) && img != RemoteImageManager.getPlaceholder()) {
                return img;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Image getPetStagePng(int templateId, int evoStage) {
        if (templateId < 0 || templateId >= PET_COUNT) return null;
        int st = evoStage < 0 ? 0 : (evoStage >= EVO_STAGES ? EVO_STAGES - 1 : evoStage);
        Image img = petStagePngCache[templateId][st];
        if (img != null) return img;
        img = loadRemotePetImage("/pet/pet" + templateId + "_s" + st + ".png");
        if (img != null) {
            petStagePngCache[templateId][st] = img;
            return img;
        }
        return getPetPng(templateId);
    }

    private static Image getPetPng(int templateId) {
        if (templateId < 0 || templateId >= PET_COUNT) return null;
        Image img = petPngCache[templateId];
        if (img != null) return img;
        img = loadRemotePetImage("/pet/pet" + templateId + ".png");
        if (img != null) {
            petPngCache[templateId] = img;
        }
        return img;
    }

    private static Image getEquipPng(int equipTemplateId) {
        if (equipTemplateId < 0 || equipTemplateId >= EQUIP_COUNT) return null;
        Image img = equipPngCache[equipTemplateId];
        if (img != null) return img;
        img = loadRemotePetImage("/pet/equip" + equipTemplateId + ".png");
        if (img != null) {
            equipPngCache[equipTemplateId] = img;
        }
        return img;
    }

    // Quy dao nhap nho sin 16 buoc muot ma cho Pet bay (0,1,4,5) va Pet di bo (2,3,6,7)
    private static final int[] FLY_BOB_CURVE = new int[]{0, -1, -2, -3, -4, -4, -4, -3, -2, -1, 0, 1, 1, 1, 1, 0};
    private static final int[] WALK_BOB_CURVE = new int[]{0, -1, -2, -1, 0, 0, -1, 0};
    private static final int[] ORBIT_COS = new int[]{14, 13, 10, 5, 0, -5, -10, -13, -14, -13, -10, -5, 0, 5, 10, 13};
    private static final int[] ORBIT_SIN = new int[]{0, 3, 5, 6, 7, 6, 5, 3, 0, -3, -5, -6, -7, -6, -5, -3};

    private static boolean isFlyingPet(int safeId) {
        return safeId == 0 || safeId == 1 || safeId == 4 || safeId == 5;
    }

    /**
     * Ve Pet dang bay/di theo tai toa do (cx, cy) voi huong dir (0=trai, 2=phai).
     */
    public static void paintPet(Graphics g, int templateId, int petType, int level, int equipCount,
                                int cx, int cy, int dir, int tick, boolean drawShadow, boolean showBadge) {
        paintPet(g, templateId, petType, level, equipCount, 0, cx, cy, dir, tick, drawShadow, showBadge, false);
    }

    public static void paintPet(Graphics g, int templateId, int petType, int level, int equipCount,
                                int cx, int cy, int dir, int tick, boolean drawShadow, boolean showBadge, boolean moving) {
        paintPet(g, templateId, petType, level, equipCount, 0, cx, cy, dir, tick, drawShadow, showBadge, moving);
    }

    /**
     * Ve Pet theo dung giai doan tien hoa (0=So sinh 20px -> 1=Thieu nien 26px -> 2=Truong thanh 32px -> 3=Than Thu 42px),
     * animation 4 frame muot ma, hao quang & hat nang luong tang manh theo bac tien hoa.
     */
    public static void paintPet(Graphics g, int templateId, int petType, int level, int equipCount, int evoStage,
                                int cx, int cy, int dir, int tick, boolean drawShadow, boolean showBadge, boolean moving) {
        if (g == null || templateId < 0) {
            return;
        }
        int safeId = templateId % PET_COUNT;
        if (safeId < 0) safeId = 0;
        int starStage = evoStage < 0 ? 0 : (evoStage > PetData.MAX_EVOLUTION_STAGE ? PetData.MAX_EVOLUTION_STAGE : evoStage);
        // Anh xa 0..5* -> 4 hinh thai sprite (0=Trung, 1=Be, 2=Chien thu, 3=Than thu)
        int st = PetData.getEvoSpriteStage(starStage);

        // Giai doan So sinh (Stage 0 = Trung Linh Thu) nam tren mat dat nhay nay chu khong bay cao
        boolean flyer = (st > 0) && isFlyingPet(safeId);
        int bobY;
        if (flyer) {
            int idx = ((moving ? (tick * 2) : tick) / 2) & 15;
            bobY = FLY_BOB_CURVE[idx] - (moving ? 1 : 0);
        } else {
            int idx = (tick / (moving ? 2 : 4)) & 7;
            bobY = moving ? (WALK_BOB_CURVE[idx] - 1) : (WALK_BOB_CURVE[idx] / 2);
        }

        int facingRight = (dir == 2) ? 1 : 0;

        if (drawShadow) {
            Image shImg = getShadowImageForStage(st, bobY <= -2);
            if (shImg != null) {
                g.drawImage(shImg, cx, cy, Graphics.HCENTER | Graphics.VCENTER);
            }
        }

        // Can tam theo chieu cao tung giai doan tien hoa (24 / 28 / 34 / 42px) de chan dat dung mat dat / be dung
        int baseLift = (st == 0) ? 11 : (st == 1 ? 14 : (st == 2 ? 17 : 21));
        if (flyer) baseLift += 3;
        int drawY = cy - baseLift + bobY;
        int typeCol = getStageParticleColor(petType, safeId, st);

        // Vet hat sang bay lui phia sau khi Pet dang di chuyen theo chu
        if (moving) {
            int back = (facingRight == 1) ? -1 : 1;
            int trailCnt = (st >= 3) ? 5 : (st >= 2 ? 4 : (st >= 1 ? 3 : 2));
            for (int t = 0; t < trailCnt; ++t) {
                int age = (tick + t * 2) % 8;
                int tx = cx + back * ((st >= 3 ? 15 : 10) + age * 2);
                int ty = drawY + 2 + ((t - 1) * 4) + ((age & 1) == 0 ? -1 : 1);
                g.setColor((t == 1 || st >= 3 && t == 3) ? 0xFFF59D : (t == 2 ? 0xFFFFFF : typeCol));
                int sz = (age < 4) ? 2 : 1;
                g.fillRect(tx, ty, sz, sz);
            }
        }

        // Hieu ung hao quang phia sau Pet (tang dan theo sao 0*..5*: 3* vong he, 4* Than Thu 4 sao, 5* Chi Ton 6 sao!)
        paintElementAuraBack(g, petType, safeId, equipCount, starStage, cx, drawY, tick);

        int speedDiv = (st == 0) ? (moving ? 5 : 9) : (moving ? 3 : 5);
        Image png = getPetStagePng(safeId, st);
        if (png != null) {
            int imgW = png.getWidth();
            int imgH = png.getHeight();
            int frameCount = (imgH > 0 && imgW >= imgH * 2) ? (imgW / imgH) : 1;
            int frameW = (frameCount > 1) ? (imgW / frameCount) : imgW;
            int frameIdx = (frameCount > 1) ? ((tick / speedDiv) % frameCount) : 0;
            int transform = (facingRight == 1) ? 0 : 2;
            g.drawRegion(png, frameIdx * frameW, 0, frameW, imgH, transform, cx, drawY, Graphics.HCENTER | Graphics.VCENTER);
        } else {
            int fallbackFrame = (tick / (moving ? 3 : 5)) & 1;
            Image sprite = getPetImage(safeId, fallbackFrame, facingRight);
            if (sprite != null) {
                g.drawImage(sprite, cx, drawY, Graphics.HCENTER | Graphics.VCENTER);
            }
        }

        // Hieu ung hat nang luong dong phia truoc Pet (tu Thieu nien tro len; Than Thu bung no cuc ngau)
        if (st >= 1 || equipCount >= 3) {
            paintElementParticlesFront(g, petType, safeId, equipCount, st, cx, drawY, tick);
        }

        if (showBadge) {
            int barX = cx - 6;
            int barY = drawY - (st == 0 ? 12 : (st == 1 ? 15 : (st == 2 ? 19 : 24)));
            for (int i = 0; i < 3; ++i) {
                g.setColor(i < equipCount ? 0xFFD54F : 0x37474F);
                g.fillRect(barX + i * 5, barY, 3, 2);
            }
        }
    }

    private static void paintElementAuraBack(Graphics g, int petType, int safeId, int equipCount, int starStage, int cx, int cy, int tick) {
        if (starStage <= 1 && equipCount < 3) {
            return;
        }
        int pulse = (tick / 5) % 3;
        if (starStage >= 4) {
            // 4* Than Thu & 5* Chi Ton: vong hao quang doi vang kim + 4 (hoac 6) ngoi sao quay quy dao!
            Image godRing = getGodAuraImage(petType, pulse);
            if (godRing != null) {
                g.drawImage(godRing, cx, cy, Graphics.HCENTER | Graphics.VCENTER);
            }
            int typeCol = getStageParticleColor(petType, safeId, 3);
            int baseIdx = (tick / 2) & 15;
            int starCount = (starStage >= 5) ? 6 : 4;
            int step = (starStage >= 5) ? 3 : 4;
            for (int k = 0; k < starCount; ++k) {
                int idx = (baseIdx + k * step) & 15;
                int ox = cx + (ORBIT_COS[idx] * 14) / 10;
                int oy = cy + (ORBIT_SIN[idx] * 14) / 10;
                g.setColor((k & 1) == 0 ? 0xFFF59D : typeCol);
                g.fillRect(ox - 1, oy - 1, 2, 2);
                if ((k & 1) == 0) {
                    g.setColor(0xFFFFFF);
                    g.fillRect(ox, oy, 1, 1);
                }
            }
            return;
        }
        if (starStage >= 3 || equipCount >= 3) {
            Image ring = getAuraRingImage(petType, pulse);
            if (ring != null) {
                g.drawImage(ring, cx, cy, Graphics.HCENTER | Graphics.VCENTER);
            }
            int orbitIdx = (tick / 2) & 15;
            g.setColor(0xFFF59D);
            g.fillRect(cx + ORBIT_COS[orbitIdx] - 1, cy + ORBIT_SIN[orbitIdx] - 1, 2, 2);
            if (starStage >= 3) {
                int idx2 = (orbitIdx + 8) & 15;
                g.setColor(PetData.getTypeColor(petType));
                g.fillRect(cx + ORBIT_COS[idx2] - 1, cy + ORBIT_SIN[idx2] - 1, 2, 2);
            }
        }
    }

    private static int getStageParticleColor(int petType, int safeId, int evoStage) {
        if (evoStage >= 3) {
            if (safeId == 0) return 0x00E5FF; // Hac Hoa Long Than: lua ma lam
            if (safeId == 3) return 0xB388FF; // Than Loc Ngan Ha: anh sao tim
            if (safeId == 7) return 0xE040FB; // Than Lan Loi De: sam set tim
        }
        return PetData.getTypeColor(petType);
    }

    private static void paintElementParticlesFront(Graphics g, int petType, int safeId, int equipCount, int evoStage, int cx, int cy, int tick) {
        int spread = (evoStage >= 3) ? 16 : (evoStage >= 2 ? 11 : 9);
        if (petType == PetData.TYPE_DAME) {
            int cnt = (evoStage >= 3) ? 4 : 2;
            boolean blueFlame = (evoStage >= 3 && safeId == 0);
            for (int i = 0; i < cnt; ++i) {
                int p = (tick + i * 5) % 18;
                int side = ((i & 1) == 0 ? -1 : 1) * (spread - (i >= 2 ? 5 : 0));
                int fx = cx + side + ((p % 4 < 2) ? 1 : -1);
                int fy = cy + 10 - p;
                if (blueFlame) {
                    g.setColor(p < 6 ? 0x0091EA : (p < 12 ? 0x00E5FF : 0xE1F5FE));
                } else {
                    g.setColor(p < 6 ? 0xFF3D00 : (p < 12 ? 0xFFAB00 : 0xFFFF8D));
                }
                g.fillRect(fx, fy, (p < 10) ? 2 : 1, (p < 10) ? 2 : 1);
            }
        } else if (petType == PetData.TYPE_HP) {
            int cnt = (evoStage >= 3) ? 2 : 1;
            for (int i = 0; i < cnt; ++i) {
                int p = (tick + i * 10) % 20;
                int hx = cx + (((tick / 20 + i) % 2 == 0) ? -spread : spread);
                int hy = cy + 10 - p;
                g.setColor((evoStage >= 3 && safeId == 3) ? (i == 0 ? 0xB388FF : 0xFFF59D) : (i == 0 ? 0x69F0AE : 0xB9F6CA));
                if (p < 14 && (equipCount >= 1 || evoStage >= 2)) {
                    g.fillRect(hx - 1, hy, 3, 1);
                    g.fillRect(hx, hy - 1, 1, 3);
                } else {
                    g.fillRect(hx, hy, 2, 2);
                }
            }
        } else if (petType == PetData.TYPE_TEAM) {
            int idx1 = (tick / 2) & 15;
            int idx2 = (idx1 + 8) & 15;
            int mult = (evoStage >= 3) ? 13 : 10;
            g.setColor(evoStage >= 3 ? 0xFFD54F : 0x80D8FF);
            g.fillRect(cx + (ORBIT_COS[idx1] * mult) / 10, cy - 2 + (ORBIT_SIN[idx1] * mult) / 10, 2, 2);
            g.setColor(0xFFFFFF);
            g.fillRect(cx + (ORBIT_COS[idx2] * mult) / 10, cy - 2 + (ORBIT_SIN[idx2] * mult) / 10, 2, 2);
        } else if (petType == PetData.TYPE_DEF) {
            int p = (tick / 3) % 8;
            if (p < 6) {
                boolean thunderQilin = (evoStage >= 3 && safeId == 7);
                g.setColor(thunderQilin ? (p < 3 ? 0xE040FB : 0x80D8FF) : (p < 3 ? 0xFFD54F : 0xFFFFFF));
                g.fillRect(cx - spread, cy - 4 + p, 2, 2);
                g.fillRect(cx + spread - 1, cy + 3 - p, 2, 2);
                if (evoStage >= 3) {
                    g.setColor(thunderQilin ? 0xFFD54F : 0xFF5722);
                    g.fillRect(cx - spread + 4, cy + 5 - p, 2, 2);
                    g.fillRect(cx + spread - 5, cy - 5 + p, 2, 2);
                }
            }
        }
    }

    /** Ve icon lon hon (trong man hinh PetScreen) kem be tron phat sang mem & dung bac tien hoa. */
    public static void paintPetPreview(Graphics g, int templateId, int petType, int equipCount, int cx, int cy, int tick) {
        paintPetPreview(g, templateId, petType, equipCount, 0, cx, cy, tick);
    }

    public static void paintPetPreview(Graphics g, int templateId, int petType, int equipCount, int evoStage, int cx, int cy, int tick) {
        if (g == null || templateId < 0) return;
        int safeId = templateId % PET_COUNT;
        if (safeId < 0) safeId = 0;

        Image ped = getPedestalImage(petType);
        if (ped != null) {
            g.drawImage(ped, cx, cy + 14, Graphics.HCENTER | Graphics.VCENTER);
        }

        paintPet(g, safeId, petType, 1, equipCount, evoStage, cx, cy + 12, 2, tick, false, false, false);
    }

    private static Image getGodAuraImage(int petType, int pulse) {
        int t = (petType < 0 || petType > 3) ? 0 : petType;
        int p = (pulse < 0 || pulse > 2) ? 0 : pulse;
        if (godAuraCache[t][p] != null) {
            return godAuraCache[t][p];
        }
        int size = 48;
        int elemRgb = PetData.getTypeColor(t) & 0x00FFFFFF;
        int goldRgb = 0xFFD54F;
        int[] argb = new int[size * size];
        int half = size / 2;
        int rOuter = 19 + p;
        int rOuterSq = rOuter * rOuter;
        int rMidSq = (rOuter - 3) * (rOuter - 3);
        int rInnerSq = (rOuter - 7) * (rOuter - 7);
        int rHaloSq = (rOuter + 2) * (rOuter + 2);
        for (int y = 0; y < size; ++y) {
            int dy = y - half;
            for (int x = 0; x < size; ++x) {
                int dx = x - half;
                int d2 = dx * dx + dy * dy;
                if (d2 >= rMidSq && d2 <= rOuterSq) {
                    argb[y * size + x] = (175 << 24) | goldRgb;
                } else if (d2 >= rInnerSq && d2 < rMidSq) {
                    argb[y * size + x] = (115 << 24) | elemRgb;
                } else if (d2 < rInnerSq) {
                    argb[y * size + x] = (46 << 24) | elemRgb;
                } else if (d2 <= rHaloSq) {
                    argb[y * size + x] = (70 << 24) | goldRgb;
                }
            }
        }
        Image img = Image.createRGBImage(argb, size, size, true);
        godAuraCache[t][p] = img;
        return img;
    }

    private static Image getShadowImageForStage(int evoStage, boolean high) {
        if (evoStage == 0) {
            if (shadowBabyImg == null) shadowBabyImg = createShadowImg(13, 5);
            return shadowBabyImg;
        }
        if (evoStage >= 3) {
            if (shadowGiantImg == null) shadowGiantImg = createShadowImg(28, 8);
            return high ? getShadowImage(true) : shadowGiantImg;
        }
        return getShadowImage(!high);
    }

    private static Image createShadowImg(int w, int h) {
        int[] argb = new int[w * h];
        int rx = Math.max(1, w / 2);
        int ry = Math.max(1, h / 2);
        for (int y = 0; y < h; ++y) {
            int dy = y - ry;
            for (int x = 0; x < w; ++x) {
                int dx = x - rx;
                int norm = (dx * dx * 100) / (rx * rx) + (dy * dy * 100) / (ry * ry);
                if (norm <= 100) {
                    int alpha = (norm <= 50) ? 135 : 70;
                    argb[y * w + x] = (alpha << 24) | 0x081018;
                }
            }
        }
        return Image.createRGBImage(argb, w, h, true);
    }

    private static Image getAuraRingImage(int petType, int pulse) {
        int t = (petType < 0 || petType > 3) ? 0 : petType;
        int p = (pulse < 0 || pulse > 2) ? 0 : pulse;
        if (auraRingCache[t][p] != null) {
            return auraRingCache[t][p];
        }
        int size = 34;
        int rgb = PetData.getTypeColor(t) & 0x00FFFFFF;
        int[] argb = new int[size * size];
        int half = size / 2;
        int rOuter = 13 + p;
        int rOuterSq = rOuter * rOuter;
        int rInnerSq = (rOuter - 3) * (rOuter - 3);
        int rGlowSq = (rOuter + 2) * (rOuter + 2);
        for (int y = 0; y < size; ++y) {
            int dy = y - half;
            for (int x = 0; x < size; ++x) {
                int dx = x - half;
                int d2 = dx * dx + dy * dy;
                int a = 0;
                if (d2 >= rInnerSq && d2 <= rOuterSq) {
                    a = 155;
                } else if (d2 < rInnerSq) {
                    a = 38; // anh sang nen mem ben trong
                } else if (d2 <= rGlowSq) {
                    a = 65; // vien toa sang mem ben ngoai
                }
                if (a > 0) {
                    argb[y * size + x] = (a << 24) | rgb;
                }
            }
        }
        Image img = Image.createRGBImage(argb, size, size, true);
        auraRingCache[t][p] = img;
        return img;
    }

    private static Image getPedestalImage(int petType) {
        int t = (petType < 0 || petType > 3) ? 0 : petType;
        if (pedestalCache[t] != null) {
            return pedestalCache[t];
        }
        int w = 38;
        int h = 12;
        int rgb = PetData.getTypeColor(t) & 0x00FFFFFF;
        int[] argb = new int[w * h];
        int rx = w / 2 - 1;
        int ry = h / 2 - 1;
        for (int y = 0; y < h; ++y) {
            int dy = y - h / 2;
            for (int x = 0; x < w; ++x) {
                int dx = x - w / 2;
                int norm = (dx * dx * 100) / (rx * rx) + (dy * dy * 100) / (ry * ry);
                if (norm <= 100) {
                    if (norm >= 72) {
                        argb[y * w + x] = (200 << 24) | rgb;
                    } else {
                        argb[y * w + x] = (150 << 24) | 0x0D2137;
                    }
                }
            }
        }
        Image img = Image.createRGBImage(argb, w, h, true);
        pedestalCache[t] = img;
        return img;
    }

    private static Image getShadowImage(boolean large) {
        if (large && shadowLargeImg != null) return shadowLargeImg;
        if (!large && shadowSmallImg != null) return shadowSmallImg;
        int w = large ? 22 : 16;
        int h = 7;
        int[] argb = new int[w * h];
        int rx = w / 2;
        int ry = h / 2;
        for (int y = 0; y < h; ++y) {
            int dy = y - ry;
            for (int x = 0; x < w; ++x) {
                int dx = x - rx;
                int norm = (dx * dx * 100) / (rx * rx) + (dy * dy * 100) / (ry * ry);
                if (norm <= 100) {
                    int alpha = (norm <= 50) ? 130 : 70;
                    argb[y * w + x] = (alpha << 24) | 0x081018;
                }
            }
        }
        Image img = Image.createRGBImage(argb, w, h, true);
        if (large) shadowLargeImg = img; else shadowSmallImg = img;
        return img;
    }

    /** Ve icon trang bi Pet theo dung templateId (0..8) uu tien PNG that, fallback pixel-art. */
    public static void paintEquipIconByTemplate(Graphics g, int equipTemplateId, int slot, int rarity, int x, int y) {
        if (g == null) return;
        Image png = getEquipPng(equipTemplateId);
        if (png != null) {
            g.drawImage(png, x + 8, y + 8, Graphics.HCENTER | Graphics.VCENTER);
            return;
        }
        paintEquipIcon(g, slot, rarity, x, y);
    }

    /** Ve icon trang bi Pet (16x16) cho 3 o: 0=Vu khi, 1=Giap, 2=Phu hieu. */
    public static void paintEquipIcon(Graphics g, int slot, int rarity, int x, int y) {
        if (g == null) return;
        int s = (slot < 0 || slot > 2) ? 0 : slot;
        int r = (rarity < 0 || rarity > 2) ? 0 : rarity;
        Image img = getEquipIconImage(s, r);
        if (img != null) {
            g.drawImage(img, x, y, Graphics.TOP | Graphics.LEFT);
        }
    }

    private static Image getPetImage(int templateId, int frame, int facingRight) {
        Image cached = petCache[templateId][frame][facingRight];
        if (cached != null) {
            return cached;
        }
        String[] shape;
        int shapeGroup = templateId / 2;
        if (shapeGroup == 0) {
            shape = (frame == 0) ? SHAPE_DRAGON_F0 : SHAPE_DRAGON_F1;
        } else if (shapeGroup == 1) {
            shape = (frame == 0) ? SHAPE_TURTLE_F0 : SHAPE_TURTLE_F1;
        } else if (shapeGroup == 2) {
            shape = (frame == 0) ? SHAPE_FAIRY_F0 : SHAPE_FAIRY_F1;
        } else {
            shape = (frame == 0) ? SHAPE_GOLEM_F0 : SHAPE_GOLEM_F1;
        }

        int[] pal = PET_PALETTES[templateId];
        int[] argb = new int[SPRITE_W * SPRITE_H];
        for (int y = 0; y < SPRITE_H; ++y) {
            String row = shape[y];
            for (int x = 0; x < SPRITE_W; ++x) {
                char c = row.charAt(x);
                int col = 0;
                switch (c) {
                    case 'O': col = 0xFF101820; break;
                    case 'M': col = pal[0]; break;
                    case 'D': col = pal[1]; break;
                    case 'A': col = pal[2]; break;
                    case 'E': col = pal[3]; break;
                    case 'W': col = pal[4]; break;
                    default: col = 0; break;
                }
                int dx = (facingRight == 1) ? x : (SPRITE_W - 1 - x);
                argb[y * SPRITE_W + dx] = col;
            }
        }
        Image img = Image.createRGBImage(argb, SPRITE_W, SPRITE_H, true);
        petCache[templateId][frame][facingRight] = img;
        return img;
    }

    private static Image getEquipIconImage(int slot, int rarity) {
        Image cached = equipIconCache[slot][rarity];
        if (cached != null) {
            return cached;
        }
        int mainCol = (rarity == 2) ? 0xFFFFCA28 : (rarity == 1 ? 0xFF42A5F5 : 0xFFB0BEC5);
        int darkCol = (rarity == 2) ? 0xFFE65100 : (rarity == 1 ? 0xFF1565C0 : 0xFF546E7A);
        int glowCol = (rarity == 2) ? 0xFFFFFFFF : (rarity == 1 ? 0xFFE1F5FE : 0xFFECEFF1);

        String[] shape;
        if (slot == 0) {
            // Vu khi: Mong vuot / Dao
            shape = new String[]{
                "................",
                "...........OOO..",
                ".........OOGMO..",
                "........OGMMO...",
                ".......OGMMDO...",
                "......OGMMDO....",
                ".....OGMMDO.....",
                "....OGMMDO......",
                "...OOMMDO.......",
                "..OODDDDO.......",
                "..OODDDMOO......",
                "...OOODMMO......",
                "....OODDO.......",
                ".....OOO........",
                "................",
                "................"
            };
        } else if (slot == 1) {
            // Giap: Khien / Vong co giap
            shape = new String[]{
                "................",
                "....OOOOOOOO....",
                "...OMMMMMMMMO...",
                "..OMGGGGGGGGMO..",
                "..OMMDDDDDDMMO..",
                "..OMMDGMMDMMMO..",
                "..OMMDGGMDMMMO..",
                "..OMMDDDDDDMMO..",
                "...OMMMMMMMMO...",
                "...ODMMMMMMDO...",
                "....ODMMMMDO....",
                ".....ODMMDO.....",
                "......ODDO......",
                ".......OO.......",
                "................",
                "................"
            };
        } else {
            // Phu hieu: Linh chau / Ngoc dong doi
            shape = new String[]{
                "................",
                "......OOOO......",
                ".....OGGGGO.....",
                "....OMGGGGMO....",
                "...OMMGGGGMMO...",
                "..OMMMGGGGMMMO..",
                "..OMMMGDDGMMMO..",
                "..OMMMGDDGMMMO..",
                "..OMMMMMMMMMMO..",
                "...ODMMMMMMDO...",
                "....ODMMMMDO....",
                ".....OODDOO.....",
                "......OOOO......",
                ".....OOGGOO.....",
                "......OOOO......",
                "................"
            };
        }

        int[] argb = new int[16 * 16];
        for (int y = 0; y < 16; ++y) {
            String row = shape[y];
            for (int x = 0; x < 16; ++x) {
                char c = row.charAt(x);
                int col = 0;
                if (c == 'O') col = 0xFF0B131E;
                else if (c == 'M') col = mainCol;
                else if (c == 'D') col = darkCol;
                else if (c == 'G') col = glowCol;
                argb[y * 16 + x] = col;
            }
        }
        Image img = Image.createRGBImage(argb, 16, 16, true);
        equipIconCache[slot][rarity] = img;
        return img;
    }

    /** Tinh toa do X dich phia sau lung nhan vat theo huong dir (0=trai, 2=phai). */
    public static int followTargetX(int ownerX, int dir, int dist) {
        return (dir == 2) ? (ownerX - dist) : (ownerX + dist);
    }

    /** Buoc noi suy muot cho Pet di theo chu nhan. */
    public static int stepFollow(int cur, int target, int maxJump) {
        int d = target - cur;
        if (d == 0) return cur;
        if (d > maxJump || d < -maxJump) {
            return target;
        }
        int step = d / 5;
        if (step == 0) {
            step = d > 0 ? 1 : -1;
        }
        return cur + step;
    }
}
