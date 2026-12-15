package tab.tab5;

import java.util.Vector;
import javax.microedition.lcdui.Graphics;

/**
 * Man hinh He Thong Thu Cung (Pet):
 * - Tab 0: Pet cua toi (Xem, Trieu hoi/Thu hoi, Nang cap Lv, xem 3 trang bi & chi so cong)
 * - Tab 1: 3 Trang bi Pet (Lap / Thao vao 3 o Vu khi - Giap - Phu hieu, Cuong hoa +, Ban)
 * - Tab 2: Cua hang Pet (4 he: Dame, Mau, Dong doi, Thu - 8 loai Pet)
 * - Tab 3: Shop Trang bi Pet (9 mon cho 3 o trang bi Pet)
 */
public final class PetScreen extends BaseScreen {
    private static PetScreen instance;

    private static final int TAB_MY_PETS = 0;
    private static final int TAB_EQUIPS = 1;
    private static final int TAB_SHOP_PET = 2;
    private static final int TAB_SHOP_EQUIP = 3;
    private static final String[] TAB_LABELS = new String[]{"Pet", "3 Trang b\u1ecb", "H\u1ed9p Pet", "Gh\u00e9p \u0110\u1ed3"};
    // PopupMenu su dung FontRenderer.f (chi ho tro CHU IN HOA co dau + 0-9 + -/().,:!?)
    private static final String[] POPUP_TAB_LABELS = new String[]{"PET", "3 TRANG B\u1eca", "H\u1ed8P PET", "GH\u00c9P \u0110\u1ed2"};

    private static final int COL_PANEL_MID = 0x24496D;
    private static final int COL_PANEL_DARK = 0x153152;
    private static final int COL_PANEL_STEEL = 0x3F6C9B;
    private static final int COL_ROW_BG = 0x1A3B5E;
    private static final int COL_ROW_SEL = 0x2B5E8E;
    private static final int COL_TAB_ACTIVE = 0x2E7D32;
    private static final int COL_TAB_IDLE = 0x17395E;
    private static final int COL_GOLD = 0xFFD54F;

    private BaseScreen prevScreen;
    private int activeTab = TAB_MY_PETS;
    private int selIndex = 0;
    private int scrollOffset = 0;
    private int targetPetUid = -1; // Pet dang chon de lap 3 trang bi
    private int selEquipSlot = -1; // -1 = tat ca, 0/1/2 = loc theo o
    private int shopPreviewStage = 0; // Xem thu 4 bac tien hoa trong Shop Pet (0..3)
    private int animTick = 0;
    private int evolveFlashTick = 0;

    // Layout
    private int frameTiles;
    private int boxX, boxY, boxW, boxH;
    private int tabY, tabH, tabW;
    private int leftX, leftY, leftW, leftH;
    private int rightX, rightY, rightW, rightH;
    private int rowH = 32;
    private int footerY;

    // Vi tri 3 o trang bi tren tab 0 & tab 1 de ho tro click truc tiep
    private int slotRowX, slotRowY, slotSize, slotGap;
    // Nut thao tac nhanh o goc duoi khung phai (Tab Pet co 3 nut: Goi/Thu, Nang Lv, Tien hoa)
    private int btn1X, btn1Y, btn1W, btn1H;
    private int btn2X, btn2Y, btn2W, btn2H;
    private int btn3X, btn3Y, btn3W, btn3H;

    public static PetScreen getInstance() {
        if (instance == null) {
            instance = new PetScreen();
        }
        return instance;
    }

    public static void requestOpen(BaseScreen backTo) {
        PetScreen scr = getInstance();
        if (backTo != null && backTo != scr) {
            scr.prevScreen = backTo;
        } else if (scr.prevScreen == null) {
            scr.prevScreen = MenuScreen.var_game_MenuScreen_a;
        }
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetOpen(true);
        GameCanvas.void_a(StringUtils.ds());
    }

    public static void onDataSynced(boolean openUi) {
        GameCanvas.d();
        PetScreen scr = getInstance();
        scr.ensureValidSelection();
        if (openUi) {
            BaseScreen cur = GameCanvas.var_game_BaseScreen_a;
            if (cur != null && cur != scr && scr.prevScreen == null) {
                scr.prevScreen = cur;
            }
            if (scr.prevScreen == MenuScreen.var_game_MenuScreen_a && MenuScreen.var_game_MenuScreen_a != null) {
                MenuScreen.var_game_MenuScreen_a.var_boolean_b = true;
            }
            scr.rebuildCommands();
            scr.b_();
        } else if (GameCanvas.var_game_BaseScreen_a == scr) {
            scr.rebuildCommands();
        }
    }

    public static void triggerEvolveFlash() {
        if (instance != null) {
            instance.evolveFlashTick = 28;
        }
    }

    public static void resetSession() {
        PetData.clearAll();
        if (instance != null) {
            instance.prevScreen = null;
            instance.activeTab = TAB_MY_PETS;
            instance.selIndex = 0;
            instance.scrollOffset = 0;
            instance.targetPetUid = -1;
            instance.selEquipSlot = -1;
        }
    }

    private void closeScreen() {
        BaseScreen back = this.prevScreen != null ? this.prevScreen : MenuScreen.var_game_MenuScreen_a;
        this.prevScreen = null;
        if (back != null) {
            back.b_();
        }
    }

    private void switchTab(int tab) {
        if (tab < 0 || tab >= TAB_LABELS.length) return;
        this.activeTab = tab;
        this.selIndex = 0;
        this.scrollOffset = 0;
        this.ensureValidSelection();
        this.rebuildCommands();
    }

    private void ensureValidSelection() {
        // Dam bao targetPetUid hop le
        if (PetData.findOwnedPet(this.targetPetUid) == null) {
            if (PetData.activePetUid > 0 && PetData.findOwnedPet(PetData.activePetUid) != null) {
                this.targetPetUid = PetData.activePetUid;
            } else if (PetData.ownedPets != null && PetData.ownedPets.length > 0) {
                this.targetPetUid = PetData.ownedPets[0].uid;
            } else {
                this.targetPetUid = -1;
            }
        }
        int cnt = getListCount();
        if (cnt <= 0) {
            this.selIndex = 0;
            this.scrollOffset = 0;
        } else if (this.selIndex >= cnt) {
            this.selIndex = cnt - 1;
        } else if (this.selIndex < 0) {
            this.selIndex = 0;
        }
    }

    private PetData.OwnedPet getSelectedTargetPet() {
        if (this.activeTab == TAB_MY_PETS && PetData.ownedPets != null
                && this.selIndex >= 0 && this.selIndex < PetData.ownedPets.length) {
            PetData.OwnedPet p = PetData.ownedPets[this.selIndex];
            if (p != null) {
                this.targetPetUid = p.uid;
                return p;
            }
        }
        PetData.OwnedPet p = PetData.findOwnedPet(this.targetPetUid);
        if (p == null && PetData.ownedPets != null && PetData.ownedPets.length > 0) {
            p = PetData.ownedPets[0];
            this.targetPetUid = p.uid;
        }
        return p;
    }

    private PetData.OwnedEquip[] getFilteredEquips() {
        PetData.OwnedEquip[] all = PetData.ownedEquips;
        if (all == null || all.length == 0) {
            return new PetData.OwnedEquip[0];
        }
        if (this.selEquipSlot < 0) {
            return all;
        }
        Vector v = new Vector();
        for (int i = 0; i < all.length; ++i) {
            PetData.OwnedEquip e = all[i];
            if (e == null) continue;
            PetData.EquipTemplate t = PetData.findEquipTemplate(e.templateId);
            if (t != null && t.slot == this.selEquipSlot) {
                v.addElement(e);
            }
        }
        PetData.OwnedEquip[] res = new PetData.OwnedEquip[v.size()];
        for (int i = 0; i < v.size(); ++i) {
            res[i] = (PetData.OwnedEquip)v.elementAt(i);
        }
        return res;
    }

    private int getListCount() {
        switch (this.activeTab) {
            case TAB_MY_PETS: return PetData.ownedPets != null ? PetData.ownedPets.length : 0;
            case TAB_EQUIPS: return getFilteredEquips().length;
            case TAB_SHOP_PET: return PetData.petCatalog != null ? PetData.petCatalog.length : 0;
            case TAB_SHOP_EQUIP: return PetData.equipCatalog != null ? PetData.equipCatalog.length : 0;
            default: return 0;
        }
    }

    private void rebuildCommands() {
        this.h = new GameCommand("\u0110\u00f3ng", new IActionListener() {
            public void a() {
                PetScreen.this.closeScreen();
            }
        });
        this.f = new GameCommand("Menu", new IActionListener() {
            public void a() {
                PetScreen.this.openActionMenu();
            }
        });
        String centerLabel = "Ch\u1ecdn";
        if (this.activeTab == TAB_MY_PETS) {
            PetData.OwnedPet p = getSelectedTargetPet();
            if (p != null) {
                centerLabel = (p.uid == PetData.activePetUid) ? "Thu h\u1ed3i" : "Xu\u1ea5t chi\u1ebfn";
            } else {
                centerLabel = "H\u1ed9p Pet";
            }
        } else if (this.activeTab == TAB_EQUIPS) {
            PetData.OwnedEquip[] list = getFilteredEquips();
            if (list.length > 0 && this.selIndex < list.length) {
                PetData.OwnedEquip eq = list[this.selIndex];
                centerLabel = (eq.equippedPetUid > 0) ? "Th\u00e1o" : "L\u1eafp";
            } else {
                centerLabel = "Gh\u00e9p \u0110\u1ed3";
            }
        } else if (this.activeTab == TAB_SHOP_PET) {
            centerLabel = (PetData.petBoxCount > 0) ? "M\u1edf H\u1ed9p" : "Gh\u00e9p H\u1ed9p";
        } else if (this.activeTab == TAB_SHOP_EQUIP) {
            centerLabel = "Gh\u00e9p \u0110\u1ed3";
        }
        this.g = new GameCommand(centerLabel, new IActionListener() {
            public void a() {
                PetScreen.this.doPrimaryAction();
            }
        });
    }

    private void openActionMenu() {
        Vector cmds = new Vector();
        // Chuyen tab nhanh (PopupMenu dung FontRenderer.f -> bat buoc viet CHU IN HOA!)
        for (int i = 0; i < POPUP_TAB_LABELS.length; ++i) {
            final int ti = i;
            String prefix = (ti == this.activeTab) ? "- " : "";
            cmds.addElement(new GameCommand(prefix + POPUP_TAB_LABELS[i], new IActionListener() {
                public void a() {
                    PetScreen.this.switchTab(ti);
                }
            }));
        }
        if (this.activeTab == TAB_MY_PETS) {
            final PetData.OwnedPet pet = getSelectedTargetPet();
            if (pet != null) {
                cmds.addElement(new GameCommand(pet.uid == PetData.activePetUid ? "THU H\u1ed2I PET" : "XU\u1ea4T CHI\u1ebeN PET", new IActionListener() {
                    public void a() {
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetEquip(pet.uid == PetData.activePetUid ? -1 : pet.uid);
                    }
                }));
                cmds.addElement(new GameCommand("N\u00c2NG 1 LV PET", new IActionListener() {
                    public void a() {
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetUpgrade(pet.uid, 1);
                    }
                }));
                cmds.addElement(new GameCommand("N\u00c2NG 10 LV PET", new IActionListener() {
                    public void a() {
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetUpgrade(pet.uid, 10);
                    }
                }));
                if (pet.evoStage < PetData.MAX_EVOLUTION_STAGE) {
                    cmds.addElement(new GameCommand("TI\u1ebeN H\u00d3A SAO", new IActionListener() {
                        public void a() {
                            PetScreen.this.doEvolveAction();
                        }
                    }));
                }
                cmds.addElement(new GameCommand("XEM N\u1ed8I T\u1ea0I", new IActionListener() {
                    public void a() {
                        GameCanvas.void_a("N\u1ed9i t\u1ea1i: " + PetData.getPassiveName(pet.passiveId)
                                + " - " + PetData.getPassiveDesc(pet.passiveId));
                    }
                }));
                cmds.addElement(new GameCommand("L\u1eaeP 3 TRANG B\u1eca", new IActionListener() {
                    public void a() {
                        PetScreen.this.targetPetUid = pet.uid;
                        PetScreen.this.switchTab(TAB_EQUIPS);
                    }
                }));
                if (pet.uid != PetData.activePetUid) {
                    cmds.addElement(new GameCommand("TH\u1ea2 PET", new IActionListener() {
                        public void a() {
                            GameCanvas.a("Th\u1ea3 Pet " + getPetName(pet) + " Lv." + pet.level + " v\u1ec1 t\u1ef1 nhi\u00ean?",
                                    new IActionListener() {
                                        public void a() {
                                            GameCanvas.d();
                                            ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetRelease(pet.uid);
                                        }
                                    });
                        }
                    }));
                }
            }
        } else if (this.activeTab == TAB_SHOP_PET) {
            cmds.addElement(new GameCommand("GH\u00c9P H\u1ed8P PET", new IActionListener() {
                public void a() {
                    PetScreen.this.doCraftPetBox();
                }
            }));
            cmds.addElement(new GameCommand("M\u1ede H\u1ed8P TH\u00da C\u01afNG", new IActionListener() {
                public void a() {
                    PetScreen.this.doOpenPetBox();
                }
            }));
        } else if (this.activeTab == TAB_EQUIPS) {
            PetData.OwnedEquip[] list = getFilteredEquips();
            if (list.length > 0 && this.selIndex < list.length) {
                final PetData.OwnedEquip eq = list[this.selIndex];
                final PetData.EquipTemplate tpl = PetData.findEquipTemplate(eq.templateId);
                if (tpl != null) {
                    if (eq.equippedPetUid > 0) {
                        cmds.addElement(new GameCommand("TH\u00c1O TRANG B\u1eca", new IActionListener() {
                            public void a() {
                                ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetEquipItem(0, tpl.slot, -1);
                            }
                        }));
                    } else {
                        cmds.addElement(new GameCommand("L\u1eaeP TRANG B\u1eca", new IActionListener() {
                            public void a() {
                                ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetEquipItem(0, tpl.slot, eq.uid);
                            }
                        }));
                    }
                }
                cmds.addElement(new GameCommand("C\u01af\u1edcNG H\u00d3A", new IActionListener() {
                    public void a() {
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetUpgradeEquip(eq.uid);
                    }
                }));
            }
        }
        GameCanvas.var_game_PopupMenu_a.a(cmds);
    }

    private void cycleTargetPet() {
        if (PetData.ownedPets == null || PetData.ownedPets.length <= 1) return;
        int idx = 0;
        for (int i = 0; i < PetData.ownedPets.length; ++i) {
            if (PetData.ownedPets[i].uid == this.targetPetUid) {
                idx = (i + 1) % PetData.ownedPets.length;
                break;
            }
        }
        this.targetPetUid = PetData.ownedPets[idx].uid;
        this.rebuildCommands();
    }

    private void doPrimaryAction() {
        if (this.activeTab == TAB_MY_PETS) {
            PetData.OwnedPet p = getSelectedTargetPet();
            if (p == null) {
                switchTab(TAB_SHOP_PET);
                return;
            }
            int sendUid = (p.uid == PetData.activePetUid) ? -1 : p.uid;
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetEquip(sendUid);
        } else if (this.activeTab == TAB_EQUIPS) {
            PetData.OwnedEquip[] list = getFilteredEquips();
            if (list.length == 0) {
                switchTab(TAB_SHOP_EQUIP);
                return;
            }
            if (this.selIndex < 0 || this.selIndex >= list.length) return;
            PetData.OwnedEquip eq = list[this.selIndex];
            PetData.EquipTemplate tpl = PetData.findEquipTemplate(eq.templateId);
            if (tpl == null) return;
            int equipUidToSend = (eq.equippedPetUid > 0) ? -1 : eq.uid;
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetEquipItem(0, tpl.slot, equipUidToSend);
        } else if (this.activeTab == TAB_SHOP_PET) {
            if (PetData.petBoxCount > 0) {
                doOpenPetBox();
            } else {
                doCraftPetBox();
            }
        } else if (this.activeTab == TAB_SHOP_EQUIP) {
            if (PetData.equipCatalog == null || this.selIndex < 0 || this.selIndex >= PetData.equipCatalog.length) return;
            final PetData.EquipTemplate tpl = PetData.equipCatalog[this.selIndex];
            if (PetData.hasOwnedEquipTemplate(tpl.id)) {
                GameCanvas.void_a("B\u1ea1n \u0111\u00e3 c\u00f3 " + tpl.name + " r\u1ed3i!");
                return;
            }
            int have = PetData.getEquipShardOwned(tpl.id);
            if (have < tpl.shardNeed) {
                GameCanvas.void_a("Ch\u01b0a \u0111\u1ee7 m\u1ea3nh gh\u00e9p " + tpl.name + " (" + have + "/" + tpl.shardNeed + ")!");
                return;
            }
            GameCanvas.a("Gh\u00e9p " + tpl.name + " (" + PetData.getSlotName(tpl.slot) + ") t\u1eeb " + tpl.shardNeed + " m\u1ea3nh?",
                    new IActionListener() {
                        public void a() {
                            GameCanvas.d();
                            ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetBuyEquip(tpl.id);
                        }
                    });
        }
    }

    private void doCraftPetBox() {
        int have = PetData.petBoxShardCount;
        int need = PetData.petBoxShardNeed > 0 ? PetData.petBoxShardNeed : 30;
        if (have < need) {
            GameCanvas.void_a("Ch\u01b0a \u0111\u1ee7 M\u1ea3nh H\u1ed9p Pet (" + have + "/" + need + ")!");
            return;
        }
        GameCanvas.a("Gh\u00e9p 1 H\u1ed9p Th\u00fa C\u01b0ng t\u1eeb " + need + " M\u1ea3nh H\u1ed9p Pet?",
                new IActionListener() {
                    public void a() {
                        GameCanvas.d();
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetCraftBox();
                    }
                });
    }

    private void doOpenPetBox() {
        if (PetData.petBoxCount < 1) {
            GameCanvas.void_a("B\u1ea1n ch\u01b0a c\u00f3 H\u1ed9p Th\u00fa C\u01b0ng! H\u00e3y gh\u00e9p t\u1eeb " + PetData.petBoxShardNeed + " M\u1ea3nh H\u1ed9p Pet.");
            return;
        }
        GameCanvas.a("M\u1edf 1 H\u1ed9p Th\u00fa C\u01b0ng nh\u1eadn 1 Tr\u1ee9ng Pet ng\u1eabu nhi\u00ean (ch\u1ec9 s\u1ed1 100-1000)?",
                new IActionListener() {
                    public void a() {
                        GameCanvas.d();
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetOpenBox();
                    }
                });
    }

    private void doSecondaryAction() {
        if (this.activeTab == TAB_MY_PETS) {
            PetData.OwnedPet p = getSelectedTargetPet();
            if (p != null) {
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetUpgrade(p.uid, 1);
            }
        } else if (this.activeTab == TAB_EQUIPS) {
            PetData.OwnedEquip[] list = getFilteredEquips();
            if (list.length > 0 && this.selIndex >= 0 && this.selIndex < list.length) {
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetUpgradeEquip(list[this.selIndex].uid);
            }
        } else if (this.activeTab == TAB_SHOP_PET) {
            doOpenPetBox();
        }
    }

    private void doEvolveAction() {
        if (this.activeTab != TAB_MY_PETS) return;
        final PetData.OwnedPet p = getSelectedTargetPet();
        if (p == null) return;
        if (p.evoStage >= PetData.MAX_EVOLUTION_STAGE) {
            GameCanvas.void_a("Pet \u0111\u00e3 \u0111\u1ea1t t\u1ed1i \u0111a 5* (Ch\u00ed T\u00f4n)!");
            return;
        }
        if (p.level < p.evoReqLevel) {
            GameCanvas.void_a("C\u1ea7n n\u00e2ng Pet \u0111\u1ea1t Lv." + p.evoReqLevel + " \u0111\u1ec3 ti\u1ebfn h\u00f3a l\u00ean "
                    + (p.evoStage + 1) + "*!");
            return;
        }
        String nextName = PetData.getEvoName(p.evoStage + 1);
        String nextForm = PetData.getEvolvedPetName(p.templateId, p.evoStage + 1, nextName);
        if (PetData.evolveStoneCount < p.evoStoneCost) {
            GameCanvas.void_a("Thi\u1ebfu \u0110\u00e1 Ti\u1ebfn H\u00f3a Pet! C\u1ea7n " + p.evoStoneCost
                    + " vi\u00ean (\u0111ang c\u00f3 " + PetData.evolveStoneCount + ").");
            return;
        }
        GameCanvas.a("Ti\u1ebfn h\u00f3a " + getPetName(p) + " l\u00ean " + (p.evoStage + 1) + "* (" + nextForm + ", " + p.evoStoneCost + " \u0110\u00e1 TH)? +500 t\u1ea5t c\u1ea3 5 ch\u1ec9 s\u1ed1!",
                new IActionListener() {
                    public void a() {
                        GameCanvas.d();
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPetEvolve(p.uid);
                    }
                });
    }

    private void computeLayout() {
        int sw = GameCanvas.var_int_b;
        int sh = GameCanvas.var_int_c;
        int barH = BaseScreen.var_int_r;
        int hudTop = 10;

        int maxTiles = Math.max(8, (sw - 12) / 21);
        int desiredTiles = Math.min(maxTiles, Math.max(10, (sw - 20) / 21));
        if (desiredTiles > 20) desiredTiles = 20;
        this.frameTiles = desiredTiles;
        this.boxW = this.frameTiles * 21;
        this.boxX = (sw - this.boxW) / 2;

        int availH = sh - barH - hudTop - 6;
        this.boxH = Math.min(availH, Math.max(185, sh - barH - 22));
        this.boxY = hudTop + (sh - barH - hudTop - this.boxH) / 2;
        if (this.boxY < hudTop + 2) this.boxY = hudTop + 2;

        int innerX = this.boxX + 9;
        int innerW = this.boxW - 18;

        this.tabY = this.boxY + 24;
        this.tabH = 18;
        this.tabW = innerW / TAB_LABELS.length;

        int contentTop = this.tabY + this.tabH + 4;
        int contentBottom = this.boxY + this.boxH - 20;
        int contentH = Math.max(96, contentBottom - contentTop);

        this.leftX = innerX;
        this.leftY = contentTop;
        this.leftW = (innerW * 47) / 100;
        this.leftH = contentH;

        this.rightX = this.leftX + this.leftW + 4;
        this.rightY = contentTop;
        this.rightW = innerW - this.leftW - 4;
        this.rightH = contentH;

        this.slotSize = Math.min(26, Math.max(20, (this.rightW - 22) / 3));
        this.slotGap = 5;
        int slotsTotalW = this.slotSize * 3 + this.slotGap * 2;
        this.slotRowX = this.rightX + (this.rightW - slotsTotalW) / 2;
        this.slotRowY = this.rightY + 52;

        // Nut thao tac nhanh o day khung phai (3 nut tren Tab Pet, 2 nut tren Tab Trang bi)
        int btnH = 18;
        int btnY = this.rightY + this.rightH - btnH - 4;
        if (this.activeTab == TAB_MY_PETS) {
            int gap = 3;
            int w3 = (this.rightW - 8 - gap * 2) / 3;
            this.btn1X = this.rightX + 4;
            this.btn1Y = btnY;
            this.btn1W = w3;
            this.btn1H = btnH;

            this.btn2X = this.btn1X + w3 + gap;
            this.btn2Y = btnY;
            this.btn2W = w3;
            this.btn2H = btnH;

            this.btn3X = this.btn2X + w3 + gap;
            this.btn3Y = btnY;
            this.btn3W = this.rightX + this.rightW - 4 - this.btn3X;
            this.btn3H = btnH;
        } else {
            int halfBtn = (this.rightW - 12) / 2;
            this.btn1X = this.rightX + 4;
            this.btn1Y = btnY;
            this.btn1W = halfBtn;
            this.btn1H = btnH;

            this.btn2X = this.btn1X + halfBtn + 4;
            this.btn2Y = btnY;
            this.btn2W = this.rightW - halfBtn - 12;
            this.btn2H = btnH;

            this.btn3X = -100;
            this.btn3Y = -100;
            this.btn3W = 0;
            this.btn3H = 0;
        }

        this.footerY = this.boxY + this.boxH - 16;
    }

    public final void c() {
        ++this.animTick;
        if (this.evolveFlashTick > 0) {
            --this.evolveFlashTick;
        }
    }

    public final void a(Graphics g) {
        if (this.prevScreen != null) {
            this.prevScreen.a(g);
        }
        g.translate(-g.getTranslateX(), -g.getTranslateY());
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);

        this.computeLayout();
        this.ensureValidSelection();

        BaseScreen.a(g, this.boxY, this.frameTiles, this.boxH, "Th\u00fa C\u01b0ng (Pet)");

        // 4 Tab tren cung
        for (int i = 0; i < TAB_LABELS.length; ++i) {
            int tx = this.leftX + i * this.tabW;
            int tw = (i == TAB_LABELS.length - 1) ? (this.boxX + this.boxW - 9 - tx) : (this.tabW - 2);
            boolean active = (i == this.activeTab);
            g.setColor(active ? COL_TAB_ACTIVE : COL_TAB_IDLE);
            g.fillRoundRect(tx, this.tabY, tw, this.tabH, 4, 4);
            g.setColor(active ? COL_GOLD : COL_PANEL_STEEL);
            g.drawRoundRect(tx, this.tabY, tw - 1, this.tabH - 1, 4, 4);
            (active ? FontRenderer.b : FontRenderer.e).a(g, TAB_LABELS[i], tx + tw / 2, this.tabY + 3, 2);
        }

        // Khung trai & khung phai
        g.setColor(COL_PANEL_MID);
        g.fillRoundRect(this.leftX, this.leftY, this.leftW, this.leftH, 5, 5);
        g.setColor(COL_PANEL_STEEL);
        g.drawRoundRect(this.leftX, this.leftY, this.leftW - 1, this.leftH - 1, 5, 5);

        g.setColor(COL_PANEL_MID);
        g.fillRoundRect(this.rightX, this.rightY, this.rightW, this.rightH, 5, 5);
        g.setColor(COL_PANEL_STEEL);
        g.drawRoundRect(this.rightX, this.rightY, this.rightW - 1, this.rightH - 1, 5, 5);

        this.paintLeftList(g);
        this.paintRightDetail(g);

        // Footer: So luong Da Nang Cap Pet & Da Tien Hoa Pet trong Ruong Do (nen toi sac net, dung '-' thay '|')
        String footer = "\u0110\u00e1 NC Pet: " + PetData.upgradeStoneCount + "  -  \u0110\u00e1 TH Pet: " + PetData.evolveStoneCount;
        int pillW = Math.min(this.boxW - 18, FontRenderer.b.a(footer) + 14);
        int pillX = this.boxX + (this.boxW - pillW) / 2;
        g.setColor(COL_PANEL_DARK);
        g.fillRoundRect(pillX, this.footerY - 1, pillW, 14, 4, 4);
        g.setColor(COL_PANEL_STEEL);
        g.drawRoundRect(pillX, this.footerY - 1, pillW - 1, 13, 4, 4);
        FontRenderer.b.a(g, footer, this.boxX + this.boxW / 2, this.footerY, 2);

        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
        super.a(g);
    }

    private void paintLeftList(Graphics g) {
        int count = getListCount();
        int visibleRows = Math.max(1, (this.leftH - 8) / this.rowH);
        if (this.selIndex < this.scrollOffset) {
            this.scrollOffset = this.selIndex;
        } else if (this.selIndex >= this.scrollOffset + visibleRows) {
            this.scrollOffset = this.selIndex - visibleRows + 1;
        }
        int maxScroll = Math.max(0, count - visibleRows);
        if (this.scrollOffset > maxScroll) this.scrollOffset = maxScroll;
        if (this.scrollOffset < 0) this.scrollOffset = 0;

        g.setClip(this.leftX + 2, this.leftY + 2, this.leftW - 4, this.leftH - 4);
        if (count == 0) {
            String empty = (this.activeTab == TAB_MY_PETS)
                    ? "Ch\u01b0a c\u00f3 Pet.\nQua tab H\u1ed9p Pet m\u1edf Tr\u1ee9ng!"
                    : "Kho \u0111\u1ed3 Pet tr\u1ed1ng.\nQua tab Gh\u00e9p \u0110\u1ed3!";
            drawLines(g, FontRenderer.e, empty, this.leftX + 6, this.leftY + 12, this.leftW - 12, this.leftY + this.leftH - 6);
            g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
            return;
        }

        PetData.OwnedEquip[] filteredEq = (this.activeTab == TAB_EQUIPS) ? getFilteredEquips() : null;
        PetData.OwnedPet targetPet = getSelectedTargetPet();

        for (int i = 0; i < visibleRows; ++i) {
            int idx = this.scrollOffset + i;
            if (idx >= count) break;
            int ry = this.leftY + 4 + i * this.rowH;
            boolean sel = (idx == this.selIndex);
            g.setColor(sel ? COL_ROW_SEL : COL_ROW_BG);
            g.fillRect(this.leftX + 4, ry, this.leftW - 8, this.rowH - 2);
            g.setColor(sel ? COL_GOLD : 0x355C80);
            g.drawRect(this.leftX + 4, ry, this.leftW - 9, this.rowH - 3);

            int textX = this.leftX + 36;
            if (this.activeTab == TAB_MY_PETS) {
                PetData.OwnedPet p = PetData.ownedPets[idx];
                PetData.PetTemplate t = PetData.findPetTemplate(p.templateId);
                int type = t != null ? t.type : 0;
                int eqCnt = countEquipped(p);
                PetSprite.paintPet(g, p.templateId, type, p.level, eqCnt, Math.min(2, p.evoStage), this.leftX + 19, ry + 29, 2, this.animTick + idx * 3, false, false, false);
                String formName = PetData.getEvolvedPetName(p.templateId, p.evoStage, t != null ? t.name : "Pet");
                String name = formName + " Lv." + p.level;
                (p.uid == PetData.activePetUid ? FontRenderer.c : FontRenderer.b).a(g, clipText(name, this.leftW - 42), textX, ry + 3, 0);
                String sub = PetData.getEvoName(p.evoStage) + (p.uid == PetData.activePetUid ? " *G\u1ecdi" : "");
                g.setColor(PetData.getEvoColor(p.evoStage));
                g.fillRect(textX, ry + 18, 3, 7);
                FontRenderer.e.a(g, clipText(sub, this.leftW - 46), textX + 5, ry + 15, 0);
            } else if (this.activeTab == TAB_EQUIPS) {
                PetData.OwnedEquip eq = filteredEq[idx];
                PetData.EquipTemplate t = PetData.findEquipTemplate(eq.templateId);
                int slot = t != null ? t.slot : 0;
                int rarity = t != null ? t.rarity : 0;
                PetSprite.paintEquipIconByTemplate(g, eq.templateId, slot, rarity, this.leftX + 10, ry + 7);
                String name = (t != null ? t.name : "\u0110\u1ed3 Pet") + (eq.upgradeLevel > 0 ? " +" + eq.upgradeLevel : "");
                boolean worn = (eq.equippedPetUid > 0);
                (worn ? FontRenderer.c : FontRenderer.b).a(g, clipText(name, this.leftW - 42), textX, ry + 3, 0);
                String sub = PetData.getSlotName(slot) + (worn ? " (M\u1eb7c)" : "");
                FontRenderer.e.a(g, sub, textX, ry + 15, 0);
            } else if (this.activeTab == TAB_SHOP_PET) {
                PetData.PetTemplate t = PetData.petCatalog[idx];
                PetSprite.paintPet(g, t.id, t.type, 1, 0, 2, this.leftX + 19, ry + 29, 2, this.animTick + idx * 3, false, false, false);
                (t.rarity > 0 ? FontRenderer.c : FontRenderer.b).a(g, clipText(t.name, this.leftW - 42), textX, ry + 3, 0);
                g.setColor(PetData.getTypeColor(t.type));
                g.fillRect(textX, ry + 18, 3, 7);
                FontRenderer.e.a(g, PetData.getTypeShortTag(t.type) + " - Ng\u1eabu nhi\u00ean", textX + 5, ry + 15, 0);
            } else if (this.activeTab == TAB_SHOP_EQUIP) {
                PetData.EquipTemplate t = PetData.equipCatalog[idx];
                PetSprite.paintEquipIconByTemplate(g, t.id, t.slot, t.rarity, this.leftX + 10, ry + 7);
                boolean owned = PetData.hasOwnedEquipTemplate(t.id);
                int have = PetData.getEquipShardOwned(t.id);
                boolean ready = !owned && have >= t.shardNeed;
                (ready ? FontRenderer.c : FontRenderer.b).a(g, clipText(t.name, this.leftW - 42), textX, ry + 3, 0);
                String tag = owned ? "\u0110\u00e3 c\u00f3" : ("M\u1ea3nh: " + have + "/" + t.shardNeed);
                FontRenderer.e.a(g, PetData.getSlotName(t.slot) + " - " + tag, textX, ry + 15, 0);
            }
        }
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
    }

    private void paintRightDetail(Graphics g) {
        g.setClip(this.rightX + 2, this.rightY + 2, this.rightW - 4, this.rightH - 4);
        int px = this.rightX + 6;
        int pw = this.rightW - 12;
        int maxTextY = this.btn1Y - 4;

        if (this.activeTab == TAB_MY_PETS) {
            PetData.OwnedPet pet = getSelectedTargetPet();
            if (pet == null) {
                drawLines(g, FontRenderer.e, "Ch\u01b0a s\u1edf h\u1eefu Pet.\nGh\u00e9p v\u00e0 m\u1edf H\u1ed9p Th\u00fa C\u01b0ng t\u1ea1i tab H\u1ed9p Pet!", px, this.rightY + 12, pw, maxTextY);
                g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
                return;
            }
            PetData.PetTemplate tpl = PetData.findPetTemplate(pet.templateId);
            int type = tpl != null ? tpl.type : 0;
            int eqCnt = countEquipped(pet);

            // Preview dung bac tien hoa thuc te (So sinh -> Thieu nien -> Truong thanh -> Than Thu)
            int prevCx = this.rightX + 27;
            int prevCy = this.rightY + 29;
            PetSprite.paintPetPreview(g, pet.templateId, type, eqCnt, pet.evoStage, prevCx, prevCy, this.animTick);
            if (this.evolveFlashTick > 0) {
                int r = (28 - this.evolveFlashTick) + 6;
                for (int k = 0; k < 8; ++k) {
                    int sx = prevCx + ((k % 3 - 1) * r) / 2;
                    int sy = prevCy - 4 + ((k / 3 - 1) * r) / 2;
                    g.setColor((k & 1) == 0 ? 0xFFF59D : 0xFFFFFF);
                    g.fillRect(sx, sy, 3, 3);
                }
            }
            String evoFormName = PetData.getEvolvedPetName(pet.templateId, pet.evoStage, tpl != null ? tpl.name : "Pet");
            FontRenderer.c.a(g, clipText(evoFormName + " Lv." + pet.level, pw - 50), this.rightX + 52, this.rightY + 5, 0);
            FontRenderer.b.a(g, clipText(PetData.getEvoName(pet.evoStage) + (pet.uid == PetData.activePetUid ? " (G\u1ecdi)" : ""), pw - 50), this.rightX + 52, this.rightY + 18, 0);
            FontRenderer.d.a(g, clipText("NT: " + PetData.getPassiveName(pet.passiveId), pw - 50), this.rightX + 52, this.rightY + 31, 0);

            // 3 o trang bi Pet dung chung
            paintThreeSlots(g, pet, false);

            // Tong chi so Pet (da nhan he so tien hoa) + 3 trang bi
            PetData.StatSummary sum = PetData.computePetStats(pet);
            int ty = this.slotRowY + this.slotSize + 4;
            ty = drawStatSummary(g, sum, px, ty, pw, maxTextY - 22);

            if (pet.level < PetData.MAX_PET_LEVEL && ty <= maxTextY - 11) {
                String upCost = "N\u00e2ng Lv: " + pet.upgradeStoneCost + " \u0110\u00e1 NC";
                FontRenderer.d.a(g, clipText(upCost, pw), px, ty, 0);
                ty += 12;
            }
            if (pet.evoStage < PetData.MAX_EVOLUTION_STAGE && ty <= maxTextY - 10) {
                String evoInfo = "Ti\u1ebfn h\u00f3a(Lv." + pet.evoReqLevel + "): " + pet.evoStoneCost + " \u0110\u00e1 TH";
                FontRenderer.c.a(g, clipText(evoInfo, pw), px, ty, 0);
            }

            boolean canUp = (pet.level < PetData.MAX_PET_LEVEL && PetData.upgradeStoneCount >= pet.upgradeStoneCost);
            boolean canEvo = (pet.evoStage < PetData.MAX_EVOLUTION_STAGE
                    && pet.level >= pet.evoReqLevel
                    && PetData.evolveStoneCount >= pet.evoStoneCost);
            drawActionButton(g, this.btn1X, this.btn1Y, this.btn1W, this.btn1H,
                    pet.uid == PetData.activePetUid ? "Thu" : "G\u1ecdi",
                    pet.uid == PetData.activePetUid ? 0x8E24AA : 0x2E7D32);
            drawActionButton(g, this.btn2X, this.btn2Y, this.btn2W, this.btn2H,
                    pet.level < PetData.MAX_PET_LEVEL ? "Lv+" : "MAX",
                    pet.level < PetData.MAX_PET_LEVEL ? (canUp ? 0x1565C0 : 0x455A64) : 0x455A64);
            drawActionButton(g, this.btn3X, this.btn3Y, this.btn3W, this.btn3H,
                    pet.evoStage >= PetData.MAX_EVOLUTION_STAGE ? "Th\u1ea7n" : "T.H\u00f3a",
                    pet.evoStage >= PetData.MAX_EVOLUTION_STAGE ? 0x455A64 : (canEvo ? 0xE65100 : 0x5D4037));
        } else if (this.activeTab == TAB_EQUIPS) {
            FontRenderer.c.a(g, clipText("3 \u00d4 Trang B\u1ecb (D\u00f9ng chung)", pw), px, this.rightY + 5, 0);
            FontRenderer.e.a(g, "T\u1ea5t c\u1ea3 Pet d\u00f9ng chung 3 \u00f4 n\u00e0y:", px, this.rightY + 18, 0);

            int savedSlotY = this.slotRowY;
            this.slotRowY = this.rightY + 32;
            paintThreeSlots(g, null, true);

            int ty = this.slotRowY + this.slotSize + 4;
            PetData.OwnedEquip[] list = getFilteredEquips();
            if (list.length > 0 && this.selIndex >= 0 && this.selIndex < list.length) {
                PetData.OwnedEquip eq = list[this.selIndex];
                PetData.EquipTemplate tpl = PetData.findEquipTemplate(eq.templateId);
                if (tpl != null) {
                    FontRenderer.b.a(g, clipText(tpl.name + " +" + eq.upgradeLevel, pw), px, ty, 0);
                    ty += 12;
                    int mult = 100 + eq.upgradeLevel * 10;
                    PetData.StatSummary es = new PetData.StatSummary();
                    es.hpFlat = PetData.scale(tpl.hpFlat, mult);
                    es.hpPct = PetData.scale(tpl.hpPct, mult);
                    es.dameFlat = PetData.scale(tpl.dameFlat, mult);
                    es.damePct = PetData.scale(tpl.damePct, mult);
                    es.defFlat = PetData.scale(tpl.defFlat, mult);
                    es.defPct = PetData.scale(tpl.defPct, mult);
                    es.teamFlat = PetData.scale(tpl.teamFlat, mult);
                    es.teamPct = PetData.scale(tpl.teamPct, mult);
                    ty = drawStatSummary(g, es, px, ty, pw, maxTextY - 12);
                    if (eq.upgradeLevel < PetData.MAX_EQUIP_UPGRADE && ty <= maxTextY - 10) {
                        FontRenderer.d.a(g, clipText("\u0110\u1eadp +: " + eq.upgradeStoneCost + " \u0110\u00e1 NC", pw), px, ty, 0);
                    }
                    boolean worn = (eq.equippedPetUid > 0);
                    boolean canUpEq = (eq.upgradeLevel < PetData.MAX_EQUIP_UPGRADE && PetData.upgradeStoneCount >= eq.upgradeStoneCost);
                    drawActionButton(g, this.btn1X, this.btn1Y, this.btn1W, this.btn1H,
                            worn ? "Th\u00e1o \u0111\u1ed3" : "L\u1eafp \u0111\u1ed3", worn ? 0xAD1457 : 0x2E7D32);
                    drawActionButton(g, this.btn2X, this.btn2Y, this.btn2W, this.btn2H,
                            eq.upgradeLevel < PetData.MAX_EQUIP_UPGRADE ? "\u0110\u1eadp +" : "MAX",
                            canUpEq ? 0x1565C0 : 0x455A64);
                }
            } else {
                drawLines(g, FontRenderer.e, "Ch\u1ecdn \u0111\u1ed3 b\u00ean tr\u00e1i ho\u1eb7c qua tab Gh\u00e9p \u0110\u1ed3 \u0111\u1ec3 gh\u00e9p 3 trang b\u1ecb Pet.", px, ty, pw, maxTextY);
            }
            this.slotRowY = savedSlotY;
        } else if (this.activeTab == TAB_SHOP_PET) {
            if (PetData.petCatalog != null && this.selIndex >= 0 && this.selIndex < PetData.petCatalog.length) {
                PetData.PetTemplate t = PetData.petCatalog[this.selIndex];
                PetSprite.paintPetPreview(g, t.id, t.type, this.shopPreviewStage >= 3 ? 3 : 0, this.shopPreviewStage,
                        this.rightX + 27, this.rightY + 29, this.animTick);
                String previewName = PetData.getEvolvedPetName(t.id, this.shopPreviewStage, t.name);
                FontRenderer.c.a(g, clipText(previewName, pw - 50), this.rightX + 52, this.rightY + 5, 0);
                int haveSh = PetData.petBoxShardCount;
                int needSh = PetData.petBoxShardNeed > 0 ? PetData.petBoxShardNeed : 30;
                boolean canCraftBox = haveSh >= needSh;
                boolean canOpenBox = PetData.petBoxCount > 0;
                (canCraftBox ? FontRenderer.c : FontRenderer.b).a(g, clipText("M\u1ea3nh H\u1ed9p: " + haveSh + "/" + needSh, pw - 50), this.rightX + 52, this.rightY + 18, 0);
                (canOpenBox ? FontRenderer.c : FontRenderer.d).a(g, clipText("H\u1ed9p Pet: " + PetData.petBoxCount, pw - 50), this.rightX + 52, this.rightY + 30, 0);
                FontRenderer.e.a(g, clipText("Xem: " + PetData.getEvoName(this.shopPreviewStage) + " (ch\u1ea1m)", pw), px, this.rightY + 46, 0);

                String info = "M\u1edf H\u1ed9p ra 1 Tr\u1ee9ng Pet ng\u1eabu nhi\u00ean.\nDame/HP/PT/MM/DD: 100-1000 + 1 N\u1ed9i t\u1ea1i.\nC\u1ee9 100 Lv ti\u1ebfn h\u00f3a 1* (+500 all ch\u1ec9 s\u1ed1, max 5*).";
                drawLines(g, FontRenderer.e, info, px, this.rightY + 60, pw, maxTextY);

                drawActionButton(g, this.btn1X, this.btn1Y, this.btn1W, this.btn1H, "Gh\u00e9p H\u1ed9p", canCraftBox ? 0x2E7D32 : 0x455A64);
                drawActionButton(g, this.btn2X, this.btn2Y, this.btn2W, this.btn2H, "M\u1edf (" + PetData.petBoxCount + ")", canOpenBox ? 0xE65100 : 0x455A64);
            }
        } else if (this.activeTab == TAB_SHOP_EQUIP) {
            if (PetData.equipCatalog != null && this.selIndex >= 0 && this.selIndex < PetData.equipCatalog.length) {
                PetData.EquipTemplate t = PetData.equipCatalog[this.selIndex];
                g.setColor(COL_PANEL_DARK);
                g.fillRoundRect(this.rightX + 8, this.rightY + 8, 28, 28, 4, 4);
                g.setColor(PetData.getRarityColor(t.rarity));
                g.drawRoundRect(this.rightX + 8, this.rightY + 8, 27, 27, 4, 4);
                PetSprite.paintEquipIconByTemplate(g, t.id, t.slot, t.rarity, this.rightX + 14, this.rightY + 14);

                FontRenderer.c.a(g, clipText(t.name, pw - 38), this.rightX + 42, this.rightY + 6, 0);
                FontRenderer.b.a(g, "\u00d4 " + (t.slot + 1) + ": " + PetData.getSlotName(t.slot), this.rightX + 42, this.rightY + 19, 0);
                int have = PetData.getEquipShardOwned(t.id);
                boolean owned = PetData.hasOwnedEquipTemplate(t.id);
                boolean ready = !owned && have >= t.shardNeed;
                String shardLine = owned ? "\u0110\u00e3 s\u1edf h\u1eefu" : ("M\u1ea3nh: " + have + "/" + t.shardNeed);
                (ready ? FontRenderer.c : FontRenderer.d).a(g, clipText(shardLine, pw - 38), this.rightX + 42, this.rightY + 31, 0);

                PetData.StatSummary base = new PetData.StatSummary();
                base.hpFlat = t.hpFlat; base.hpPct = t.hpPct;
                base.dameFlat = t.dameFlat; base.damePct = t.damePct;
                base.defFlat = t.defFlat; base.defPct = t.defPct;
                base.teamFlat = t.teamFlat; base.teamPct = t.teamPct;
                int ty = this.rightY + 46;
                ty = drawStatSummary(g, base, px, ty, pw, maxTextY - 22);
                drawLines(g, FontRenderer.e, t.desc, px, ty + 2, pw, maxTextY);

                String btnLabel = owned ? "\u0110\u00e3 s\u1edf h\u1eefu"
                        : (ready ? ("Gh\u00e9p \u0110\u1ed3 (" + have + "/" + t.shardNeed + ")") : ("Thi\u1ebfu m\u1ea3nh (" + have + "/" + t.shardNeed + ")"));
                drawActionButton(g, this.btn1X, this.btn1Y, this.rightW - 8, this.btn1H, btnLabel, ready ? 0x2E7D32 : 0x455A64);
            }
        }
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
    }

    private void paintThreeSlots(Graphics g, PetData.OwnedPet pet, boolean showFilterBorder) {
        for (int s = 0; s < PetData.EQUIP_SLOTS; ++s) {
            int sx = this.slotRowX + s * (this.slotSize + this.slotGap);
            int sy = this.slotRowY;
            g.setColor(COL_PANEL_DARK);
            g.fillRect(sx, sy, this.slotSize, this.slotSize);
            boolean filterSelected = showFilterBorder && (this.selEquipSlot == s);
            int sharedUid = (PetData.sharedEquipUids != null && s < PetData.sharedEquipUids.length)
                    ? PetData.sharedEquipUids[s] : -1;
            PetData.OwnedEquip worn = PetData.findOwnedEquip(sharedUid);
            if (worn != null) {
                PetData.EquipTemplate tpl = PetData.findEquipTemplate(worn.templateId);
                int rarity = tpl != null ? tpl.rarity : 0;
                PetSprite.paintEquipIconByTemplate(g, worn.templateId, s, rarity, sx + (this.slotSize - 16) / 2, sy + (this.slotSize - 16) / 2);
                if (worn.upgradeLevel > 0) {
                    FontRenderer.c.a(g, "+" + worn.upgradeLevel, sx + this.slotSize - 1, sy + this.slotSize - 10, 1);
                }
                g.setColor(filterSelected ? 0xFFFFFF : PetData.getRarityColor(rarity));
            } else {
                String tag = (s == 0) ? "VK" : (s == 1 ? "GP" : "PH");
                FontRenderer.e.a(g, tag, sx + this.slotSize / 2, sy + (this.slotSize - 10) / 2, 2);
                g.setColor(filterSelected ? COL_GOLD : 0x5584B0);
            }
            g.drawRect(sx, sy, this.slotSize - 1, this.slotSize - 1);
        }
    }

    private static void drawActionButton(Graphics g, int x, int y, int w, int h, String label, int bgCol) {
        g.setColor(bgCol);
        g.fillRoundRect(x, y, w, h, 4, 4);
        g.setColor(0xFFFFFF);
        g.drawRoundRect(x, y, w - 1, h - 1, 4, 4);
        FontRenderer.b.a(g, label, x + w / 2, y + 3, 2);
    }

    private static int drawStatSummary(Graphics g, PetData.StatSummary s, int x, int y, int maxW, int maxY) {
        if (s == null) return y;
        StringBuffer sb = new StringBuffer();
        if (s.dameFlat > 0 || s.damePct > 0 || s.hpFlat > 0 || s.hpPct > 0) {
            if (s.dameFlat > 0 || s.damePct > 0) {
                sb.append("Dame:").append(s.dameFlat);
                if (s.damePct > 0) sb.append("+").append(s.damePct).append("%");
                sb.append(" ");
            }
            if (s.hpFlat > 0 || s.hpPct > 0) {
                sb.append("HP:").append(s.hpFlat);
                if (s.hpPct > 0) sb.append("+").append(s.hpPct).append("%");
            }
            sb.append("\n");
        }
        if (s.defFlat > 0 || s.defPct > 0 || s.luckFlat > 0 || s.luckPct > 0) {
            if (s.defFlat > 0 || s.defPct > 0) {
                sb.append("PT:").append(s.defFlat);
                if (s.defPct > 0) sb.append("+").append(s.defPct).append("%");
                sb.append(" ");
            }
            if (s.luckFlat > 0 || s.luckPct > 0) {
                sb.append("MM:").append(s.luckFlat);
                if (s.luckPct > 0) sb.append("+").append(s.luckPct).append("%");
            }
            sb.append("\n");
        }
        if (s.teamFlat > 0 || s.teamPct > 0) {
            sb.append("DD:").append(s.teamFlat);
            if (s.teamPct > 0) sb.append("+").append(s.teamPct).append("%");
            sb.append("\n");
        }
        if (sb.length() == 0) {
            return y;
        }
        return drawLines(g, FontRenderer.b, sb.toString().trim(), x, y, maxW, maxY);
    }

    private static int drawLines(Graphics g, FontRenderer font, String text, int x, int y, int maxW, int maxY) {
        if (text == null || text.length() == 0) return y;
        int curY = y;
        int start = 0;
        int len = text.length();
        while (start <= len && curY <= maxY - 10) {
            int nl = text.indexOf('\n', start);
            String seg = (nl >= 0) ? text.substring(start, nl) : text.substring(start);
            String[] wrapped = font.a(seg, maxW);
            for (int i = 0; i < wrapped.length && curY <= maxY - 10; ++i) {
                font.a(g, wrapped[i], x, curY, 0);
                curY += 12;
            }
            if (nl < 0) break;
            start = nl + 1;
        }
        return curY;
    }

    private static int countEquipped(PetData.OwnedPet p) {
        return PetData.countSharedEquipped();
    }

    private static String getPetName(PetData.OwnedPet p) {
        if (p == null) return "";
        PetData.PetTemplate t = PetData.findPetTemplate(p.templateId);
        return t != null ? t.name : "Pet";
    }

    private static String formatCost(long xu, long luong) {
        if (xu > 0 && luong > 0) {
            return DataUtils.a(xu) + " Xu + " + DataUtils.a(luong) + " L";
        }
        if (xu > 0) return DataUtils.a(xu) + " Xu";
        if (luong > 0) return DataUtils.a(luong) + " L\u01b0\u1ee3ng";
        return "Mi\u1ec5n ph\u00ed";
    }

    private static String clipText(String s, int maxPx) {
        if (s == null) return "";
        if (FontRenderer.b.a(s) <= maxPx) return s;
        String t = s;
        while (t.length() > 3 && FontRenderer.b.a(t + "..") > maxPx) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "..";
    }

    public final void void_b() {
        super.void_b();
        this.computeLayout();
        int count = getListCount();

        if (GameCanvas.var_boolean_arr_a[4]) {
            GameCanvas.var_boolean_arr_a[4] = false;
            switchTab((this.activeTab + TAB_LABELS.length - 1) % TAB_LABELS.length);
            return;
        }
        if (GameCanvas.var_boolean_arr_a[6]) {
            GameCanvas.var_boolean_arr_a[6] = false;
            switchTab((this.activeTab + 1) % TAB_LABELS.length);
            return;
        }
        if (GameCanvas.var_boolean_arr_a[2]) {
            GameCanvas.var_boolean_arr_a[2] = false;
            if (count > 0) {
                this.selIndex = (this.selIndex - 1 + count) % count;
                this.rebuildCommands();
            }
            return;
        }
        if (GameCanvas.var_boolean_arr_a[8]) {
            GameCanvas.var_boolean_arr_a[8] = false;
            if (count > 0) {
                this.selIndex = (this.selIndex + 1) % count;
                this.rebuildCommands();
            }
            return;
        }

        if (GameCanvas.var_boolean_c) {
            int px = GameCanvas.f;
            int py = GameCanvas.g;
            if (py >= GameCanvas.var_int_c - BaseScreen.var_int_r) {
                return;
            }
            // Click tren 4 tab
            if (py >= this.tabY && py <= this.tabY + this.tabH && px >= this.leftX && px <= this.boxX + this.boxW - 9) {
                int ti = (px - this.leftX) / Math.max(1, this.tabW);
                if (ti >= TAB_LABELS.length) ti = TAB_LABELS.length - 1;
                switchTab(ti);
                return;
            }
            // Click tren danh sach ben trai
            if (px >= this.leftX && px <= this.leftX + this.leftW && py >= this.leftY && py <= this.leftY + this.leftH) {
                int rel = (py - (this.leftY + 4)) / this.rowH;
                int clicked = this.scrollOffset + rel;
                if (rel >= 0 && clicked >= 0 && clicked < count) {
                    if (clicked == this.selIndex && (this.activeTab == TAB_MY_PETS || this.activeTab == TAB_EQUIPS)) {
                        // Bam lan 2: giu chon
                    }
                    this.selIndex = clicked;
                    if (this.activeTab == TAB_MY_PETS && PetData.ownedPets != null && clicked < PetData.ownedPets.length) {
                        this.targetPetUid = PetData.ownedPets[clicked].uid;
                    }
                    this.rebuildCommands();
                }
                return;
            }
            // Click 3 o trang bi o khung phai
            int checkSlotY = (this.activeTab == TAB_EQUIPS) ? (this.rightY + 32) : this.slotRowY;
            if ((this.activeTab == TAB_MY_PETS || this.activeTab == TAB_EQUIPS)
                    && py >= checkSlotY && py <= checkSlotY + this.slotSize) {
                for (int s = 0; s < PetData.EQUIP_SLOTS; ++s) {
                    int sx = this.slotRowX + s * (this.slotSize + this.slotGap);
                    if (px >= sx && px <= sx + this.slotSize) {
                        if (this.activeTab == TAB_MY_PETS) {
                            this.selEquipSlot = s;
                            switchTab(TAB_EQUIPS);
                        } else {
                            this.selEquipSlot = (this.selEquipSlot == s) ? -1 : s;
                            this.selIndex = 0;
                            this.scrollOffset = 0;
                            this.rebuildCommands();
                        }
                        return;
                    }
                }
            }
            // Cham vao vung thong tin tren Tab Pet de xem chi tiet Noi Tai Pet
            if (this.activeTab == TAB_MY_PETS
                    && px >= this.rightX + 4 && px <= this.rightX + this.rightW - 4
                    && py >= this.rightY + 4 && py <= this.rightY + 48) {
                PetData.OwnedPet pet = getSelectedTargetPet();
                if (pet != null) {
                    GameCanvas.void_a("N\u1ed9i t\u1ea1i: " + PetData.getPassiveName(pet.passiveId)
                            + " - " + PetData.getPassiveDesc(pet.passiveId));
                    return;
                }
            }
            // Cham vao vung preview tren Hop Pet de xem thu 6 bac sao tien hoa (0* -> 5*)
            if (this.activeTab == TAB_SHOP_PET
                    && px >= this.rightX + 4 && px <= this.rightX + this.rightW - 4
                    && py >= this.rightY + 4 && py <= this.rightY + 58) {
                this.shopPreviewStage = (this.shopPreviewStage + 1) % 6;
                return;
            }
            // Click nut thao tac nhanh o day khung phai
            if (py >= this.btn1Y && py <= this.btn1Y + this.btn1H) {
                if (this.activeTab == TAB_SHOP_EQUIP) {
                    if (px >= this.btn1X && px <= this.rightX + this.rightW - 4) {
                        doPrimaryAction();
                        return;
                    }
                } else if (this.activeTab == TAB_SHOP_PET) {
                    if (px >= this.btn1X && px <= this.btn1X + this.btn1W) {
                        doCraftPetBox();
                        return;
                    }
                    if (px >= this.btn2X && px <= this.btn2X + this.btn2W) {
                        doOpenPetBox();
                        return;
                    }
                } else {
                    if (px >= this.btn1X && px <= this.btn1X + this.btn1W) {
                        doPrimaryAction();
                        return;
                    }
                    if (px >= this.btn2X && px <= this.btn2X + this.btn2W) {
                        doSecondaryAction();
                        return;
                    }
                    if (this.activeTab == TAB_MY_PETS && px >= this.btn3X && px <= this.btn3X + this.btn3W) {
                        doEvolveAction();
                        return;
                    }
                }
            }
        }
    }
}
