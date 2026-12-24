package tab.tab1;

import java.util.Vector;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Man hinh PHOM chuan Avatar (RoomListOnScr -> BoardListOnScr -> BoardScr / PBoardScr).
 * Dung dung he thong Menu popup (Menu -> Tim ban choi / Cap nhat / Den ban / Cai dat / Duoi / Roi ban)
 * va 3 phim mem Trai - Giua - Phai giong het client Avatar goc.
 */
public final class PhomScreen
extends BaseScreen {
    public static PhomScreen var_game_PhomScreen_a;
    public static final String TITLE = "PHỎM";

    private static final int VIEW_ROOMS = 0;
    private static final int VIEW_BOARDS = 1;
    private static final int VIEW_TABLE = 2;

    // Dung nguyen nhan T.roomLevelText cua Avatar
    private static final String[] LEVEL_NAMES = new String[]{
        "Phòng sơ cấp", "Phòng trung cấp", "Phòng cao thủ"
    };

    private static final int[] PHOM_COLORS = new int[]{
        PhomCardRenderer.COLOR_PHOM_1,
        PhomCardRenderer.COLOR_PHOM_2,
        PhomCardRenderer.COLOR_PHOM_3
    };

    private int view = VIEW_ROOMS;
    private PhomHandler.RoomEntry[] rooms = new PhomHandler.RoomEntry[0];
    private int[] roomRowType = new int[0]; // -1 = header level, >= 0 = index rooms[]
    private int[] roomRowLevel = new int[0];
    private int roomSel = 1;
    private int roomScroll = 0;
    private int roomMaxScroll = 0;

    private PhomHandler.BoardListPacket boardList = null;
    private int boardSel = 0;
    private int boardScroll = 0;
    private int boardMaxScroll = 0;
    private byte pendingPassRoomId = 0;
    private byte pendingPassBoardId = 0;

    private PhomHandler.BoardState state = null;
    private long stateReceivedAt = 0L;
    private int animTick = 0;
    private boolean showResultOverlay = false;

    // Tay bai cua minh
    private byte[] localHand = new byte[0];
    private boolean[] cardSelected = new boolean[0];
    private int[] cardPhomColor = new int[0];
    private int cursorIdx = 0;
    private boolean cardLifted = false;
    private int lastTapCardIdx = -1;
    private long lastTapCardAt = 0L;
    private boolean ptrWasDown = false;
    private int ptrDownX = 0;
    private int ptrDownY = 0;
    private int ptrCardIdx = -1;
    private boolean ptrDraggedCard = false;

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

    private int deckCx, deckCy, deckW, deckH;
    private int handBaseX, handBaseY, handStepX, handCardW, handCardH;

    // He thong animation: la bai bay (chia/boc/danh/an/gui), xu vang bay, chu noi +/- xu & AN CHOT / U / CHAY
    private static final int MAX_FLY_CARDS = 20;
    private static final int MAX_FLY_COINS = 24;
    private static final int MAX_FLY_TEXTS = 14;

    private boolean[] fcActive = new boolean[MAX_FLY_CARDS];
    private byte[] fcCardId = new byte[MAX_FLY_CARDS];
    private boolean[] fcSmall = new boolean[MAX_FLY_CARDS];
    private int[] fcDelay = new int[MAX_FLY_CARDS];
    private int[] fcX = new int[MAX_FLY_CARDS];
    private int[] fcY = new int[MAX_FLY_CARDS];
    private int[] fcToX = new int[MAX_FLY_CARDS];
    private int[] fcToY = new int[MAX_FLY_CARDS];
    private byte[] fcHideCard = new byte[MAX_FLY_CARDS]; // >= 0: an la nay tren tay cho toi khi bay den

    private boolean[] fnActive = new boolean[MAX_FLY_COINS];
    private int[] fnDelay = new int[MAX_FLY_COINS];
    private int[] fnStep = new int[MAX_FLY_COINS];
    private int[] fnDur = new int[MAX_FLY_COINS];
    private int[] fnStartX = new int[MAX_FLY_COINS];
    private int[] fnStartY = new int[MAX_FLY_COINS];
    private int[] fnToX = new int[MAX_FLY_COINS];
    private int[] fnToY = new int[MAX_FLY_COINS];

    private static final int FT_NUMBER = 0;
    private static final int FT_BIG = 1;
    private static final int FT_BORDER = 2;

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

    private int[] cachedSeatX = new int[4];
    private int[] cachedSeatY = new int[4];
    private int[] cachedDiscardX = new int[4];
    private int[] cachedDiscardY = new int[4];
    private int[] cachedPhomX = new int[4];
    private int[] cachedPhomY = new int[4];
    private static Image imgCoin;

    // Che do nhap InputScreen
    private static final int INPUT_NONE = 0;
    private static final int INPUT_JOIN_PASS = 1;
    private static final int INPUT_SET_BET = 2;
    private static final int INPUT_SET_PASS = 3;
    private static final int INPUT_CHAT = 4;
    private static final int INPUT_GO_TO_BOARD = 5;
    private int inputMode = INPUT_NONE;

    // 3 phim mem chuan Avatar (Trai = Menu, Giua = hanh dong chinh, Phai = Dong / Nhan / Danh)
    private GameCommand cmdMenu;
    private GameCommand cmdCenter;
    private GameCommand cmdRight;

    public PhomScreen() {
        this.cmdMenu = new GameCommand("Menu", new CmdMenu());
        this.cmdCenter = new GameCommand("Chọn", new CmdCenter());
        this.cmdRight = new GameCommand("Đóng", new CmdRight());
        this.f = this.cmdMenu;
        this.g = this.cmdCenter;
        this.h = this.cmdRight;
    }

    public static void open(BaseScreen back) {
        if (var_game_PhomScreen_a == null) {
            var_game_PhomScreen_a = new PhomScreen();
        }
        var_game_PhomScreen_a.a(back);
    }

    public final void a(BaseScreen backScreen) {
        PhomCardRenderer.ensureAssets();
        this.b = backScreen;
        this.view = VIEW_ROOMS;
        this.roomSel = 1;
        this.roomScroll = 0;
        this.boardSel = 0;
        this.boardScroll = 0;
        this.state = null;
        this.showResultOverlay = false;
        this.localHand = new byte[0];
        this.cardSelected = new boolean[0];
        this.cardPhomColor = new int[0];
        this.cardLifted = false;
        this.ptrCardIdx = -1;
        this.ptrDraggedCard = false;
        this.clearAnimations();
        if (imgCoin == null) {
            try {
                imgCoin = RemoteImageManager.getImage("/coin.png");
            } catch (Throwable ignored) {
            }
        }
        this.statusToast = "Đang tải phòng Phỏm...";
        this.statusToastUntil = System.currentTimeMillis() + 5000L;
        this.updateSoftkeys();
        super.b_();
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomRoomList();
    }

    /** Dong bo dung 3 phim mem Trai - Giua - Phai theo RoomListOnScr / BoardListOnScr / BoardScr / PBoardScr. */
    private void updateSoftkeys() {
        this.f = this.cmdMenu;
        this.cmdMenu.var_java_lang_String_a = "Menu";

        if (this.view == VIEW_ROOMS) {
            this.cmdCenter.var_java_lang_String_a = "Chọn";
            this.cmdRight.var_java_lang_String_a = "Đóng";
            this.g = this.cmdCenter;
            this.h = this.cmdRight;
        } else if (this.view == VIEW_BOARDS) {
            this.cmdCenter.var_java_lang_String_a = "Chọn";
            this.cmdRight.var_java_lang_String_a = "Đóng";
            this.g = this.cmdCenter;
            this.h = this.cmdRight;
        } else {
            if (this.state == null) {
                this.g = null;
                this.cmdRight.var_java_lang_String_a = "Đóng";
                this.h = this.cmdRight;
                return;
            }
            if (!this.state.playing) {
                if (this.showResultOverlay && this.state.hasLastResult) {
                    // PBoardScr.setContinue(): Center = "Tiếp tục"
                    this.cmdCenter.var_java_lang_String_a = "Tiếp tục";
                    this.g = this.cmdCenter;
                    this.h = null;
                } else {
                    // BoardScr.updateReady(): Center = "Bắt đầu" (chủ bàn) / "Sẵn sàng" / "Không s.sàng"
                    if (this.isOwner()) {
                        this.cmdCenter.var_java_lang_String_a = "Bắt đầu";
                    } else {
                        this.cmdCenter.var_java_lang_String_a = this.isMyReady() ? "Không s.sàng" : "Sẵn sàng";
                    }
                    this.g = this.cmdCenter;
                    this.cmdRight.var_java_lang_String_a = "Rời bàn";
                    this.h = this.cmdRight;
                }
            } else {
                // PBoardScr: CHI hien "An" khi canEatNow == true!
                if (this.isMyTurn()) {
                    if (this.state.turnStage == PhomHandler.STAGE_DRAW_OR_EAT) {
                        if (this.state.canEatNow) {
                            this.cmdCenter.var_java_lang_String_a = "Ăn";
                            this.cmdRight.var_java_lang_String_a = "Nhận";
                        } else {
                            this.cmdCenter.var_java_lang_String_a = "Nhận";
                            this.cmdRight.var_java_lang_String_a = "Xếp bài";
                        }
                        this.g = this.cmdCenter;
                        this.h = this.cmdRight;
                    } else if (this.state.canLowerOrSend && !this.hasMyLoweredPhom()) {
                        // PBoardScr.setcmdHaPhom(): Center = "Hạ Phỏm", Right = "Đánh"
                        this.cmdCenter.var_java_lang_String_a = "Hạ Phỏm";
                        this.cmdRight.var_java_lang_String_a = "Đánh";
                        this.g = this.cmdCenter;
                        this.h = this.cmdRight;
                    } else if (this.hasMyLoweredPhom()) {
                        // Sau khi ha phom: Center = "Đánh", Right = "Gửi bài"
                        this.cmdCenter.var_java_lang_String_a = "Đánh";
                        this.cmdRight.var_java_lang_String_a = "Gửi bài";
                        this.g = this.cmdCenter;
                        this.h = this.cmdRight;
                    } else {
                        // PBoardScr.setCmdFire(): Center = "Đánh", Right = "Xếp bài"
                        this.cmdCenter.var_java_lang_String_a = "Đánh";
                        this.cmdRight.var_java_lang_String_a = "Xếp bài";
                        this.g = this.cmdCenter;
                        this.h = this.cmdRight;
                    }
                } else {
                    // Khong phai luot minh: Trai = Menu, Phai = Xep bai
                    this.g = null;
                    this.cmdRight.var_java_lang_String_a = "Xếp bài";
                    this.h = this.cmdRight;
                }
            }
        }
    }

    // ==================== MO MENU POPUP CHUAN AVATAR (Menu.gI().startAt) ====================

    private void openAvatarMenu() {
        Vector items = new Vector();
        if (this.view == VIEW_ROOMS) {
            // RoomListOnScr.commandTab(0): Tim ban choi | Cap nhat | Dong
            items.addElement(new GameCommand("Tìm bàn chơi", new IActionListener() {
                public final void a() {
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomJoinAny((byte)-1);
                }
            }));
            items.addElement(new GameCommand("Cập nhật", new IActionListener() {
                public final void a() {
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomRoomList();
                }
            }));
            items.addElement(new GameCommand("Đóng", new IActionListener() {
                public final void a() {
                    if (PhomScreen.this.b != null) {
                        PhomScreen.this.b.b_();
                    }
                }
            }));
        } else if (this.view == VIEW_BOARDS) {
            // BoardListOnScr.commandTab(6): Tim ban choi | Den ban | Cap nhat | Doi phong
            items.addElement(new GameCommand("Tìm bàn chơi", new IActionListener() {
                public final void a() {
                    byte rid = PhomScreen.this.boardList != null ? PhomScreen.this.boardList.roomId : (byte)-1;
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomJoinAny(rid);
                }
            }));
            items.addElement(new GameCommand("Đến bàn", new IActionListener() {
                public final void a() {
                    PhomScreen.this.openInput(INPUT_GO_TO_BOARD, "Đến bàn số..", 3);
                }
            }));
            items.addElement(new GameCommand("Cập nhật", new IActionListener() {
                public final void a() {
                    if (PhomScreen.this.boardList != null) {
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomBoardList(PhomScreen.this.boardList.roomId);
                    }
                }
            }));
            items.addElement(new GameCommand("Đổi phòng", new IActionListener() {
                public final void a() {
                    PhomScreen.this.view = VIEW_ROOMS;
                    PhomScreen.this.updateSoftkeys();
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomRoomList();
                }
            }));
        } else if (this.state != null) {
            // BoardScr.commandTab(0):
            // - Chu ban (chua choi): Cai dat (Dat tien cuoc / Dat mat khau), Duoi (neu > 1 nguoi)
            // - Trong van: Xep bai, Ha Phom (neu du dk), Gui bai (neu da ha)
            // - Chung: Chat, Roi ban
            if (!this.state.playing && this.isOwner()) {
                items.addElement(new GameCommand("Cài đặt", new IActionListener() {
                    public final void a() {
                        PhomScreen.this.openBoardSettingsSubMenu();
                    }
                }));
                if (this.countOtherPlayers() > 0) {
                    items.addElement(new GameCommand("Đuổi", new IActionListener() {
                        public final void a() {
                            PhomScreen.this.openKickSubMenu();
                        }
                    }));
                }
            }
            if (this.state.playing) {
                items.addElement(new GameCommand("Xếp bài", new IActionListener() {
                    public final void a() {
                        PhomScreen.this.sortHandSmart();
                        PhomScreen.this.showToast("Đã xếp bài!", 1500L);
                    }
                }));
                if (this.isMyTurn() && this.state.turnStage == PhomHandler.STAGE_DISCARD && this.state.canLowerOrSend) {
                    items.addElement(new GameCommand("Hạ Phỏm", new IActionListener() {
                        public final void a() {
                            PhomScreen.this.doLowerPhom();
                        }
                    }));
                }
                if (this.isMyTurn() && this.state.turnStage == PhomHandler.STAGE_DISCARD && this.hasMyLoweredPhom()) {
                    items.addElement(new GameCommand("Gửi bài", new IActionListener() {
                        public final void a() {
                            PhomScreen.this.doSendCard();
                        }
                    }));
                }
            }
            items.addElement(new GameCommand("Chat", new IActionListener() {
                public final void a() {
                    PhomScreen.this.openInput(INPUT_CHAT, "Nhập nội dung chat:", 80);
                }
            }));
            items.addElement(new GameCommand("Rời bàn", new IActionListener() {
                public final void a() {
                    PhomScreen.this.requestLeaveBoard();
                }
            }));
        }
        if (items.size() > 0) {
            GameCanvas.var_game_GameHelper10_a.a(items, 0);
        }
    }

    /** Menu con "Cai dat" cua Chu ban giong BoardScr.commandActionPointer(1). */
    private void openBoardSettingsSubMenu() {
        if (this.state == null) return;
        Vector sub = new Vector();
        sub.addElement(new GameCommand("Đặt tiền cược", new IActionListener() {
            public final void a() {
                if (PhomScreen.this.state == null) return;
                PhomScreen.this.openInput(INPUT_SET_BET,
                        "Đặt tiền cược (" + LuckyWheelScreen.money(PhomScreen.this.state.minBet)
                        + " - " + LuckyWheelScreen.money(PhomScreen.this.state.maxBet) + " xu):", 14);
            }
        }));
        sub.addElement(new GameCommand("Đặt mật khẩu", new IActionListener() {
            public final void a() {
                PhomScreen.this.openInput(INPUT_SET_PASS, "Đặt mật khẩu (để trống = gỡ):", 16);
            }
        }));
        GameCanvas.var_game_GameHelper10_a.a(sub, 0);
    }

    /** Menu con "Duoi" liet ke dung ten tung nguoi choi khac giong BoardScr.doKick(). */
    private void openKickSubMenu() {
        if (this.state == null) return;
        Vector sub = new Vector();
        for (int i = 0; i < 4; ++i) {
            final PhomHandler.SeatInfo s = this.state.seats[i];
            if (s != null && s.userId != this.state.ownerId) {
                sub.addElement(new GameCommand(s.username, new IActionListener() {
                    public final void a() {
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomKick(s.userId);
                    }
                }));
            }
        }
        if (sub.size() > 0) {
            GameCanvas.var_game_GameHelper10_a.a(sub, 0);
        }
    }

    private int countOtherPlayers() {
        if (this.state == null) return 0;
        int c = 0;
        for (int i = 0; i < 4; ++i) {
            if (this.state.seats[i] != null && this.state.seats[i].userId != this.state.ownerId) {
                ++c;
            }
        }
        return c;
    }

    private void requestLeaveBoard() {
        if (this.state != null && this.state.playing) {
            // Xac nhan roi ban giua van giong BoardScr.doExit()
            GameCanvas.b("Bạn có muốn thoát không? (Rời giữa ván phạt x4 cược)", new IActionListener() {
                public final void a() {
                    GameCanvas.d();
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomLeave();
                }
            });
        } else {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomLeave();
        }
    }

    // ==================== CALLBACKS TU SERVER ====================

    void onRoomList(PhomHandler.RoomEntry[] list) {
        this.rooms = list == null ? new PhomHandler.RoomEntry[0] : list;
        for (int i = 0; i < this.rooms.length - 1; ++i) {
            for (int j = i + 1; j < this.rooms.length; ++j) {
                if (this.rooms[j].level < this.rooms[i].level) {
                    PhomHandler.RoomEntry tmp = this.rooms[i];
                    this.rooms[i] = this.rooms[j];
                    this.rooms[j] = tmp;
                }
            }
        }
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

    void onBoardList(PhomHandler.BoardListPacket bl) {
        this.boardList = bl;
        if (this.boardList != null && this.boardList.boards != null) {
            if (this.boardSel >= this.boardList.boards.length) {
                this.boardSel = Math.max(0, this.boardList.boards.length - 1);
            }
        }
        if (this.view != VIEW_TABLE) {
            this.view = VIEW_BOARDS;
        }
        this.statusToast = "";
        this.updateSoftkeys();
    }

    void onBoardState(PhomHandler.BoardState bs) {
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
        this.syncLocalHand(bs.myHand);
        this.computeLayoutCoords(GameCanvas.var_int_b, GameCanvas.var_int_c);
        this.triggerEventAnimations(bs);
        if (bs.toast != null && bs.toast.length() > 0) {
            this.showToast(bs.toast, 4500L);
        }
        this.updateSoftkeys();
    }

    void onLeftBoard(byte roomId, String reason) {
        this.state = null;
        this.showResultOverlay = false;
        this.localHand = new byte[0];
        this.cardSelected = new boolean[0];
        this.cardPhomColor = new int[0];
        this.cardLifted = false;
        this.ptrCardIdx = -1;
        this.ptrDraggedCard = false;
        this.clearAnimations();
        if (imgCoin == null) {
            try {
                imgCoin = RemoteImageManager.getImage("/coin.png");
            } catch (Throwable ignored) {
            }
        }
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

    private void syncLocalHand(byte[] serverHand) {
        if (serverHand == null || serverHand.length == 0) {
            this.localHand = new byte[0];
            this.cardSelected = new boolean[0];
            this.cardPhomColor = new int[0];
            this.cursorIdx = 0;
            this.cardLifted = false;
            this.ptrCardIdx = -1;
            this.ptrDraggedCard = false;
            return;
        }
        int oldLen = this.localHand.length;
        byte prevLiftedId = (this.cardLifted && this.cursorIdx >= 0 && this.cursorIdx < oldLen)
                ? this.localHand[this.cursorIdx] : (byte)-1;

        byte[] next = new byte[serverHand.length];
        int pos = 0;
        for (int i = 0; i < this.localHand.length; ++i) {
            byte c = this.localHand[i];
            if (containsByte(serverHand, c) && !containsByteRange(next, pos, c)) {
                next[pos++] = c;
            }
        }
        boolean hadOld = oldLen > 0;
        for (int i = 0; i < serverHand.length; ++i) {
            byte c = serverHand[i];
            if (!containsByteRange(next, pos, c)) {
                next[pos++] = c;
            }
        }
        this.localHand = next;
        this.cardSelected = new boolean[next.length];
        this.cardPhomColor = new int[next.length];
        if (!hadOld) {
            this.cardLifted = false;
            this.sortHandSmart();
        } else {
            this.recolorPhomsOnHand();
            if (prevLiftedId >= 0 && next.length == oldLen) {
                boolean found = false;
                for (int i = 0; i < next.length; ++i) {
                    if (next[i] == prevLiftedId) {
                        this.cursorIdx = i;
                        this.cardLifted = true;
                        this.cardSelected[i] = true;
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    this.cardLifted = false;
                }
            } else {
                this.cardLifted = false;
            }
        }
        if (this.cursorIdx >= this.localHand.length) {
            this.cursorIdx = Math.max(0, this.localHand.length - 1);
        }
    }

    private void clearSelection() {
        for (int i = 0; i < this.cardSelected.length; ++i) {
            this.cardSelected[i] = false;
        }
    }

    private void syncSingleSelection() {
        this.clearSelection();
        if (this.cardLifted && this.cursorIdx >= 0 && this.cursorIdx < this.cardSelected.length) {
            this.cardSelected[this.cursorIdx] = true;
        }
    }

    private void moveHandCard(int fromIdx, int toIdx) {
        int n = this.localHand.length;
        if (n <= 1 || fromIdx < 0 || fromIdx >= n || toIdx < 0 || toIdx >= n || fromIdx == toIdx) {
            return;
        }
        byte moved = this.localHand[fromIdx];
        if (fromIdx < toIdx) {
            for (int i = fromIdx; i < toIdx; ++i) {
                this.localHand[i] = this.localHand[i + 1];
            }
        } else {
            for (int i = fromIdx; i > toIdx; --i) {
                this.localHand[i] = this.localHand[i - 1];
            }
        }
        this.localHand[toIdx] = moved;
        this.cursorIdx = toIdx;
        this.syncSingleSelection();
        this.recolorPhomsOnHand();
    }

    private static boolean containsByte(byte[] arr, byte val) {
        if (arr == null) return false;
        for (int i = 0; i < arr.length; ++i) {
            if (arr[i] == val) return true;
        }
        return false;
    }

    private static boolean containsByteRange(byte[] arr, int len, byte val) {
        for (int i = 0; i < len; ++i) {
            if (arr[i] == val) return true;
        }
        return false;
    }

    private void sortHandSmart() {
        int n = this.localHand.length;
        if (n <= 1) {
            this.recolorPhomsOnHand();
            return;
        }
        byte[] work = new byte[n];
        System.arraycopy(this.localHand, 0, work, 0, n);
        for (int i = 0; i < n - 1; ++i) {
            for (int j = i + 1; j < n; ++j) {
                if ((work[i] & 0xFF) > (work[j] & 0xFF)) {
                    byte t = work[i];
                    work[i] = work[j];
                    work[j] = t;
                }
            }
        }
        boolean[] used = new boolean[n];
        byte[] ordered = new byte[n];
        int[] colors = new int[n];
        int outPos = 0;
        int groupIdx = 0;

        for (int v = 0; v < 13; ++v) {
            int[] idxs = new int[4];
            int cnt = 0;
            for (int i = 0; i < n; ++i) {
                if (!used[i] && PhomCardRenderer.getValue(work[i]) == v) {
                    idxs[cnt++] = i;
                }
            }
            if (cnt >= 3) {
                int col = PHOM_COLORS[groupIdx % PHOM_COLORS.length];
                ++groupIdx;
                for (int k = 0; k < cnt; ++k) {
                    used[idxs[k]] = true;
                    ordered[outPos] = work[idxs[k]];
                    colors[outPos] = col;
                    ++outPos;
                }
            }
        }
        for (int s = 0; s < 4; ++s) {
            int[] idxs = new int[13];
            int cnt = 0;
            for (int i = 0; i < n; ++i) {
                if (!used[i] && PhomCardRenderer.getSuit(work[i]) == s) {
                    idxs[cnt++] = i;
                }
            }
            int start = 0;
            while (start < cnt) {
                int end = start;
                while (end + 1 < cnt
                        && PhomCardRenderer.getValue(work[idxs[end + 1]]) == PhomCardRenderer.getValue(work[idxs[end]]) + 1) {
                    ++end;
                }
                if (end - start + 1 >= 3) {
                    int col = PHOM_COLORS[groupIdx % PHOM_COLORS.length];
                    ++groupIdx;
                    for (int k = start; k <= end; ++k) {
                        used[idxs[k]] = true;
                        ordered[outPos] = work[idxs[k]];
                        colors[outPos] = col;
                        ++outPos;
                    }
                }
                start = end + 1;
            }
        }
        for (int i = 0; i < n; ++i) {
            if (!used[i]) {
                ordered[outPos] = work[i];
                colors[outPos] = 0;
                ++outPos;
            }
        }
        this.localHand = ordered;
        this.cardPhomColor = colors;
        this.cardSelected = new boolean[n];
    }

    private void recolorPhomsOnHand() {
        int n = this.localHand.length;
        this.cardPhomColor = new int[n];
        if (n < 3) return;
        int groupIdx = 0;
        int i = 0;
        while (i + 2 < n) {
            int endSame = i;
            while (endSame + 1 < n
                    && PhomCardRenderer.getValue(this.localHand[endSame + 1]) == PhomCardRenderer.getValue(this.localHand[i])) {
                ++endSame;
            }
            if (endSame - i + 1 >= 3) {
                int col = PHOM_COLORS[groupIdx % PHOM_COLORS.length];
                ++groupIdx;
                for (int k = i; k <= endSame; ++k) this.cardPhomColor[k] = col;
                i = endSame + 1;
                continue;
            }
            int endRun = i;
            int suit = PhomCardRenderer.getSuit(this.localHand[i]);
            while (endRun + 1 < n
                    && PhomCardRenderer.getSuit(this.localHand[endRun + 1]) == suit
                    && PhomCardRenderer.getValue(this.localHand[endRun + 1]) == PhomCardRenderer.getValue(this.localHand[endRun]) + 1) {
                ++endRun;
            }
            if (endRun - i + 1 >= 3) {
                int col = PHOM_COLORS[groupIdx % PHOM_COLORS.length];
                ++groupIdx;
                for (int k = i; k <= endRun; ++k) this.cardPhomColor[k] = col;
                i = endRun + 1;
                continue;
            }
            ++i;
        }
    }

    private boolean isOwner() {
        return this.state != null && this.state.mySeat >= 0
                && this.state.seats[this.state.mySeat] != null
                && this.state.seats[this.state.mySeat].userId == this.state.ownerId;
    }

    private boolean isMyReady() {
        return this.state != null && this.state.mySeat >= 0
                && this.state.seats[this.state.mySeat] != null
                && this.state.seats[this.state.mySeat].ready;
    }

    private boolean isMyTurn() {
        return this.state != null && this.state.playing
                && this.state.mySeat >= 0 && this.state.currentTurnSeat == this.state.mySeat;
    }

    private int remainTurnSec() {
        if (this.state == null || !this.state.playing) return 0;
        long elapsed = (System.currentTimeMillis() - this.stateReceivedAt) / 1000L;
        int rem = this.state.turnRemainSec - (int)elapsed;
        return rem < 0 ? 0 : rem;
    }

    private boolean hasMyLoweredPhom() {
        if (this.state == null || this.state.mySeat < 0) return false;
        PhomHandler.SeatInfo me = this.state.seats[this.state.mySeat];
        return me != null && me.loweredPhoms != null && me.loweredPhoms.length > 0;
    }

    public final void c() {
        ++this.animTick;
        this.updateAnimations();
        if (this.b != null) {
            this.b.c();
        }
    }

    private static int line() {
        int h = FontRenderer.e.a();
        return h < 13 ? 13 : h;
    }

    private static String fit(String s, int maxW, FontRenderer font) {
        if (s == null) return "";
        while (s.length() > 0 && font.a(s) > maxW) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    // ==================== VE GIAO DIEN CHUAN AVATAR ====================

    public final void a(Graphics g) {
        PhomCardRenderer.ensureAssets();
        int w = GameCanvas.var_int_b;
        int h = GameCanvas.var_int_c;
        int lh = line();
        if (this.view == VIEW_ROOMS) {
            this.paintRoomListAvatar(g, w, h, lh);
        } else if (this.view == VIEW_BOARDS) {
            this.paintBoardListAvatar(g, w, h, lh);
        } else {
            this.paintPhomBoardAvatar(g, w, h, lh);
        }
        // Thanh softkey day man hinh chuan Avatar (MediumPaint.paintBackground)
        int tabH = 26;
        g.setColor(PhomCardRenderer.COLOR_BOLD);
        g.fillRect(0, h - tabH, w, tabH);
        g.setColor(PhomCardRenderer.COLOR_LIGHT);
        g.fillRect(0, h - tabH, w, 1);
        super.a(g);
    }

    /** RoomListOnScr chuan Avatar: khong co nut thua, dung Menu popup + 3 phim mem. */
    private void paintRoomListAvatar(Graphics g, int w, int h, int lh) {
        PhomCardRenderer.paintAvatarBg(g, w, h);

        int hdrW = Math.min(w - 20, 200);
        int hdrH = 44;
        int hdrY = 5;
        PhomCardRenderer.drawAvatarContainer(g, (w - hdrW) / 2, hdrY, hdrW, hdrH);
        FontRenderer.f.a(g, "Phòng Phỏm", w / 2, hdrY + (hdrH - FontRenderer.f.a()) / 2, 2);

        this.listX = 0;
        this.listY = hdrY + hdrH + 4;
        this.listW = w;
        this.listH = h - 27 - this.listY;
        this.roomScroll = Math.max(0, Math.min(this.roomScroll, this.roomMaxScroll));

        int cx = g.getClipX(), cy = g.getClipY(), cw = g.getClipWidth(), ch = g.getClipHeight();
        g.clipRect(this.listX, this.listY, this.listW, this.listH);

        int y = this.listY - this.roomScroll + 2;
        int rowH = 50;
        int hdrRowH = 28;
        if (this.roomRowType.length == 0) {
            FontRenderer.e.a(g, "Đang tải danh sách phòng...", w / 2, y + 16, 2);
        } else {
            for (int i = 0; i < this.roomRowType.length; ++i) {
                int rIdx = this.roomRowType[i];
                if (rIdx == -1) {
                    int lv = this.roomRowLevel[i];
                    String lvTitle = (lv >= 0 && lv < LEVEL_NAMES.length) ? LEVEL_NAMES[lv] : "Phòng";
                    FontRenderer.f.a(g, lvTitle, 15, y + 4, 0);
                    g.setColor(PhomCardRenderer.COLOR_BOLD);
                    g.fillRect(0, y + hdrRowH - 3, w, 2);
                    y += hdrRowH;
                } else {
                    PhomHandler.RoomEntry r = this.rooms[rIdx];
                    if (i == this.roomSel) {
                        g.setColor(PhomCardRenderer.COLOR_SELECT);
                        g.fillRect(2, y, w - 4, rowH);
                    }
                    PhomCardRenderer.drawDoor(g, 26, y + rowH / 2);

                    String t1 = "Phòng " + ((r.id & 0xFF) + 1);
                    String t2 = "Cược: " + LuckyWheelScreen.money(r.minBet) + " - " + LuckyWheelScreen.money(r.maxBet) + " xu";
                    FontRenderer.f.a(g, fit(t1, w - 82, FontRenderer.f), 54, y + 7, 0);
                    FontRenderer.e.a(g, fit(t2, w - 82, FontRenderer.e), 54, y + 27, 0);

                    PhomCardRenderer.drawRoomStat(g, r.freeLevel, w - 20, y + rowH / 2);
                    y += rowH;
                }
            }
        }
        this.roomMaxScroll = Math.max(0, y + this.roomScroll - this.listY - this.listH);
        g.setClip(cx, cy, cw, ch);
    }

    /** BoardListOnScr chuan Avatar: dung Menu popup + 3 phim mem. */
    private void paintBoardListAvatar(Graphics g, int w, int h, int lh) {
        PhomCardRenderer.paintAvatarBg(g, w, h);

        int hdrW = Math.min(w - 20, 200);
        int hdrH = 44;
        int hdrY = 5;
        String title = (this.boardList != null)
                ? ("Phòng Phỏm " + ((this.boardList.roomId & 0xFF) + 1))
                : "Phòng Phỏm";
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

        PhomHandler.BoardEntry[] arr = (this.boardList != null && this.boardList.boards != null)
                ? this.boardList.boards : new PhomHandler.BoardEntry[0];
        int totalRows = (arr.length + this.gridCols - 1) / this.gridCols;

        for (int i = 0; i < arr.length; ++i) {
            PhomHandler.BoardEntry b = arr[i];
            int row = i / this.gridCols;
            int col = i % this.gridCols;
            int cellX = this.gridStartX + col * this.gridCellW + this.gridCellW / 2;
            int cellY = this.listY - this.boardScroll + row * this.gridCellH + this.gridCellH / 2 + 4;
            if (cellY + 46 < this.listY || cellY - 46 > this.listY + this.listH) {
                continue;
            }

            if (i == this.boardSel && PhomCardRenderer.imgSelectBan != null) {
                g.drawImage(PhomCardRenderer.imgSelectBan, cellX, cellY, 3);
            }
            PhomCardRenderer.drawBan4(g, b.nPlayer, cellX, cellY);

            int badgeX = cellX - this.gridCellW / 4 - 4;
            int badgeY = cellY - 29;
            if (PhomCardRenderer.imgKhungSoBan != null) {
                g.drawImage(PhomCardRenderer.imgKhungSoBan, badgeX, badgeY, 3);
            }
            FontRenderer.e.a(g, String.valueOf((b.boardId & 0xFF) + 1), badgeX, badgeY - lh / 2, 2);

            if (b.betXu > 0L) {
                FontRenderer.e.a(g, fit(compactXu(b.betXu), this.gridCellW - 22, FontRenderer.e), cellX + 8, badgeY - lh / 2, 2);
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

    /** BoardScr / PBoardScr chuan Avatar: sach thoang, khong thanh nut thua, dung 3 phim mem & Menu popup. */
    private void paintPhomBoardAvatar(Graphics g, int w, int h, int lh) {
        PhomCardRenderer.paintAvatarBg(g, w, h);

        if (this.state == null) {
            FontRenderer.f.a(g, "Đang vào bàn Phỏm...", w / 2, h / 2, 2);
            return;
        }

        int playH = h - 27;
        int mySeat = this.state.mySeat >= 0 ? this.state.mySeat : 0;

        int seatTop = -1, seatLeft = -1, seatRight = -1;
        int playerCnt = 0;
        int otherSeat = -1;
        for (int i = 0; i < 4; ++i) {
            if (this.state.seats[i] != null) {
                ++playerCnt;
                if (i != mySeat) otherSeat = i;
            }
        }
        if (playerCnt == 2 && otherSeat >= 0) {
            seatTop = otherSeat;
        } else {
            seatRight = (mySeat + 1) % 4;
            seatTop = (mySeat + 2) % 4;
            seatLeft = (mySeat + 3) % 4;
        }

        if (!this.state.playing) {
            int centerY = playH / 2 - 4;
            if (this.showResultOverlay && this.state.hasLastResult) {
                this.paintAvatarResultPopup(g, w, centerY, lh);
            } else {
                FontRenderer.f.a(g, "P: " + ((this.state.roomId & 0xFF) + 1) + " - B: " + ((this.state.boardId & 0xFF) + 1),
                        w / 2, centerY - 12, 2);
                String betStr = LuckyWheelScreen.money(this.state.betXu) + " xu" + (this.state.hasPass ? " [Khóa]" : "");
                FontRenderer.e.a(g, betStr, w / 2, centerY + 8, 2);
            }

            if (seatTop >= 0) this.paintWaitingPlayer(g, seatTop, w / 2, 54, 2, lh);
            if (seatLeft >= 0) this.paintWaitingPlayer(g, seatLeft, 36, playH / 2 + 6, 2, lh);
            if (seatRight >= 0) this.paintWaitingPlayer(g, seatRight, w - 36, playH / 2 + 6, 0, lh);
            this.paintWaitingPlayer(g, mySeat, w / 2, playH - 34, 0, lh);

            this.deckW = 0;
            this.handCardW = 0;
        } else {
            boolean useFullCards = (w >= 210);
            int hw = w / 2;

            this.handCardW = useFullCards ? PhomCardRenderer.FULL_W : PhomCardRenderer.SMALL_W;
            this.handCardH = useFullCards ? PhomCardRenderer.FULL_H : PhomCardRenderer.SMALL_H;
            int handCenterY = playH - this.handCardH / 2 - 2;
            int handTop = handCenterY - this.handCardH / 2;
            int availMid = handTop - 38;
            boolean spacious = (availMid >= 165);

            int topPhomY = spacious ? 56 : 50;
            int topFiredY = spacious ? 90 : 72;
            int myPhomY = spacious ? (handTop - 20) : (handTop - 18);
            int myFiredY = spacious ? (handTop - 54) : (handTop - 42);
            int sideStartY = playH / 2 - 24;

            // 1. Nhan vat & 2 hang bai RIENG BIET cho tung doi thu: hang phom ha/bai an (d[]) va hang bai danh ra (c[])
            if (seatTop >= 0) {
                this.paintPlayingOpponent(g, seatTop, hw, 24, 2, 2, lh);
                this.paintSeatCardsInGame(g, seatTop, hw, topFiredY, hw, topPhomY, true, false);
            }
            if (seatLeft >= 0) {
                this.paintPlayingOpponent(g, seatLeft, 24, playH / 2 - 48, 0, 2, lh);
                this.paintSeatCardsInGame(g, seatLeft, 50, sideStartY, 20, sideStartY, false, true);
            }
            if (seatRight >= 0) {
                this.paintPlayingOpponent(g, seatRight, w - 24, playH / 2 - 48, 1, 0, lh);
                this.paintSeatCardsInGame(g, seatRight, w - 50, sideStartY, w - 20, sideStartY, false, true);
            }

            // 2. Noc o giua ban + dem nguoc 22s (cham thang vao Noc de Nhan bai!)
            this.deckCx = hw;
            this.deckCy = spacious ? 132 : (38 + availMid / 2);
            if (useFullCards && w >= 360 && availMid >= 210) {
                this.deckW = PhomCardRenderer.FULL_W;
                this.deckH = PhomCardRenderer.FULL_H;
                PhomCardRenderer.paintBackFull(g, this.deckCx, this.deckCy);
            } else {
                this.deckW = PhomCardRenderer.SMALL_W;
                this.deckH = PhomCardRenderer.SMALL_H;
                PhomCardRenderer.paintBackSmall(g, this.deckCx, this.deckCy);
            }
            if (this.isMyTurn() && this.state.turnStage == PhomHandler.STAGE_DRAW_OR_EAT) {
                g.setColor(0xFFEA00);
                g.drawRect(this.deckCx - this.deckW / 2 - 1, this.deckCy - this.deckH / 2 - 1, this.deckW + 2, this.deckH + 2);
            }
            FontRenderer.f.a(g, String.valueOf(this.state.deckCount), this.deckCx, this.deckCy - FontRenderer.f.a() / 2, 2);
            int sec = this.remainTurnSec();
            if (sec > 0) {
                FontRenderer.f.a(g, String.valueOf(sec), this.deckCx, this.deckCy - this.deckH / 2 - FontRenderer.f.a() - 1, 2);
            }

            // 3. Hang bai danh ra (tren) va hang phom da ha (duoi) cua minh + ten/xu khong de nhau
            this.paintSeatCardsInGame(g, mySeat, hw, myFiredY, hw, myPhomY, true, false);
            if (spacious) {
                this.paintPlayingPlayerInfo(g, mySeat, hw, this.deckCy + this.deckH / 2 + 3, 2, lh);
            } else {
                this.paintPlayingPlayerInfo(g, mySeat, 6, this.deckCy - lh / 2, 0, lh);
            }

            // 4. Bai tren tay minh o sat day ban
            int n = this.localHand.length;

            if (n > 0) {
                int maxSpan = w - 12 - this.handCardW;
                int idealStep = useFullCards ? (this.handCardW * 2 / 3) : 18;
                this.handStepX = (n > 1) ? Math.min(idealStep, Math.max(13, maxSpan / (n - 1))) : this.handCardW;
                int totalW = (n - 1) * this.handStepX + this.handCardW;
                this.handBaseX = (w - totalW) / 2 + this.handCardW / 2;
                this.handBaseY = handCenterY;

                for (int i = 0; i < n; ++i) {
                    byte cid = this.localHand[i];
                    if (this.isCardHiddenByFlight(cid)) {
                        continue;
                    }
                    boolean lifted = (i == this.cursorIdx && this.cardLifted)
                            || (i < this.cardSelected.length && this.cardSelected[i]);
                    boolean eaten = containsByte(this.state.myEaten, cid);
                    int pCol = (i < this.cardPhomColor.length) ? this.cardPhomColor[i] : 0;
                    int cx = this.handBaseX + i * this.handStepX;
                    int cy = this.handBaseY - (lifted ? 14 : 0);

                    if (!useFullCards) {
                        PhomCardRenderer.paintSmall(g, cid, cx, cy, false);
                        PhomCardRenderer.paintPhomBadge(g, pCol, eaten, lifted, cx, cy, true, this.animTick);
                    } else {
                        // Luon ve du mat la bai (paintFull) giong client Avatar, khong de trang giua la
                        PhomCardRenderer.paintFull(g, cid, cx, cy);
                        PhomCardRenderer.paintPhomBadge(g, pCol, eaten, lifted, cx, cy, false, this.animTick);
                    }
                }

                // Ve mui ten vang chuan Avatar (up.png) chi vao la dang chon (ve sau cung de khong bi la khac che)
                if (this.cursorIdx >= 0 && this.cursorIdx < n && !this.isCardHiddenByFlight(this.localHand[this.cursorIdx])) {
                    int acx = this.handBaseX + this.cursorIdx * this.handStepX;
                    boolean curLifted = this.cardLifted
                            || (this.cursorIdx < this.cardSelected.length && this.cardSelected[this.cursorIdx]);
                    int acy = this.handBaseY - (curLifted ? 14 : 0);
                    int arrowX = (this.cursorIdx == n - 1 || curLifted)
                            ? acx
                            : (acx - this.handCardW / 2 + Math.max(12, this.handStepX / 2));
                    int arrowTipY = acy - this.handCardH / 2 - 2;
                    PhomCardRenderer.paintSelectArrow(g, arrowX, arrowTipY, this.cardLifted, this.animTick);
                }
            }
        }

        // Ve animation la bai bay, xu vang bay va chu noi +/- xu / AN CHOT / U / CHAY
        this.paintAnimations(g, lh);

        // Chat / Toast thong bao ngan
        long now = System.currentTimeMillis();
        String banner = (this.chatLine.length() > 0 && now < this.chatLineUntil)
                ? this.chatLine
                : ((this.statusToast.length() > 0 && now < this.statusToastUntil) ? this.statusToast : "");
        if (banner.length() > 0) {
            int bw = Math.min(w - 16, FontRenderer.e.a(banner) + 18);
            int bx = (w - bw) / 2;
            int by = 2;
            g.setColor(PhomCardRenderer.COLOR_NORMAL);
            g.fillRect(bx, by, bw, lh + 4);
            g.setColor(PhomCardRenderer.COLOR_LIGHT);
            g.drawRect(bx, by, bw, lh + 4);
            FontRenderer.e.a(g, fit(banner, bw - 8, FontRenderer.e), w / 2, by + 2, 2);
        }
    }

    /** Ve nhan vat MobiArmy2 that (mac full trang bi / cai trang) + owner/ready + ten + xu (khong hop den!). */
    private void paintWaitingPlayer(Graphics g, int seatIdx, int cx, int footY, int dir, int lh) {
        PhomHandler.SeatInfo s = this.state.seats[seatIdx];
        if (s == null) return;

        // 1. Nhan vat MobiArmy2 goc (giong TownMapView / BoardScreen)
        drawSeatCharacter(g, s, cx, footY, dir);

        // 2. Icon CHU (owner.on) / SAN SANG (ready.on) noi ngay tren dau nhan vat (giong BoardScr.paintReady)
        int badgeY = footY - 40;
        if (s.userId == this.state.ownerId) {
            if (PhomCardRenderer.imgOwner != null) {
                g.drawImage(PhomCardRenderer.imgOwner, cx, badgeY, 3);
            }
        } else if (s.ready) {
            if (PhomCardRenderer.imgReady != null) {
                g.drawImage(PhomCardRenderer.imgReady, cx, badgeY, 3);
            }
        }

        // 3. Ten & so xu gon duoi chan nhan vat (chu nho chuan Avatar, khong ve khung hop den!)
        FontRenderer.e.a(g, fit(s.username, 110, FontRenderer.e), cx, footY + 1, 2);
        FontRenderer.c.a(g, fit(LuckyWheelScreen.money(s.xu) + " xu", 110, FontRenderer.c), cx, footY + 13, 2);
    }

    /** Ve nhan vat doi thu khi dang choi van Phom (giong PBoardScr.paintNamePlayers). */
    private void paintPlayingOpponent(Graphics g, int seatIdx, int cx, int footY, int anchor, int dir, int lh) {
        PhomHandler.SeatInfo s = this.state.seats[seatIdx];
        if (s == null) return;
        drawSeatCharacter(g, s, cx, footY, dir);
        int textX = (anchor == 0) ? (cx - 16) : (anchor == 1 ? (cx + 16) : cx);
        this.paintPlayingPlayerInfo(g, seatIdx, textX, footY + 1, anchor, lh);
    }

    private static void drawSeatCharacter(Graphics g, PhomHandler.SeatInfo s, int x, int y, int dir) {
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

    private void paintPlayingPlayerInfo(Graphics g, int seatIdx, int x, int y, int anchor, int lh) {
        PhomHandler.SeatInfo s = this.state.seats[seatIdx];
        if (s == null) return;
        boolean isTurn = (this.state.currentTurnSeat == seatIdx);
        if (!isTurn || (this.animTick % 16) > 4) {
            String info = s.username + " (" + compactXu(s.xu) + ")";
            if (seatIdx != this.state.mySeat) {
                info = info + " [" + s.handCount + "]";
            }
            FontRenderer.e.a(g, fit(info, 150, FontRenderer.e), x, y, anchor);
        }
        if (this.state.firstHaSeat == seatIdx && PhomCardRenderer.imgStar != null) {
            int sx = (anchor == 2) ? (x - 56) : (anchor == 0 ? (x + 2) : (x - 16));
            g.drawImage(PhomCardRenderer.imgStar, sx, y + lh + 2, 0);
        }
    }

    /**
     * Ve tach biet 2 hang bai chuan Avatar (c[] = bai rac danh ra, d[] = bai phom ha / bai da an).
     */
    private void paintSeatCardsInGame(Graphics g, int seatIdx, int firedX, int firedY, int phomX, int phomY,
                                      boolean horizontal, boolean sideVertical) {
        PhomHandler.SeatInfo s = this.state.seats[seatIdx];
        if (s == null) return;
        int firedCnt = s.fired != null ? s.fired.length : 0;
        int phomGroups = s.loweredPhoms != null ? s.loweredPhoms.length : 0;
        int phomTotal = 0;
        for (int p = 0; p < phomGroups; ++p) {
            phomTotal += s.loweredPhoms[p].length;
        }
        // Doi thu da an bai nhung chua ha phom thi hien bai da an o hang d[] giong PBoardScr.R[]
        boolean showEatenOnPhomRow = (seatIdx != this.state.mySeat && phomTotal == 0 && s.eaten != null && s.eaten.length > 0);
        if (firedCnt == 0 && phomTotal == 0 && !showEatenOnPhomRow) return;

        if (horizontal) {
            int step = 16;
            // Hang 1: Bai da danh ra (c[])
            if (firedCnt > 0) {
                int totalW = (firedCnt - 1) * step + PhomCardRenderer.SMALL_W;
                int sx = firedX - totalW / 2 + PhomCardRenderer.SMALL_W / 2;
                for (int i = 0; i < firedCnt; ++i) {
                    byte cid = s.fired[i];
                    boolean isLast = (this.state.lastFiredSeat == seatIdx && this.state.lastFiredCard == cid && i == firedCnt - 1);
                    PhomCardRenderer.paintSmall(g, cid, sx, firedY, false);
                    if (isLast) {
                        PhomCardRenderer.paintPhomBadge(g, 0, false, true, sx, firedY, true, this.animTick);
                    }
                    sx += step;
                }
            }
            // Hang 2: Phom da ha (hoac bai da an cua doi thu) tach rieng hoan toan (d[])
            if (phomTotal > 0) {
                int groupGap = 6;
                int totalW = (phomTotal - 1) * step + PhomCardRenderer.SMALL_W + Math.max(0, phomGroups - 1) * groupGap;
                int sx = phomX - totalW / 2 + PhomCardRenderer.SMALL_W / 2;
                for (int p = 0; p < phomGroups; ++p) {
                    if (p > 0) sx += groupGap;
                    int col = PHOM_COLORS[p % PHOM_COLORS.length];
                    byte[] grp = s.loweredPhoms[p];
                    for (int k = 0; k < grp.length; ++k) {
                        PhomCardRenderer.paintSmall(g, grp[k], sx, phomY, false);
                        PhomCardRenderer.paintPhomBadge(g, col, false, false, sx, phomY, true, this.animTick);
                        sx += step;
                    }
                }
            } else if (showEatenOnPhomRow) {
                int eCnt = s.eaten.length;
                int totalW = (eCnt - 1) * step + PhomCardRenderer.SMALL_W;
                int sx = phomX - totalW / 2 + PhomCardRenderer.SMALL_W / 2;
                for (int i = 0; i < eCnt; ++i) {
                    PhomCardRenderer.paintSmall(g, s.eaten[i], sx, phomY, false);
                    PhomCardRenderer.paintPhomBadge(g, 0, true, false, sx, phomY, true, this.animTick);
                    sx += step;
                }
            }
        } else if (sideVertical) {
            // Cot 1: Bai da danh ra (c[] - gan giua ban)
            if (firedCnt > 0) {
                int sy = firedY;
                for (int i = 0; i < firedCnt; ++i) {
                    byte cid = s.fired[i];
                    boolean isLast = (this.state.lastFiredSeat == seatIdx && this.state.lastFiredCard == cid && i == firedCnt - 1);
                    PhomCardRenderer.paintSmall(g, cid, firedX, sy, true);
                    if (isLast) {
                        PhomCardRenderer.paintPhomBadge(g, 0, false, true, firedX, sy, true, this.animTick);
                    }
                    sy += 16;
                }
            }
            // Cot 2: Phom da ha / bai da an (d[] - sat mep ngoai phia nguoi choi)
            if (phomTotal > 0) {
                int py = phomY;
                for (int p = 0; p < phomGroups; ++p) {
                    if (p > 0) py += 5;
                    int col = PHOM_COLORS[p % PHOM_COLORS.length];
                    byte[] grp = s.loweredPhoms[p];
                    for (int k = 0; k < grp.length; ++k) {
                        PhomCardRenderer.paintSmall(g, grp[k], phomX, py, true);
                        PhomCardRenderer.paintPhomBadge(g, col, false, false, phomX, py, true, this.animTick);
                        py += 14;
                    }
                }
            } else if (showEatenOnPhomRow) {
                int py = phomY;
                for (int i = 0; i < s.eaten.length; ++i) {
                    PhomCardRenderer.paintSmall(g, s.eaten[i], phomX, py, true);
                    PhomCardRenderer.paintPhomBadge(g, 0, true, false, phomX, py, true, this.animTick);
                    py += 16;
                }
            }
        }
    }

    private void paintAvatarResultPopup(Graphics g, int w, int centerY, int lh) {
        int lines = 1;
        for (int i = 0; i < 4; ++i) {
            if (this.state.resultNames[i] != null && this.state.resultNames[i].length() > 0) ++lines;
        }
        int bw = Math.min(w - 20, 260);
        int bh = lines * (lh + 3) + 22;
        int bx = (w - bw) / 2;
        int by = centerY - bh / 2;
        PhomCardRenderer.drawAvatarContainer(g, bx, by, bw, bh);
        int ty = by + 9;
        FontRenderer.e.a(g, fit(this.state.lastBanner, bw - 20, FontRenderer.e), w / 2, ty, 2);
        ty += lh + 4;
        for (int i = 0; i < 4; ++i) {
            String nm = this.state.resultNames[i];
            if (nm == null || nm.length() == 0) continue;
            long delta = this.state.resultMoney[i];
            String mStr = (delta > 0L ? "+" : "") + LuckyWheelScreen.money(delta);
            FontRenderer.e.a(g, fit(nm + ": " + this.state.resultTags[i] + " (" + mStr + ")", bw - 22, FontRenderer.e), w / 2, ty, 2);
            ty += lh + 2;
        }
    }

    private static String compactXu(long v) {
        if (v >= 1000000L && (v % 1000000L) == 0L) {
            return (v / 1000000L) + "M";
        }
        if (v >= 1000L && (v % 1000L) == 0L) {
            return (v / 1000L) + "k";
        }
        return LuckyWheelScreen.money(v);
    }

    // ==================== INPUT ====================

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
            int tapY = GameCanvas.g - this.listY + this.roomScroll - 2;
            int y = 0;
            for (int i = 0; i < this.roomRowType.length; ++i) {
                int rh = (this.roomRowType[i] == -1) ? 28 : 50;
                if (tapY >= y && tapY < y + rh) {
                    if (this.roomRowType[i] != -1) {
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
        if (next >= 0 && next < this.roomRowType.length) {
            this.roomSel = next;
        }
    }

    private void handleBoardsInput() {
        PhomHandler.BoardEntry[] arr = (this.boardList != null && this.boardList.boards != null)
                ? this.boardList.boards : new PhomHandler.BoardEntry[0];
        if (GameCanvas.var_boolean_arr_a[4]) {
            GameCanvas.var_boolean_arr_a[4] = false;
            if (this.boardSel > 0) --this.boardSel;
        }
        if (GameCanvas.var_boolean_arr_a[6]) {
            GameCanvas.var_boolean_arr_a[6] = false;
            if (this.boardSel + 1 < arr.length) ++this.boardSel;
        }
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
        if (GameCanvas.var_boolean_arr_a[5]) {
            GameCanvas.var_boolean_arr_a[5] = false;
            this.enterSelectedBoard();
        }
        if (GameCanvas.var_boolean_c && GameCanvas.a(this.listX, this.listY, this.listW, this.listH)) {
            GameCanvas.var_boolean_c = false;
            int relX = GameCanvas.f - this.gridStartX;
            int relY = GameCanvas.g - this.listY + this.boardScroll - 4;
            int col = relX / this.gridCellW;
            int row = relY / this.gridCellH;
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
        if (this.state == null) {
            this.ptrWasDown = GameCanvas.var_boolean_b;
            return;
        }
        int n = this.localHand.length;
        if (this.state.playing && n > 0) {
            if (GameCanvas.var_boolean_arr_a[4]) {
                GameCanvas.var_boolean_arr_a[4] = false;
                int target = (this.cursorIdx - 1 + n) % n;
                if (this.cardLifted) {
                    this.moveHandCard(this.cursorIdx, target);
                } else {
                    this.cursorIdx = target;
                }
            }
            if (GameCanvas.var_boolean_arr_a[6]) {
                GameCanvas.var_boolean_arr_a[6] = false;
                int target = (this.cursorIdx + 1) % n;
                if (this.cardLifted) {
                    this.moveHandCard(this.cursorIdx, target);
                } else {
                    this.cursorIdx = target;
                }
            }
            if (GameCanvas.var_boolean_arr_a[2]) {
                GameCanvas.var_boolean_arr_a[2] = false;
                this.cardLifted = !this.cardLifted;
                this.syncSingleSelection();
            }
            if (GameCanvas.var_boolean_arr_a[8]) {
                GameCanvas.var_boolean_arr_a[8] = false;
                if (this.cardLifted) {
                    this.cardLifted = false;
                    this.clearSelection();
                }
            }
            if (GameCanvas.var_boolean_arr_a[5]) {
                GameCanvas.var_boolean_arr_a[5] = false;
                this.performCenterInGame();
            }
        }

        // Xu ly chuot / cam ung: bam chon de nhac len, keo ngang de di chuyen sap xep bai ngay lap tuc
        if (this.state.playing && this.handCardW > 0 && n > 0) {
            if (GameCanvas.var_boolean_b && !this.ptrWasDown) {
                this.ptrCardIdx = this.hitTestHandCard(GameCanvas.f, GameCanvas.g);
                this.ptrDownX = GameCanvas.f;
                this.ptrDownY = GameCanvas.g;
                this.ptrDraggedCard = false;
            } else if (GameCanvas.var_boolean_b && this.ptrWasDown && this.ptrCardIdx >= 0) {
                int dx = GameCanvas.f - this.ptrDownX;
                if (!this.ptrDraggedCard && Math.abs(dx) >= 8) {
                    this.ptrDraggedCard = true;
                    this.cursorIdx = Math.max(0, Math.min(n - 1, this.ptrCardIdx));
                    this.cardLifted = true;
                    this.syncSingleSelection();
                }
                if (this.ptrDraggedCard) {
                    int leftEdge = this.handBaseX - this.handCardW / 2;
                    int step = Math.max(1, this.handStepX);
                    int targetIdx = (GameCanvas.f - leftEdge) / step;
                    if (targetIdx < 0) targetIdx = 0;
                    if (targetIdx >= n) targetIdx = n - 1;
                    if (targetIdx != this.cursorIdx) {
                        this.moveHandCard(this.cursorIdx, targetIdx);
                        this.ptrCardIdx = targetIdx;
                    }
                }
            }
        }

        if (GameCanvas.var_boolean_c) {
            if (this.ptrDraggedCard) {
                GameCanvas.var_boolean_c = false;
                this.cardLifted = false;
                this.clearSelection();
                this.ptrDraggedCard = false;
                this.ptrCardIdx = -1;
                this.ptrWasDown = false;
                return;
            }
            int tapped = this.ptrCardIdx;
            this.ptrCardIdx = -1;
            if (tapped < 0 && this.state.playing && this.handCardW > 0 && n > 0) {
                tapped = this.hitTestHandCard(GameCanvas.f, GameCanvas.g);
            }
            if (tapped >= 0 && tapped < n) {
                GameCanvas.var_boolean_c = false;
                long now = System.currentTimeMillis();
                if (this.cardLifted && tapped == this.cursorIdx) {
                    if (tapped == this.lastTapCardIdx && (now - this.lastTapCardAt) <= 420L
                            && this.isMyTurn() && this.state.turnStage == PhomHandler.STAGE_DISCARD) {
                        this.lastTapCardIdx = -1;
                        this.cardLifted = false;
                        this.clearSelection();
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomDiscard(this.localHand[tapped]);
                    } else {
                        this.cardLifted = false;
                        this.clearSelection();
                        this.lastTapCardIdx = -1;
                    }
                } else {
                    this.cursorIdx = tapped;
                    this.cardLifted = true;
                    this.syncSingleSelection();
                    this.lastTapCardIdx = tapped;
                    this.lastTapCardAt = now;
                }
                this.ptrWasDown = false;
                return;
            }
            // Cham vao Noc de Nhan (boc) bai nhanh
            if (this.state.playing && this.deckW > 0
                    && this.isMyTurn() && this.state.turnStage == PhomHandler.STAGE_DRAW_OR_EAT
                    && GameCanvas.a(this.deckCx - this.deckW / 2 - 4, this.deckCy - this.deckH / 2 - 4, this.deckW + 8, this.deckH + 8)) {
                GameCanvas.var_boolean_c = false;
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomDraw();
                this.ptrWasDown = false;
                return;
            }
        }
        this.ptrWasDown = GameCanvas.var_boolean_b;
    }

    private int hitTestHandCard(int px, int py) {
        int n = this.localHand.length;
        for (int i = n - 1; i >= 0; --i) {
            boolean lifted = (i == this.cursorIdx && this.cardLifted)
                    || (i < this.cardSelected.length && this.cardSelected[i]);
            int cx = this.handBaseX + i * this.handStepX;
            int cy = this.handBaseY - (lifted ? 14 : 0);
            int leftX = cx - this.handCardW / 2;
            int hitW = (i == n - 1) ? this.handCardW : this.handStepX;
            if (px >= leftX && px <= leftX + hitW && py >= cy - this.handCardH / 2 - 4 && py <= cy + this.handCardH / 2 + 10) {
                return i;
            }
        }
        return -1;
    }

    // ==================== HANH DONG CHOI PHOM ====================

    private void performCenterInGame() {
        if (this.state == null || !this.state.playing || !this.isMyTurn()) return;
        if (this.state.turnStage == PhomHandler.STAGE_DRAW_OR_EAT) {
            if (this.state.canEatNow) {
                this.doEatCard();
            } else {
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomDraw();
            }
        } else if (this.state.canLowerOrSend && !this.hasMyLoweredPhom()) {
            this.doLowerPhom();
        } else {
            this.doDiscardCard();
        }
    }

    private void performRightInGame() {
        if (this.state == null || !this.state.playing) return;
        if (this.isMyTurn()) {
            if (this.state.turnStage == PhomHandler.STAGE_DRAW_OR_EAT) {
                if (this.state.canEatNow) {
                    ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomDraw();
                } else {
                    this.sortHandSmart();
                    this.showToast("Đã xếp bài!", 1500L);
                }
            } else if (this.state.canLowerOrSend && !this.hasMyLoweredPhom()) {
                this.doDiscardCard();
            } else if (this.hasMyLoweredPhom()) {
                this.doSendCard();
            } else {
                this.sortHandSmart();
                this.showToast("Đã xếp bài!", 1500L);
            }
        } else {
            this.sortHandSmart();
            this.showToast("Đã xếp bài!", 1500L);
        }
    }

    // ==================== ANIMATION CHIA BAI / LA BAI BAY / XU BAY / CHU NOI ====================

    private void clearAnimations() {
        for (int i = 0; i < MAX_FLY_CARDS; ++i) {
            this.fcActive[i] = false;
            this.fcHideCard[i] = -1;
        }
        for (int i = 0; i < MAX_FLY_COINS; ++i) {
            this.fnActive[i] = false;
        }
        for (int i = 0; i < MAX_FLY_TEXTS; ++i) {
            this.ftActive[i] = false;
        }
    }

    private void computeLayoutCoords(int w, int h) {
        if (this.state == null) return;
        int playH = h - 27;
        int hw = w / 2;
        int mySeat = this.state.mySeat >= 0 ? this.state.mySeat : 0;
        boolean useFull = (w >= 210);
        int hcW = useFull ? PhomCardRenderer.FULL_W : PhomCardRenderer.SMALL_W;
        int hcH = useFull ? PhomCardRenderer.FULL_H : PhomCardRenderer.SMALL_H;
        this.deckCx = hw;
        this.deckCy = playH / 2 - 14;

        int playerCnt = 0;
        int otherSeat = -1;
        for (int i = 0; i < 4; ++i) {
            if (this.state.seats[i] != null) {
                ++playerCnt;
                if (i != mySeat) otherSeat = i;
            }
        }
        int seatTop = -1, seatLeft = -1, seatRight = -1;
        if (playerCnt == 2 && otherSeat >= 0) {
            seatTop = otherSeat;
        } else {
            seatRight = (mySeat + 1) % 4;
            seatTop = (mySeat + 2) % 4;
            seatLeft = (mySeat + 3) % 4;
        }

        int handCenterY = playH - hcH / 2 - 2;
        int handTop = handCenterY - hcH / 2;
        int availMid = handTop - 38;
        boolean spacious = (availMid >= 165);
        this.deckCy = spacious ? 132 : (38 + availMid / 2);

        int topPhomY = spacious ? 56 : 50;
        int topFiredY = spacious ? 90 : 72;
        int myPhomY = spacious ? (handTop - 20) : (handTop - 18);
        int myFiredY = spacious ? (handTop - 54) : (handTop - 42);
        int sideStartY = playH / 2 - 24;

        this.cachedSeatX[mySeat] = hw;
        this.cachedSeatY[mySeat] = handCenterY;
        this.cachedDiscardX[mySeat] = hw;
        this.cachedDiscardY[mySeat] = myFiredY;
        this.cachedPhomX[mySeat] = hw;
        this.cachedPhomY[mySeat] = myPhomY;

        if (seatTop >= 0) {
            this.cachedSeatX[seatTop] = hw;
            this.cachedSeatY[seatTop] = 24;
            this.cachedDiscardX[seatTop] = hw;
            this.cachedDiscardY[seatTop] = topFiredY;
            this.cachedPhomX[seatTop] = hw;
            this.cachedPhomY[seatTop] = topPhomY;
        }
        if (seatLeft >= 0) {
            this.cachedSeatX[seatLeft] = 24;
            this.cachedSeatY[seatLeft] = playH / 2 - 48;
            this.cachedDiscardX[seatLeft] = 50;
            this.cachedDiscardY[seatLeft] = sideStartY;
            this.cachedPhomX[seatLeft] = 20;
            this.cachedPhomY[seatLeft] = sideStartY;
        }
        if (seatRight >= 0) {
            this.cachedSeatX[seatRight] = w - 24;
            this.cachedSeatY[seatRight] = playH / 2 - 48;
            this.cachedDiscardX[seatRight] = w - 50;
            this.cachedDiscardY[seatRight] = sideStartY;
            this.cachedPhomX[seatRight] = w - 20;
            this.cachedPhomY[seatRight] = sideStartY;
        }

        // Tinh san vi tri tung la tren tay minh de bay chinh xac vao dung o
        int n = this.localHand.length;
        if (n > 0) {
            int maxSpan = w - 12 - hcW;
            int idealStep = useFull ? (hcW * 2 / 3) : 18;
            this.handStepX = (n > 1) ? Math.min(idealStep, Math.max(13, maxSpan / (n - 1))) : hcW;
            int totalW = (n - 1) * this.handStepX + hcW;
            this.handBaseX = (w - totalW) / 2 + hcW / 2;
            this.handBaseY = handCenterY;
            this.handCardW = hcW;
            this.handCardH = hcH;
        }
    }

    private int findHandSlotX(byte cardId) {
        for (int i = 0; i < this.localHand.length; ++i) {
            if (this.localHand[i] == cardId) {
                return this.handBaseX + i * this.handStepX;
            }
        }
        return GameCanvas.var_int_b / 2;
    }

    private void triggerEventAnimations(PhomHandler.BoardState bs) {
        if (bs == null || bs.eventType == PhomHandler.EVENT_NONE) {
            return;
        }
        int ev = bs.eventType;
        int actor = bs.eventActorSeat;
        int victim = bs.eventVictimSeat;
        int mySeat = bs.mySeat;
        boolean useFull = (GameCanvas.var_int_b >= 210);

        if (ev == PhomHandler.EVENT_DEAL) {
            this.clearAnimations();
            // Chia tung la tu Noc bay muot ve tay minh (stagger 2 tick moi la giong Avatar)
            for (int i = 0; i < this.localHand.length; ++i) {
                byte cid = this.localHand[i];
                int tx = this.handBaseX + i * this.handStepX;
                int ty = this.handBaseY;
                this.spawnFlyCard(cid, !useFull, i * 2, this.deckCx, this.deckCy, tx, ty, cid);
            }
            // Chia mat up ve cac doi thu
            int oppDelay = 1;
            for (int s = 0; s < 4; ++s) {
                if (s != mySeat && bs.seats[s] != null) {
                    this.spawnFlyCard((byte)-1, true, oppDelay, this.deckCx, this.deckCy, this.cachedSeatX[s], this.cachedSeatY[s], (byte)-1);
                    this.spawnFlyCard((byte)-1, true, oppDelay + 4, this.deckCx, this.deckCy, this.cachedSeatX[s], this.cachedSeatY[s], (byte)-1);
                    oppDelay += 2;
                }
            }
            this.spawnFlyText("Chia bài", this.deckCx, this.deckCy - 20, FT_BORDER, 0, 26);
        } else if (ev == PhomHandler.EVENT_DRAW) {
            if (actor == mySeat && bs.eventCard >= 0) {
                int tx = this.findHandSlotX(bs.eventCard);
                this.spawnFlyCard(bs.eventCard, !useFull, 0, this.deckCx, this.deckCy, tx, this.handBaseY, bs.eventCard);
            } else if (actor >= 0 && actor < 4) {
                this.spawnFlyCard((byte)-1, true, 0, this.deckCx, this.deckCy, this.cachedSeatX[actor], this.cachedSeatY[actor], (byte)-1);
            }
        } else if (ev == PhomHandler.EVENT_DISCARD) {
            if (actor >= 0 && actor < 4 && bs.eventCard >= 0) {
                int sx = this.cachedSeatX[actor];
                int sy = this.cachedSeatY[actor];
                int tx = this.cachedDiscardX[actor];
                int ty = this.cachedDiscardY[actor];
                this.spawnFlyCard(bs.eventCard, true, 0, sx, sy, tx, ty, (byte)-1);
            }
        } else if (ev == PhomHandler.EVENT_EAT || ev == PhomHandler.EVENT_EAT_CHOT) {
            boolean isChot = (ev == PhomHandler.EVENT_EAT_CHOT);
            if (actor >= 0 && actor < 4 && victim >= 0 && victim < 4) {
                // La bai an bay tu bai rac nguoi bi an ve tay nguoi an
                int sx = this.cachedDiscardX[victim];
                int sy = this.cachedDiscardY[victim];
                int tx = (actor == mySeat && bs.eventCard >= 0) ? this.findHandSlotX(bs.eventCard) : this.cachedSeatX[actor];
                int ty = (actor == mySeat) ? this.handBaseY : this.cachedSeatY[actor];
                byte hideId = (actor == mySeat) ? bs.eventCard : (byte)-1;
                this.spawnFlyCard(bs.eventCard, actor != mySeat || !useFull, 0, sx, sy, tx, ty, hideId);

                // Chi bay 1 lan so xu vang tu nguoi bi an -> nguoi an (khong icon $), chu an font nho Avatar!
                if (bs.eventXu > 0L) {
                    this.spawnTravelingMoney("+" + bs.eventXu,
                            this.cachedSeatX[victim], this.cachedSeatY[victim] - 10,
                            this.cachedSeatX[actor], this.cachedSeatY[actor] - 16, 0, 22, 42);
                    this.spawnFlyText("-" + bs.eventXu,
                            this.cachedSeatX[victim], this.cachedSeatY[victim] - 12, FT_NUMBER, 0, 36);
                }
                String tag = (bs.eventTag != null && bs.eventTag.length() > 0) ? bs.eventTag : (isChot ? "Ăn chốt" : "Ăn bài");
                this.spawnFlyText(tag, this.cachedSeatX[actor], this.cachedSeatY[actor] - 32, FT_BORDER, 0, isChot ? 44 : 36);
            }
        } else if (ev == PhomHandler.EVENT_LOWER) {
            if (actor >= 0 && actor < 4) {
                this.spawnFlyText("Hạ phỏm", this.cachedSeatX[actor], this.cachedSeatY[actor] - 18, FT_BORDER, 0, 34);
            }
        } else if (ev == PhomHandler.EVENT_SEND) {
            if (actor >= 0 && actor < 4 && victim >= 0 && victim < 4 && bs.eventCard >= 0) {
                this.spawnFlyCard(bs.eventCard, true, 0,
                        this.cachedSeatX[actor], this.cachedSeatY[actor],
                        this.cachedPhomX[victim], this.cachedPhomY[victim], (byte)-1);
                this.spawnFlyText("Gửi bài", this.cachedSeatX[actor], this.cachedSeatY[actor] - 18, FT_BORDER, 0, 32);
            }
        } else if (ev == PhomHandler.EVENT_FINISH && bs.hasLastResult) {
            int winSeat = actor;
            if (winSeat < 0) {
                for (int i = 0; i < 4; ++i) {
                    if (bs.resultMoney[i] > 0L) {
                        winSeat = i;
                        break;
                    }
                }
            }
            int dly = 0;
            boolean hasLoser = false;
            for (int i = 0; i < 4; ++i) {
                if (bs.resultMoney[i] < 0L) { hasLoser = true; break; }
            }
            for (int i = 0; i < 4; ++i) {
                long delta = bs.resultMoney[i];
                if (delta < 0L) {
                    // Chi bay 1 lan so xu vang tu nguoi thua -> nguoi thang (khong icon $, khong lap 2 lan!)
                    if (winSeat >= 0 && winSeat < 4) {
                        this.spawnTravelingMoney("+" + (-delta),
                                this.cachedSeatX[i], this.cachedSeatY[i] - 10,
                                this.cachedSeatX[winSeat], this.cachedSeatY[winSeat] - 16, dly, 22, 44);
                        dly += 5;
                    }
                    this.spawnFlyText("-" + (-delta), this.cachedSeatX[i], this.cachedSeatY[i] - 12, FT_NUMBER, 0, 40);
                    String loseLbl = (bs.resultScores[i] == -2) ? "Cháy" : "Thua";
                    this.spawnFlyText(loseLbl, this.cachedSeatX[i], this.cachedSeatY[i] - 28, FT_BORDER, 0, 42);
                } else if (delta > 0L) {
                    if (!hasLoser) {
                        this.spawnFlyText("+" + delta, this.cachedSeatX[i], this.cachedSeatY[i] - 16, FT_NUMBER, 0, 44);
                    }
                    String winLbl = (bs.eventTag != null && bs.eventTag.length() > 0) ? bs.eventTag : "Thắng";
                    this.spawnFlyText(winLbl, this.cachedSeatX[i], this.cachedSeatY[i] - 32, FT_BORDER, 0, 44);
                }
            }
        }
    }

    private void spawnFlyCard(byte cardId, boolean small, int delay, int sx, int sy, int tx, int ty, byte hideHandCard) {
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
                this.fcHideCard[i] = hideHandCard;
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

    /** So tien vang (f_number.png) bay vong cung tu nguoi thua -> nguoi thang. */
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

    private boolean isCardHiddenByFlight(byte cardId) {
        for (int i = 0; i < MAX_FLY_CARDS; ++i) {
            if (this.fcActive[i] && this.fcHideCard[i] == cardId) {
                return true;
            }
        }
        return false;
    }

    private void updateAnimations() {
        // 1. Cap nhat la bai bay (easing giong Card.translate() cua Avatar)
        for (int i = 0; i < MAX_FLY_CARDS; ++i) {
            if (!this.fcActive[i]) continue;
            if (this.fcDelay[i] > 0) {
                --this.fcDelay[i];
                continue;
            }
            int dx = this.fcToX[i] - this.fcX[i];
            int dy = this.fcToY[i] - this.fcY[i];
            if (Math.abs(dx) <= 3 && Math.abs(dy) <= 3) {
                this.fcActive[i] = false;
                this.fcHideCard[i] = -1;
            } else {
                this.fcX[i] += (dx != 0) ? (dx / 2 == 0 ? (dx > 0 ? 1 : -1) : dx / 2) : 0;
                this.fcY[i] += (dy != 0) ? (dy / 2 == 0 ? (dy > 0 ? 1 : -1) : dy / 2) : 0;
            }
        }
        // 2. Cap nhat dong xu vang bay vong cung tu nguoi thua -> nguoi thang
        for (int i = 0; i < MAX_FLY_COINS; ++i) {
            if (!this.fnActive[i]) continue;
            if (this.fnDelay[i] > 0) {
                --this.fnDelay[i];
                continue;
            }
            ++this.fnStep[i];
            if (this.fnStep[i] >= this.fnDur[i]) {
                this.fnActive[i] = false;
            }
        }
        // 3. Cap nhat chu/tien bay (ho tro bay vong cung tu nguoi nay -> nguoi kia giong Avatar!)
        for (int i = 0; i < MAX_FLY_TEXTS; ++i) {
            if (!this.ftActive[i]) continue;
            if (this.ftDelay[i] > 0) {
                --this.ftDelay[i];
                continue;
            }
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

    private void paintAnimations(Graphics g, int lh) {
        // 1. La bai dang bay
        for (int i = 0; i < MAX_FLY_CARDS; ++i) {
            if (!this.fcActive[i] || this.fcDelay[i] > 0) continue;
            byte cid = this.fcCardId[i];
            if (cid < 0) {
                if (this.fcSmall[i]) {
                    PhomCardRenderer.paintBackSmall(g, this.fcX[i], this.fcY[i]);
                } else {
                    PhomCardRenderer.paintBackFull(g, this.fcX[i], this.fcY[i]);
                }
            } else if (this.fcSmall[i]) {
                PhomCardRenderer.paintSmall(g, cid, this.fcX[i], this.fcY[i], false);
            } else {
                PhomCardRenderer.paintFull(g, cid, this.fcX[i], this.fcY[i]);
            }
        }

        // 2. Dong xu vang bay vong cung
        for (int i = 0; i < MAX_FLY_COINS; ++i) {
            if (!this.fnActive[i] || this.fnDelay[i] > 0) continue;
            int step = this.fnStep[i];
            int dur = Math.max(1, this.fnDur[i]);
            int cx = this.fnStartX[i] + (this.fnToX[i] - this.fnStartX[i]) * step / dur;
            int cy = this.fnStartY[i] + (this.fnToY[i] - this.fnStartY[i]) * step / dur;
            // Cong parabol: 4 * t * (1 - t) * 26
            int arc = (4 * step * (dur - step) * 26) / (dur * dur);
            cy -= arc;
            if (imgCoin != null) {
                g.drawImage(imgCoin, cx, cy, 3);
            } else {
                g.setColor(0xD97706);
                g.fillRect(cx - 5, cy - 5, 10, 10);
                g.setColor(0xFDE047);
                g.fillRect(cx - 4, cy - 4, 8, 8);
                g.setColor(0x92400E);
                g.drawRect(cx - 5, cy - 5, 10, 10);
            }
        }

        // 3. Chu / tien bay goc chuan Avatar (khong ve hop nen!)
        for (int i = 0; i < MAX_FLY_TEXTS; ++i) {
            if (!this.ftActive[i] || this.ftDelay[i] > 0 || this.ftText[i] == null) continue;
            int fx = this.ftX[i];
            if (fx < 36) fx = 36;
            if (fx > GameCanvas.var_int_b - 36) fx = GameCanvas.var_int_b - 36;
            int fy = this.ftY[i];
            if (this.ftStyle[i] == FT_NUMBER) {
                PhomCardRenderer.drawAvatarNumber(g, this.ftText[i], fx, fy);
            } else if (this.ftStyle[i] == FT_BIG) {
                PhomCardRenderer.drawAvatarBig(g, this.ftText[i], fx, fy);
            } else {
                PhomCardRenderer.drawAvatarBorder(g, this.ftText[i], fx, fy);
            }
        }
    }

    private void doEatCard() {
        byte[] selCards = this.getSelectedCards();
        this.cardLifted = false;
        this.clearSelection();
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomEat(selCards.length >= 2 ? selCards : new byte[0]);
    }

    private void doDiscardCard() {
        byte[] selCards = this.getSelectedCards();
        byte cardToFire = -1;
        if (selCards.length == 1) {
            cardToFire = selCards[0];
        } else if (selCards.length == 0 && this.cursorIdx >= 0 && this.cursorIdx < this.localHand.length) {
            cardToFire = this.localHand[this.cursorIdx];
        } else {
            this.showToast("Chỉ chọn 1 lá bài để đánh!", 2500L);
            return;
        }
        this.cardLifted = false;
        this.clearSelection();
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomDiscard(cardToFire);
    }

    private void doLowerPhom() {
        byte[] selCards = this.getSelectedCards();
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomLower(selCards.length >= 3 ? selCards : new byte[0]);
    }

    private void doSendCard() {
        byte[] selCards = this.getSelectedCards();
        byte cardToSend = (selCards.length == 1) ? selCards[0]
                : (this.cursorIdx >= 0 && this.cursorIdx < this.localHand.length ? this.localHand[this.cursorIdx] : -1);
        if (cardToSend < 0) {
            this.showToast("Chọn 1 lá bài để gửi!", 2500L);
            return;
        }
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomSendCard(cardToSend, (byte)-1, (byte)-1);
    }

    private void enterSelectedRoom() {
        if (this.roomSel < 0 || this.roomSel >= this.roomRowType.length) return;
        int rIdx = this.roomRowType[this.roomSel];
        if (rIdx < 0 || rIdx >= this.rooms.length) return;
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomBoardList(this.rooms[rIdx].id);
    }

    private void enterSelectedBoard() {
        if (this.boardList == null || this.boardList.boards == null) return;
        if (this.boardSel < 0 || this.boardSel >= this.boardList.boards.length) return;
        PhomHandler.BoardEntry b = this.boardList.boards[this.boardSel];
        if (b.hasPass) {
            this.pendingPassRoomId = this.boardList.roomId;
            this.pendingPassBoardId = b.boardId;
            this.openInput(INPUT_JOIN_PASS, "Nhập mật khẩu bàn " + ((b.boardId & 0xFF) + 1) + ":", 16);
        } else {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomJoinBoard(this.boardList.roomId, b.boardId, "");
        }
    }

    private byte[] getSelectedCards() {
        int cnt = 0;
        for (int i = 0; i < this.cardSelected.length && i < this.localHand.length; ++i) {
            if (this.cardSelected[i]) ++cnt;
        }
        byte[] out = new byte[cnt];
        int p = 0;
        for (int i = 0; i < this.cardSelected.length && i < this.localHand.length; ++i) {
            if (this.cardSelected[i]) out[p++] = this.localHand[i];
        }
        return out;
    }

    private void openInput(int mode, String title, int maxLen) {
        this.inputMode = mode;
        GameCanvas.var_game_InputScreen_a.a(title, new InputOk(), new InputCancel(), maxLen);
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
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomJoinBoard(this.pendingPassRoomId, this.pendingPassBoardId, text);
        } else if (mode == INPUT_SET_BET) {
            try {
                long bet = LuckyWheelScreen.parse(text);
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomSetMoney(bet);
            } catch (Exception e) {
                GameCanvas.void_a("Số xu cược không hợp lệ.");
            }
        } else if (mode == INPUT_SET_PASS) {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomSetPassword(text);
        } else if (mode == INPUT_CHAT && text.length() > 0) {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomChat(text);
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
        }
    }

    // ==================== TIEM MENU CHINH NGAY DUOI TAI XIU ====================

    static void injectMenuItems() {
        MenuScreen.var_java_lang_String_arr_a = insertAfterTaiXiu(MenuScreen.var_java_lang_String_arr_a);
        String[][] subs = MenuScreen.var_java_lang_String_arr_arr_a;
        if (subs == null || subs.length == 0) {
            return;
        }
        subs[0] = insertAfterTaiXiu(subs[0]);
    }

    private static String[] insertAfterTaiXiu(String[] labels) {
        if (labels == null || menuIndex(labels) >= 0) {
            return labels;
        }
        int at = TaiXiuScreen.menuIndex(labels);
        if (at < 0) {
            at = LuckyWheelScreen.menuIndex(labels);
        }
        if (at < 0) {
            return labels;
        }
        String[] out = new String[labels.length + 1];
        System.arraycopy(labels, 0, out, 0, at + 1);
        out[at + 1] = TITLE;
        System.arraycopy(labels, at + 1, out, at + 2, labels.length - at - 1);
        return out;
    }

    public static int menuIndex(String[] labels) {
        if (labels == null) return -1;
        for (int i = 0; i < labels.length; ++i) {
            if (labels[i] != null && TITLE.equalsIgnoreCase(labels[i])) {
                return i;
            }
        }
        return -1;
    }

    public static boolean isMenuIndex(String[] labels, int selected) {
        return selected >= 0 && selected == menuIndex(labels);
    }

    private final class CmdMenu implements IActionListener {
        public final void a() {
            PhomScreen.this.openAvatarMenu();
        }
    }

    private final class CmdCenter implements IActionListener {
        public final void a() {
            if (PhomScreen.this.view == VIEW_ROOMS) {
                PhomScreen.this.enterSelectedRoom();
            } else if (PhomScreen.this.view == VIEW_BOARDS) {
                PhomScreen.this.enterSelectedBoard();
            } else if (PhomScreen.this.state != null) {
                if (!PhomScreen.this.state.playing) {
                    if (PhomScreen.this.showResultOverlay && PhomScreen.this.state.hasLastResult) {
                        PhomScreen.this.showResultOverlay = false;
                        PhomScreen.this.updateSoftkeys();
                    } else if (PhomScreen.this.isOwner()) {
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomStart();
                    } else {
                        ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomReady(!PhomScreen.this.isMyReady());
                    }
                } else {
                    PhomScreen.this.performCenterInGame();
                }
            }
        }
    }

    private final class CmdRight implements IActionListener {
        public final void a() {
            if (PhomScreen.this.view == VIEW_ROOMS) {
                if (PhomScreen.this.b != null) {
                    PhomScreen.this.b.b_();
                }
            } else if (PhomScreen.this.view == VIEW_BOARDS) {
                PhomScreen.this.view = VIEW_ROOMS;
                PhomScreen.this.updateSoftkeys();
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendPhomRoomList();
            } else if (PhomScreen.this.state != null) {
                if (!PhomScreen.this.state.playing) {
                    PhomScreen.this.requestLeaveBoard();
                } else {
                    PhomScreen.this.performRightInGame();
                }
            }
        }
    }

    private final class InputOk implements IActionListener {
        public final void a() {
            PhomScreen.this.acceptInput();
        }
    }

    private final class InputCancel implements IActionListener {
        public final void a() {
            PhomScreen.this.inputMode = INPUT_NONE;
            GameCanvas.d();
        }
    }
}
