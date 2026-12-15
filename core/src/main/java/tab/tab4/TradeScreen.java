package tab.tab4;

import java.util.Vector;
import javax.microedition.lcdui.Graphics;

/**
 * Man hinh Giao Dich theo giao dien border chuan Mobi Army 2 (2 tab: Giao dich <-> Hanh trang).
 * 4 buoc:
 *  - Buoc 1: Chon item trong Hanh trang.
 *  - Buoc 2: Chon so xu (cho du 3s ke tu luc mo de duoc Khoa).
 *  - Buoc 3: Khoa giao dich (sau khi ca 2 cung khoa, cho 3s de duoc Dong y).
 *  - Buoc 4: Dong y (hoac bam Dong bat ky luc nao de huy giao dich).
 */
public final class TradeScreen extends BaseScreen {
    private static TradeScreen instance;

    private static final int TAB_TRADE = 0;
    private static final int TAB_BAG = 1;
    private static final int MAX_SLOTS = 12;

    // Bang mau chuan cua Mobi Army 2 (EquipScreen / InventoryScreen / BaseScreen)
    private static final int COL_PANEL_DARK = 1521982;   // 0x17395E
    private static final int COL_PANEL_MID = 2378093;    // 0x24496D
    private static final int COL_PANEL_STEEL = 4156571;  // 0x3F6C9B
    private static final int COL_PANEL_BORDER = 6985149; // 0x6A95BD
    private static final int COL_SLOT_BG = 0x153152;
    private static final int COL_SLOT_LINE = 0x5584B0;
    private static final int COL_SLOT_STAR = 0x284D76;
    private static final int COL_SELECT = 16767817;      // 0xFFD889
    private static final int COL_LOCKED = 0x43A047;
    private static final int COL_IN_TRADE = 0x00E676;

    // Trang thai phien giao dich
    private int tradeId;
    private int partnerUserId;
    private String partnerName = "";
    private int[] inUseEquipKeys = new int[0];

    private int myStep = 1; // 1 = chon item, 2 = chon xu, 3 = da khoa, 4 = da dong y
    private long myXu = 0L;
    private Vector myOfferItems = new Vector(); // Vector<TradeHandler.TradeSlotItem>

    private int partnerStep = 1;
    private long partnerXu = 0L;
    private Vector partnerOfferItems = new Vector(); // Vector<TradeHandler.TradeSlotItem>

    private long lockReadyAtMs;
    private long confirmReadyAtMs = -1L; // -1 = chua khoa ca 2

    // Tab & dieu huong UI
    private int activeTab = TAB_TRADE;
    private int selSide = 0; // 0 = ben trai (minh), 1 = ben phai (doi phuong)
    private int selSlot = 0; // 0..11

    // Tab Hanh trang
    private Vector bagItems = new Vector(); // Vector<ItemTemplate>
    private int bagSel = 0;
    private int bagScrollY = 0;
    private int bagTargetScrollY = 0;
    private int bagDragStartY = 0;
    private boolean bagDragging = false;

    // Vung cam ung (duoc tinh lai theo kich thuoc man hinh)
    private int frameTiles;
    private int boxX, boxY, boxW, boxH;
    private int headerTabX, headerTabY, headerTabW, headerTabH;
    private int leftArrowX, leftArrowY, rightArrowX, rightArrowY, arrowSize;
    private int cellSize;
    private int leftGridX, leftGridY;
    private int rightGridX, rightGridY;
    private int centerBoxX, centerBoxY, centerBoxW, centerBoxH;
    private int myXuRectX, myXuRectY, myXuRectW, myXuRectH;
    private int footerY;
    private int bagGridX, bagGridY, bagGridW, bagGridH, bagCols, bagCell;

    private BaseScreen prevScreen;

    public static TradeScreen getInstance() {
        if (instance == null) {
            instance = new TradeScreen();
        }
        return instance;
    }

    public static boolean isOpen() {
        return instance != null && GameCanvas.var_game_BaseScreen_a == instance;
    }

    public static void resetSession() {
        if (instance != null) {
            instance.tradeId = 0;
            instance.prevScreen = null;
            instance.myOfferItems.removeAllElements();
            instance.partnerOfferItems.removeAllElements();
            instance.bagItems.removeAllElements();
        }
        if (BottomTradeTicker.active != null) {
            BottomTradeTicker.active.queue.removeAllElements();
            GameCanvas.var_java_util_Vector_a.removeElement(BottomTradeTicker.active);
        }
    }

    public static void openFromServer(int tradeId, int partnerId, String partnerName, int lockDelayMs, int[] inUseKeys) {
        TradeScreen scr = getInstance();
        scr.resetForSession(tradeId, partnerId, partnerName, lockDelayMs, inUseKeys);
        BaseScreen cur = GameCanvas.var_game_BaseScreen_a;
        if (cur != null && cur != scr) {
            scr.prevScreen = cur;
        } else if (scr.prevScreen == null) {
            scr.prevScreen = MenuScreen.var_game_MenuScreen_a;
        }
        if (scr.prevScreen == MenuScreen.var_game_MenuScreen_a && MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.var_boolean_b = true;
        }
        GameCanvas.d();
        scr.b_();
    }

    public static void onStateUpdate(int tradeId, int myStep, long myXu, Vector myItems,
                                     int partnerStep, long partnerXu, Vector partnerItems,
                                     int lockRemainMs, int confirmRemainMs) {
        if (instance == null || instance.tradeId != tradeId) {
            return;
        }
        long now = System.currentTimeMillis();
        instance.myStep = myStep;
        instance.myXu = myXu;
        instance.myOfferItems = myItems != null ? myItems : new Vector();
        instance.partnerStep = partnerStep;
        instance.partnerXu = partnerXu;
        instance.partnerOfferItems = partnerItems != null ? partnerItems : new Vector();
        instance.lockReadyAtMs = now + (lockRemainMs > 0 ? lockRemainMs : 0);
        instance.confirmReadyAtMs = (confirmRemainMs < 0) ? -1L : (now + confirmRemainMs);
        if (myStep >= 3 && instance.activeTab == TAB_BAG) {
            instance.activeTab = TAB_TRADE;
        }
        instance.rebuildCommands();
    }

    public static void showBottomTicker(String message) {
        BottomTradeTicker.show(message);
    }

    public static void onClosed(int tradeId, boolean success, String message) {
        if (instance != null && (tradeId == 0 || instance.tradeId == tradeId)) {
            instance.closeLocal();
        }
        if (message != null && message.length() > 0) {
            if (success) {
                BottomTradeTicker.show(message);
            } else {
                GameCanvas.void_a(message);
            }
        }
    }

    /**
     * Dong chu chay phia duoi man hinh (khong khung):
     * chay nhanh tu phai sang den khoang 1/3 man hinh ben trai thi dung lai va chay mat tung chu mot.
     */
    private static final class BottomTradeTicker extends Point4D {
        private static BottomTradeTicker active;
        private static final int SLIDE_SPEED = 8;
        private static final int HOLD_TICKS = 12;
        private static final int CHAR_TICKS = 2;

        private final Vector queue = new Vector();
        private int scrollX;
        private int phase; // 0 = chay nhanh vao, 1 = dung nhip ngan, 2 = chay mat tung chu
        private int tickCount;
        private int trimIndex;

        static void show(String text) {
            if (text == null || text.length() == 0) {
                return;
            }
            if (active == null) {
                active = new BottomTradeTicker();
            }
            active.enqueue(text);
        }

        private void startCurrent() {
            this.scrollX = GameCanvas.var_int_b;
            this.phase = 0;
            this.tickCount = 0;
            this.trimIndex = 0;
        }

        private void enqueue(String text) {
            this.queue.addElement(text);
            if (this.queue.size() == 1) {
                this.startCurrent();
            }
            boolean added = false;
            for (int i = 0; i < GameCanvas.var_java_util_Vector_a.size(); ++i) {
                if (GameCanvas.var_java_util_Vector_a.elementAt(i) == this) {
                    added = true;
                    break;
                }
            }
            if (!added) {
                super.b();
            }
        }

        public final void a() {
            if (this.queue.size() == 0) {
                GameCanvas.var_java_util_Vector_a.removeElement(this);
                return;
            }
            String text = (String) this.queue.elementAt(0);
            int stopX = GameCanvas.var_int_b / 3;
            if (this.phase == 0) {
                this.scrollX -= SLIDE_SPEED;
                if (this.scrollX <= stopX) {
                    this.scrollX = stopX;
                    this.phase = 1;
                    this.tickCount = 0;
                }
            } else if (this.phase == 1) {
                ++this.tickCount;
                if (this.tickCount >= HOLD_TICKS) {
                    this.phase = 2;
                    this.tickCount = 0;
                }
            } else {
                ++this.tickCount;
                if (this.tickCount >= CHAR_TICKS) {
                    this.tickCount = 0;
                    ++this.trimIndex;
                    if (this.trimIndex >= text.length()) {
                        this.queue.removeElementAt(0);
                        if (this.queue.size() <= 0) {
                            GameCanvas.var_java_util_Vector_a.removeElement(this);
                            return;
                        }
                        this.startCurrent();
                    }
                }
            }
        }

        public final void a(Graphics g) {
            if (this.queue.size() == 0) {
                return;
            }
            String text = (String) this.queue.elementAt(0);
            if (this.trimIndex >= text.length()) {
                return;
            }
            String visible = (this.trimIndex > 0) ? text.substring(this.trimIndex) : text;
            int sw = GameCanvas.var_int_b;
            int y = GameCanvas.var_int_c - BaseScreen.var_int_r - 18;
            g.translate(-g.getTranslateX(), -g.getTranslateY());
            g.setClip(0, 0, sw, GameCanvas.var_int_c);
            FontRenderer.b.a(g, visible, this.scrollX, y, 0);
        }
    }

    private TradeScreen() {
        this.rebuildCommands();
    }

    private void resetForSession(int tradeId, int partnerId, String partnerName, int lockDelayMs, int[] inUseKeys) {
        this.tradeId = tradeId;
        this.partnerUserId = partnerId;
        this.partnerName = partnerName != null ? partnerName : "";
        this.inUseEquipKeys = inUseKeys != null ? inUseKeys : new int[0];
        this.myStep = 1;
        this.myXu = 0L;
        this.myOfferItems = new Vector();
        this.partnerStep = 1;
        this.partnerXu = 0L;
        this.partnerOfferItems = new Vector();
        long now = System.currentTimeMillis();
        this.lockReadyAtMs = now + (lockDelayMs > 0 ? lockDelayMs : 0);
        this.confirmReadyAtMs = -1L;
        this.activeTab = TAB_TRADE;
        this.selSide = 0;
        this.selSlot = 0;
        this.bagSel = 0;
        this.bagScrollY = 0;
        this.bagTargetScrollY = 0;
        this.refreshBagItems();
        this.rebuildCommands();
    }

    private void closeLocal() {
        this.tradeId = 0;
        BaseScreen back = this.prevScreen;
        this.prevScreen = null;
        if (GameCanvas.var_game_BaseScreen_a == this) {
            if (back != null) {
                back.b_();
            } else if (MenuScreen.var_game_MenuScreen_a != null) {
                MenuScreen.var_game_MenuScreen_a.b_();
            }
        }
    }

    private boolean isKeyInUse(int key) {
        for (int i = 0; i < this.inUseEquipKeys.length; ++i) {
            if (this.inUseEquipKeys[i] == key) {
                return true;
            }
        }
        return false;
    }

    private void refreshBagItems() {
        this.bagItems.removeAllElements();
        Vector all = EquipScreen.var_java_util_Vector_a;
        if (all == null) {
            return;
        }
        for (int i = 0; i < all.size(); ++i) {
            ItemTemplate it = (ItemTemplate) all.elementAt(i);
            if (it == null) continue;
            if (!it.var_boolean_d) {
                if (isKeyInUse(it.var_int_a)) continue;
                if (it.var_byte_e == 0 && !it.var_boolean_e) continue;
                this.bagItems.addElement(it);
            } else {
                if (it.var_int_b <= 0) continue;
                if (it.var_javax_microedition_lcdui_Image_a == null) {
                    if (GameHelper37.boolean_a(it.var_short_a)) {
                        it.var_javax_microedition_lcdui_Image_a = GameHelper37.javax_microedition_lcdui_Image_a(it.var_short_a);
                    } else {
                        ConnectionWatchdog.game_ConnectionWatchdog_a().a((byte) 0, it.var_short_a, (byte) -1);
                    }
                }
                this.bagItems.addElement(it);
            }
        }
        if (this.bagSel >= this.bagItems.size()) {
            this.bagSel = Math.max(0, this.bagItems.size() - 1);
        }
    }

    private int findOfferIndexForBagItem(ItemTemplate it) {
        if (it == null) return -1;
        byte wantKind = it.var_boolean_d ? TradeHandler.KIND_SPECIAL : TradeHandler.KIND_EQUIP;
        int wantId = it.var_boolean_d ? it.var_short_a : it.var_int_a;
        for (int i = 0; i < this.myOfferItems.size(); ++i) {
            TradeHandler.TradeSlotItem s = (TradeHandler.TradeSlotItem) this.myOfferItems.elementAt(i);
            if (s.kind == wantKind && s.idOrKey == wantId) {
                return i;
            }
        }
        return -1;
    }

    private int getLockRemainSec() {
        long rem = this.lockReadyAtMs - System.currentTimeMillis();
        if (rem <= 0L) return 0;
        return (int) ((rem + 999L) / 1000L);
    }

    private int getConfirmRemainSec() {
        if (this.confirmReadyAtMs < 0L) return -1;
        long rem = this.confirmReadyAtMs - System.currentTimeMillis();
        if (rem <= 0L) return 0;
        return (int) ((rem + 999L) / 1000L);
    }

    private void rebuildCommands() {
        this.h = new GameCommand("\u0110\u00f3ng", new IActionListener() {
            public void a() {
                TradeScreen.this.cancelTrade();
            }
        });

        if (this.activeTab == TAB_BAG) {
            if (this.myStep <= 2) {
                this.f = new GameCommand("Nh\u1eadp xu", new IActionListener() {
                    public void a() {
                        TradeScreen.this.actionGoToStep2Xu();
                    }
                });
                ItemTemplate cur = getSelectedBagItem();
                String lbl = (cur != null && findOfferIndexForBagItem(cur) >= 0) ? "B\u1ecf ch\u1ecdn" : "Ch\u1ecdn";
                this.g = new GameCommand(lbl, new IActionListener() {
                    public void a() {
                        TradeScreen.this.toggleSelectedBagItem();
                    }
                });
            } else {
                this.f = new GameCommand("Giao d\u1ecbch", new IActionListener() {
                    public void a() {
                        TradeScreen.this.switchTab(TAB_TRADE);
                    }
                });
                this.g = new GameCommand("Chi ti\u1ebft", new IActionListener() {
                    public void a() {
                        TradeScreen.this.openItemDetailPopup(getSelectedBagItem());
                    }
                });
            }
            return;
        }

        // TAB_TRADE: nut Khoa / Dong y (sau 5s) nam ben trai, Chi tiet/Hanh trang o giua, Dong ben phai
        final ItemTemplate sel = getSelectedTradeItem();
        if (this.myStep <= 2) {
            int sec = getLockRemainSec();
            String lockLbl = sec > 0 ? ("Kh\u00f3a (" + sec + "s)") : "Kh\u00f3a";
            this.f = new GameCommand(lockLbl, new IActionListener() {
                public void a() {
                    TradeScreen.this.actionLockTrade();
                }
            });
            if (sel != null) {
                this.g = new GameCommand("Chi ti\u1ebft", new IActionListener() {
                    public void a() {
                        TradeScreen.this.openItemDetailPopup(sel);
                    }
                });
            } else {
                this.g = new GameCommand("H\u00e0nh trang", new IActionListener() {
                    public void a() {
                        TradeScreen.this.switchTab(TAB_BAG);
                    }
                });
            }
        } else if (this.myStep == 3) {
            if (this.partnerStep < 3) {
                this.f = new GameCommand("Ch\u1edd kh\u00f3a", new IActionListener() {
                    public void a() {
                        GameCanvas.void_a("Ch\u1edd " + partnerName + " kh\u00f3a giao d\u1ecbch.");
                    }
                });
            } else {
                int csec = getConfirmRemainSec();
                String okLbl = csec > 0 ? ("\u0110\u1ed3ng \u00fd (" + csec + "s)") : "\u0110\u1ed3ng \u00fd";
                this.f = new GameCommand(okLbl, new IActionListener() {
                    public void a() {
                        TradeScreen.this.actionConfirmTrade();
                    }
                });
            }
            this.g = sel != null ? new GameCommand("Chi ti\u1ebft", new IActionListener() {
                public void a() {
                    TradeScreen.this.openItemDetailPopup(sel);
                }
            }) : null;
        } else {
            this.f = new GameCommand("\u0110\u00e3 \u0111\u1ed3ng \u00fd", new IActionListener() {
                public void a() {
                }
            });
            this.g = sel != null ? new GameCommand("Chi ti\u1ebft", new IActionListener() {
                public void a() {
                    TradeScreen.this.openItemDetailPopup(sel);
                }
            }) : null;
        }
    }

    private void switchTab(int tab) {
        this.activeTab = tab;
        if (tab == TAB_BAG) {
            this.refreshBagItems();
            if (this.myStep == 2) {
                this.myStep = 1;
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeStep(1);
            }
        }
        this.rebuildCommands();
    }

    private void actionGoToStep2Xu() {
        if (this.myStep >= 3) {
            GameCanvas.void_a("\u0110\u00e3 kh\u00f3a giao d\u1ecbch, kh\u00f4ng th\u1ec3 \u0111\u1ed5i s\u1ed1 xu.");
            return;
        }
        if (this.activeTab == TAB_BAG) {
            this.activeTab = TAB_TRADE;
        }
        if (this.myStep == 1) {
            this.myStep = 2;
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeStep(2);
            this.rebuildCommands();
        }
        this.openXuInput();
    }

    private void openXuInput() {
        if (this.myStep >= 3) {
            GameCanvas.void_a("\u0110\u00e3 kh\u00f3a giao d\u1ecbch, kh\u00f4ng th\u1ec3 \u0111\u1ed5i s\u1ed1 xu.");
            return;
        }
        final long maxXu = TerrainMidlet.myInfo != null ? TerrainMidlet.myInfo.var_long_c : 0L;
        GameCanvas.var_game_InputScreen_a.a("B\u01b0\u1edbc 2 - Nh\u1eadp s\u1ed1 xu kh\u00f4ng kh\u00f3a (c\u00f3 " + DataUtils.a(maxXu) + "):", new IActionListener() {
            public void a() {
                String raw = GameCanvas.var_game_InputScreen_a.a.java_lang_String_a();
                GameCanvas.d();
                long val = 0L;
                try {
                    if (raw != null && raw.trim().length() > 0) {
                        val = Long.parseLong(raw.trim());
                    }
                } catch (Exception e) {
                    GameCanvas.void_a("S\u1ed1 xu kh\u00f4ng h\u1ee3p l\u1ec7.");
                    return;
                }
                if (val < 0L) {
                    val = 0L;
                }
                if (val > maxXu) {
                    GameCanvas.void_a("B\u1ea1n ch\u1ec9 c\u00f3 " + DataUtils.a(maxXu) + " xu.");
                    return;
                }
                TradeScreen.this.myXu = val;
                TradeScreen.this.activeTab = TAB_TRADE;
                if (TradeScreen.this.myStep == 1) {
                    TradeScreen.this.myStep = 2;
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeStep(2);
                }
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeOffer(
                    TradeHandler.C2S_UPDATE_OFFER, TradeScreen.this.myXu, TradeScreen.this.myOfferItems);
                TradeScreen.this.rebuildCommands();
            }
        }, new IActionListener() {
            public void a() {
                GameCanvas.d();
            }
        }, 1);
        GameCanvas.var_game_InputScreen_a.a.a(String.valueOf(this.myXu));
        GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_InputScreen_a;
    }

    private void toggleSelectedBagItem() {
        if (this.myStep >= 3) {
            GameCanvas.void_a("\u0110\u00e3 kh\u00f3a giao d\u1ecbch, kh\u00f4ng th\u1ec3 \u0111\u1ed5i v\u1eadt ph\u1ea9m.");
            return;
        }
        final ItemTemplate it = getSelectedBagItem();
        if (it == null) {
            return;
        }
        int existingIdx = findOfferIndexForBagItem(it);
        if (existingIdx >= 0) {
            this.myOfferItems.removeElementAt(existingIdx);
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeOffer(
                TradeHandler.C2S_UPDATE_OFFER, this.myXu, this.myOfferItems);
            this.rebuildCommands();
            return;
        }
        if (this.myOfferItems.size() >= MAX_SLOTS) {
            GameCanvas.void_a("Ch\u1ec9 \u0111\u01b0\u1ee3c ch\u1ecdn t\u1ed1i \u0111a " + MAX_SLOTS + " v\u1eadt ph\u1ea9m.");
            return;
        }
        if (!it.var_boolean_d) {
            if (it.isLocked) {
                GameCanvas.void_a("Trang b\u1ecb n\u00e0y \u0111ang b\u1ecb kh\u00f3a, kh\u00f4ng th\u1ec3 giao d\u1ecbch.");
                return;
            }
            TradeHandler.TradeSlotItem slot = new TradeHandler.TradeSlotItem();
            slot.kind = TradeHandler.KIND_EQUIP;
            slot.idOrKey = it.var_int_a;
            slot.quantity = 1;
            slot.item = it;
            this.myOfferItems.addElement(slot);
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeOffer(
                TradeHandler.C2S_UPDATE_OFFER, this.myXu, this.myOfferItems);
            this.rebuildCommands();
            return;
        }
        final int owned = it.getUnlockedQty();
        if (owned <= 0) {
            GameCanvas.void_a("V\u1eadt ph\u1ea9m n\u00e0y \u0111ang b\u1ecb kh\u00f3a, kh\u00f4ng th\u1ec3 giao d\u1ecbch.");
            return;
        }
        if (owned <= 1) {
            TradeHandler.TradeSlotItem slot = new TradeHandler.TradeSlotItem();
            slot.kind = TradeHandler.KIND_SPECIAL;
            slot.idOrKey = it.var_short_a;
            slot.quantity = 1;
            slot.item = it;
            this.myOfferItems.addElement(slot);
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeOffer(
                TradeHandler.C2S_UPDATE_OFFER, this.myXu, this.myOfferItems);
            this.rebuildCommands();
            return;
        }
        GameCanvas.var_game_InputScreen_a.a("Nh\u1eadp s\u1ed1 l\u01b0\u1ee3ng " + it.var_java_lang_String_a + " (1-" + owned + "):", new IActionListener() {
            public void a() {
                String raw = GameCanvas.var_game_InputScreen_a.a.java_lang_String_a();
                GameCanvas.d();
                int qty = 1;
                try {
                    if (raw != null && raw.trim().length() > 0) {
                        qty = Integer.parseInt(raw.trim());
                    }
                } catch (Exception e) {
                    GameCanvas.void_a("S\u1ed1 l\u01b0\u1ee3ng kh\u00f4ng h\u1ee3p l\u1ec7.");
                    return;
                }
                if (qty <= 0 || qty > owned) {
                    GameCanvas.void_a("S\u1ed1 l\u01b0\u1ee3ng ph\u1ea3i t\u1eeb 1 \u0111\u1ebfn " + owned + ".");
                    return;
                }
                if (TradeScreen.this.myStep >= 3 || TradeScreen.this.myOfferItems.size() >= MAX_SLOTS) {
                    return;
                }
                TradeHandler.TradeSlotItem slot = new TradeHandler.TradeSlotItem();
                slot.kind = TradeHandler.KIND_SPECIAL;
                slot.idOrKey = it.var_short_a;
                slot.quantity = qty;
                slot.item = it;
                TradeScreen.this.myOfferItems.addElement(slot);
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeOffer(
                    TradeHandler.C2S_UPDATE_OFFER, TradeScreen.this.myXu, TradeScreen.this.myOfferItems);
                TradeScreen.this.rebuildCommands();
            }
        }, new IActionListener() {
            public void a() {
                GameCanvas.d();
            }
        }, 1);
        GameCanvas.var_game_InputScreen_a.a.a("1");
        GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_InputScreen_a;
    }

    private void actionLockTrade() {
        if (this.myStep >= 3) return;
        int sec = getLockRemainSec();
        if (sec > 0) {
            GameCanvas.void_a("Vui l\u00f2ng ch\u1edd " + sec + " gi\u00e2y n\u1eefa \u0111\u1ec3 kh\u00f3a giao d\u1ecbch.");
            return;
        }
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeOffer(
            TradeHandler.C2S_LOCK, this.myXu, this.myOfferItems);
    }

    private void actionConfirmTrade() {
        if (this.myStep != 3) return;
        if (this.partnerStep < 3) {
            GameCanvas.void_a("Vui l\u00f2ng ch\u1edd " + this.partnerName + " kh\u00f3a giao d\u1ecbch.");
            return;
        }
        int csec = getConfirmRemainSec();
        if (csec > 0) {
            GameCanvas.void_a("Vui l\u00f2ng ch\u1edd " + csec + " gi\u00e2y n\u1eefa \u0111\u1ec3 \u0111\u1ed3ng \u00fd.");
            return;
        }
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeConfirm();
    }

    private void cancelTrade() {
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendTradeCancel();
        this.closeLocal();
    }

    private void openItemDetailPopup(ItemTemplate it) {
        if (it == null) return;
        if (!it.var_boolean_d) {
            EquipScreen.var_game_EquipDurationEntry_a.a(it);
            GameCanvas.var_game_GameHelper21_a = EquipScreen.var_game_EquipDurationEntry_a;
        } else {
            String desc = it.var_java_lang_String_a;
            if (it.var_java_lang_String_b != null && it.var_java_lang_String_b.length() > 0) {
                desc = desc + ": " + it.var_java_lang_String_b;
            }
            GameCanvas.void_a(desc);
        }
    }

    private TradeHandler.TradeSlotItem getSelectedTradeSlot() {
        Vector list = (this.selSide == 0) ? this.myOfferItems : this.partnerOfferItems;
        if (list != null && this.selSlot >= 0 && this.selSlot < list.size()) {
            return (TradeHandler.TradeSlotItem) list.elementAt(this.selSlot);
        }
        return null;
    }

    private ItemTemplate getSelectedTradeItem() {
        TradeHandler.TradeSlotItem slot = getSelectedTradeSlot();
        return slot != null ? slot.item : null;
    }

    private ItemTemplate getSelectedBagItem() {
        if (this.bagItems != null && this.bagSel >= 0 && this.bagSel < this.bagItems.size()) {
            return (ItemTemplate) this.bagItems.elementAt(this.bagSel);
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Cap nhat & Bo cuc theo khung Army 2 (BaseScreen.a)
    // ------------------------------------------------------------------

    public final void c() {
        if (this.prevScreen != null) {
            this.prevScreen.c();
        }
        syncSpecialIcons(this.myOfferItems);
        syncSpecialIcons(this.partnerOfferItems);
        for (int i = 0; i < this.bagItems.size(); ++i) {
            ItemTemplate it = (ItemTemplate) this.bagItems.elementAt(i);
            if (it != null && it.var_boolean_d && it.var_javax_microedition_lcdui_Image_a == null && GameHelper37.boolean_a(it.var_short_a)) {
                it.var_javax_microedition_lcdui_Image_a = GameHelper37.javax_microedition_lcdui_Image_a(it.var_short_a);
            }
        }
        if (this.bagScrollY != this.bagTargetScrollY) {
            int diff = this.bagTargetScrollY - this.bagScrollY;
            if (Math.abs(diff) <= 2) {
                this.bagScrollY = this.bagTargetScrollY;
            } else {
                this.bagScrollY += diff / 3;
            }
        }
        this.rebuildCommands();
    }

    private static void syncSpecialIcons(Vector slots) {
        if (slots == null) return;
        for (int i = 0; i < slots.size(); ++i) {
            TradeHandler.TradeSlotItem s = (TradeHandler.TradeSlotItem) slots.elementAt(i);
            if (s != null && s.kind == TradeHandler.KIND_SPECIAL && s.item != null
                    && s.item.var_javax_microedition_lcdui_Image_a == null
                    && GameHelper37.boolean_a(s.item.var_short_a)) {
                s.item.var_javax_microedition_lcdui_Image_a = GameHelper37.javax_microedition_lcdui_Image_a(s.item.var_short_a);
            }
        }
    }

    private void computeLayout() {
        int sw = GameCanvas.var_int_b;
        int sh = GameCanvas.var_int_c;
        int barH = BaseScreen.var_int_r;
        int availH = sh - barH;

        // Kich thuoc khop chinh xac voi BaseScreen.a(g, y, frameTiles, h, title): w = (tiles << 5) + 56
        int maxW = Math.min(sw - 10, 344);
        this.frameTiles = clamp((maxW - 56) / 32, 5, 9);
        this.boxW = (this.frameTiles << 5) + 56;
        this.boxH = clamp(availH - 12, 180, 224);
        this.boxX = sw / 2 - this.boxW / 2;
        this.boxY = Math.max(4, (availH - this.boxH) / 2);

        String title = (this.activeTab == TAB_TRADE) ? "Giao d\u1ecbch" : "H\u00e0nh trang";
        this.headerTabW = FontRenderer.e.a(title) + 12;
        this.headerTabH = 18;
        this.headerTabX = sw / 2 - this.headerTabW / 2;
        this.headerTabY = this.boxY + 1;
        this.arrowSize = 14;
        this.leftArrowX = this.headerTabX - this.arrowSize - 6;
        this.leftArrowY = this.headerTabY + 2;
        this.rightArrowX = this.headerTabX + this.headerTabW + 6;
        this.rightArrowY = this.headerTabY + 2;

        // Kich thuoc o 3x4 hai ben
        int maxCellByW = (this.boxW - 96) / 6;
        int maxCellByH = (this.boxH - 84) / 4;
        this.cellSize = clamp(Math.min(maxCellByW, maxCellByH), 19, 25);

        int gridW = this.cellSize * 3;
        int gridH = this.cellSize * 4;
        int gridTop = this.boxY + 38;
        this.leftGridX = this.boxX + 8;
        this.leftGridY = gridTop;
        this.rightGridX = this.boxX + this.boxW - 8 - gridW;
        this.rightGridY = gridTop;

        this.centerBoxX = this.leftGridX + gridW + 5;
        this.centerBoxW = this.rightGridX - 5 - this.centerBoxX;
        this.centerBoxY = this.boxY + 26;
        this.centerBoxH = gridH + 22;

        this.myXuRectX = this.leftGridX;
        this.myXuRectY = this.leftGridY + gridH + 3;
        this.myXuRectW = gridW;
        this.myXuRectH = 15;

        this.footerY = this.boxY + this.boxH - 18;

        // Tab Hanh trang
        this.bagCell = GameCanvas.var_boolean_d ? 28 : 24;
        this.bagGridX = this.boxX + 10;
        this.bagGridY = this.boxY + 26;
        this.bagGridW = this.boxW - 20;
        this.bagGridH = this.boxH - 70;
        this.bagCols = Math.max(4, this.bagGridW / this.bagCell);
    }

    // ------------------------------------------------------------------
    // Ve giao dien theo border chuan Mobi Army 2
    // ------------------------------------------------------------------

    public final void a(Graphics g) {
        if (this.prevScreen != null) {
            this.prevScreen.a(g);
        }
        g.translate(-g.getTranslateX(), -g.getTranslateY());
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);

        this.computeLayout();
        String title = (this.activeTab == TAB_TRADE) ? "Giao d\u1ecbch" : "H\u00e0nh trang";
        // Khung vien chuan cua Mobi Army 2 (giong Trang bi / Hanh trang / Shop)
        BaseScreen.a(g, this.boxY, this.frameTiles, this.boxH, title);
        this.paintTabArrows(g);

        if (this.activeTab == TAB_TRADE) {
            this.paintTradeTab(g);
        } else {
            this.paintBagTab(g);
        }

        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
        super.a(g);
    }

    private void paintTabArrows(Graphics g) {
        drawHorizontalArrow(g, this.leftArrowX + this.arrowSize / 2, this.leftArrowY + this.arrowSize / 2, true, COL_SELECT);
        drawHorizontalArrow(g, this.rightArrowX + this.arrowSize / 2, this.rightArrowY + this.arrowSize / 2, false, COL_SELECT);
    }

    private static void drawHorizontalArrow(Graphics g, int cx, int cy, boolean left, int color) {
        g.setColor(COL_PANEL_DARK);
        if (left) {
            for (int i = 0; i < 6; ++i) {
                g.fillRect(cx - 5 + i, cy - i, 1, i * 2 + 1);
            }
            g.fillRect(cx + 1, cy - 3, 5, 7);
        } else {
            for (int i = 0; i < 6; ++i) {
                g.fillRect(cx + 5 - i, cy - i, 1, i * 2 + 1);
            }
            g.fillRect(cx - 5, cy - 3, 5, 7);
        }
        g.setColor(color);
        if (left) {
            for (int i = 0; i < 5; ++i) {
                g.fillRect(cx - 4 + i, cy - i, 1, i * 2 + 1);
            }
            g.fillRect(cx + 1, cy - 2, 4, 5);
        } else {
            for (int i = 0; i < 5; ++i) {
                g.fillRect(cx + 4 - i, cy - i, 1, i * 2 + 1);
            }
            g.fillRect(cx - 4, cy - 2, 4, 5);
        }
    }

    private void paintTradeTab(Graphics g) {
        String myName = (TerrainMidlet.myInfo != null && TerrainMidlet.myInfo.var_java_lang_String_a != null)
                ? TerrainMidlet.myInfo.var_java_lang_String_a : "B\u1ea1n";
        int gridW = this.cellSize * 3;
        int gridH = this.cellSize * 4;

        // Ten 2 nguoi choi tren nen Army 2
        FontRenderer.a.a(g, trimToWidth(myName, gridW + 10), this.leftGridX, this.leftGridY - 14, 0);
        FontRenderer.a.a(g, trimToWidth(this.partnerName, gridW + 10), this.rightGridX + gridW, this.rightGridY - 14, 1);

        // 2 bang 3x4 vat pham (khung xanh thep Army 2)
        paintTradeGrid(g, this.leftGridX, this.leftGridY, this.myOfferItems, this.selSide == 0, this.myStep >= 3);
        paintTradeGrid(g, this.rightGridX, this.rightGridY, this.partnerOfferItems, this.selSide == 1, this.partnerStep >= 3);

        // So xu 2 ben (hop xanh dam kieu EquipScreen)
        g.setColor(this.myStep == 2 ? COL_PANEL_STEEL : COL_PANEL_DARK);
        g.fillRoundRect(this.myXuRectX, this.myXuRectY, gridW, 14, 4, 4);
        if (this.myStep == 2) {
            g.setColor(COL_SELECT);
            g.drawRoundRect(this.myXuRectX, this.myXuRectY, gridW, 14, 4, 4);
        }
        FontRenderer.b.a(g, DataUtils.a(this.myXu) + " Xu", this.myXuRectX + 3, this.myXuRectY + 1, 0);

        g.setColor(COL_PANEL_DARK);
        g.fillRoundRect(this.rightGridX, this.myXuRectY, gridW, 14, 4, 4);
        FontRenderer.b.a(g, DataUtils.a(this.partnerXu) + " Xu", this.rightGridX + gridW - 3, this.myXuRectY + 1, 1);

        // Thanh tien trinh 4 buoc: 1 -> 2 -> 3 -> 4
        int stepY = this.myXuRectY + 16;
        paintStepProgress(g, this.leftGridX, stepY, this.myStep, false);
        paintStepProgress(g, this.rightGridX + gridW, stepY, this.partnerStep, true);

        // O thong tin vat pham o giua (style Army 2)
        paintCenterInfoBox(g);

        // Dong huong dan 4 buoc o day khung
        String hint;
        if (this.myStep == 1) {
            hint = "Sang H\u00e0nh Trang ch\u1ecdn item v\u00e0 nh\u1eadp xu";
        } else if (this.myStep == 2) {
            hint = "\u1ea4n Kh\u00f3a b\u00ean tr\u00e1i \u0111\u1ec3 kh\u00f3a giao d\u1ecbch";
        } else if (this.myStep == 3) {
            if (this.partnerStep < 3) {
                hint = "\u0110\u00e3 kh\u00f3a, ch\u1edd " + this.partnerName + " kh\u00f3a...";
            } else {
                int csec = getConfirmRemainSec();
                hint = csec > 0
                        ? ("Ch\u1edd " + csec + "s \u0111\u1ec3 \u0110\u1ed3ng \u00fd giao d\u1ecbch...")
                        : "\u1ea4n \u0110\u1ed3ng \u00fd b\u00ean tr\u00e1i ho\u1eb7c \u0110\u00f3ng \u0111\u1ec3 h\u1ee7y";
            }
        } else {
            hint = "\u0110\u00e3 \u0111\u1ed3ng \u00fd, ch\u1edd " + this.partnerName + "...";
        }
        FontRenderer.a.a(g, trimToWidthA(hint, this.boxW - 14), this.boxX + this.boxW / 2, this.footerY, 2);
    }

    private void paintTradeGrid(Graphics g, int gx, int gy, Vector items, boolean isSelectedSide, boolean isLocked) {
        int cs = this.cellSize;
        int gw = cs * 3;
        int gh = cs * 4;
        g.setColor(COL_PANEL_STEEL);
        g.fillRoundRect(gx - 2, gy - 2, gw + 4, gh + 4, 4, 4);

        for (int i = 0; i < MAX_SLOTS; ++i) {
            int row = i / 3;
            int col = i % 3;
            int sx = gx + col * cs;
            int sy = gy + row * cs;

            g.setColor(COL_SLOT_BG);
            g.fillRect(sx, sy, cs, cs);

            // Hoa van nen o trong tong xanh Army 2
            int cx = sx + cs / 2;
            int cy = sy + cs / 2;
            g.setColor(COL_SLOT_STAR);
            g.drawLine(cx - 4, cy, cx + 4, cy);
            g.drawLine(cx, cy - 4, cx, cy + 4);
            g.drawLine(cx - 3, cy - 3, cx + 3, cy + 3);
            g.drawLine(cx - 3, cy + 3, cx + 3, cy - 3);

            if (items != null && i < items.size()) {
                TradeHandler.TradeSlotItem slot = (TradeHandler.TradeSlotItem) items.elementAt(i);
                if (slot != null && slot.item != null) {
                    int ix = sx + (cs - 16) / 2;
                    int iy = sy + (cs - 16) / 2;
                    slot.item.a(g, ix, iy);
                    if (slot.kind == TradeHandler.KIND_SPECIAL && slot.quantity > 1) {
                        FontRenderer.b.a(g, String.valueOf(slot.quantity), sx + cs - 2, sy + cs - 11, 1);
                    } else if (slot.kind == TradeHandler.KIND_EQUIP && slot.item.h > 0) {
                        FontRenderer.c.a(g, "+" + slot.item.h, sx + cs - 1, sy + 1, 1);
                    }
                }
            }

            g.setColor(isLocked ? COL_LOCKED : COL_SLOT_LINE);
            g.drawRect(sx, sy, cs, cs);

            if (isSelectedSide && i == this.selSlot) {
                g.setColor(COL_SELECT);
                g.drawRect(sx + 1, sy + 1, cs - 2, cs - 2);
            }
        }
    }

    private void paintStepProgress(Graphics g, int anchorX, int y, int step, boolean rightAlign) {
        // 1 -> 2 -> 3 -> 4 (tong chieu rong ~66px)
        int totalW = 64;
        int x = rightAlign ? (anchorX - totalW) : anchorX;

        g.setColor(COL_PANEL_DARK);
        g.fillRoundRect(x - 2, y - 1, totalW + 4, 14, 4, 4);

        drawStepNumber(g, "1", x + 1, y, step == 1 ? 1 : (step > 1 ? 2 : 0));
        drawMiniRightArrow(g, x + 12, y + 6, COL_SELECT);
        drawStepNumber(g, "2", x + 18, y, step == 2 ? 1 : (step > 2 ? 2 : 0));
        drawMiniRightArrow(g, x + 29, y + 6, COL_SELECT);
        drawStepNumber(g, "3", x + 35, y, step == 3 ? 1 : (step > 3 ? 2 : 0));
        drawMiniRightArrow(g, x + 46, y + 6, COL_SELECT);
        drawStepNumber(g, "4", x + 52, y, step >= 4 ? 2 : 0);
    }

    private static void drawStepNumber(Graphics g, String num, int x, int y, int state) {
        // state: 0 = chua toi (trang mo), 1 = dang o buoc nay (vang), 2 = da xong (xanh la)
        if (state == 2) {
            FontRenderer.c.a(g, num, x, y, 0);
        } else if (state == 1) {
            FontRenderer.b.a(g, num, x, y, 0);
        } else {
            FontRenderer.e.a(g, num, x, y, 0);
        }
    }

    private static void drawMiniRightArrow(Graphics g, int cx, int cy, int color) {
        g.setColor(color);
        g.fillRect(cx - 2, cy - 1, 3, 3);
        g.fillRect(cx + 1, cy - 2, 1, 5);
        g.fillRect(cx + 2, cy - 1, 1, 3);
    }

    private void paintCenterInfoBox(Graphics g) {
        int cx = this.centerBoxX;
        int cy = this.centerBoxY;
        int cw = this.centerBoxW;
        int ch = this.centerBoxH;

        g.setColor(COL_PANEL_MID);
        g.fillRoundRect(cx, cy, cw, ch, 6, 6);
        g.setColor(COL_PANEL_STEEL);
        g.drawRoundRect(cx, cy, cw - 1, ch - 1, 6, 6);

        TradeHandler.TradeSlotItem slot = getSelectedTradeSlot();
        g.setClip(cx + 2, cy + 2, cw - 4, ch - 4);
        if (slot == null || slot.item == null) {
            String[] lines = FontRenderer.e.a("Ch\u1ecdn v\u1eadt ph\u1ea9m \u0111\u1ec3 xem th\u00f4ng tin.", cw - 10);
            int startY = cy + (ch - lines.length * 14) / 2;
            for (int i = 0; i < lines.length; ++i) {
                FontRenderer.e.a(g, lines[i], cx + cw / 2, startY + i * 14, 2);
            }
        } else {
            ItemTemplate it = slot.item;
            int ty = cy + 4;
            String title = it.var_java_lang_String_a != null ? it.var_java_lang_String_a : "";
            if (!it.var_boolean_d && it.h > 0) {
                title = title + " +" + it.h;
            } else if (it.var_boolean_d) {
                title = title + " x" + slot.quantity;
            }
            String[] titleLines = FontRenderer.b.a(title, cw - 8);
            for (int i = 0; i < titleLines.length && ty < cy + ch - 12; ++i) {
                FontRenderer.b.a(g, titleLines[i], cx + cw / 2, ty, 2);
                ty += 13;
            }
            if (!it.var_boolean_d) {
                String hsd = (it.var_boolean_e || it.var_byte_e < 0) ? "V\u0129nh vi\u1ec5n"
                        : (it.var_byte_e > 0 ? ("HSD: " + it.var_byte_e + " ng\u00e0y") : "H\u1ebft h\u1ea1n");
                FontRenderer.e.a(g, hsd, cx + cw / 2, ty, 2);
                ty += 13;
                String[] statNames = new String[]{"HP", "C\u00f4ng", "Th\u1ee7", "May", "\u0110.\u0111\u1ed9i"};
                for (int s = 0; s < 5 && ty < cy + ch - 12; ++s) {
                    int pt = it.var_int_arr_a[s];
                    int pct = it.var_int_arr_b[s];
                    if (pt == 0 && pct == 0) continue;
                    StringBuffer sb = new StringBuffer(statNames[s]).append(": ");
                    if (pt != 0) sb.append("+").append(pt);
                    if (pct != 0) {
                        if (pt != 0) sb.append(" ");
                        sb.append("+").append(pct).append("%");
                    }
                    FontRenderer.c.a(g, sb.toString(), cx + 5, ty, 0);
                    ty += 12;
                }
                if (it.var_int_arr_c != null && it.var_int_arr_c.length > 0 && ty < cy + ch - 10) {
                    int gems = 0;
                    for (int k = 0; k < it.var_int_arr_c.length; ++k) {
                        if (it.var_int_arr_c[k] != -1) ++gems;
                    }
                    FontRenderer.e.a(g, "Ng\u1ecdc: " + gems + "/" + it.var_int_arr_c.length, cx + 5, ty, 0);
                }
            } else {
                String detail = it.var_java_lang_String_b != null ? it.var_java_lang_String_b : "";
                String[] dLines = FontRenderer.e.a(detail, cw - 10);
                for (int i = 0; i < dLines.length && ty < cy + ch - 10; ++i) {
                    FontRenderer.e.a(g, dLines[i], cx + 5, ty, 0);
                    ty += 13;
                }
            }
        }
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
    }

    private void paintBagTab(Graphics g) {
        int gx = this.bagGridX;
        int gy = this.bagGridY;
        int gw = this.bagGridW;
        int gh = this.bagGridH;

        g.setColor(COL_PANEL_STEEL);
        g.fillRoundRect(gx, gy, gw, gh, 6, 6);
        g.setColor(COL_PANEL_BORDER);
        g.drawRoundRect(gx, gy, gw - 1, gh - 1, 6, 6);

        int totalRows = (this.bagItems.size() + this.bagCols - 1) / this.bagCols;
        int maxScroll = Math.max(0, totalRows * this.bagCell - (gh - 4));
        if (this.bagTargetScrollY > maxScroll) this.bagTargetScrollY = maxScroll;
        if (this.bagTargetScrollY < 0) this.bagTargetScrollY = 0;
        if (this.bagScrollY > maxScroll) this.bagScrollY = maxScroll;
        if (this.bagScrollY < 0) this.bagScrollY = 0;

        int gridUsedW = this.bagCols * this.bagCell;
        int startX = gx + (gw - gridUsedW) / 2;

        g.setClip(gx + 1, gy + 1, gw - 2, gh - 2);
        if (this.bagItems.size() == 0) {
            FontRenderer.e.a(g, "Kh\u00f4ng c\u00f3 v\u1eadt ph\u1ea9m c\u00f3 th\u1ec3 giao d\u1ecbch.", gx + gw / 2, gy + gh / 2 - 6, 2);
        } else {
            for (int i = 0; i < this.bagItems.size(); ++i) {
                int r = i / this.bagCols;
                int c = i % this.bagCols;
                int sx = startX + c * this.bagCell;
                int sy = gy + 2 + r * this.bagCell - this.bagScrollY;
                if (sy + this.bagCell < gy || sy > gy + gh) continue;

                ItemTemplate it = (ItemTemplate) this.bagItems.elementAt(i);
                int offerIdx = findOfferIndexForBagItem(it);

                g.setColor(COL_SLOT_BG);
                g.fillRect(sx + 1, sy + 1, this.bagCell - 2, this.bagCell - 2);

                if (offerIdx >= 0) {
                    g.setColor(0x1B5E20);
                    g.fillRect(sx + 2, sy + 2, this.bagCell - 4, this.bagCell - 4);
                }

                it.a(g, sx + (this.bagCell - 16) / 2, sy + (this.bagCell - 16) / 2);

                if (!it.var_boolean_d && it.h > 0) {
                    FontRenderer.c.a(g, "+" + it.h, sx + this.bagCell - 2, sy + 1, 1);
                }
                if (offerIdx >= 0) {
                    g.setColor(COL_IN_TRADE);
                    g.drawRect(sx + 1, sy + 1, this.bagCell - 3, this.bagCell - 3);
                } else {
                    g.setColor(COL_SLOT_LINE);
                    g.drawRect(sx + 1, sy + 1, this.bagCell - 3, this.bagCell - 3);
                }
                if (i == this.bagSel) {
                    g.setColor(COL_SELECT);
                    g.drawRect(sx, sy, this.bagCell - 1, this.bagCell - 1);
                }
            }
        }
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);

        // Thong tin vat pham dang chon phia duoi
        ItemTemplate cur = getSelectedBagItem();
        int infoY = gy + gh + 4;
        if (cur != null) {
            String name = cur.var_java_lang_String_a;
            if (!cur.var_boolean_d && cur.h > 0) name = name + " +" + cur.h;
            else if (cur.var_boolean_d) name = name + " (SL: " + cur.var_int_b + ", GD: " + cur.getUnlockedQty() + ")";
            name = name + cur.getLockSuffix();
            int offerIdx = findOfferIndexForBagItem(cur);
            if (offerIdx >= 0) {
                TradeHandler.TradeSlotItem s = (TradeHandler.TradeSlotItem) this.myOfferItems.elementAt(offerIdx);
                name = name + (cur.var_boolean_d ? (" [\u0110\u00e3 ch\u1ecdn: " + s.quantity + "]") : " [\u0110\u00e3 ch\u1ecdn]");
            }
            FontRenderer.a.a(g, trimToWidthA(name, this.boxW - 16), this.boxX + this.boxW / 2, infoY, 2);
        }
        String foot = "\u0110\u00e3 ch\u1ecdn " + this.myOfferItems.size() + "/" + MAX_SLOTS + " \u00f4 - " + DataUtils.a(this.myXu) + " Xu";
        FontRenderer.a.a(g, foot, this.boxX + this.boxW / 2, this.footerY, 2);
    }

    // ------------------------------------------------------------------
    // Xu ly Phim & Cham man hinh
    // ------------------------------------------------------------------

    public final void void_b() {
        super.void_b();
        this.computeLayout();

        if (GameCanvas.var_boolean_arr_a[10] || GameCanvas.var_boolean_arr_a[11]) {
            GameCanvas.var_boolean_arr_a[10] = false;
            GameCanvas.var_boolean_arr_a[11] = false;
            switchTab(this.activeTab == TAB_TRADE ? TAB_BAG : TAB_TRADE);
            return;
        }

        if (this.activeTab == TAB_TRADE) {
            handleTradeTabKeys();
        } else {
            handleBagTabKeys();
        }

        if (this.activeTab == TAB_BAG && GameCanvas.var_boolean_b) {
            if (GameCanvas.a(this.bagGridX, this.bagGridY, this.bagGridW, this.bagGridH)) {
                if (!this.bagDragging) {
                    this.bagDragging = true;
                    this.bagDragStartY = this.bagScrollY;
                }
                this.bagTargetScrollY = this.bagDragStartY + (GameCanvas.h - GameCanvas.g);
            }
        }

        if (GameCanvas.var_boolean_c) {
            this.bagDragging = false;
            int px = GameCanvas.f;
            int py = GameCanvas.g;
            if (py >= GameCanvas.var_int_c - BaseScreen.var_int_r) {
                return;
            }
            if (Math.abs(GameCanvas.h - GameCanvas.g) >= 12) {
                return;
            }

            // 1. Cham mui ten trai/phai hoac tieu de -> doi tab Giao dich <-> Hanh trang
            if (hit(px, py, this.leftArrowX - 6, this.headerTabY - 2, this.arrowSize + 12, this.headerTabH + 4)
                    || hit(px, py, this.rightArrowX - 6, this.headerTabY - 2, this.arrowSize + 12, this.headerTabH + 4)
                    || hit(px, py, this.headerTabX, this.headerTabY, this.headerTabW, this.headerTabH)) {
                switchTab(this.activeTab == TAB_TRADE ? TAB_BAG : TAB_TRADE);
                return;
            }

            if (this.activeTab == TAB_TRADE) {
                int gridW = this.cellSize * 3;
                int gridH = this.cellSize * 4;
                // 2. Cham luoi ben trai (minh)
                if (hit(px, py, this.leftGridX, this.leftGridY, gridW, gridH)) {
                    int col = (px - this.leftGridX) / this.cellSize;
                    int row = (py - this.leftGridY) / this.cellSize;
                    int idx = row * 3 + col;
                    if (idx >= 0 && idx < MAX_SLOTS) {
                        boolean same = (this.selSide == 0 && this.selSlot == idx);
                        this.selSide = 0;
                        this.selSlot = idx;
                        if (same) {
                            openItemDetailPopup(getSelectedTradeItem());
                        }
                    }
                    return;
                }
                // 3. Cham luoi ben phai (doi phuong)
                if (hit(px, py, this.rightGridX, this.rightGridY, gridW, gridH)) {
                    int col = (px - this.rightGridX) / this.cellSize;
                    int row = (py - this.rightGridY) / this.cellSize;
                    int idx = row * 3 + col;
                    if (idx >= 0 && idx < MAX_SLOTS) {
                        boolean same = (this.selSide == 1 && this.selSlot == idx);
                        this.selSide = 1;
                        this.selSlot = idx;
                        if (same) {
                            openItemDetailPopup(getSelectedTradeItem());
                        }
                    }
                    return;
                }
                // 4. Cham o Xu cua minh -> Buoc 2: Nhap so xu
                if (this.myStep <= 2 && hit(px, py, this.myXuRectX, this.myXuRectY - 2, this.myXuRectW, this.myXuRectH + 4)) {
                    actionGoToStep2Xu();
                    return;
                }
                // 5. Cham o thong tin o giua -> mo chi tiet full
                if (hit(px, py, this.centerBoxX, this.centerBoxY, this.centerBoxW, this.centerBoxH)) {
                    ItemTemplate sel = getSelectedTradeItem();
                    if (sel != null) {
                        openItemDetailPopup(sel);
                    }
                    return;
                }
                // 6. Cham dong huong dan ben duoi
                if (this.myStep == 1 && hit(px, py, this.boxX + 16, this.footerY - 4, this.boxW - 32, 20)) {
                    switchTab(TAB_BAG);
                    return;
                }
                if (this.myStep == 2 && hit(px, py, this.boxX + 16, this.footerY - 4, this.boxW - 32, 20)) {
                    openXuInput();
                    return;
                }
            } else {
                // Tab Hanh trang
                if (hit(px, py, this.bagGridX, this.bagGridY, this.bagGridW, this.bagGridH) && this.bagItems.size() > 0) {
                    int gridUsedW = this.bagCols * this.bagCell;
                    int startX = this.bagGridX + (this.bagGridW - gridUsedW) / 2;
                    int col = (px - startX) / this.bagCell;
                    int row = (py - (this.bagGridY + 2) + this.bagScrollY) / this.bagCell;
                    if (col >= 0 && col < this.bagCols && row >= 0) {
                        int idx = row * this.bagCols + col;
                        if (idx >= 0 && idx < this.bagItems.size()) {
                            if (idx == this.bagSel) {
                                if (this.myStep <= 2) {
                                    toggleSelectedBagItem();
                                } else {
                                    openItemDetailPopup(getSelectedBagItem());
                                }
                            } else {
                                this.bagSel = idx;
                                this.rebuildCommands();
                            }
                        }
                    }
                    return;
                }
            }
        }
    }

    private void handleTradeTabKeys() {
        int col = this.selSlot % 3;
        int row = this.selSlot / 3;
        if (GameCanvas.var_boolean_arr_a[4]) {
            GameCanvas.var_boolean_arr_a[4] = false;
            if (col > 0) {
                --col;
            } else {
                this.selSide = 1 - this.selSide;
                col = 2;
            }
            this.selSlot = row * 3 + col;
        } else if (GameCanvas.var_boolean_arr_a[6]) {
            GameCanvas.var_boolean_arr_a[6] = false;
            if (col < 2) {
                ++col;
            } else {
                this.selSide = 1 - this.selSide;
                col = 0;
            }
            this.selSlot = row * 3 + col;
        } else if (GameCanvas.var_boolean_arr_a[2]) {
            GameCanvas.var_boolean_arr_a[2] = false;
            row = (row + 3) % 4;
            this.selSlot = row * 3 + col;
        } else if (GameCanvas.var_boolean_arr_a[8]) {
            GameCanvas.var_boolean_arr_a[8] = false;
            row = (row + 1) % 4;
            this.selSlot = row * 3 + col;
        }
    }

    private void handleBagTabKeys() {
        int n = this.bagItems.size();
        if (n <= 0) return;
        boolean moved = false;
        if (GameCanvas.var_boolean_arr_a[4]) {
            GameCanvas.var_boolean_arr_a[4] = false;
            this.bagSel = (this.bagSel - 1 + n) % n;
            moved = true;
        } else if (GameCanvas.var_boolean_arr_a[6]) {
            GameCanvas.var_boolean_arr_a[6] = false;
            this.bagSel = (this.bagSel + 1) % n;
            moved = true;
        } else if (GameCanvas.var_boolean_arr_a[2]) {
            GameCanvas.var_boolean_arr_a[2] = false;
            this.bagSel = Math.max(0, this.bagSel - this.bagCols);
            moved = true;
        } else if (GameCanvas.var_boolean_arr_a[8]) {
            GameCanvas.var_boolean_arr_a[8] = false;
            this.bagSel = Math.min(n - 1, this.bagSel + this.bagCols);
            moved = true;
        }
        if (moved) {
            int row = this.bagSel / this.bagCols;
            int itemY = row * this.bagCell;
            if (itemY < this.bagTargetScrollY) {
                this.bagTargetScrollY = itemY;
            } else if (itemY + this.bagCell > this.bagTargetScrollY + this.bagGridH - 4) {
                this.bagTargetScrollY = itemY + this.bagCell - (this.bagGridH - 4);
            }
            this.rebuildCommands();
        }
    }

    private static String trimToWidth(String s, int maxW) {
        if (s == null) return "";
        if (maxW <= 12 || FontRenderer.a.a(s) <= maxW) return s;
        String t = s;
        while (t.length() > 1 && FontRenderer.a.a(t + "..") > maxW) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "..";
    }

    private static String trimToWidthA(String s, int maxW) {
        return trimToWidth(s, maxW);
    }

    private static boolean hit(int px, int py, int x, int y, int w, int h) {
        return px >= x && px <= x + w && py >= y && py <= y + h;
    }

    private static int clamp(int v, int min, int max) {
        if (v < min) return min;
        if (v > max) return max;
        return v;
    }
}
