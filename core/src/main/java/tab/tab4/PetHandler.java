package tab.tab4;

import java.io.DataInputStream;

/**
 * Bo xu ly goi tin He Thong Pet (CMD = -79, magic 0x5045 "PE", version 1).
 */
public final class PetHandler {
    public static final int CMD_PET = -79;
    public static final int MAGIC = 0x5045;
    public static final int VERSION = 4;

    public static final int C2S_OPEN = 0;
    public static final int C2S_CRAFT_PET_BOX = 1;
    public static final int C2S_EQUIP_PET = 2;
    public static final int C2S_UPGRADE_PET = 3;
    public static final int C2S_BUY_EQUIP = 4;
    public static final int C2S_EQUIP_ITEM = 5;
    public static final int C2S_UPGRADE_EQUIP = 6;
    public static final int C2S_SELL_EQUIP = 7;
    public static final int C2S_REQ_ASSETS = 8;
    public static final int C2S_EVOLVE_PET = 9;
    public static final int C2S_OPEN_PET_BOX = 10;
    public static final int C2S_RELEASE_PET = 11;
    public static final int C2S_CONVERT_PET = 12;

    public static final int S2C_FULL_DATA = 0;
    public static final int S2C_NOTICE = 1;
    public static final int S2C_APPEARANCE_BATCH = 2;
    public static final int S2C_APPEARANCE_ONE = 3;
    public static final int S2C_ASSET_PACK = 4;
    public static final int S2C_CONVERT_RESULT = 5;
    public static final int S2C_CONVERT_CONFIG = 6;

    private PetHandler() {
    }

    public static void handleMessage(Message msg) {
        if (msg == null) {
            return;
        }
        try {
            DataInputStream in = msg.java_io_DataInputStream_a();
            if (in == null) {
                return;
            }
            int magic = in.readUnsignedShort();
            if (magic != MAGIC) {
                return;
            }
            int version = in.readUnsignedByte();
            if (version != VERSION) {
                return;
            }
            int sub = in.readUnsignedByte();
            switch (sub) {
                case S2C_FULL_DATA: {
                    boolean openUi = in.readByte() != 0;

                    int petCatCount = in.readUnsignedByte();
                    PetData.PetTemplate[] petCat = new PetData.PetTemplate[petCatCount];
                    for (int i = 0; i < petCatCount; ++i) {
                        PetData.PetTemplate t = new PetData.PetTemplate();
                        t.id = in.readByte();
                        t.name = in.readUTF();
                        t.type = in.readByte();
                        t.rarity = in.readByte();
                        t.desc = in.readUTF();
                        petCat[i] = t;
                    }

                    int eqCatCount = in.readUnsignedByte();
                    PetData.EquipTemplate[] eqCat = new PetData.EquipTemplate[eqCatCount];
                    for (int i = 0; i < eqCatCount; ++i) {
                        PetData.EquipTemplate e = new PetData.EquipTemplate();
                        e.id = in.readByte();
                        e.name = in.readUTF();
                        e.slot = in.readByte();
                        e.rarity = in.readByte();
                        e.shardItemId = in.readShort();
                        e.shardNeed = in.readUnsignedShort();
                        e.hpFlat = in.readInt();
                        e.hpPct = in.readShort();
                        e.dameFlat = in.readInt();
                        e.damePct = in.readShort();
                        e.defFlat = in.readInt();
                        e.defPct = in.readShort();
                        e.teamFlat = in.readInt();
                        e.teamPct = in.readShort();
                        e.desc = in.readUTF();
                        eqCat[i] = e;
                    }

                    int activeUid = in.readInt();
                    int[] sharedSlots = new int[PetData.EQUIP_SLOTS];
                    for (int s = 0; s < PetData.EQUIP_SLOTS; ++s) {
                        sharedSlots[s] = in.readInt();
                    }
                    int ownedPetCount = in.readUnsignedShort();
                    PetData.OwnedPet[] ownedPets = new PetData.OwnedPet[ownedPetCount];
                    for (int i = 0; i < ownedPetCount; ++i) {
                        PetData.OwnedPet p = new PetData.OwnedPet();
                        p.uid = in.readInt();
                        p.templateId = in.readByte();
                        p.level = in.readUnsignedShort();
                        for (int s = 0; s < PetData.EQUIP_SLOTS; ++s) {
                            p.equipUids[s] = in.readInt();
                        }
                        p.baseDame = in.readUnsignedShort();
                        p.baseHp = in.readUnsignedShort();
                        p.baseDef = in.readUnsignedShort();
                        p.baseLuck = in.readUnsignedShort();
                        p.baseTeam = in.readUnsignedShort();
                        p.passiveId = in.readByte();
                        p.upgradeStoneCost = in.readUnsignedShort();
                        p.evoStage = in.readUnsignedByte();
                        p.evoReqLevel = in.readUnsignedShort();
                        p.evoStoneCost = in.readUnsignedShort();
                        ownedPets[i] = p;
                    }

                    int ownedEqCount = in.readUnsignedShort();
                    PetData.OwnedEquip[] ownedEquips = new PetData.OwnedEquip[ownedEqCount];
                    for (int i = 0; i < ownedEqCount; ++i) {
                        PetData.OwnedEquip e = new PetData.OwnedEquip();
                        e.uid = in.readInt();
                        e.templateId = in.readByte();
                        e.upgradeLevel = in.readUnsignedByte();
                        e.equippedPetUid = in.readInt();
                        e.upgradeStoneCost = in.readUnsignedShort();
                        ownedEquips[i] = e;
                    }

                    PetData.StatSummary sum = new PetData.StatSummary();
                    sum.hpFlat = in.readInt();
                    sum.hpPct = in.readShort();
                    sum.dameFlat = in.readInt();
                    sum.damePct = in.readShort();
                    sum.defFlat = in.readInt();
                    sum.defPct = in.readShort();
                    sum.luckFlat = in.readInt();
                    sum.luckPct = in.readShort();
                    sum.teamFlat = in.readInt();
                    sum.teamPct = in.readShort();

                    int boxShards = in.readUnsignedShort();
                    int boxNeed = in.readUnsignedShort();
                    int boxCnt = in.readUnsignedShort();
                    int eqShardLen = in.readUnsignedByte();
                    int[] eqShards = new int[eqShardLen];
                    for (int i = 0; i < eqShardLen; ++i) {
                        eqShards[i] = in.readUnsignedShort();
                    }
                    int upStoneCnt = in.readUnsignedShort();
                    int evoStoneCnt = in.readUnsignedShort();

                    PetData.petCatalog = petCat;
                    PetData.equipCatalog = eqCat;
                    PetData.ownedPets = ownedPets;
                    PetData.ownedEquips = ownedEquips;
                    PetData.activePetUid = activeUid;
                    PetData.sharedEquipUids = sharedSlots;
                    PetData.activeBonus = sum;
                    PetData.petBoxShardCount = boxShards;
                    PetData.petBoxShardNeed = boxNeed > 0 ? boxNeed : 30;
                    PetData.petBoxCount = boxCnt;
                    PetData.equipShardCounts = eqShards;
                    PetData.upgradeStoneCount = upStoneCnt;
                    PetData.evolveStoneCount = evoStoneCnt;
                    PetData.hasLoaded = true;

                    // Dong bo ngoai hinh Pet cua chinh minh vao bang tra cuu
                    if (TerrainMidlet.myInfo != null && TerrainMidlet.myInfo.var_int_a > 0) {
                        PetData.OwnedPet act = PetData.findOwnedPet(activeUid);
                        if (act != null) {
                            PetData.PetTemplate tpl = PetData.findPetTemplate(act.templateId);
                            PetData.putVisual(TerrainMidlet.myInfo.var_int_a, act.templateId,
                                    tpl != null ? tpl.type : 0, act.level, PetData.countSharedEquipped(), act.evoStage);
                        } else {
                            PetData.putVisual(TerrainMidlet.myInfo.var_int_a, -1, 0, 0, 0, 0);
                        }
                    }

                    PetScreen.onDataSynced(openUi);
                    PetConvertScreen.onPetDataUpdated();
                    return;
                }
                case S2C_NOTICE: {
                    boolean ok = in.readByte() != 0;
                    String text = in.readUTF();
                    GameCanvas.d();
                    if (text != null && text.length() > 0) {
                        if (ok) {
                            if (text.indexOf("ti\u1ebfn h\u00f3a") >= 0) {
                                PetScreen.triggerEvolveFlash();
                            }
                            TradeScreen.showBottomTicker(text);
                        } else {
                            GameCanvas.void_a(text);
                        }
                    }
                    return;
                }
                case S2C_APPEARANCE_BATCH: {
                    int count = in.readUnsignedShort();
                    if (count > 256) return;
                    for (int i = 0; i < count; ++i) {
                        int userId = in.readInt();
                        int tplId = in.readByte();
                        int type = in.readByte();
                        int level = in.readUnsignedShort();
                        int eqCnt = in.readUnsignedByte();
                        int evoStage = in.readUnsignedByte();
                        PetData.putVisual(userId, tplId, type, level, eqCnt, evoStage);
                    }
                    return;
                }
                case S2C_APPEARANCE_ONE: {
                    int userId = in.readInt();
                    int tplId = in.readByte();
                    int type = in.readByte();
                    int level = in.readUnsignedShort();
                    int eqCnt = in.readUnsignedByte();
                    int evoStage = in.readUnsignedByte();
                    PetData.putVisual(userId, tplId, type, level, eqCnt, evoStage);
                    return;
                }
                case S2C_ASSET_PACK: {
                    int count = in.readUnsignedShort();
                    if (count > 64) return;
                    for (int i = 0; i < count; ++i) {
                        int kind = in.readUnsignedByte();
                        int id = in.readUnsignedByte();
                        int len = in.readInt();
                        if (len > 0 && len <= 131072) {
                            byte[] buf = new byte[len];
                            in.readFully(buf);
                            PetSprite.onPngAssetReceived(kind, id, buf);
                        }
                    }
                    return;
                }
                case S2C_CONVERT_RESULT: {
                    boolean ok = in.readByte() != 0;
                    String text = in.readUTF();
                    if (PetConvertScreen.isOpen()) {
                        PetConvertScreen.onConvertResult(ok, text);
                    } else if (text != null && text.length() > 0) {
                        GameCanvas.void_a(text);
                    }
                    return;
                }
                case S2C_CONVERT_CONFIG: {
                    byte mode = in.readByte();
                    long cost = in.readLong();
                    PetConvertScreen.onConvertConfig(mode, cost);
                    return;
                }
            }
        } catch (Throwable t) {
            // Khong crash client neu goi tin loi
        }
    }
}
