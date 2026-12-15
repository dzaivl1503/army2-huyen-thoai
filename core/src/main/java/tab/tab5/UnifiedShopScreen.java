package tab.tab5;

import java.util.Vector;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Man hinh Cua hang hop nhat 4 tab canh nhau: Item | Trang bi | Ngoc | Biet doi.
 * Bo cuc luoi vat pham ben trai + khung thong tin & mua nhanh ben phai + thanh Xu/Luong o day,
 * dung khung border va bang mau chuan cua Mobi Army 2.
 */
public final class UnifiedShopScreen extends BaseScreen {
    public static final int TAB_ITEM = 0;
    public static final int TAB_EQUIP = 1;
    public static final int TAB_GEM = 2;
    public static final int TAB_CLAN = 3;
    public static final int TAB_COUNT = 4;

    private static final String[] TAB_LABELS = new String[]{
        "Item",
        "Trang b\u1ecb",
        "Ng\u1ecdc",
        "Bi\u1ec7t \u0111\u1ed9i"
    };

    // Bang mau chuan Mobi Army 2
    private static final int COL_PANEL_DARK = 0x102845;
    private static final int COL_PANEL_MID = 0x1B3D63;
    private static final int COL_PANEL_STEEL = 0x2A537E;
    private static final int COL_PANEL_BORDER = 0x6A95BD;
    private static final int COL_GRID_BG = 0x0E233B;
    private static final int COL_CELL_BG = 0x163456;
    private static final int COL_CELL_BORDER = 0x2F5A86;
    private static final int COL_CELL_SEL_BG = 0x265482;
    private static final int COL_DETAIL_BG = 0x153152;
    private static final int COL_SELECT = 0xFFD889;
    private static final int COL_BTN_XU = 0x8A5A12;
    private static final int COL_BTN_LUONG = 0x1B6B5C;
    private static final int COL_FOOTER_BG = 0x0C1E33;

    private static UnifiedShopScreen instance;

    private BaseScreen prevScreen;
    private int activeTab = TAB_ITEM;

    // Du lieu cua 4 tab
    private Vector equipAll = new Vector();
    private Vector equipFiltered = new Vector();
    private Vector gemItems = new Vector();
    private Vector clanItems = new Vector();
    private boolean equipLoaded = false;
    private boolean gemLoaded = false;
    private boolean clanLoaded = false;

    // Trang thai chon & cuon cho tung tab
    private final int[] selectedIdx = new int[]{0, 0, 0, 0};
    private int scrollY = 0;
    private int targetScrollY = 0;
    private int maxScrollY = 0;
    private boolean dragging = false;
    private int dragStartY = 0;
    private int dragBaseScroll = 0;

    // Bo cuc dong theo kich thuoc man hinh
    private int frameTiles;
    private int boxX, boxY, boxW, boxH;
    private int tabBarX, tabBarY, tabBarW, tabBarH;
    private int gridX, gridY, gridW, gridH;
    private int gridCols, cellSize, gridPadX, gridPadY;
    private int detailX, detailY, detailW, detailH;
    private int footerX, footerY, footerW, footerH;
    private int btnXuX, btnXuY, btnXuW, btnXuH;
    private int btnLuongX, btnLuongY, btnLuongW, btnLuongH;
    private int btnFormulaX, btnFormulaY, btnFormulaW, btnFormulaH;
    private boolean hasBtnXu, hasBtnLuong, hasBtnFormula;
    private short formulaBtnItemId = -1;

    private UnifiedShopScreen() {
    }

    public static UnifiedShopScreen getInstance() {
        if (instance == null) {
            instance = new UnifiedShopScreen();
        }
        return instance;
    }

    public static boolean isOpen() {
        return instance != null && GameCanvas.var_game_BaseScreen_a == instance;
    }

    public static void resetSession() {
        if (instance != null) {
            instance.equipAll.removeAllElements();
            instance.equipFiltered.removeAllElements();
            instance.gemItems.removeAllElements();
            instance.clanItems.removeAllElements();
            instance.equipLoaded = false;
            instance.gemLoaded = false;
            instance.clanLoaded = false;
            for (int i = 0; i < TAB_COUNT; ++i) {
                instance.selectedIdx[i] = 0;
            }
            instance.scrollY = 0;
            instance.targetScrollY = 0;
            instance.prevScreen = null;
        }
    }

    public static void open(BaseScreen parent, int initialTab) {
        UnifiedShopScreen scr = getInstance();
        BaseScreen cur = (parent != null) ? parent : GameCanvas.var_game_BaseScreen_a;
        if (cur != null && cur != scr) {
            scr.prevScreen = cur;
        } else if (scr.prevScreen == null) {
            scr.prevScreen = MenuScreen.var_game_MenuScreen_a;
        }
        if (scr.prevScreen == MenuScreen.var_game_MenuScreen_a && MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.var_boolean_b = true;
        }

        scr.activeTab = clamp(initialTab, 0, TAB_COUNT - 1);
        scr.scrollY = 0;
        scr.targetScrollY = 0;
        scr.dragging = false;

        // Dong bo danh sach Item chien dau
        if (ExplosionEffect.var_game_ExplosionEffect_a == null) {
            ExplosionEffect.var_game_ExplosionEffect_a = new ExplosionEffect();
        }
        if (ExplosionEffect.getFightItems() != null) {
            ExplosionEffect.e();
        }

        // Tai du lieu 3 tab con lai tu server song song de chuyen tab la hien ngay
        scr.equipLoaded = false;
        scr.gemLoaded = false;
        scr.clanLoaded = false;
        ConnectionWatchdog cw = ConnectionWatchdog.game_ConnectionWatchdog_a();
        if (cw != null) {
            cw.l();                                    // Cmd 103: Shop trang bi
            cw.a((byte) 0, (byte) -1, (short) -1, -1); // Cmd -3:  Shop ngoc
            cw.c((byte) 0, (byte) -1, (byte) -1);      // Cmd -12: Item biet doi
        }

        scr.rebuildCommands();
        GameCanvas.d();
        scr.b_();
    }

    public static void onEquipShopLoaded(Vector items) {
        UnifiedShopScreen scr = getInstance();
        scr.equipAll.removeAllElements();
        scr.equipFiltered.removeAllElements();
        byte myChar = (TerrainMidlet.myInfo != null) ? TerrainMidlet.myInfo.var_byte_a : 0;
        if (items != null) {
            for (int i = 0; i < items.size(); ++i) {
                ItemTemplate it = (ItemTemplate) items.elementAt(i);
                if (it == null) continue;
                scr.equipAll.addElement(it);
                if (it.var_byte_b == myChar) {
                    scr.equipFiltered.addElement(it);
                }
            }
            if (scr.equipFiltered.size() == 0) {
                for (int i = 0; i < scr.equipAll.size(); ++i) {
                    scr.equipFiltered.addElement(scr.equipAll.elementAt(i));
                }
            }
        }
        scr.equipLoaded = true;
        scr.clampSelection(TAB_EQUIP);
    }

    public static void onSpecialShopLoaded(Vector items) {
        UnifiedShopScreen scr = getInstance();
        scr.gemItems.removeAllElements();
        if (items != null) {
            for (int i = 0; i < items.size(); ++i) {
                ItemTemplate it = (ItemTemplate) items.elementAt(i);
                if (it == null) continue;
                if (it.var_javax_microedition_lcdui_Image_a == null && GameHelper37.boolean_a(it.var_short_a)) {
                    it.var_javax_microedition_lcdui_Image_a = GameHelper37.javax_microedition_lcdui_Image_a(it.var_short_a);
                }
                scr.gemItems.addElement(it);
            }
        }
        scr.gemLoaded = true;
        scr.clampSelection(TAB_GEM);
    }

    public static void onSpecialIconLoaded(int iconId, Image img) {
        if (instance == null || img == null) {
            return;
        }
        for (int i = 0; i < instance.gemItems.size(); ++i) {
            ItemTemplate it = (ItemTemplate) instance.gemItems.elementAt(i);
            if (it != null && it.var_short_a == iconId) {
                it.var_javax_microedition_lcdui_Image_a = img;
            }
        }
    }

    public static void onClanShopLoaded(Vector items) {
        UnifiedShopScreen scr = getInstance();
        scr.clanItems.removeAllElements();
        if (items != null) {
            for (int i = 0; i < items.size(); ++i) {
                if (items.elementAt(i) != null) {
                    scr.clanItems.addElement(items.elementAt(i));
                }
            }
        }
        scr.clanLoaded = true;
        scr.clampSelection(TAB_CLAN);
    }

    public void closeScreen() {
        GameCanvas.d();
        BaseScreen back = (this.prevScreen != null) ? this.prevScreen : MenuScreen.var_game_MenuScreen_a;
        if (back == MenuScreen.var_game_MenuScreen_a && MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.var_boolean_b = false;
        }
        if (back != null) {
            back.b_();
        }
    }

    private void switchTab(int tab) {
        tab = clamp(tab, 0, TAB_COUNT - 1);
        this.activeTab = tab;
        this.scrollY = 0;
        this.targetScrollY = 0;
        this.dragging = false;
        clampSelection(tab);

        // Neu tab chua tai xong thi goi lai 1 lan de bao dam co du lieu
        ConnectionWatchdog cw = ConnectionWatchdog.game_ConnectionWatchdog_a();
        if (cw != null) {
            if (tab == TAB_EQUIP && !this.equipLoaded) {
                cw.l();
            } else if (tab == TAB_GEM && !this.gemLoaded) {
                cw.a((byte) 0, (byte) -1, (short) -1, -1);
            } else if (tab == TAB_CLAN && !this.clanLoaded) {
                cw.c((byte) 0, (byte) -1, (byte) -1);
            }
        }
        ensureSelectedVisible();
    }

    private Vector getActiveList() {
        switch (this.activeTab) {
            case TAB_ITEM: {
                Vector v = ExplosionEffect.getFightItems();
                return v != null ? v : new Vector();
            }
            case TAB_EQUIP:
                return this.equipFiltered;
            case TAB_GEM:
                return this.gemItems;
            case TAB_CLAN:
                return this.clanItems;
            default:
                return new Vector();
        }
    }

    private boolean isActiveTabLoading() {
        if (this.activeTab == TAB_EQUIP) return !this.equipLoaded;
        if (this.activeTab == TAB_GEM) return !this.gemLoaded;
        if (this.activeTab == TAB_CLAN) return !this.clanLoaded;
        return false;
    }

    private void clampSelection(int tab) {
        int size = 0;
        if (tab == TAB_ITEM) {
            Vector v = ExplosionEffect.getFightItems();
            size = (v != null) ? v.size() : 0;
        } else if (tab == TAB_EQUIP) {
            size = this.equipFiltered.size();
        } else if (tab == TAB_GEM) {
            size = this.gemItems.size();
        } else if (tab == TAB_CLAN) {
            size = this.clanItems.size();
        }
        if (size <= 0) {
            this.selectedIdx[tab] = 0;
        } else {
            this.selectedIdx[tab] = clamp(this.selectedIdx[tab], 0, size - 1);
        }
    }

    private void rebuildCommands() {
        this.f = new GameCommand("\u0110\u1ed5i tab", new IActionListener() {
            public void a() {
                switchTab((activeTab + 1) % TAB_COUNT);
            }
        });
        this.g = new GameCommand("Mua", new IActionListener() {
            public void a() {
                triggerBuySelected(-1);
            }
        });
        this.h = new GameCommand("\u0110\u00f3ng", new IActionListener() {
            public void a() {
                closeScreen();
            }
        });
    }

    // ------------------------------------------------------------------
    // Logic Mua hang chuan cho tung tab (khong doi giao thuc server)
    // ------------------------------------------------------------------

    /** preferredCurrency: 0 = Xu, 1 = Luong, -1 = tu chon / mo menu neu co ca 2. */
    private void triggerBuySelected(int preferredCurrency) {
        Vector list = getActiveList();
        if (list == null || list.size() == 0) {
            return;
        }
        int idx = clamp(this.selectedIdx[this.activeTab], 0, list.size() - 1);
        Object obj = list.elementAt(idx);
        if (obj == null) {
            return;
        }

        if (this.activeTab == TAB_ITEM) {
            buyFightItem((GameHelper31) obj, preferredCurrency);
        } else if (this.activeTab == TAB_EQUIP) {
            buyEquipItem((ItemTemplate) obj, preferredCurrency);
        } else if (this.activeTab == TAB_GEM) {
            buyGemItem((ItemTemplate) obj, preferredCurrency);
        } else if (this.activeTab == TAB_CLAN) {
            buyClanItem((PlayerSlot) obj, preferredCurrency);
        }
    }

    private void buyFightItem(final GameHelper31 item, final int preferredCurrency) {
        if (item == null) return;
        if (item.var_boolean_b) {
            GameCanvas.void_a("V\u1eadt ph\u1ea9m n\u00e0y mi\u1ec5n ph\u00ed, kh\u00f4ng c\u1ea7n mua.");
            return;
        }
        final boolean hasXu = item.var_int_a >= 0;
        final boolean hasLuong = item.var_int_b >= 0;
        if (!hasXu && !hasLuong) {
            GameCanvas.void_a("V\u1eadt ph\u1ea9m n\u00e0y kh\u00f4ng th\u1ec3 mua.");
            return;
        }
        if (item.var_byte_a == 36 || item.var_byte_a == 37) {
            GameCanvas.a(StringUtils.r(), new IActionListener() {
                public void a() {
                    GameCanvas.d();
                    promptFightItemQty(item, preferredCurrency);
                }
            }, new IActionListener() {
                public void a() {
                    GameCanvas.d();
                }
            });
            return;
        }
        promptFightItemQty(item, preferredCurrency);
    }

    private void promptFightItemQty(final GameHelper31 item, final int preferredCurrency) {
        GameCanvas.var_game_InputScreen_a.a("Nh\u1eadp s\u1ed1 l\u01b0\u1ee3ng (" + item.var_java_lang_String_a + "):", new IActionListener() {
            public void a() {
                int qty = parsePositiveInt(GameCanvas.var_game_InputScreen_a.a.java_lang_String_a(), 1);
                GameCanvas.var_game_GameHelper21_a = null;
                boolean hasXu = item.var_int_a >= 0;
                boolean hasLuong = item.var_int_b >= 0;
                if (preferredCurrency == 0 && hasXu) {
                    executeBuyFightItem((byte) 0, item, qty);
                } else if (preferredCurrency == 1 && hasLuong) {
                    executeBuyFightItem((byte) 1, item, qty);
                } else if (hasXu && hasLuong) {
                    Vector cmds = new Vector();
                    final int finalQty = qty;
                    cmds.addElement(new GameCommand("Mua b\u1eb1ng Xu (" + DataUtils.a((long) item.var_int_a * finalQty) + ")", new IActionListener() {
                        public void a() {
                            executeBuyFightItem((byte) 0, item, finalQty);
                        }
                    }));
                    cmds.addElement(new GameCommand("Mua b\u1eb1ng L\u01b0\u1ee3ng (" + DataUtils.a((long) item.var_int_b * finalQty) + ")", new IActionListener() {
                        public void a() {
                            executeBuyFightItem((byte) 1, item, finalQty);
                        }
                    }));
                    GameCanvas.var_game_GameHelper10_a.a(cmds, 2);
                } else if (hasXu) {
                    executeBuyFightItem((byte) 0, item, qty);
                } else if (hasLuong) {
                    executeBuyFightItem((byte) 1, item, qty);
                }
            }
        }, new IActionListener() {
            public void a() {
                GameCanvas.var_game_GameHelper21_a = null;
            }
        }, 1);
        GameCanvas.var_game_InputScreen_a.a.a("1");
        GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_InputScreen_a;
    }

    private void executeBuyFightItem(byte buyType, GameHelper31 item, int qty) {
        long cost = (buyType == 0) ? (long) item.var_int_a * qty : (long) item.var_int_b * qty;
        if (buyType == 0 && cost > TerrainMidlet.myInfo.getTotalXu()) {
            GameCanvas.void_a(StringUtils.bx());
            return;
        }
        if (buyType != 0 && cost > TerrainMidlet.myInfo.getTotalLuong()) {
            GameCanvas.void_a(StringUtils.bx());
            return;
        }
        ConnectionWatchdog.game_ConnectionWatchdog_a().a(buyType, item.var_byte_a, qty);
        GameCanvas.d();
    }

    private void buyEquipItem(final ItemTemplate item, int preferredCurrency) {
        if (item == null) return;
        boolean hasXu = item.var_int_e != -1;
        boolean hasLuong = item.var_int_f != -1;
        if (preferredCurrency == 0 && hasXu) {
            confirmBuyEquip(item, (byte) 0);
        } else if (preferredCurrency == 1 && hasLuong) {
            confirmBuyEquip(item, (byte) 1);
        } else if (hasXu && hasLuong) {
            Vector cmds = new Vector();
            cmds.addElement(new GameCommand(StringUtils.af() + " (" + DataUtils.a((long) item.var_int_e) + ")", new IActionListener() {
                public void a() {
                    confirmBuyEquip(item, (byte) 0);
                }
            }));
            cmds.addElement(new GameCommand(StringUtils.ae() + " (" + DataUtils.a((long) item.var_int_f) + ")", new IActionListener() {
                public void a() {
                    confirmBuyEquip(item, (byte) 1);
                }
            }));
            GameCanvas.var_game_GameHelper10_a.a(cmds, 2);
        } else if (hasXu) {
            confirmBuyEquip(item, (byte) 0);
        } else if (hasLuong) {
            confirmBuyEquip(item, (byte) 1);
        }
    }

    private void confirmBuyEquip(final ItemTemplate item, final byte buyType) {
        long price = (buyType == 0) ? item.var_int_e : item.var_int_f;
        String unit = (buyType == 0) ? StringUtils.aq() : StringUtils.ar();
        GameCanvas.b(StringUtils.t() + DataUtils.a(price) + " " + unit + "?", new IActionListener() {
            public void a() {
                GameCanvas.void_a(StringUtils.ds());
                ConnectionWatchdog.game_ConnectionWatchdog_a().a((byte) 0, null, (short) item.var_int_d, buyType);
            }
        });
    }

    private void buyGemItem(final ItemTemplate item, int preferredCurrency) {
        if (item == null) return;
        boolean hasXu = item.var_int_e != -1;
        boolean hasLuong = item.var_int_f != -1;
        if (preferredCurrency == 0 && hasXu) {
            promptGemQtyAndConfirm(item, (byte) 0);
        } else if (preferredCurrency == 1 && hasLuong) {
            promptGemQtyAndConfirm(item, (byte) 1);
        } else if (hasXu && hasLuong) {
            Vector cmds = new Vector();
            cmds.addElement(new GameCommand(StringUtils.af() + " (" + DataUtils.a((long) item.var_int_e) + ")", new IActionListener() {
                public void a() {
                    promptGemQtyAndConfirm(item, (byte) 0);
                }
            }));
            cmds.addElement(new GameCommand(StringUtils.ae() + " (" + DataUtils.a((long) item.var_int_f) + ")", new IActionListener() {
                public void a() {
                    promptGemQtyAndConfirm(item, (byte) 1);
                }
            }));
            GameCanvas.var_game_GameHelper10_a.a(cmds, 2);
        } else if (hasXu) {
            promptGemQtyAndConfirm(item, (byte) 0);
        } else if (hasLuong) {
            promptGemQtyAndConfirm(item, (byte) 1);
        }
    }

    private void promptGemQtyAndConfirm(final ItemTemplate item, final byte buyType) {
        if (item.var_boolean_b) {
            GameCanvas.var_game_InputScreen_a.a("Nh\u1eadp s\u1ed1 l\u01b0\u1ee3ng (" + item.var_java_lang_String_a + "):", new IActionListener() {
                public void a() {
                    int qty = parsePositiveInt(GameCanvas.var_game_InputScreen_a.a.java_lang_String_a(), 1);
                    GameCanvas.var_game_GameHelper21_a = null;
                    confirmBuyGem(item, buyType, qty);
                }
            }, new IActionListener() {
                public void a() {
                    GameCanvas.var_game_GameHelper21_a = null;
                }
            }, 1);
            GameCanvas.var_game_InputScreen_a.a.a("1");
            GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_InputScreen_a;
        } else {
            confirmBuyGem(item, buyType, 1);
        }
    }

    private void confirmBuyGem(final ItemTemplate item, final byte buyType, final int qty) {
        long unitPrice = (buyType == 0) ? item.var_int_e : item.var_int_f;
        String unit = (buyType == 0) ? StringUtils.aq() : StringUtils.ar();
        GameCanvas.b(StringUtils.t() + DataUtils.a(unitPrice * qty) + " " + unit + "?", new IActionListener() {
            public void a() {
                GameCanvas.void_a(StringUtils.ds());
                ConnectionWatchdog.game_ConnectionWatchdog_a().a((byte) 1, buyType, item.var_short_a, qty);
            }
        });
    }

    private void buyClanItem(final PlayerSlot slot, int preferredCurrency) {
        if (slot == null) return;
        boolean hasXu = slot.var_int_a != -1;
        boolean hasLuong = slot.var_int_b != -1;
        if (preferredCurrency == 0 && hasXu) {
            confirmBuyClan(slot, (byte) 0);
        } else if (preferredCurrency == 1 && hasLuong) {
            confirmBuyClan(slot, (byte) 1);
        } else if (hasXu && hasLuong) {
            Vector cmds = new Vector();
            cmds.addElement(new GameCommand(StringUtils.af() + " (" + DataUtils.a((long) slot.var_int_a) + ")", new IActionListener() {
                public void a() {
                    confirmBuyClan(slot, (byte) 0);
                }
            }));
            cmds.addElement(new GameCommand(StringUtils.ae() + " (" + DataUtils.a((long) slot.var_int_b) + ")", new IActionListener() {
                public void a() {
                    confirmBuyClan(slot, (byte) 1);
                }
            }));
            GameCanvas.var_game_GameHelper10_a.a(cmds, 2);
        } else if (hasXu) {
            confirmBuyClan(slot, (byte) 0);
        } else if (hasLuong) {
            confirmBuyClan(slot, (byte) 1);
        }
    }

    private void confirmBuyClan(final PlayerSlot slot, final byte buyType) {
        long price = (buyType == 0) ? slot.var_int_a : slot.var_int_b;
        String unit = (buyType == 0) ? StringUtils.aq() : StringUtils.ar();
        GameCanvas.b("Mua \"" + slot.var_java_lang_String_a + "\" v\u1edbi gi\u00e1 " + DataUtils.a(price) + " " + unit + "?", new IActionListener() {
            public void a() {
                ConnectionWatchdog.game_ConnectionWatchdog_a().c((byte) 1, buyType, slot.var_byte_a);
            }
        });
    }

    // ------------------------------------------------------------------
    // Tinh bo cuc dong & Cap nhat
    // ------------------------------------------------------------------

    public final void c() {
        if (this.prevScreen != null) {
            this.prevScreen.c();
        }
        if (this.scrollY != this.targetScrollY) {
            int diff = this.targetScrollY - this.scrollY;
            if (Math.abs(diff) <= 2) {
                this.scrollY = this.targetScrollY;
            } else {
                this.scrollY += diff / 3;
            }
        }
    }

    private void computeLayout() {
        int sw = GameCanvas.var_int_b;
        int sh = GameCanvas.var_int_c;
        int softH = BaseScreen.var_int_r;
        int availH = sh - softH;

        int maxW = Math.min(sw - 6, 376);
        this.frameTiles = clamp((maxW - 56) / 32, 5, 10);
        this.boxW = (this.frameTiles << 5) + 56;
        this.boxH = clamp(availH - 6, 188, 268);
        this.boxX = sw / 2 - this.boxW / 2;
        this.boxY = Math.max(3, (availH - this.boxH) / 2);

        int innerX = this.boxX + 7;
        int innerY = this.boxY + 22;
        int innerW = this.boxW - 14;
        int innerH = this.boxH - 28;

        // 1. Hang 4 tab canh nhau: Item | Trang bi | Ngoc | Biet doi
        this.tabBarX = innerX;
        this.tabBarY = innerY;
        this.tabBarW = innerW;
        this.tabBarH = 20;

        // 2. Thanh thong tin tien (Xu / Chi so / Luong / Khoa) o day khung
        this.footerH = 24;
        this.footerX = innerX;
        this.footerY = innerY + innerH - this.footerH;
        this.footerW = innerW;

        // 3. Than giua chia 2 cot: Luoi o vuong ben trai + Bang thong tin & mua ben phai
        int bodyY = this.tabBarY + this.tabBarH + 3;
        int bodyH = this.footerY - bodyY - 3;

        this.gridW = clamp(innerW * 55 / 100, 114, 198);
        this.gridX = innerX;
        this.gridY = bodyY;
        this.gridH = bodyH;

        this.cellSize = (this.gridW >= 166) ? 26 : 24;
        this.gridCols = Math.max(4, (this.gridW - 8) / this.cellSize);
        this.gridPadX = Math.max(3, (this.gridW - 4 - this.gridCols * this.cellSize) / 2);
        this.gridPadY = 4;

        this.detailX = this.gridX + this.gridW + 4;
        this.detailY = bodyY;
        this.detailW = innerX + innerW - this.detailX;
        this.detailH = bodyH;

        Vector list = getActiveList();
        int rows = (list.size() + this.gridCols - 1) / this.gridCols;
        int contentH = this.gridPadY * 2 + rows * this.cellSize;
        this.maxScrollY = Math.max(0, contentH - (this.gridH - 4));
        this.scrollY = clamp(this.scrollY, 0, this.maxScrollY);
        this.targetScrollY = clamp(this.targetScrollY, 0, this.maxScrollY);
    }

    private void ensureSelectedVisible() {
        this.computeLayout();
        int sel = this.selectedIdx[this.activeTab];
        int row = sel / Math.max(1, this.gridCols);
        int itemTop = this.gridPadY + row * this.cellSize;
        int itemBot = itemTop + this.cellSize;
        int viewH = this.gridH - 4;
        if (itemTop < this.targetScrollY) {
            this.targetScrollY = clamp(itemTop - 2, 0, this.maxScrollY);
        } else if (itemBot > this.targetScrollY + viewH) {
            this.targetScrollY = clamp(itemBot - viewH + 2, 0, this.maxScrollY);
        }
    }

    // ------------------------------------------------------------------
    // Ve giao dien Cua hang (border Mobi Army 2)
    // ------------------------------------------------------------------

    public final void a(Graphics g) {
        if (this.prevScreen != null) {
            this.prevScreen.a(g);
        }
        g.translate(-g.getTranslateX(), -g.getTranslateY());
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);

        this.computeLayout();

        // 1. Khung chuan Mobi Army 2
        BaseScreen.a(g, this.boxY, this.frameTiles, this.boxH, "C\u1eeda h\u00e0ng");

        // 2. Hang 4 tab canh nhau
        paintTabBar(g);

        // 3. Luoi o vat pham ben trai
        paintItemGrid(g);

        // 4. Khung thong tin chi tiet + nut Mua ben phai
        paintDetailPanel(g);

        // 5. Thanh Xu / Chi so / Luong / Khoa o day
        paintFooter(g);

        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
        super.a(g);
    }

    private void paintTabBar(Graphics g) {
        int gap = 2;
        int tw = (this.tabBarW - gap * (TAB_COUNT - 1)) / TAB_COUNT;
        for (int i = 0; i < TAB_COUNT; ++i) {
            int tx = this.tabBarX + i * (tw + gap);
            int curW = (i == TAB_COUNT - 1) ? (this.tabBarX + this.tabBarW - tx) : tw;
            boolean active = (i == this.activeTab);

            g.setColor(active ? COL_PANEL_DARK : COL_PANEL_STEEL);
            g.fillRoundRect(tx, this.tabBarY, curW, this.tabBarH, 4, 4);
            g.setColor(active ? COL_SELECT : COL_PANEL_BORDER);
            g.drawRoundRect(tx, this.tabBarY, curW - 1, this.tabBarH - 1, 4, 4);
            if (active) {
                g.setColor(COL_SELECT);
                g.fillRect(tx + 3, this.tabBarY + this.tabBarH - 2, curW - 6, 2);
            }

            FontRenderer fnt = active ? FontRenderer.c : FontRenderer.e;
            String lbl = trimToWidth(TAB_LABELS[i], curW - 4, fnt);
            fnt.a(g, lbl, tx + curW / 2, this.tabBarY + (this.tabBarH - 12) / 2, 2);
        }
    }

    private void paintItemGrid(Graphics g) {
        int x = this.gridX, y = this.gridY, w = this.gridW, h = this.gridH;
        g.setColor(COL_GRID_BG);
        g.fillRoundRect(x, y, w, h, 4, 4);
        g.setColor(COL_PANEL_BORDER);
        g.drawRoundRect(x, y, w - 1, h - 1, 4, 4);

        g.setClip(x + 2, y + 2, w - 4, h - 4);

        Vector list = getActiveList();
        if (list.size() == 0) {
            String msg = isActiveTabLoading()
                    ? "\u0110ang t\u1ea3i..."
                    : "Ch\u01b0a c\u00f3 v\u1eadt ph\u1ea9m.";
            FontRenderer.e.a(g, msg, x + w / 2, y + h / 2 - 6, 2);
            g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
            return;
        }

        int sel = clamp(this.selectedIdx[this.activeTab], 0, list.size() - 1);
        int visibleRows = Math.max(4, (h - this.gridPadY * 2 + this.cellSize - 1) / this.cellSize);
        int totalCells = Math.max(list.size(), visibleRows * this.gridCols);

        for (int i = 0; i < totalCells; ++i) {
            int col = i % this.gridCols;
            int row = i / this.gridCols;
            int cx = x + this.gridPadX + col * this.cellSize;
            int cy = y + this.gridPadY + row * this.cellSize - this.scrollY;
            if (cy + this.cellSize < y || cy > y + h) {
                continue;
            }
            boolean hasItem = (i < list.size());
            boolean isSel = hasItem && (i == sel);

            g.setColor(isSel ? COL_CELL_SEL_BG : COL_CELL_BG);
            g.fillRect(cx + 1, cy + 1, this.cellSize - 2, this.cellSize - 2);
            g.setColor(isSel ? COL_SELECT : COL_CELL_BORDER);
            g.drawRect(cx + 1, cy + 1, this.cellSize - 3, this.cellSize - 3);
            if (isSel) {
                g.drawRect(cx + 2, cy + 2, this.cellSize - 5, this.cellSize - 5);
            }

            if (hasItem) {
                paintGridCellIcon(g, list.elementAt(i), cx, cy, this.cellSize);
            }
        }

        // Thanh cuon ben phai luoi
        if (this.maxScrollY > 0) {
            int trackH = h - 8;
            int rows = (list.size() + this.gridCols - 1) / this.gridCols;
            int contentH = this.gridPadY * 2 + rows * this.cellSize;
            int thumbH = Math.max(14, (trackH * h) / Math.max(h, contentH));
            int thumbY = y + 4 + ((trackH - thumbH) * this.scrollY) / this.maxScrollY;
            g.setColor(COL_SELECT);
            g.fillRect(x + w - 4, thumbY, 2, thumbH);
        }

        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
    }

    private void paintGridCellIcon(Graphics g, Object obj, int cx, int cy, int size) {
        int ix = cx + (size - 16) / 2;
        int iy = cy + (size - 16) / 2;

        if (this.activeTab == TAB_ITEM) {
            GameHelper31 it = (GameHelper31) obj;
            it.a(g, ix, iy);
            if (it.var_boolean_b) {
                FontRenderer.h.a(g, "Free", cx + size - 3, cy + size - 9, 1);
            } else if (it.g > 0) {
                FontRenderer.h.a(g, String.valueOf(it.g), cx + size - 3, cy + size - 9, 1);
            }
        } else if (this.activeTab == TAB_EQUIP) {
            ItemTemplate it = (ItemTemplate) obj;
            it.a(g, ix, iy);
        } else if (this.activeTab == TAB_GEM) {
            ItemTemplate it = (ItemTemplate) obj;
            if (it.var_javax_microedition_lcdui_Image_a == null && GameHelper37.boolean_a(it.var_short_a)) {
                it.var_javax_microedition_lcdui_Image_a = GameHelper37.javax_microedition_lcdui_Image_a(it.var_short_a);
            }
            if (it.var_javax_microedition_lcdui_Image_a != null) {
                g.drawImage(it.var_javax_microedition_lcdui_Image_a, cx + size / 2, cy + size / 2, 3);
            } else {
                it.a(g, ix, iy);
            }
        } else if (this.activeTab == TAB_CLAN) {
            PlayerSlot slot = (PlayerSlot) obj;
            paintClanItemIcon(g, cx + size / 2, cy + size / 2, slot);
            FontRenderer.h.a(g, "L" + slot.c, cx + size - 3, cy + size - 9, 1);
        }
    }

    private static void paintClanItemIcon(Graphics g, int cx, int cy, PlayerSlot slot) {
        int id = slot != null ? (slot.var_byte_a & 0xFF) : 0;
        String name = (slot != null) ? slot.var_java_lang_String_a : "";
        Image icon = ClanItemIconArt.getIcon(id, name);
        if (icon != null) {
            g.drawImage(icon, cx, cy, 3);
            return;
        }
        // Fallback neu thiet bi khong tao duoc anh RGB
        g.setColor(0x42A5F5);
        g.fillRoundRect(cx - 6, cy - 7, 12, 11, 3, 3);
        g.setColor(COL_SELECT);
        g.drawRoundRect(cx - 6, cy - 7, 11, 10, 3, 3);
    }

    private void paintDetailPanel(Graphics g) {
        int x = this.detailX, y = this.detailY, w = this.detailW, h = this.detailH;
        g.setColor(COL_DETAIL_BG);
        g.fillRoundRect(x, y, w, h, 4, 4);
        g.setColor(COL_PANEL_BORDER);
        g.drawRoundRect(x, y, w - 1, h - 1, 4, 4);

        this.hasBtnXu = false;
        this.hasBtnLuong = false;
        this.hasBtnFormula = false;
        this.formulaBtnItemId = -1;

        Vector list = getActiveList();
        if (list.size() == 0) {
            String hint = isActiveTabLoading()
                    ? "\u0110ang t\u1ea3i c\u1eeda h\u00e0ng..."
                    : "Ch\u1ecdn v\u1eadt ph\u1ea9m \u0111\u1ec3 xem th\u00f4ng tin.";
            String[] lines = FontRenderer.e.a(hint, Math.max(40, w - 10));
            int ty = y + (h - lines.length * 13) / 2;
            for (int i = 0; i < lines.length; ++i) {
                FontRenderer.e.a(g, lines[i], x + w / 2, ty + i * 13, 2);
            }
            return;
        }

        int sel = clamp(this.selectedIdx[this.activeTab], 0, list.size() - 1);
        Object obj = list.elementAt(sel);

        String title = "";
        Vector infoLines = new Vector();
        long priceXu = -1;
        long priceLuong = -1;
        boolean isFree = false;

        if (this.activeTab == TAB_ITEM) {
            GameHelper31 it = (GameHelper31) obj;
            title = it.var_java_lang_String_a != null ? it.var_java_lang_String_a : "Item";
            isFree = it.var_boolean_b;
            priceXu = it.var_int_a;
            priceLuong = it.var_int_b;
            if (isFree) {
                infoLines.addElement("Tr\u1ea1ng th\u00e1i: Mi\u1ec5n ph\u00ed");
            } else {
                infoLines.addElement("\u0110ang c\u00f3: " + Math.max(0, it.g) + " c\u00e1i");
            }
            if (it.var_boolean_a) {
                infoLines.addElement("M\u1edf th\u00eam \u00f4 mang \u0111\u1ed3 trong tr\u1eadn.");
            }
        } else if (this.activeTab == TAB_EQUIP) {
            ItemTemplate it = (ItemTemplate) obj;
            title = it.var_java_lang_String_a != null ? it.var_java_lang_String_a : "Trang b\u1ecb";
            priceXu = it.var_int_e;
            priceLuong = it.var_int_f;
            if (it.var_byte_e > 0) {
                infoLines.addElement("H\u1ea1n s\u1eed d\u1ee5ng: " + it.var_byte_e + " ng\u00e0y");
            }
            String stats = it.java_lang_String_b();
            if (stats != null && stats.trim().length() > 0) {
                infoLines.addElement(stats.trim());
            }
        } else if (this.activeTab == TAB_GEM) {
            ItemTemplate it = (ItemTemplate) obj;
            title = it.var_java_lang_String_a != null ? it.var_java_lang_String_a : "Ng\u1ecdc";
            priceXu = it.var_int_e;
            priceLuong = it.var_int_f;
            if (it.var_byte_e > 0) {
                infoLines.addElement("H\u1ea1n: " + it.var_byte_e + " ng\u00e0y");
            }
            if (it.var_java_lang_String_b != null && it.var_java_lang_String_b.trim().length() > 0) {
                infoLines.addElement(it.var_java_lang_String_b.trim());
                if (it.var_java_lang_String_b.startsWith(StringUtils.j())) {
                    this.hasBtnFormula = true;
                    this.formulaBtnItemId = it.var_short_a;
                }
            }
        } else if (this.activeTab == TAB_CLAN) {
            PlayerSlot slot = (PlayerSlot) obj;
            title = slot.var_java_lang_String_a != null ? slot.var_java_lang_String_a : "Item bi\u1ec7t \u0111\u1ed9i";
            priceXu = slot.var_int_a;
            priceLuong = slot.var_int_b;
            infoLines.addElement("Y\u00eau c\u1ea7u Bi\u1ec7t \u0111\u1ed9i Lv." + slot.c);
            infoLines.addElement("Th\u1eddi h\u1ea1n: " + slot.var_byte_b + " gi\u1edd");
        }

        // Khung nho cho icon + ten vat pham o dau panel phai
        g.setClip(x + 2, y + 2, w - 4, h - 4);
        int iconBoxX = x + 5;
        int iconBoxY = y + 5;
        g.setColor(COL_GRID_BG);
        g.fillRoundRect(iconBoxX, iconBoxY, 24, 24, 3, 3);
        g.setColor(COL_SELECT);
        g.drawRoundRect(iconBoxX, iconBoxY, 23, 23, 3, 3);
        paintGridCellIcon(g, obj, iconBoxX, iconBoxY, 24);

        int titleX = iconBoxX + 28;
        int titleMaxW = Math.max(30, x + w - titleX - 4);
        String[] titleLines = FontRenderer.c.a(title, titleMaxW);
        int maxTitleLines = Math.min(2, titleLines.length);
        for (int i = 0; i < maxTitleLines; ++i) {
            FontRenderer.c.a(g, titleLines[i], titleX, iconBoxY + i * 12, 0);
        }

        // Duong ke ngan
        int divY = iconBoxY + 28;
        g.setColor(COL_PANEL_BORDER);
        g.drawLine(x + 5, divY, x + w - 6, divY);

        // Vung nut Mua (va nut Cong thuc neu la sach cong thuc) o day panel phai
        boolean hasBuyRow = !isFree && (priceXu >= 0 || priceLuong >= 0);
        int btnAreaH = (hasBuyRow ? 22 : 0) + (this.hasBtnFormula ? 20 : 0);
        int infoTop = divY + 4;
        int infoBot = y + h - btnAreaH - 4;

        // Dong gia Xu / Luong ro rang
        int curY = infoTop;
        if (!isFree) {
            if (priceXu >= 0 && curY + 11 <= infoBot) {
                FontRenderer.c.a(g, "Xu: " + DataUtils.a(priceXu), x + 5, curY, 0);
                curY += 12;
            }
            if (priceLuong >= 0 && curY + 11 <= infoBot) {
                FontRenderer.b.a(g, "L\u01b0\u1ee3ng: " + DataUtils.a(priceLuong), x + 5, curY, 0);
                curY += 12;
            }
        }

        // Mo ta / chi so tu dong ngat dong
        int descMaxW = Math.max(40, w - 10);
        for (int i = 0; i < infoLines.size() && curY + 11 <= infoBot; ++i) {
            String raw = (String) infoLines.elementAt(i);
            String[] wrapped = FontRenderer.e.a(raw, descMaxW);
            for (int k = 0; k < wrapped.length && curY + 11 <= infoBot; ++k) {
                FontRenderer.e.a(g, wrapped[k], x + 5, curY, 0);
                curY += 12;
            }
        }

        // Ve nut Xem Cong Thuc (che do) ngay tren hang nut Mua neu la sach cong thuc
        if (this.hasBtnFormula) {
            this.btnFormulaX = x + 5;
            this.btnFormulaY = y + h - (hasBuyRow ? 42 : 22);
            this.btnFormulaW = w - 10;
            this.btnFormulaH = 17;
            paintActionBtn(g, this.btnFormulaX, this.btnFormulaY, this.btnFormulaW, this.btnFormulaH, 0x264D73, "Xem c\u00f4ng th\u1ee9c");
        }

        // Ve nut Mua Xu / Mua Luong ngay trong khung phai
        if (hasBuyRow) {
            int by = y + h - 22;
            int bh = 18;
            boolean showXu = priceXu >= 0;
            boolean showLuong = priceLuong >= 0;
            if (showXu && showLuong) {
                int bw = (w - 13) / 2;
                this.btnXuX = x + 5;
                this.btnXuY = by;
                this.btnXuW = bw;
                this.btnXuH = bh;
                this.hasBtnXu = true;

                this.btnLuongX = this.btnXuX + bw + 3;
                this.btnLuongY = by;
                this.btnLuongW = x + w - 5 - this.btnLuongX;
                this.btnLuongH = bh;
                this.hasBtnLuong = true;

                paintActionBtn(g, this.btnXuX, this.btnXuY, this.btnXuW, this.btnXuH, COL_BTN_XU, "Mua Xu");
                paintActionBtn(g, this.btnLuongX, this.btnLuongY, this.btnLuongW, this.btnLuongH, COL_BTN_LUONG, "L\u01b0\u1ee3ng");
            } else if (showXu) {
                this.btnXuX = x + 5;
                this.btnXuY = by;
                this.btnXuW = w - 10;
                this.btnXuH = bh;
                this.hasBtnXu = true;
                paintActionBtn(g, this.btnXuX, this.btnXuY, this.btnXuW, this.btnXuH, COL_BTN_XU, "Mua b\u1eb1ng Xu");
            } else if (showLuong) {
                this.btnLuongX = x + 5;
                this.btnLuongY = by;
                this.btnLuongW = w - 10;
                this.btnLuongH = bh;
                this.hasBtnLuong = true;
                paintActionBtn(g, this.btnLuongX, this.btnLuongY, this.btnLuongW, this.btnLuongH, COL_BTN_LUONG, "Mua b\u1eb1ng L\u01b0\u1ee3ng");
            }
        }

        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
    }

    private static void paintActionBtn(Graphics g, int x, int y, int w, int h, int bg, String label) {
        g.setColor(bg);
        g.fillRoundRect(x, y, w, h, 4, 4);
        g.setColor(COL_SELECT);
        g.drawRoundRect(x, y, w - 1, h - 1, 4, 4);
        String txt = trimToWidth(label, w - 4, FontRenderer.b);
        FontRenderer.b.a(g, txt, x + w / 2, y + (h - 12) / 2, 2);
    }

    private void paintFooter(Graphics g) {
        int x = this.footerX, y = this.footerY, w = this.footerW, h = this.footerH;
        g.setColor(COL_FOOTER_BG);
        g.fillRoundRect(x, y, w, h, 4, 4);
        g.setColor(COL_PANEL_BORDER);
        g.drawRoundRect(x, y, w - 1, h - 1, 4, 4);

        PlayerAccountInfo info = TerrainMidlet.myInfo;
        long xu = (info != null) ? info.var_long_c : 0L;
        long luong = (info != null) ? info.e : 0L;
        long xuK = (info != null) ? info.xuKhoa : 0L;
        long luongK = (info != null) ? info.luongKhoa : 0L;

        Vector list = getActiveList();
        int total = list.size();
        int cur = total > 0 ? (clamp(this.selectedIdx[this.activeTab], 0, total - 1) + 1) : 0;

        // Hang 1: Xu (trai) | stt/tong (giua) | Luong (phai)
        FontRenderer.c.a(g, "Xu: " + DataUtils.a(xu), x + 5, y + 1, 0);
        FontRenderer.e.a(g, cur + "/" + total, x + w / 2, y + 1, 2);
        FontRenderer.b.a(g, "L\u01b0\u1ee3ng: " + DataUtils.a(luong), x + w - 5, y + 1, 1);

        // Hang 2: Xu khoa & Luong khoa (gon giua)
        String lockedLine = "Kh\u00f3a: " + DataUtils.a(xuK) + " xu - " + DataUtils.a(luongK) + " l\u01b0\u1ee3ng";
        FontRenderer.e.a(g, trimToWidth(lockedLine, w - 10, FontRenderer.e), x + w / 2, y + 12, 2);
    }

    // ------------------------------------------------------------------
    // Xu ly Phim & Cham man hinh
    // ------------------------------------------------------------------

    public final void void_b() {
        super.void_b();
        this.computeLayout();

        Vector list = getActiveList();
        int size = list.size();
        boolean moved = false;

        if (size > 0) {
            int sel = this.selectedIdx[this.activeTab];
            if (GameCanvas.var_boolean_arr_a[2]) { // Len
                GameCanvas.var_boolean_arr_a[2] = false;
                sel = Math.max(0, sel - this.gridCols);
                moved = true;
            }
            if (GameCanvas.var_boolean_arr_a[8]) { // Xuong
                GameCanvas.var_boolean_arr_a[8] = false;
                sel = Math.min(size - 1, sel + this.gridCols);
                moved = true;
            }
            if (GameCanvas.var_boolean_arr_a[4]) { // Trai
                GameCanvas.var_boolean_arr_a[4] = false;
                sel = (sel > 0) ? (sel - 1) : (size - 1);
                moved = true;
            }
            if (GameCanvas.var_boolean_arr_a[6]) { // Phai
                GameCanvas.var_boolean_arr_a[6] = false;
                sel = (sel < size - 1) ? (sel + 1) : 0;
                moved = true;
            }
            if (moved) {
                this.selectedIdx[this.activeTab] = sel;
                ensureSelectedVisible();
            }
        }

        // Keo cuon luoi vat pham
        if (GameCanvas.var_boolean_b && hit(GameCanvas.f, GameCanvas.g, this.gridX, this.gridY, this.gridW, this.gridH)) {
            if (!this.dragging) {
                this.dragging = true;
                this.dragStartY = GameCanvas.g;
                this.dragBaseScroll = this.scrollY;
            }
            this.targetScrollY = clamp(this.dragBaseScroll + (this.dragStartY - GameCanvas.g), 0, this.maxScrollY);
        }

        if (GameCanvas.var_boolean_c) {
            boolean wasDrag = this.dragging && Math.abs(GameCanvas.g - this.dragStartY) >= 10;
            this.dragging = false;
            int px = GameCanvas.f;
            int py = GameCanvas.g;
            if (py >= GameCanvas.var_int_c - BaseScreen.var_int_r) {
                return;
            }

            // 1. Cham vao 4 tab phia tren
            if (hit(px, py, this.tabBarX, this.tabBarY, this.tabBarW, this.tabBarH)) {
                int gap = 2;
                int tw = (this.tabBarW - gap * (TAB_COUNT - 1)) / TAB_COUNT;
                for (int i = 0; i < TAB_COUNT; ++i) {
                    int tx = this.tabBarX + i * (tw + gap);
                    int curW = (i == TAB_COUNT - 1) ? (this.tabBarX + this.tabBarW - tx) : tw;
                    if (px >= tx && px < tx + curW) {
                        switchTab(i);
                        return;
                    }
                }
            }

            // 2. Cham nut Xem cong thuc / Mua Xu / Mua Luong trong panel phai
            if (this.hasBtnFormula && this.formulaBtnItemId >= 0
                    && hit(px, py, this.btnFormulaX, this.btnFormulaY, this.btnFormulaW, this.btnFormulaH)) {
                GameCanvas.void_a(StringUtils.ds());
                ConnectionWatchdog.game_ConnectionWatchdog_a().b((byte) this.formulaBtnItemId, (byte) 1, (byte) -1);
                return;
            }
            if (this.hasBtnXu && hit(px, py, this.btnXuX, this.btnXuY, this.btnXuW, this.btnXuH)) {
                triggerBuySelected(0);
                return;
            }
            if (this.hasBtnLuong && hit(px, py, this.btnLuongX, this.btnLuongY, this.btnLuongW, this.btnLuongH)) {
                triggerBuySelected(1);
                return;
            }

            // 3. Cham vao o vat pham trong luoi ben trai
            if (!wasDrag && size > 0 && hit(px, py, this.gridX, this.gridY, this.gridW, this.gridH)) {
                int relX = px - (this.gridX + this.gridPadX);
                int relY = py - (this.gridY + this.gridPadY) + this.scrollY;
                if (relX >= 0 && relY >= 0) {
                    int col = relX / this.cellSize;
                    int row = relY / this.cellSize;
                    if (col >= 0 && col < this.gridCols) {
                        int idx = row * this.gridCols + col;
                        if (idx >= 0 && idx < size) {
                            this.selectedIdx[this.activeTab] = idx;
                            ensureSelectedVisible();
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Tien ich
    // ------------------------------------------------------------------

    private static int parsePositiveInt(String s, int def) {
        if (s == null) return def;
        try {
            int v = Integer.parseInt(s.trim());
            return v > 0 ? v : def;
        } catch (Throwable t) {
            return def;
        }
    }

    private static String trimToWidth(String text, int maxW, FontRenderer font) {
        if (text == null) return "";
        if (font.a(text) <= maxW) return text;
        String s = text;
        while (s.length() > 1 && font.a(s + "..") > maxW) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "..";
    }

    private static boolean hit(int px, int py, int x, int y, int w, int h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    private static int clamp(int val, int min, int max) {
        if (val < min) return min;
        if (val > max) return max;
        return val;
    }
}
