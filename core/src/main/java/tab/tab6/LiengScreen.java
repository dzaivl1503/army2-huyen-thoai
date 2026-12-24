package tab.tab6;

import java.util.Vector;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Man hinh LIENG (3 la - To / Theo / Xem / Tat tay / Up bai) chuan giao dien Avatar.
 * Co 4 phong rieng (16 ban/phong, 2-6 nguoi/ban), nhan vat that MobiArmy2, chia bai bay,
 * xu vang bay ve Pot / nguoi thang va font bay goc Avatar (khong hop nen).
 */
public final class LiengScreen
extends BaseScreen {
    public static LiengScreen var_game_LiengScreen_a;

    private static final int VIEW_ROOMS = 0;
    private static final int VIEW_BOARDS = 1;
    private static final int VIEW_TABLE = 2;

    private static final String[] LEVEL_NAMES = new String[]{
        "Phòng sơ cấp", "Phòng trung cấp", "Phòng cao thủ"
    };

    private int view = VIEW_ROOMS;
    private LiengHandler.RoomEntry[] rooms = new LiengHandler.RoomEntry[0];
    private int[] roomRowType = new int[0];
    private int[] roomRowLevel = new int[0];
    private int roomSel = 1;
    private int roomScroll = 0;
    private int roomMaxScroll = 0;

    private LiengHandler.BoardListPacket boardList = null;
    private int boardSel = 0;
    private int boardScroll = 0;
    private int boardMaxScroll = 0;
    private byte pendingPassRoomId = 0;
    private byte pendingPassBoardId = 0;

    private LiengHandler.BoardState state = null;
    private long stateReceivedAt = 0L;
    private int animTick = 0;
    private boolean showResultOverlay = false;

    private String statusToast = "";
    private long statusToastUntil = 0L;
    private String chatLine = "";
    private long chatLineUntil = 0L;

    // Vung hit-test
    private int listX, listY, listW, listH;
    private int gridCols = 3;
    private int gridCellW = 90;
    private int gridCellH = 82;
    private int gridStartX = 0;

    // 4 nut hanh dong nhanh tren ban khi den luot to: Up bai | Xem/Theo | To | Tat tay
    private int[] actBtnX = new int[4];
    private int[] actBtnY = new int[4];
    private int[] actBtnW = new int[4];
    private int[] actBtnH = new int[4];
    private boolean actBtnsVisible = false;

    // Toa do 6 ghe + Pot giua ban
    private int potCx, potCy;
    private int[] seatX = new int[LiengHandler.MAX_PLAYERS];
    private int[] seatY = new int[LiengHandler.MAX_PLAYERS];
    private int[] seatAnchor = new int[LiengHandler.MAX_PLAYERS]; // 0=left, 1=right, 2=center
    private int[] seatDir = new int[LiengHandler.MAX_PLAYERS];

    // Animation pools: la bai bay, xu vang bay, chu/tien bay goc Avatar (khong hop nen)
    private static final int MAX_FLY_CARDS = 18;
    private static final int MAX_FLY_COINS = 28;
    private static final int MAX_FLY_TEXTS = 14;
    private static final int FT_NUMBER = 0;
    private static final int FT_BIG = 1;
    private static final int FT_BORDER = 2;

    private boolean[] fcActive = new boolean[MAX_FLY_CARDS];
    private byte[] fcCardId = new byte[MAX_FLY_CARDS];
    private boolean[] fcSmall = new boolean[MAX_FLY_CARDS];
    private int[] fcDelay = new int[MAX_FLY_CARDS];
    private int[] fcX = new int[MAX_FLY_CARDS];
    private int[] fcY = new int[MAX_FLY_CARDS];
    private int[] fcToX = new int[MAX_FLY_CARDS];
    private int[] fcToY = new int[MAX_FLY_CARDS];
    private int[] fcHideMySlot = new int[MAX_FLY_CARDS]; // 0..2 de an la tren tay cho den khi bay den

    private boolean[] fnActive = new boolean[MAX_FLY_COINS];
    private int[] fnDelay = new int[MAX_FLY_COINS];
    private int[] fnStep = new int[MAX_FLY_COINS];
    private int[] fnDur = new int[MAX_FLY_COINS];
    private int[] fnStartX = new int[MAX_FLY_COINS];
    private int[] fnStartY = new int[MAX_FLY_COINS];
    private int[] fnToX = new int[MAX_FLY_COINS];
    private int[] fnToY = new int[MAX_FLY_COINS];

    private boolean[] ftActive = new boolean[MAX_FLY_TEXTS];
    private String[] ftText = new String[MAX_FLY_TEXTS];
    private int[] ftX = new int[MAX_FLY_TEXTS];
    private int[] ftY = new int[MAX_FLY_TEXTS];
    private int[] ftStartX = new int[MAX_FLY_TEXTS];
    private int[] ftStartY = new int[MAX_FLY_TEXTS];
    private int[] ftToX = new int[MAX_FLY_TEXTS];
    private int[] ftToY = new int[MAX_FLY_TEXTS];
    private boolean[] ftTravel = new boolean[MAX_FLY_TEXTS];
    private int[] ftTravelDur = new int[MAX_FLY_TEXTS];
    private int[] ftStyle = new int[MAX_FLY_TEXTS];
    private int[] ftDelay = new int[MAX_FLY_TEXTS];
    private int[] ftState = new int[MAX_FLY_TEXTS];
    private int[] ftMaxState = new int[MAX_FLY_TEXTS];

    private static Image imgCoin;

    // Che do nhap InputScreen
    private static final int INPUT_NONE = 0;
    private static final int INPUT_JOIN_PASS = 1;
    private static final int INPUT_SET_BET = 2;
    private static final int INPUT_SET_PASS = 3;
    private static final int INPUT_CHAT = 4;
    private static final int INPUT_GO_TO_BOARD = 5;
    private static final int INPUT_CUSTOM_RAISE = 6;
    private int inputMode = INPUT_NONE;

    private GameCommand cmdMenu;
    private GameCommand cmdCenter;
    private GameCommand cmdRight;

    public LiengScreen() {
        this.cmdMenu = new GameCommand("Menu", new IActionListener() {
            public final void a() { LiengScreen.this.openAvatarMenu(); }
        });
        this.cmdCenter = new GameCommand("Chọn", new IActionListener() {
            public final void a() { LiengScreen.this.onCenterSoftkey(); }
        });
        this.cmdRight = new GameCommand("Đóng", new IActionListener() {
            public final void a() { LiengScreen.this.onRightSoftkey(); }
        });
        this.f = this.cmdMenu;
        this.g = this.cmdCenter;
        this.h = this.cmdRight;
    }

    public static void open(BaseScreen back) {
        if (var_game_LiengScreen_a == null) {
            var_game_LiengScreen_a = new LiengScreen();
        }
        var_game_LiengScreen_a.a(back);
    }

    public final void a(BaseScreen back) {
        PhomCardRenderer.ensureAssets();
        this.b = back;
        if (imgCoin == null) {
            try { imgCoin = RemoteImageManager.getImage("/coin.png"); } catch (Throwable ignored) {}
        }
        this.view = VIEW_ROOMS;
        this.state = null;
        this.showResultOverlay = false;
        this.clearAnimations();
        this.statusToast = "Đang tải danh sách phòng Liêng...";
        this.statusToastUntil = System.currentTimeMillis() + 5000L;
        this.updateSoftkeys();
        super.b_();
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengRoomList();
    }

    private void closeScreen() {
        if (this.state != null) {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengLeave();
            this.state = null;
        }
        if (this.b != null) {
            this.b.b_();
        } else if (MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.b_();
        }
    }

    // ==================== 3 PHIM MEM & MENU POPUP CHUAN AVATAR ====================

    private void updateSoftkeys() {
        if (this.view == VIEW_ROOMS) {
            this.cmdMenu.var_java_lang_String_a = "Menu";
            this.cmdCenter.var_java_lang_String_a = "Chọn";
            this.cmdRight.var_java_lang_String_a = "Đóng";
            this.f = this.cmdMenu;
            this.g = this.cmdCenter;
            this.h = this.cmdRight;
            return;
        }
        if (this.view == VIEW_BOARDS) {
            this.cmdMenu.var_java_lang_String_a = "Menu";
            this.cmdCenter.var_java_lang_String_a = "Vào";
            this.cmdRight.var_java_lang_String_a = "Đóng";
            this.f = this.cmdMenu;
            this.g = this.cmdCenter;
            this.h = this.cmdRight;
            return;
        }
        this.cmdMenu.var_java_lang_String_a = "Menu";
        this.f = this.cmdMenu;
        if (this.state == null) {
            this.g = null;
            this.cmdRight.var_java_lang_String_a = "Rời bàn";
            this.h = this.cmdRight;
            return;
        }
        if (!this.state.playing) {
            if (this.showResultOverlay && this.state.hasLastResult) {
                this.cmdCenter.var_java_lang_String_a = "Tiếp tục";
                this.g = this.cmdCenter;
                this.cmdRight.var_java_lang_String_a = "Rời bàn";
                this.h = this.cmdRight;
                return;
            }
            if (this.isMeOwner()) {
                this.cmdCenter.var_java_lang_String_a = "Bắt đầu";
            } else {
                this.cmdCenter.var_java_lang_String_a = this.isMeReady() ? "Hủy SS" : "Sẵn sàng";
            }
            this.g = this.cmdCenter;
            this.cmdRight.var_java_lang_String_a = "Rời bàn";
            this.h = this.cmdRight;
            return;
        }
        // Dang choi Lieng
        if (this.isMyTurn()) {
            this.cmdCenter.var_java_lang_String_a = (this.state.myCallAmount == 0L) ? "Xem" : "Theo";
            this.g = this.cmdCenter;
            this.cmdRight.var_java_lang_String_a = this.state.canRaise ? "Tố" : "Úp bài";
            this.h = this.cmdRight;
        } else {
            this.g = null;
            this.h = null;
        }
    }

    private void onCenterSoftkey() {
        if (this.view == VIEW_ROOMS) {
            this.enterSelectedRoom();
        } else if (this.view == VIEW_BOARDS) {
            this.enterSelectedBoard();
        } else if (this.view == VIEW_TABLE && this.state != null) {
            if (!this.state.playing) {
                if (this.showResultOverlay && this.state.hasLastResult) {
                    this.showResultOverlay = false;
                    this.updateSoftkeys();
                } else if (this.isMeOwner()) {
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengStart();
                } else {
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengReady(!this.isMeReady());
                }
            } else if (this.isMyTurn()) {
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengCall();
            }
        }
    }

    private void onRightSoftkey() {
        if (this.view == VIEW_ROOMS) {
            this.closeScreen();
        } else if (this.view == VIEW_BOARDS) {
            this.view = VIEW_ROOMS;
            this.updateSoftkeys();
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengRoomList();
        } else if (this.view == VIEW_TABLE && this.state != null) {
            if (!this.state.playing) {
                this.requestLeaveBoard();
            } else if (this.isMyTurn()) {
                if (this.state.canRaise) {
                    this.openRaisePopupMenu();
                } else {
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengFold();
                }
            }
        }
    }

    private void openAvatarMenu() {
        Vector items = new Vector();
        if (this.view == VIEW_ROOMS) {
            items.addElement(new GameCommand("Tìm bàn chơi", new IActionListener() {
                public final void a() {
                    byte rid = (LiengScreen.this.rooms.length > 0) ? LiengScreen.this.rooms[0].id : 0;
                    if (LiengScreen.this.roomSel >= 0 && LiengScreen.this.roomSel < LiengScreen.this.roomRowType.length) {
                        int idx = LiengScreen.this.roomRowType[LiengScreen.this.roomSel];
                        if (idx >= 0 && idx < LiengScreen.this.rooms.length) rid = LiengScreen.this.rooms[idx].id;
                    }
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengJoinAny(rid);
                }
            }));
            items.addElement(new GameCommand("Cập nhật", new IActionListener() {
                public final void a() { ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengRoomList(); }
            }));
            items.addElement(new GameCommand("Đóng", new IActionListener() {
                public final void a() { LiengScreen.this.closeScreen(); }
            }));
        } else if (this.view == VIEW_BOARDS) {
            items.addElement(new GameCommand("Tìm bàn chơi", new IActionListener() {
                public final void a() {
                    if (LiengScreen.this.boardList != null) {
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengJoinAny(LiengScreen.this.boardList.roomId);
                    }
                }
            }));
            items.addElement(new GameCommand("Cập nhật", new IActionListener() {
                public final void a() {
                    if (LiengScreen.this.boardList != null) {
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengBoardList(LiengScreen.this.boardList.roomId);
                    }
                }
            }));
            items.addElement(new GameCommand("Đến bàn", new IActionListener() {
                public final void a() { LiengScreen.this.openInput(INPUT_GO_TO_BOARD, "Nhập số bàn (1-16):", 3); }
            }));
            items.addElement(new GameCommand("Quay lại phòng", new IActionListener() {
                public final void a() {
                    LiengScreen.this.view = VIEW_ROOMS;
                    LiengScreen.this.updateSoftkeys();
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengRoomList();
                }
            }));
        } else if (this.view == VIEW_TABLE && this.state != null) {
            if (!this.state.playing && this.isMeOwner()) {
                items.addElement(new GameCommand("Cài đặt", new IActionListener() {
                    public final void a() { LiengScreen.this.openBoardSettingsSubMenu(); }
                }));
                if (this.countOtherPlayers() > 0) {
                    items.addElement(new GameCommand("Đuổi", new IActionListener() {
                        public final void a() { LiengScreen.this.openKickSubMenu(); }
                    }));
                }
            }
            if (this.state.playing && this.isMyTurn()) {
                items.addElement(new GameCommand("Tố thêm...", new IActionListener() {
                    public final void a() { LiengScreen.this.openRaisePopupMenu(); }
                }));
                items.addElement(new GameCommand("Tất tay", new IActionListener() {
                    public final void a() { ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengAllIn(); }
                }));
                items.addElement(new GameCommand("Úp bài", new IActionListener() {
                    public final void a() { ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengFold(); }
                }));
            }
            items.addElement(new GameCommand("Chat", new IActionListener() {
                public final void a() { LiengScreen.this.openInput(INPUT_CHAT, "Nhập nội dung chat:", 80); }
            }));
            items.addElement(new GameCommand("Rời bàn", new IActionListener() {
                public final void a() { LiengScreen.this.requestLeaveBoard(); }
            }));
        }
        if (items.size() > 0) {
            GameCanvas.var_game_GameHelper10_a.a(items, 0);
        }
    }

    /** Popup chon nhanh muc To Lieng: x1, x2, x5, x10, Nhap so xu, Tat tay, Up bai. */
    private void openRaisePopupMenu() {
        if (this.state == null || !this.state.playing || !this.isMyTurn()) return;
        final long base = Math.max(1L, this.state.betXu);
        Vector items = new Vector();
        int[] mults = new int[]{1, 2, 5, 10};
        for (int i = 0; i < mults.length; ++i) {
            final long amt = base * mults[i];
            items.addElement(new GameCommand("Tố +" + compactXu(amt) + " (x" + mults[i] + ")", new IActionListener() {
                public final void a() {
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengRaise(amt);
                }
            }));
        }
        items.addElement(new GameCommand("Tố tùy chọn...", new IActionListener() {
            public final void a() {
                LiengScreen.this.openInput(INPUT_CUSTOM_RAISE,
                        "Nhập số xu tố thêm (tối thiểu " + LuckyWheelScreen.money(base) + "):", 14);
            }
        }));
        items.addElement(new GameCommand("Tất tay!", new IActionListener() {
            public final void a() {
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengAllIn();
            }
        }));
        items.addElement(new GameCommand("Úp bài", new IActionListener() {
            public final void a() {
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengFold();
            }
        }));
        GameCanvas.var_game_GameHelper10_a.a(items, 0);
    }

    private void openBoardSettingsSubMenu() {
        if (this.state == null) return;
        Vector sub = new Vector();
        sub.addElement(new GameCommand("Đặt tiền cược", new IActionListener() {
            public final void a() {
                if (LiengScreen.this.state == null) return;
                LiengScreen.this.openInput(INPUT_SET_BET,
                        "Đặt tiền gà (" + LuckyWheelScreen.money(LiengScreen.this.state.minBet)
                        + " - " + LuckyWheelScreen.money(LiengScreen.this.state.maxBet) + " xu):", 14);
            }
        }));
        sub.addElement(new GameCommand("Đặt mật khẩu", new IActionListener() {
            public final void a() {
                LiengScreen.this.openInput(INPUT_SET_PASS, "Đặt mật khẩu (để trống = gỡ):", 16);
            }
        }));
        GameCanvas.var_game_GameHelper10_a.a(sub, 0);
    }

    private void openKickSubMenu() {
        if (this.state == null) return;
        Vector sub = new Vector();
        for (int i = 0; i < LiengHandler.MAX_PLAYERS; ++i) {
            final LiengHandler.SeatInfo s = this.state.seats[i];
            if (s != null && s.userId != this.state.ownerId) {
                sub.addElement(new GameCommand(s.username, new IActionListener() {
                    public final void a() {
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengKick(s.userId);
                    }
                }));
            }
        }
        if (sub.size() > 0) {
            GameCanvas.var_game_GameHelper10_a.a(sub, 0);
        }
    }

    private void requestLeaveBoard() {
        if (this.state != null && this.state.playing && this.isMeInActiveHand()) {
            GameCanvas.b("Bạn đang trong ván Liêng, rời bàn sẽ tự úp bài và mất xu đã cược. Thoát?", new IActionListener() {
                public final void a() {
                    GameCanvas.d();
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengLeave();
                }
            });
        } else {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengLeave();
        }
    }

    // ==================== CALLBACKS TU SERVER ====================

    void onRoomList(LiengHandler.RoomEntry[] list) {
        this.rooms = list == null ? new LiengHandler.RoomEntry[0] : list;
        int totalRows = 0;
        int prevLv = -99;
        for (int i = 0; i < this.rooms.length; ++i) {
            if (this.rooms[i].level != prevLv) {
                ++totalRows;
                prevLv = this.rooms[i].level;
            }
            ++totalRows;
        }
        this.roomRowType = new int[totalRows];
        this.roomRowLevel = new int[totalRows];
        int p = 0;
        prevLv = -99;
        for (int i = 0; i < this.rooms.length; ++i) {
            if (this.rooms[i].level != prevLv) {
                this.roomRowType[p] = -1;
                this.roomRowLevel[p] = this.rooms[i].level;
                ++p;
                prevLv = this.rooms[i].level;
            }
            this.roomRowType[p] = i;
            this.roomRowLevel[p] = this.rooms[i].level;
            ++p;
        }
        this.roomSel = (totalRows > 1) ? 1 : 0;
        this.view = VIEW_ROOMS;
        this.statusToast = "";
        this.updateSoftkeys();
    }

    void onBoardList(LiengHandler.BoardListPacket bl) {
        this.boardList = bl;
        if (this.boardList != null && this.boardList.boards != null && this.boardSel >= this.boardList.boards.length) {
            this.boardSel = Math.max(0, this.boardList.boards.length - 1);
        }
        if (this.view != VIEW_TABLE) {
            this.view = VIEW_BOARDS;
        }
        this.statusToast = "";
        this.updateSoftkeys();
    }

    void onBoardState(LiengHandler.BoardState bs) {
        if (bs == null) return;
        boolean wasPlaying = (this.state != null && this.state.playing);
        this.state = bs;
        this.stateReceivedAt = System.currentTimeMillis();
        this.view = VIEW_TABLE;
        if (bs.playing) {
            this.showResultOverlay = false;
        } else if (wasPlaying && bs.hasLastResult) {
            this.showResultOverlay = true;
        }
        this.computeSeatLayout(GameCanvas.var_int_b, GameCanvas.var_int_c);
        this.triggerEventAnimations(bs);
        if (bs.toast != null && bs.toast.length() > 0) {
            this.showToast(bs.toast, 4500L);
        }
        this.updateSoftkeys();
    }

    void onLeftBoard(byte roomId, String reason) {
        this.state = null;
        this.showResultOverlay = false;
        this.clearAnimations();
        this.view = (this.boardList != null && this.boardList.roomId == roomId) ? VIEW_BOARDS : VIEW_ROOMS;
        if (reason != null && reason.length() > 0) {
            GameCanvas.void_a(reason);
        }
        this.updateSoftkeys();
    }

    void onAlert(String text) {
        if (text != null && text.length() > 0) {
            this.showToast(text, 4000L);
            GameCanvas.void_a(text);
        }
    }

    void onChat(int userId, String username, String text) {
        this.chatLine = username + ": " + text;
        this.chatLineUntil = System.currentTimeMillis() + 6000L;
    }

    private void showToast(String msg, long durationMs) {
        this.statusToast = msg == null ? "" : msg;
        this.statusToastUntil = System.currentTimeMillis() + durationMs;
    }

    // ==================== HELPERS TRANG THAI ====================

    private boolean isMeOwner() {
        if (this.state == null || this.state.mySeat < 0 || this.state.mySeat >= LiengHandler.MAX_PLAYERS) return false;
        LiengHandler.SeatInfo me = this.state.seats[this.state.mySeat];
        return me != null && me.userId == this.state.ownerId;
    }

    private boolean isMeReady() {
        if (this.state == null || this.state.mySeat < 0 || this.state.mySeat >= LiengHandler.MAX_PLAYERS) return false;
        LiengHandler.SeatInfo me = this.state.seats[this.state.mySeat];
        return me != null && me.ready;
    }

    private boolean isMeInActiveHand() {
        if (this.state == null || this.state.mySeat < 0 || this.state.mySeat >= LiengHandler.MAX_PLAYERS) return false;
        LiengHandler.SeatInfo me = this.state.seats[this.state.mySeat];
        return me != null && me.inHand && !me.folded;
    }

    private boolean isMyTurn() {
        return this.state != null && this.state.playing
                && this.state.mySeat >= 0
                && this.state.currentTurnSeat == this.state.mySeat;
    }

    private int countOtherPlayers() {
        if (this.state == null) return 0;
        int c = 0;
        for (int i = 0; i < LiengHandler.MAX_PLAYERS; ++i) {
            if (this.state.seats[i] != null && this.state.seats[i].userId != this.state.ownerId) ++c;
        }
        return c;
    }

    private int remainTurnSec() {
        if (this.state == null || !this.state.playing) return 0;
        long elapsed = (System.currentTimeMillis() - this.stateReceivedAt) / 1000L;
        return Math.max(0, (int)(this.state.turnRemainSec - elapsed));
    }

    // ==================== BO CUC 6 GHE QUANH BAN LIENG ====================

    private void computeSeatLayout(int w, int h) {
        if (this.state == null) return;
        int playH = h - 27;
        int hw = w / 2;
        int mySeat = (this.state.mySeat >= 0 && this.state.mySeat < LiengHandler.MAX_PLAYERS) ? this.state.mySeat : 0;

        this.potCx = hw;
        this.potCy = playH / 2 - 16;

        // Xac dinh danh sach doi thu dang ngoi
        int[] oppSeats = new int[5];
        int oppCount = 0;
        for (int step = 1; step < LiengHandler.MAX_PLAYERS; ++step) {
            int s = (mySeat + step) % LiengHandler.MAX_PLAYERS;
            if (this.state.seats[s] != null) {
                oppSeats[oppCount++] = s;
            }
        }

        // Ghe minh luon o duoi cung
        this.seatX[mySeat] = hw;
        this.seatY[mySeat] = playH - 36;
        this.seatAnchor[mySeat] = 2;
        this.seatDir[mySeat] = 0;

        // Phan bo doi thu dep mat cho 1..5 doi thu
        int[][] slots;
        if (oppCount == 1) {
            slots = new int[][]{{hw, 34, 2, 2}};
        } else if (oppCount == 2) {
            slots = new int[][]{
                {w - 36, playH / 2 - 28, 1, 0},
                {36, playH / 2 - 28, 0, 2}
            };
        } else if (oppCount == 3) {
            slots = new int[][]{
                {w - 34, playH / 2 - 18, 1, 0},
                {hw, 32, 2, 2},
                {34, playH / 2 - 18, 0, 2}
            };
        } else if (oppCount == 4) {
            slots = new int[][]{
                {w - 34, playH / 2 + 8, 1, 0},
                {w - 48, 38, 1, 0},
                {48, 38, 0, 2},
                {34, playH / 2 + 8, 0, 2}
            };
        } else {
            slots = new int[][]{
                {w - 34, playH / 2 + 10, 1, 0},
                {w - 38, 52, 1, 0},
                {hw, 28, 2, 2},
                {38, 52, 0, 2},
                {34, playH / 2 + 10, 0, 2}
            };
        }
        for (int i = 0; i < oppCount && i < slots.length; ++i) {
            int s = oppSeats[i];
            this.seatX[s] = slots[i][0];
            this.seatY[s] = slots[i][1];
            this.seatAnchor[s] = slots[i][2];
            this.seatDir[s] = slots[i][3];
        }
    }

    // ==================== VONG LAP UPDATE & VE ====================

    public final void c() {
        ++this.animTick;
        this.updateAnimations();
    }

    public final void a(Graphics g) {
        int w = GameCanvas.var_int_b;
        int h = GameCanvas.var_int_c;
        int lh = FontRenderer.e.a();

        if (this.view == VIEW_ROOMS) {
            this.paintRoomList(g, w, h, lh);
        } else if (this.view == VIEW_BOARDS) {
            this.paintBoardList(g, w, h, lh);
        } else {
            this.paintLiengTable(g, w, h, lh);
        }
        int tabH = 26;
        g.setColor(PhomCardRenderer.COLOR_BOLD);
        g.fillRect(0, h - tabH, w, tabH);
        g.setColor(PhomCardRenderer.COLOR_LIGHT);
        g.fillRect(0, h - tabH, w, 1);
        super.a(g);
    }

    private void paintRoomList(Graphics g, int w, int h, int lh) {
        PhomCardRenderer.paintAvatarBg(g, w, h);

        int hdrW = Math.min(w - 20, 210);
        int hdrH = 44;
        int hdrY = 5;
        PhomCardRenderer.drawAvatarContainer(g, (w - hdrW) / 2, hdrY, hdrW, hdrH);
        FontRenderer.f.a(g, "PHÒNG LIÊNG", w / 2, hdrY + (hdrH - FontRenderer.f.a()) / 2, 2);

        this.listX = 0;
        this.listY = hdrY + hdrH + 4;
        this.listW = w;
        this.listH = h - 27 - this.listY;

        int cx = g.getClipX(), cy = g.getClipY(), cw = g.getClipWidth(), ch = g.getClipHeight();
        g.clipRect(this.listX, this.listY, this.listW, this.listH);

        int y = this.listY - this.roomScroll;
        for (int i = 0; i < this.roomRowType.length; ++i) {
            int rIdx = this.roomRowType[i];
            if (rIdx == -1) {
                int lv = this.roomRowLevel[i];
                String lvName = (lv >= 0 && lv < LEVEL_NAMES.length) ? LEVEL_NAMES[lv] : "Phòng Liêng";
                int rh = 24;
                if (y + rh >= this.listY && y <= this.listY + this.listH) {
                    g.setColor(PhomCardRenderer.COLOR_BOLD);
                    g.fillRect(0, y, w, rh);
                    g.setColor(PhomCardRenderer.COLOR_LIGHT);
                    g.fillRect(0, y + rh - 1, w, 1);
                    FontRenderer.e.a(g, lvName, 10, y + (rh - lh) / 2, 0);
                }
                y += rh;
            } else {
                LiengHandler.RoomEntry r = this.rooms[rIdx];
                int rh = 50;
                if (y + rh >= this.listY && y <= this.listY + this.listH) {
                    boolean sel = (i == this.roomSel);
                    if (sel) {
                        g.setColor(PhomCardRenderer.COLOR_SELECT);
                        g.fillRect(0, y, w, rh);
                        g.setColor(PhomCardRenderer.COLOR_LIGHT);
                        g.fillRect(0, y, w, 1);
                        g.fillRect(0, y + rh - 1, w, 1);
                    }
                    PhomCardRenderer.drawDoor(g, 32, y + rh / 2);
                    PhomCardRenderer.drawRoomStat(g, r.freeLevel, 68, y + rh / 2);
                    FontRenderer.f.a(g, fit(r.name, w - 90, FontRenderer.f), 84, y + 5, 0);
                    String sub = "Gà: " + compactXu(r.minBet) + "-" + compactXu(r.maxBet) + " xu (" + r.activePlayers + " ng)";
                    FontRenderer.e.a(g, fit(sub, w - 90, FontRenderer.e), 84, y + 27, 0);
                }
                y += rh;
            }
        }
        this.roomMaxScroll = Math.max(0, y + this.roomScroll - this.listY - this.listH);
        g.setClip(cx, cy, cw, ch);
    }

    private void paintBoardList(Graphics g, int w, int h, int lh) {
        PhomCardRenderer.paintAvatarBg(g, w, h);

        int hdrW = Math.min(w - 20, 210);
        int hdrH = 44;
        int hdrY = 5;
        String title = (this.boardList != null)
                ? ("Phòng Liêng " + ((this.boardList.roomId & 0xFF) + 1))
                : "Phòng Liêng";
        PhomCardRenderer.drawAvatarContainer(g, (w - hdrW) / 2, hdrY, hdrW, hdrH);
        FontRenderer.f.a(g, fit(title, hdrW - 18, FontRenderer.f), w / 2, hdrY + (hdrH - FontRenderer.f.a()) / 2, 2);

        this.listX = 0;
        this.listY = hdrY + hdrH + 4;
        this.listW = w;
        this.listH = h - 27 - this.listY;

        this.gridCellW = w >= 380 ? 96 : (w >= 260 ? 84 : 78);
        this.gridCellH = 82;
        this.gridCols = Math.max(2, w / this.gridCellW);
        this.gridStartX = (w - this.gridCols * this.gridCellW) / 2;
        this.boardScroll = Math.max(0, Math.min(this.boardScroll, this.boardMaxScroll));

        int cx = g.getClipX(), cy = g.getClipY(), cw = g.getClipWidth(), ch = g.getClipHeight();
        g.clipRect(this.listX, this.listY, this.listW, this.listH);

        LiengHandler.BoardEntry[] arr = (this.boardList != null && this.boardList.boards != null)
                ? this.boardList.boards : new LiengHandler.BoardEntry[0];
        int totalRows = (arr.length + this.gridCols - 1) / this.gridCols;

        for (int i = 0; i < arr.length; ++i) {
            LiengHandler.BoardEntry b = arr[i];
            int row = i / this.gridCols;
            int col = i % this.gridCols;
            int cellX = this.gridStartX + col * this.gridCellW + this.gridCellW / 2;
            int cellY = this.listY - this.boardScroll + row * this.gridCellH + this.gridCellH / 2 + 4;
            if (cellY + 46 < this.listY || cellY - 46 > this.listY + this.listH) continue;

            if (i == this.boardSel && PhomCardRenderer.imgSelectBan != null) {
                g.drawImage(PhomCardRenderer.imgSelectBan, cellX, cellY, 3);
            }
            PhomCardRenderer.drawBan5(g, b.nPlayer, cellX, cellY);

            int badgeX = cellX - this.gridCellW / 4 - 4;
            int badgeY = cellY - 29;
            if (PhomCardRenderer.imgKhungSoBan != null) {
                g.drawImage(PhomCardRenderer.imgKhungSoBan, badgeX, badgeY, 3);
            }
            FontRenderer.e.a(g, String.valueOf((b.boardId & 0xFF) + 1), badgeX, badgeY - lh / 2, 2);

            if (b.betXu > 0L) {
                FontRenderer.e.a(g, fit(compactXu(b.betXu), this.gridCellW - 22, FontRenderer.e), cellX + 8, badgeY - lh / 2, 2);
            }
            if (b.nPlayer > 0) {
                FontRenderer.e.a(g, b.nPlayer + "/" + b.maxPlayer, cellX, cellY + 18, 2);
            }
            if (b.playing) {
                int px = cellX - this.gridCellW / 4;
                int py = cellY + 26;
                if (PhomCardRenderer.imgNumPlayer != null) g.drawImage(PhomCardRenderer.imgNumPlayer, px, py, 3);
                if (PhomCardRenderer.imgPlay != null) g.drawImage(PhomCardRenderer.imgPlay, px, py, 3);
            }
            if (b.hasPass) {
                int lx = cellX + this.gridCellW / 4;
                int ly = cellY + 26;
                if (PhomCardRenderer.imgNumPlayer != null) g.drawImage(PhomCardRenderer.imgNumPlayer, lx, ly, 3);
                if (PhomCardRenderer.imgLock != null) g.drawImage(PhomCardRenderer.imgLock, lx, ly, 3);
            }
        }
        this.boardMaxScroll = Math.max(0, totalRows * this.gridCellH + 10 - this.listH);
        g.setClip(cx, cy, cw, ch);
    }

    private void paintLiengTable(Graphics g, int w, int h, int lh) {
        PhomCardRenderer.paintAvatarBg(g, w, h);
        if (this.state == null) {
            FontRenderer.f.a(g, "Đang vào bàn Liêng...", w / 2, h / 2, 2);
            return;
        }
        this.computeSeatLayout(w, h);
        int playH = h - 27;
        int hw = w / 2;
        int mySeat = (this.state.mySeat >= 0 && this.state.mySeat < LiengHandler.MAX_PLAYERS) ? this.state.mySeat : 0;
        this.actBtnsVisible = false;

        if (!this.state.playing) {
            int centerY = playH / 2 - 4;
            if (this.showResultOverlay && this.state.hasLastResult) {
                this.paintResultPopup(g, w, centerY, lh);
            } else {
                FontRenderer.f.a(g, "LIÊNG P:" + ((this.state.roomId & 0xFF) + 1) + " - B:" + ((this.state.boardId & 0xFF) + 1),
                        hw, centerY - 12, 2);
                String betStr = "Gà: " + LuckyWheelScreen.money(this.state.betXu) + " xu" + (this.state.hasPass ? " [Khóa]" : "");
                FontRenderer.e.a(g, betStr, hw, centerY + 8, 2);
            }
            for (int i = 0; i < LiengHandler.MAX_PLAYERS; ++i) {
                if (this.state.seats[i] != null) {
                    this.paintWaitingSeat(g, i, lh);
                }
            }
        } else {
            // 1. Doi thu + 3 la bai up (hoac lat bai) + trang thai (Up / Tat tay / Tien da to)
            for (int i = 0; i < LiengHandler.MAX_PLAYERS; ++i) {
                if (i != mySeat && this.state.seats[i] != null) {
                    this.paintPlayingOpponentSeat(g, i, lh);
                }
            }

            // 2. Pot (Ga) o giua ban trong khung barMoney.png goc Avatar (chi so xu vang, khong icon $)
            int potBoxW = Math.min(w - 28, 120);
            int potBoxH = 22;
            PhomCardRenderer.drawAvatarPillBox(g, this.potCx - potBoxW / 2, this.potCy - potBoxH / 2, potBoxW, potBoxH);
            PhomCardRenderer.drawAvatarNumber(g, String.valueOf(this.state.potXu), this.potCx, this.potCy - 6);
            FontRenderer.e.a(g, "Tố hiện tại: " + compactXu(this.state.currentBet), this.potCx, this.potCy + potBoxH / 2 + 2, 2);
            int sec = this.remainTurnSec();
            if (sec > 0) {
                FontRenderer.f.a(g, String.valueOf(sec), this.potCx, this.potCy - potBoxH / 2 - FontRenderer.f.a() - 1, 2);
            }

            // 3. 3 la bai cua minh (du mat paintFull) + nhan diem/bo bai (SAP / LIENG / ANH / DIEM)
            boolean useFull = (w >= 210);
            int cardW = useFull ? PhomCardRenderer.FULL_W : PhomCardRenderer.SMALL_W;
            int cardH = useFull ? PhomCardRenderer.FULL_H : PhomCardRenderer.SMALL_H;
            int handY = playH - cardH / 2 - 4;
            int stepX = useFull ? (cardW + 6) : (cardW + 4);
            int n = this.state.myHand != null ? this.state.myHand.length : 0;
            if (n > 0) {
                int totalW = (n - 1) * stepX + cardW;
                int baseX = hw - totalW / 2 + cardW / 2;
                for (int i = 0; i < n; ++i) {
                    if (this.isMySlotHiddenByFlight(i)) continue;
                    int cx = baseX + i * stepX;
                    if (useFull) {
                        PhomCardRenderer.paintFull(g, this.state.myHand[i], cx, handY);
                    } else {
                        PhomCardRenderer.paintSmall(g, this.state.myHand[i], cx, handY, false);
                    }
                }
            }

            // Thong tin minh + ten bo bai ngay phia tren 3 la bai (khong bi nut che!)
            LiengHandler.SeatInfo me = this.state.seats[mySeat];
            int infoY = handY - cardH / 2 - lh - 2;
            int labelY = infoY - 15;
            if (this.state.myHandLabel != null && this.state.myHandLabel.length() > 0 && me != null && !me.folded) {
                PhomCardRenderer.drawAvatarBorder(g, this.state.myHandLabel, hw, labelY);
            }
            if (me != null) {
                String status = me.folded ? " [ÚP]" : (me.allIn ? " [TẤT TAY]" : "");
                String myInfo = me.username + " (" + compactXu(me.xu) + ")" + status;
                if (!this.isMyTurn() || (this.animTick % 16) > 4) {
                    FontRenderer.e.a(g, fit(myInfo, w - 12, FontRenderer.e), hw, infoY, 2);
                }
            }

            // 4. 4 nut hanh dong kieu nut game Avatar that (bo tron noi 3D ngoc luc bao, nam tren nhan diem)
            if (this.isMyTurn()) {
                int btnY = Math.max(this.potCy + potBoxH / 2 + lh + 4, labelY - 24);
                this.paintQuickBetButtons(g, w, btnY, lh);
            }
        }

        // Animation la bai bay, xu bay va chu/tien bay goc Avatar (khong hop nen!)
        this.paintAnimations(g);

        // Chat / Toast ngan tren cung
        long now = System.currentTimeMillis();
        String banner = (this.chatLine.length() > 0 && now < this.chatLineUntil)
                ? this.chatLine
                : ((this.statusToast.length() > 0 && now < this.statusToastUntil) ? this.statusToast : "");
        if (banner.length() > 0) {
            int bw = Math.min(w - 16, FontRenderer.e.a(banner) + 18);
            int bx = (w - bw) / 2;
            g.setColor(PhomCardRenderer.COLOR_NORMAL);
            g.fillRect(bx, 2, bw, lh + 4);
            g.setColor(PhomCardRenderer.COLOR_LIGHT);
            g.drawRect(bx, 2, bw, lh + 4);
            FontRenderer.e.a(g, fit(banner, bw - 8, FontRenderer.e), hw, 4, 2);
        }
    }

    private void paintQuickBetButtons(Graphics g, int w, int y, int lh) {
        String[] labels = new String[]{
            "Úp bài",
            (this.state.myCallAmount == 0L) ? "Xem" : ("Theo " + compactXu(this.state.myCallAmount)),
            "Tố",
            "Tất tay"
        };
        int gap = 5;
        int totalW = Math.min(w - 12, 300);
        int bw = (totalW - gap * 3) / 4;
        int bh = 21;
        int sx = (w - totalW) / 2;
        this.actBtnsVisible = true;
        for (int i = 0; i < 4; ++i) {
            int bx = sx + i * (bw + gap);
            this.actBtnX[i] = bx;
            this.actBtnY[i] = y;
            this.actBtnW[i] = bw;
            this.actBtnH[i] = bh;
            boolean disabled = (i == 2 && !this.state.canRaise);
            boolean highlight = (i == 1 || i == 2);
            PhomCardRenderer.drawAvatarGameButton(g, bx, y, bw, bh, fit(labels[i], bw - 6, FontRenderer.e), highlight, disabled);
        }
    }

    private void paintWaitingSeat(Graphics g, int seatIdx, int lh) {
        LiengHandler.SeatInfo s = this.state.seats[seatIdx];
        if (s == null) return;
        int cx = this.seatX[seatIdx];
        int footY = this.seatY[seatIdx];
        drawSeatCharacter(g, s, cx, footY, this.seatDir[seatIdx]);

        int badgeY = footY - 40;
        if (s.userId == this.state.ownerId) {
            if (PhomCardRenderer.imgOwner != null) g.drawImage(PhomCardRenderer.imgOwner, cx, badgeY, 3);
        } else if (s.ready) {
            if (PhomCardRenderer.imgReady != null) g.drawImage(PhomCardRenderer.imgReady, cx, badgeY, 3);
        }

        // Neu vua showdown xong va ghe nay duoc lat bai, dat gon 3 la bai tranh de ten/xu
        if (s.revealed && s.revealedHand != null && s.revealedHand.length == 3) {
            int cy = (seatIdx == this.state.mySeat) ? (footY - 46) : (footY + lh * 2 + 22);
            for (int c = 0; c < 3; ++c) {
                PhomCardRenderer.paintSmall(g, s.revealedHand[c], cx - 16 + c * 16, cy, false);
            }
            if (s.revealedLabel != null && s.revealedLabel.length() > 0) {
                int ly = (seatIdx == this.state.mySeat) ? (cy - 30) : (cy + 17);
                PhomCardRenderer.drawAvatarBorder(g, s.revealedLabel, cx, ly);
            }
        }

        FontRenderer.e.a(g, fit(s.username, 96, FontRenderer.e), cx, footY + 1, 2);
        FontRenderer.c.a(g, fit(compactXu(s.xu) + " xu", 96, FontRenderer.c), cx, footY + 13, 2);
    }

    private void paintPlayingOpponentSeat(Graphics g, int seatIdx, int lh) {
        LiengHandler.SeatInfo s = this.state.seats[seatIdx];
        if (s == null) return;
        int cx = this.seatX[seatIdx];
        int footY = this.seatY[seatIdx];
        int anchor = this.seatAnchor[seatIdx];
        drawSeatCharacter(g, s, cx, footY, this.seatDir[seatIdx]);

        boolean isTurn = (this.state.currentTurnSeat == seatIdx);
        int tx = (anchor == 0) ? (cx - 18) : (anchor == 1 ? (cx + 18) : cx);
        if (!isTurn || (this.animTick % 16) > 4) {
            String tag = s.folded ? " [ÚP]" : (s.allIn ? " [ALL-IN]" : "");
            FontRenderer.e.a(g, fit(s.username + " (" + compactXu(s.xu) + ")" + tag, 140, FontRenderer.e), tx, footY + 1, anchor);
        }
        if (s.inHand) {
            int cardY = footY + lh + 18;
            int cardX = (anchor == 0) ? (cx + 18) : (anchor == 1 ? (cx - 18) : cx);
            for (int c = 0; c < 3; ++c) {
                if (s.folded) {
                    // La bai up mo khi da bo bai
                    PhomCardRenderer.paintBackSmall(g, cardX - 10 + c * 10, cardY);
                } else {
                    PhomCardRenderer.paintBackSmall(g, cardX - 14 + c * 14, cardY);
                }
            }
            if (s.seatBet > 0L) {
                FontRenderer.e.a(g, compactXu(s.seatBet), cardX, cardY + 17, 2);
            }
        }
    }

    private void paintResultPopup(Graphics g, int w, int centerY, int lh) {
        int lines = 1;
        for (int i = 0; i < LiengHandler.MAX_PLAYERS; ++i) {
            if (this.state.resultNames[i] != null && this.state.resultNames[i].length() > 0) ++lines;
        }
        int bw = Math.min(w - 20, 260);
        int bh = lines * (lh + 3) + 20;
        int bx = (w - bw) / 2;
        int by = centerY - bh / 2;
        PhomCardRenderer.drawAvatarContainer(g, bx, by, bw, bh);
        int y = by + 9;
        FontRenderer.e.a(g, fit(PhomCardRenderer.prettyLabel(this.state.lastBanner), bw - 20, FontRenderer.e), w / 2, y, 2);
        y += lh + 4;
        for (int i = 0; i < LiengHandler.MAX_PLAYERS; ++i) {
            if (this.state.resultNames[i] == null || this.state.resultNames[i].length() == 0) continue;
            long delta = this.state.resultMoney[i];
            String money = (delta >= 0 ? "+" : "") + compactXu(delta);
            String line = this.state.resultNames[i] + " (" + PhomCardRenderer.prettyLabel(this.state.resultLabels[i]) + "): " + money;
            FontRenderer.e.a(g, fit(line, bw - 22, FontRenderer.e), w / 2, y, 2);
            y += lh + 2;
        }
    }

    private static void drawSeatCharacter(Graphics g, LiengHandler.SeatInfo s, int x, int y, int dir) {
        try {
            byte cid = s.charId;
            if (cid < 0 || PlayerEntity.var_javax_microedition_lcdui_Image_arr_a == null
                    || cid >= PlayerEntity.var_javax_microedition_lcdui_Image_arr_a.length) {
                cid = 0;
            }
            EquipSlotSet eq = s.equipSlotSet;
            if (TerrainMidlet.myInfo != null && s.userId == TerrainMidlet.myInfo.var_int_a) {
                eq = TerrainMidlet.resolveDisplayEquip(TerrainMidlet.myInfo);
                cid = TerrainMidlet.myInfo.var_byte_a;
            }
            PlayerEntity.a(g, s.userId, cid, 0, x, y, dir, eq);
        } catch (Throwable ignored) {
        }
    }

    // ==================== XU LY PHIM & CHUOT / CAM UNG ====================

    public final void void_b() {
        if (GameCanvas.var_game_GameHelper21_a != null
                || (GameCanvas.var_game_GameHelper10_a != null && GameCanvas.var_game_GameHelper10_a.var_boolean_a)) {
            super.void_b();
            return;
        }
        super.void_b();
        if (this.view == VIEW_ROOMS) {
            this.handleRoomsInput();
        } else if (this.view == VIEW_BOARDS) {
            this.handleBoardsInput();
        } else {
            this.handleTableInput();
        }
    }

    private void handleRoomsInput() {
        if (GameCanvas.var_boolean_arr_a[2]) {
            GameCanvas.var_boolean_arr_a[2] = false;
            this.moveRoomSelection(-1);
        }
        if (GameCanvas.var_boolean_arr_a[8]) {
            GameCanvas.var_boolean_arr_a[8] = false;
            this.moveRoomSelection(1);
        }
        if (GameCanvas.var_boolean_arr_a[5]) {
            GameCanvas.var_boolean_arr_a[5] = false;
            this.enterSelectedRoom();
        }
        if (GameCanvas.var_boolean_c && GameCanvas.a(this.listX, this.listY, this.listW, this.listH)) {
            GameCanvas.var_boolean_c = false;
            int ty = GameCanvas.g - this.listY + this.roomScroll;
            int y = 0;
            for (int i = 0; i < this.roomRowType.length; ++i) {
                int rh = (this.roomRowType[i] == -1) ? 24 : 50;
                if (ty >= y && ty < y + rh) {
                    if (this.roomRowType[i] >= 0) {
                        this.roomSel = i;
                        this.enterSelectedRoom();
                    }
                    break;
                }
                y += rh;
            }
        }
    }

    private void moveRoomSelection(int dir) {
        if (this.roomRowType.length == 0) return;
        int next = this.roomSel + dir;
        while (next >= 0 && next < this.roomRowType.length && this.roomRowType[next] == -1) {
            next += dir;
        }
        if (next >= 0 && next < this.roomRowType.length) this.roomSel = next;
    }

    private void handleBoardsInput() {
        LiengHandler.BoardEntry[] arr = (this.boardList != null && this.boardList.boards != null)
                ? this.boardList.boards : new LiengHandler.BoardEntry[0];
        if (GameCanvas.var_boolean_arr_a[4]) { GameCanvas.var_boolean_arr_a[4] = false; if (this.boardSel > 0) --this.boardSel; }
        if (GameCanvas.var_boolean_arr_a[6]) { GameCanvas.var_boolean_arr_a[6] = false; if (this.boardSel + 1 < arr.length) ++this.boardSel; }
        if (GameCanvas.var_boolean_arr_a[2]) {
            GameCanvas.var_boolean_arr_a[2] = false;
            if (this.boardSel >= this.gridCols) this.boardSel -= this.gridCols;
            this.boardScroll = Math.max(0, this.boardScroll - this.gridCellH);
        }
        if (GameCanvas.var_boolean_arr_a[8]) {
            GameCanvas.var_boolean_arr_a[8] = false;
            if (this.boardSel + this.gridCols < arr.length) this.boardSel += this.gridCols;
            this.boardScroll = Math.min(this.boardMaxScroll, this.boardScroll + this.gridCellH);
        }
        if (GameCanvas.var_boolean_arr_a[5]) { GameCanvas.var_boolean_arr_a[5] = false; this.enterSelectedBoard(); }
        if (GameCanvas.var_boolean_c && GameCanvas.a(this.listX, this.listY, this.listW, this.listH)) {
            GameCanvas.var_boolean_c = false;
            int col = (GameCanvas.f - this.gridStartX) / this.gridCellW;
            int row = (GameCanvas.g - this.listY + this.boardScroll - 4) / this.gridCellH;
            if (col >= 0 && col < this.gridCols && row >= 0) {
                int idx = row * this.gridCols + col;
                if (idx >= 0 && idx < arr.length) {
                    this.boardSel = idx;
                    this.enterSelectedBoard();
                }
            }
        }
    }

    private void handleTableInput() {
        if (this.state == null) return;
        if (this.state.playing && this.isMyTurn()) {
            // Phim tat J2ME: 1=Up bai, 5/OK=Xem/Theo, 3=To, 7=Tat tay
            if (GameCanvas.var_boolean_arr_a[1]) {
                GameCanvas.var_boolean_arr_a[1] = false;
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengFold();
                return;
            }
            if (GameCanvas.var_boolean_arr_a[5]) {
                GameCanvas.var_boolean_arr_a[5] = false;
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengCall();
                return;
            }
            if (GameCanvas.var_boolean_arr_a[3]) {
                GameCanvas.var_boolean_arr_a[3] = false;
                if (this.state.canRaise) this.openRaisePopupMenu();
                return;
            }
            if (GameCanvas.var_boolean_arr_a[7]) {
                GameCanvas.var_boolean_arr_a[7] = false;
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengAllIn();
                return;
            }
            // Cham chuot / cam ung vao 4 nut hanh dong nhanh
            if (GameCanvas.var_boolean_c && this.actBtnsVisible) {
                for (int i = 0; i < 4; ++i) {
                    if (GameCanvas.a(this.actBtnX[i], this.actBtnY[i], this.actBtnW[i], this.actBtnH[i])) {
                        GameCanvas.var_boolean_c = false;
                        if (i == 0) {
                            ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengFold();
                        } else if (i == 1) {
                            ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengCall();
                        } else if (i == 2 && this.state.canRaise) {
                            this.openRaisePopupMenu();
                        } else if (i == 3) {
                            ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengAllIn();
                        }
                        return;
                    }
                }
            }
        }
    }

    private void enterSelectedRoom() {
        if (this.roomSel < 0 || this.roomSel >= this.roomRowType.length) return;
        int rIdx = this.roomRowType[this.roomSel];
        if (rIdx < 0 || rIdx >= this.rooms.length) return;
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengBoardList(this.rooms[rIdx].id);
    }

    private void enterSelectedBoard() {
        if (this.boardList == null || this.boardList.boards == null) return;
        if (this.boardSel < 0 || this.boardSel >= this.boardList.boards.length) return;
        LiengHandler.BoardEntry b = this.boardList.boards[this.boardSel];
        if (b.hasPass) {
            this.pendingPassRoomId = this.boardList.roomId;
            this.pendingPassBoardId = b.boardId;
            this.openInput(INPUT_JOIN_PASS, "Nhập mật khẩu bàn " + ((b.boardId & 0xFF) + 1) + ":", 16);
        } else {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengJoinBoard(this.boardList.roomId, b.boardId, "");
        }
    }

    private void openInput(int mode, String title, int maxLen) {
        this.inputMode = mode;
        GameCanvas.var_game_InputScreen_a.a(title, new IActionListener() {
            public final void a() { LiengScreen.this.acceptInput(); }
        }, new IActionListener() {
            public final void a() { LiengScreen.this.inputMode = INPUT_NONE; GameCanvas.d(); }
        }, maxLen);
        GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_InputScreen_a;
    }

    private void acceptInput() {
        String text = GameCanvas.var_game_InputScreen_a.a.java_lang_String_a();
        int mode = this.inputMode;
        this.inputMode = INPUT_NONE;
        GameCanvas.d();
        if (text == null) text = "";
        text = text.trim();

        if (mode == INPUT_JOIN_PASS) {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengJoinBoard(this.pendingPassRoomId, this.pendingPassBoardId, text);
        } else if (mode == INPUT_SET_BET) {
            try {
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengSetMoney(LuckyWheelScreen.parse(text));
            } catch (Exception e) {
                GameCanvas.void_a("Số xu gà không hợp lệ.");
            }
        } else if (mode == INPUT_SET_PASS) {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengSetPassword(text);
        } else if (mode == INPUT_CHAT && text.length() > 0) {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengChat(text);
        } else if (mode == INPUT_GO_TO_BOARD && this.boardList != null) {
            try {
                int num = Integer.parseInt(text);
                if (num < 1 || this.boardList.boards == null || num > this.boardList.boards.length) {
                    GameCanvas.void_a("Số bàn không hợp lệ.");
                    return;
                }
                this.boardSel = num - 1;
                this.enterSelectedBoard();
            } catch (Exception e) {
                GameCanvas.void_a("Vui lòng nhập số bàn hợp lệ.");
            }
        } else if (mode == INPUT_CUSTOM_RAISE) {
            try {
                long amt = LuckyWheelScreen.parse(text);
                if (amt <= 0L) {
                    GameCanvas.void_a("Số xu tố không hợp lệ.");
                    return;
                }
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendLiengRaise(amt);
            } catch (Exception e) {
                GameCanvas.void_a("Số xu tố không hợp lệ.");
            }
        }
    }

    // ==================== ANIMATION CHIA BAI, XU BAY POT & FONT BAY GOC AVATAR ====================

    private void clearAnimations() {
        for (int i = 0; i < MAX_FLY_CARDS; ++i) { this.fcActive[i] = false; this.fcHideMySlot[i] = -1; }
        for (int i = 0; i < MAX_FLY_COINS; ++i) this.fnActive[i] = false;
        for (int i = 0; i < MAX_FLY_TEXTS; ++i) this.ftActive[i] = false;
    }

    private void triggerEventAnimations(LiengHandler.BoardState bs) {
        if (bs == null || bs.eventType == LiengHandler.EVENT_NONE) return;
        int ev = bs.eventType;
        int actor = bs.eventActorSeat;
        int mySeat = bs.mySeat;
        int w = GameCanvas.var_int_b;
        int playH = GameCanvas.var_int_c - 27;
        boolean useFull = (w >= 210);
        int cardW = useFull ? PhomCardRenderer.FULL_W : PhomCardRenderer.SMALL_W;
        int cardH = useFull ? PhomCardRenderer.FULL_H : PhomCardRenderer.SMALL_H;
        int handY = playH - cardH / 2 - 4;
        int stepX = useFull ? (cardW + 6) : (cardW + 4);

        if (ev == LiengHandler.EVENT_DEAL) {
            this.clearAnimations();
            // Chia 3 la tu giua ban ve tay minh
            int n = bs.myHand != null ? bs.myHand.length : 0;
            int totalW = (n > 0) ? ((n - 1) * stepX + cardW) : 0;
            int baseX = w / 2 - totalW / 2 + cardW / 2;
            for (int c = 0; c < n; ++c) {
                this.spawnFlyCard(bs.myHand[c], !useFull, c * 3, this.potCx, this.potCy, baseX + c * stepX, handY, c);
            }
            // Chia bai up ve cac doi thu (khong bay icon $)
            for (int s = 0; s < LiengHandler.MAX_PLAYERS; ++s) {
                if (bs.seats[s] != null && bs.seats[s].inHand && s != mySeat) {
                    this.spawnFlyCard((byte)-1, true, 2, this.potCx, this.potCy, this.seatX[s], this.seatY[s] + 18, -1);
                    this.spawnFlyCard((byte)-1, true, 5, this.potCx, this.potCy, this.seatX[s], this.seatY[s] + 18, -1);
                }
            }
            this.spawnFlyText("Chia bài", this.potCx, this.potCy - 24, FT_BORDER, 0, 26);
        } else if (ev == LiengHandler.EVENT_CHECK) {
            if (actor >= 0 && actor < LiengHandler.MAX_PLAYERS) {
                this.spawnFlyText("Xem", this.seatX[actor], this.seatY[actor] - 18, FT_BORDER, 0, 28);
            }
        } else if (ev == LiengHandler.EVENT_CALL || ev == LiengHandler.EVENT_RAISE || ev == LiengHandler.EVENT_ALL_IN) {
            if (actor >= 0 && actor < LiengHandler.MAX_PLAYERS) {
                // Chi bay 1 lan so xu vang tu nguoi choi vao Pot (khong icon $, khong lap 2 lan)
                if (bs.eventXu > 0L) {
                    this.spawnTravelingMoney("-" + bs.eventXu,
                            this.seatX[actor], this.seatY[actor] - 10,
                            this.potCx, this.potCy - 6, 0, 18, 26);
                }
                String tag = (bs.eventTag != null && bs.eventTag.length() > 0) ? bs.eventTag : "Tố";
                this.spawnFlyText(tag, this.seatX[actor], this.seatY[actor] - 28, FT_BORDER, 0, 32);
            }
        } else if (ev == LiengHandler.EVENT_FOLD) {
            if (actor >= 0 && actor < LiengHandler.MAX_PLAYERS) {
                this.spawnFlyText("Úp bài", this.seatX[actor], this.seatY[actor] - 18, FT_BORDER, 0, 32);
            }
        } else if (ev == LiengHandler.EVENT_SHOWDOWN && bs.hasLastResult) {
            int winSeat = bs.lastWinnerSeat;
            if (winSeat < 0 || winSeat >= LiengHandler.MAX_PLAYERS) {
                for (int i = 0; i < LiengHandler.MAX_PLAYERS; ++i) {
                    if (bs.resultMoney[i] > 0L) { winSeat = i; break; }
                }
            }
            int dly = 0;
            boolean hasLoser = false;
            for (int i = 0; i < LiengHandler.MAX_PLAYERS; ++i) {
                if (bs.resultMoney[i] < 0L) { hasLoser = true; break; }
            }
            for (int i = 0; i < LiengHandler.MAX_PLAYERS; ++i) {
                long delta = bs.resultMoney[i];
                if (delta < 0L) {
                    // Chi bay 1 lan so xu vang (+xu) tu nguoi thua -> nguoi thang (khong icon $, khong bay 2 lan!)
                    if (winSeat >= 0 && winSeat < LiengHandler.MAX_PLAYERS) {
                        this.spawnTravelingMoney("+" + (-delta),
                                this.seatX[i], this.seatY[i] - 10,
                                this.seatX[winSeat], this.seatY[winSeat] - 16, dly, 22, 42);
                        dly += 5;
                    }
                    this.spawnFlyText("-" + (-delta), this.seatX[i], this.seatY[i] - 12, FT_NUMBER, 0, 38);
                    this.spawnFlyText("Thua", this.seatX[i], this.seatY[i] - 28, FT_BORDER, 0, 36);
                } else if (delta > 0L) {
                    if (!hasLoser) {
                        this.spawnFlyText("+" + delta, this.seatX[i], this.seatY[i] - 16, FT_NUMBER, 0, 44);
                    }
                    this.spawnFlyText("Thắng", this.seatX[i], this.seatY[i] - 32, FT_BORDER, 0, 42);
                }
            }
        }
    }

    private void spawnFlyCard(byte cardId, boolean small, int delay, int sx, int sy, int tx, int ty, int hideMySlot) {
        for (int i = 0; i < MAX_FLY_CARDS; ++i) {
            if (!this.fcActive[i]) {
                this.fcActive[i] = true;
                this.fcCardId[i] = cardId;
                this.fcSmall[i] = small;
                this.fcDelay[i] = delay;
                this.fcX[i] = sx;
                this.fcY[i] = sy;
                this.fcToX[i] = tx;
                this.fcToY[i] = ty;
                this.fcHideMySlot[i] = hideMySlot;
                return;
            }
        }
    }

    private void spawnFlyCoins(int sx, int sy, int tx, int ty, int count) {
        int spawned = 0;
        for (int i = 0; i < MAX_FLY_COINS && spawned < count; ++i) {
            if (!this.fnActive[i]) {
                this.fnActive[i] = true;
                this.fnDelay[i] = spawned * 2;
                this.fnStep[i] = 0;
                this.fnDur[i] = 16;
                this.fnStartX[i] = sx + (spawned % 3 - 1) * 5;
                this.fnStartY[i] = sy + (spawned % 2) * 4;
                this.fnToX[i] = tx;
                this.fnToY[i] = ty;
                ++spawned;
            }
        }
    }

    private void spawnFlyText(String text, int x, int y, int style, int delay, int maxState) {
        for (int i = 0; i < MAX_FLY_TEXTS; ++i) {
            if (!this.ftActive[i]) {
                this.ftActive[i] = true;
                this.ftText[i] = text;
                this.ftX[i] = x;
                this.ftY[i] = y;
                this.ftTravel[i] = false;
                this.ftStyle[i] = style;
                this.ftDelay[i] = delay;
                this.ftState[i] = 0;
                this.ftMaxState[i] = maxState;
                return;
            }
        }
    }

    /** So tien vang (f_number.png) bay theo quy dao vong cung tu nguoi nay sang nguoi kia. */
    private void spawnTravelingMoney(String text, int sx, int sy, int tx, int ty, int delay, int travelDur, int totalState) {
        for (int i = 0; i < MAX_FLY_TEXTS; ++i) {
            if (!this.ftActive[i]) {
                this.ftActive[i] = true;
                this.ftText[i] = text;
                this.ftStartX[i] = sx;
                this.ftStartY[i] = sy;
                this.ftToX[i] = tx;
                this.ftToY[i] = ty;
                this.ftX[i] = sx;
                this.ftY[i] = sy;
                this.ftTravel[i] = true;
                this.ftTravelDur[i] = Math.max(1, travelDur);
                this.ftStyle[i] = FT_NUMBER;
                this.ftDelay[i] = delay;
                this.ftState[i] = 0;
                this.ftMaxState[i] = totalState;
                return;
            }
        }
    }

    private boolean isMySlotHiddenByFlight(int slot) {
        for (int i = 0; i < MAX_FLY_CARDS; ++i) {
            if (this.fcActive[i] && this.fcHideMySlot[i] == slot) return true;
        }
        return false;
    }

    private void updateAnimations() {
        for (int i = 0; i < MAX_FLY_CARDS; ++i) {
            if (!this.fcActive[i]) continue;
            if (this.fcDelay[i] > 0) { --this.fcDelay[i]; continue; }
            int dx = this.fcToX[i] - this.fcX[i];
            int dy = this.fcToY[i] - this.fcY[i];
            if (Math.abs(dx) <= 3 && Math.abs(dy) <= 3) {
                this.fcActive[i] = false;
                this.fcHideMySlot[i] = -1;
            } else {
                this.fcX[i] += (dx != 0) ? (dx / 2 == 0 ? (dx > 0 ? 1 : -1) : dx / 2) : 0;
                this.fcY[i] += (dy != 0) ? (dy / 2 == 0 ? (dy > 0 ? 1 : -1) : dy / 2) : 0;
            }
        }
        for (int i = 0; i < MAX_FLY_COINS; ++i) {
            if (!this.fnActive[i]) continue;
            if (this.fnDelay[i] > 0) { --this.fnDelay[i]; continue; }
            if (++this.fnStep[i] >= this.fnDur[i]) this.fnActive[i] = false;
        }
        for (int i = 0; i < MAX_FLY_TEXTS; ++i) {
            if (!this.ftActive[i]) continue;
            if (this.ftDelay[i] > 0) { --this.ftDelay[i]; continue; }
            ++this.ftState[i];
            if (this.ftState[i] > this.ftMaxState[i]) {
                this.ftActive[i] = false;
            } else if (this.ftTravel[i]) {
                int dur = this.ftTravelDur[i];
                if (this.ftState[i] <= dur) {
                    int s = this.ftState[i];
                    int nx = this.ftStartX[i] + (this.ftToX[i] - this.ftStartX[i]) * s / dur;
                    int ny = this.ftStartY[i] + (this.ftToY[i] - this.ftStartY[i]) * s / dur;
                    ny -= (4 * s * (dur - s) * 28) / (dur * dur);
                    this.ftX[i] = nx;
                    this.ftY[i] = ny;
                } else {
                    --this.ftY[i];
                }
            } else if (this.ftState[i] < 3) {
                this.ftY[i] += 2;
            } else {
                --this.ftY[i];
            }
        }
    }

    private void paintAnimations(Graphics g) {
        for (int i = 0; i < MAX_FLY_CARDS; ++i) {
            if (!this.fcActive[i] || this.fcDelay[i] > 0) continue;
            byte cid = this.fcCardId[i];
            if (cid < 0) {
                if (this.fcSmall[i]) PhomCardRenderer.paintBackSmall(g, this.fcX[i], this.fcY[i]);
                else PhomCardRenderer.paintBackFull(g, this.fcX[i], this.fcY[i]);
            } else if (this.fcSmall[i]) {
                PhomCardRenderer.paintSmall(g, cid, this.fcX[i], this.fcY[i], false);
            } else {
                PhomCardRenderer.paintFull(g, cid, this.fcX[i], this.fcY[i]);
            }
        }
        for (int i = 0; i < MAX_FLY_COINS; ++i) {
            if (!this.fnActive[i] || this.fnDelay[i] > 0) continue;
            int step = this.fnStep[i];
            int dur = Math.max(1, this.fnDur[i]);
            int cx = this.fnStartX[i] + (this.fnToX[i] - this.fnStartX[i]) * step / dur;
            int cy = this.fnStartY[i] + (this.fnToY[i] - this.fnStartY[i]) * step / dur;
            cy -= (4 * step * (dur - step) * 26) / (dur * dur);
            if (imgCoin != null) {
                g.drawImage(imgCoin, cx, cy, 3);
            } else {
                g.setColor(0xD97706); g.fillRect(cx - 5, cy - 5, 10, 10);
                g.setColor(0xFDE047); g.fillRect(cx - 4, cy - 4, 8, 8);
            }
        }
        for (int i = 0; i < MAX_FLY_TEXTS; ++i) {
            if (!this.ftActive[i] || this.ftDelay[i] > 0 || this.ftText[i] == null) continue;
            int fx = this.ftX[i];
            if (fx < 36) fx = 36;
            if (fx > GameCanvas.var_int_b - 36) fx = GameCanvas.var_int_b - 36;
            if (this.ftStyle[i] == FT_NUMBER) {
                PhomCardRenderer.drawAvatarNumber(g, this.ftText[i], fx, this.ftY[i]);
            } else if (this.ftStyle[i] == FT_BIG) {
                PhomCardRenderer.drawAvatarBig(g, this.ftText[i], fx, this.ftY[i]);
            } else {
                PhomCardRenderer.drawAvatarBorder(g, this.ftText[i], fx, this.ftY[i]);
            }
        }
    }

    private static String compactXu(long v) {
        boolean neg = v < 0L;
        long a = neg ? -v : v;
        String out;
        if (a >= 1000000000L) out = (a / 1000000000L) + "B";
        else if (a >= 1000000L) out = (a / 1000000L) + ((a % 1000000L) >= 100000L ? ("." + ((a % 1000000L) / 100000L) + "M") : "M");
        else if (a >= 1000L) out = (a / 1000L) + "K";
        else out = String.valueOf(a);
        return neg ? ("-" + out) : out;
    }

    private static String fit(String s, int maxW, FontRenderer font) {
        if (s == null) return "";
        if (font.a(s) <= maxW) return s;
        String out = s;
        while (out.length() > 1 && font.a(out + "..") > maxW) {
            out = out.substring(0, out.length() - 1);
        }
        return out + "..";
    }
}
