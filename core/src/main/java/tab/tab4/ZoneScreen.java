package tab.tab4;

import java.sql.Timestamp;
import java.util.Vector;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

public final class ZoneScreen extends BoardScreen {

    public static ZoneScreen instance;
    private static Image imgBauCua;
    private static Image imgODat;
    private static Image imgLine;
    private static Image imgChip;

    private boolean isDiceFinished;
    private final int[] diceCountPerAnimal = new int[6];
    private final int[] diceResults = new int[3];
    private int timeRemaining = 600;
    private final int[][] playerBets = new int[8][6];
    private final int[] myBets = new int[6];
    private final long[] playerMoney = new long[8];
    private boolean isBettingPhase = false;
    private boolean isTransferPhase = false;
    private int winLoseResult = -1;
    public final String[] animalNames = new String[]{"Nai", "Bầu", "Gà", "Cá", "Cua", "Tôm"};

    public int transferSource = -1;
    private int transferDest = -1;
    private boolean isSelectingSource = true;
    public int selectedSlot = 0;
    private int turnPlayerIdx = -1;
    private boolean isRoundActive = false;
    private int countdownBet = 0;
    private int countdownTransfer = 0;
    private long lastStateChangeTime = 0L;
    private boolean isBetPeriod = false;
    private boolean isTransferPeriod = false;
    public int readyStatus = 0;
    private long diceFinishTime = 0L;
    private boolean hasDiceFinished = false;
    private boolean payoutsApplied = false;
    /** Server BauCuaGame quay 3.5s + hien thi payout 4s = 7.5s truoc khi ve WAITING. */
    private static final int REVEAL_DELAY_MS = 3500;
    private static final int RESET_DELAY = 7500;
    private long roundStartTime = 0L;
    private GameCommand menuCommand;
    private GameCommand startCommand;
    private GameCommand readyCommand;
    private GameCommand betCommand;
    private GameCommand transferCommand;
    private GameCommand passCommand;
    public static Vector historyVector = new Vector();

    // ---- Bo cuc bang bau cua ----
    private static final int SLOT_W = 40;
    private static final int SLOT_GAP = 6;
    private static final int DICE_H = 54;

    /** Mep tren vung choi: dam bao nam duoi tai tho / Dynamic Island tren iOS (toi thieu 50px). */
    public static int contentTopY() {
        int inset = GameCanvas.var_int_safeTop;
        if (inset < 50) {
            inset = 50;
        }
        return inset;
    }

    /** Hang 3 xuc xac nam tren cung. */
    public static int diceTopY() {
        return contentTopY();
    }

    private static int slotStartX() {
        return GameCanvas.var_int_b / 2 - (3 * SLOT_W + 2 * SLOT_GAP) / 2;
    }

    private static int statusTextY() {
        return diceTopY() + DICE_H + 4;
    }

    private static int slotRow1Y() {
        return statusTextY() + 26;
    }

    private static int slotRow2Y() {
        return slotRow1Y() + SLOT_W + 6;
    }

    static {
        try {
            imgBauCua = RemoteImageManager.getImage("/baucua.png");
            imgODat = RemoteImageManager.getImage("/odat.png");
            imgLine = RemoteImageManager.getImage("/map/line.png");
            imgChip = RemoteImageManager.getImage("/chip.png");
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    public ZoneScreen() {
        super();
        instance = this;
        resetState();
        updateCommands();
    }

    @Override
    public int getMasterId() {
        return this.var_int_llI1lI1Il;
    }

    @Override
    public void void_a(int n) {
        super.void_a(n);
        this.updateCommands();
    }

    @Override
    public void b_() {
        super.b_();
        this.updateCommands();
    }

    @Override
    public void c() {
        super.c();
        this.updateCommands();
        if (this.isBettingPhase || this.isTransferPhase || this.isBetPeriod || this.isTransferPeriod || this.hasDiceFinished) {
            this.updateTimer();
        }
    }

    @Override
    public void c(int n) {
        super.c(n);
        // Xoa cuoc cua nguoi choi vua roi phong
        for (int i = 0; i < 8; ++i) {
            PlayerAccountInfo p = getPlayerAt(i);
            if (p == null || p.var_int_a == -1 || p.var_int_a == n) {
                for (int a = 0; a < 6; ++a) {
                    this.playerBets[i][a] = 0;
                }
            }
        }
    }

    @Override
    public void d(int n) {
        super.d(n);
        this.readyStatus = 0;
        this.updateCommands();
    }

    public boolean isRoundInProgress() {
        return this.isBettingPhase || this.isBetPeriod || this.isTransferPhase || this.isTransferPeriod || this.isDiceFinished || this.hasDiceFinished;
    }

    public void resetState() {
        this.isDiceFinished = false;
        this.isBettingPhase = false;
        this.isTransferPhase = false;
        this.winLoseResult = -1;
        this.transferSource = -1;
        this.transferDest = -1;
        this.isSelectingSource = true;
        this.selectedSlot = 0;
        this.turnPlayerIdx = -1;
        this.isRoundActive = false;
        this.countdownBet = 0;
        this.countdownTransfer = 0;
        this.isBetPeriod = false;
        this.isTransferPeriod = false;
        this.hasDiceFinished = false;
        this.payoutsApplied = false;
        this.diceFinishTime = 0L;
        this.roundStartTime = 0L;
        for (int i = 0; i < 6; ++i) {
            this.diceCountPerAnimal[i] = 0;
            this.myBets[i] = 0;
        }
        for (int i = 0; i < 3; ++i) {
            this.diceResults[i] = 0;
        }
        for (int i = 0; i < 8; ++i) {
            this.playerMoney[i] = 0L;
            for (int j = 0; j < 6; ++j) {
                this.playerBets[i][j] = 0;
            }
        }
    }

    public void setTime(int n) {
        this.timeRemaining = n * 60;
    }

    public void setState(byte state, byte turnPlayer) {
        this.lastStateChangeTime = System.currentTimeMillis();
        // Dong dialog "Xin cho..." khi vong moi bat dau
        GameCanvas.var_game_GameHelper21_a = null;
        int initSec = this.timeRemaining > 0 ? this.timeRemaining / 60 : 15;
        if (state == 1) {
            // Giai doan dat cuoc (15s tren server)
            this.roundStartTime = this.lastStateChangeTime;
            this.isDiceFinished = false;
            this.hasDiceFinished = false;
            this.payoutsApplied = false;
            this.isBettingPhase = true;
            this.isTransferPhase = false;
            this.isBetPeriod = true;
            this.countdownBet = initSec;
            this.isTransferPeriod = false;
            this.turnPlayerIdx = -1;
            this.transferSource = -1;
            this.transferDest = -1;
            this.isSelectingSource = true;
            for (int i = 0; i < 6; ++i) {
                this.diceCountPerAnimal[i] = 0;
                this.myBets[i] = 0;
            }
            for (int i = 0; i < 3; ++i) {
                this.diceResults[i] = 0;
            }
            for (int i = 0; i < 8; ++i) {
                this.playerMoney[i] = 0L;
                for (int j = 0; j < 6; ++j) {
                    this.playerBets[i][j] = 0;
                }
            }
            updateCommands();
        } else {
            // Giai doan ta cuoc (10s moi luot tren server)
            this.isDiceFinished = false;
            this.hasDiceFinished = false;
            this.isBettingPhase = false;
            this.isTransferPhase = true;
            this.isBetPeriod = false;
            this.countdownTransfer = initSec;
            this.isTransferPeriod = true;
            this.turnPlayerIdx = turnPlayer;
            this.transferSource = -1;
            this.transferDest = -1;
            this.isSelectingSource = true;
            for (int i = 0; i < 6; ++i) {
                this.diceCountPerAnimal[i] = 0;
            }
            for (int i = 0; i < 3; ++i) {
                this.diceResults[i] = 0;
            }
            updateCommands();
        }
    }

    private void tallyDiceResults() {
        for (int i = 0; i < 6; ++i) {
            this.diceCountPerAnimal[i] = 0;
        }
        for (int i = 0; i < 3; ++i) {
            int d = this.diceResults[i];
            if (d >= 0 && d < 6) {
                this.diceCountPerAnimal[d]++;
            }
        }
    }

    public void setDiceResult(int d1, int d2, int d3) {
        this.diceResults[0] = d1;
        this.diceResults[1] = d2;
        this.diceResults[2] = d3;
        this.isDiceFinished = true;
        this.isBettingPhase = false;
        this.isTransferPhase = false;
        this.isBetPeriod = false;
        this.isTransferPeriod = false;
        this.transferSource = -1;
        this.transferDest = -1;
        this.isSelectingSource = true;
        this.payoutsApplied = false;
        this.tallyDiceResults();
        this.diceFinishTime = System.currentTimeMillis();
        this.hasDiceFinished = true;
        this.updateCommands();
    }

    public void setWinLoseResult(int n) {
        this.winLoseResult = n;
    }

    public void setPlayerMoney(long[] money) {
        for (int i = 0; i < 8 && i < money.length; ++i) {
            this.playerMoney[i] = money[i];
            if (!this.payoutsApplied && money[i] != 0L) {
                PlayerAccountInfo p = getPlayerAt(i);
                if (p != null && p.var_int_a != -1) {
                    if (p.var_int_a == TerrainMidlet.myInfo.var_int_a) {
                        p.var_long_c = TerrainMidlet.myInfo.var_long_c;
                    } else {
                        long next = p.var_long_c + money[i];
                        p.var_long_c = next < 0L ? 0L : next;
                    }
                }
            }
        }
        this.payoutsApplied = true;
    }

    public void setPlayerBets(int playerIdx, byte[] bets) {
        if (playerIdx >= 0 && playerIdx < 8) {
            for (int i = 0; i < 6 && i < bets.length; ++i) {
                this.playerBets[playerIdx][i] = bets[i] & 0xFF;
            }
            if (this.getMyPlayerIndex() == playerIdx) {
                for (int i = 0; i < 6 && i < bets.length; ++i) {
                    this.myBets[i] = bets[i] & 0xFF;
                }
            }
        }
    }

    public void updateBet(int playerIdx, int animal, long val) {
        if (playerIdx >= 0 && playerIdx < 8 && animal >= 0 && animal < 6) {
            this.playerBets[playerIdx][animal] = (int) val;
            if (this.getMyPlayerIndex() == playerIdx) {
                this.myBets[animal] = (int) val;
            }
        }
    }

    public void onTransferBet(int playerIdx, int fromAnimal, int toAnimal, int amount) {
        if (playerIdx >= 0 && playerIdx < 8 && fromAnimal >= 0 && fromAnimal < 6 && toAnimal >= 0 && toAnimal < 6 && amount > 0) {
            int masterId = this.getMasterId();
            if (fromAnimal == toAnimal) {
                // Server giu nguyen chip cua nguoi khac, cong them cho nguoi ta
                this.playerBets[playerIdx][fromAnimal] += amount;
            } else {
                // Dong bo dung logic BauCuaGame.handleTa tren server: giu nguyen chip cua nguoi khac (preservedOthers)
                int othersChipsOnFrom = 0;
                for (int i = 0; i < 8; ++i) {
                    if (i == playerIdx) continue;
                    PlayerAccountInfo p = getPlayerAt(i);
                    if (p == null || p.var_int_a == -1 || p.var_int_a == masterId) continue;
                    othersChipsOnFrom += this.playerBets[i][fromAnimal];
                }
                int chipsFromOthers = Math.min(amount, othersChipsOnFrom);
                int chipsFromOwn = amount - chipsFromOthers;
                if (chipsFromOwn > 0) {
                    this.playerBets[playerIdx][fromAnimal] = Math.max(0, this.playerBets[playerIdx][fromAnimal] - chipsFromOwn);
                }
                this.playerBets[playerIdx][toAnimal] += amount;
            }
            if (this.getMyPlayerIndex() == playerIdx) {
                this.myBets[fromAnimal] = this.playerBets[playerIdx][fromAnimal];
                this.myBets[toAnimal] = this.playerBets[playerIdx][toAnimal];
            }
            PlayerAccountInfo pTransfer = getPlayerAt(playerIdx);
            String name = (pTransfer != null ? pTransfer.var_java_lang_String_a : "Người chơi");
            String msg = (fromAnimal == toAnimal)
                    ? (name + " tả " + amount + " chip ở " + animalNames[fromAnimal])
                    : (name + " tả " + amount + " chip từ " + animalNames[fromAnimal] + " sang " + animalNames[toAnimal]);
            GameCanvas.c(msg);
        }
    }

    public void sendBet() {
        if ((!this.isBettingPhase && !this.isBetPeriod) || this.isDiceFinished) {
            return;
        }
        if (this.getMasterId() == TerrainMidlet.myInfo.var_int_a) {
            return;
        }
        byte[] bets = new byte[6];
        for (int i = 0; i < 6; ++i) {
            bets[i] = (byte) this.myBets[i];
        }
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendBauCuaBet(bets);
    }

    public void sendTransfer(int from, int to) {
        if ((!this.isTransferPhase && !this.isTransferPeriod) || this.isDiceFinished) {
            return;
        }
        int masterId = this.getMasterId();
        int myIdx = this.getMyPlayerIndex();
        if (myIdx < 0) {
            return;
        }
        int othersChips = 0;
        for (int i = 0; i < 8; ++i) {
            if (i == myIdx) continue;
            PlayerAccountInfo p = getPlayerAt(i);
            if (p == null || p.var_int_a == -1 || p.var_int_a == masterId) continue;
            othersChips += this.playerBets[i][from];
        }
        int ownChips = this.playerBets[myIdx][from];
        int chipsToSend = (from == to) ? othersChips : (othersChips + ownChips);
        if (chipsToSend <= 0) {
            GameCanvas.c(from == to
                    ? ("Không có chip người khác ở " + animalNames[from] + " để tả!")
                    : ("Không có chip để tả ở " + animalNames[from] + "!"));
            return;
        }
        int totalMyChips = 0;
        for (int a = 0; a < 6; ++a) {
            totalMyChips += this.playerBets[myIdx][a];
        }
        int chipsFromOthers = (from == to) ? chipsToSend : Math.min(chipsToSend, othersChips);
        long requiredXu = (long) (totalMyChips + chipsFromOthers) * this.var_int_lIII1III11I;
        if (requiredXu > TerrainMidlet.myInfo.var_long_c) {
            GameCanvas.c("Bạn không đủ xu để nhận tả số chip này!");
            return;
        }
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendBauCuaTransfer(BoardScreen.var_byte_a, (byte) (this.var_int_a + 1), (byte) from, (byte) to, (byte) chipsToSend);
    }

    public void sendPassTurn() {
        if ((!this.isTransferPhase && !this.isTransferPeriod) || this.isDiceFinished) {
            return;
        }
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendBauCuaPass(BoardScreen.var_byte_a, (byte) (this.var_int_a + 1));
    }

    public void executeTransferAction() {
        if ((!this.isTransferPhase && !this.isTransferPeriod) || this.isDiceFinished) {
            return;
        }
        int myIdx = this.getMyPlayerIndex();
        if (myIdx < 0) return;
        if (this.transferSource >= 0 && this.transferDest >= 0) {
            this.sendTransfer(this.transferSource, this.transferDest);
            this.transferSource = -1;
            this.transferDest = -1;
            this.isSelectingSource = true;
        } else {
            // Cho phep dung D-pad + nut "Ta" de chon nguon va dich tuan tu
            this.onSlotSelected(this.selectedSlot);
        }
    }

    public void resetRound() {
        saveHistory();
        for (int i = 0; i < 8; ++i) {
            for (int j = 0; j < 6; ++j) {
                this.playerBets[i][j] = 0;
            }
        }
        for (int i = 0; i < 6; ++i) {
            this.myBets[i] = 0;
            this.diceCountPerAnimal[i] = 0;
        }
        for (int i = 0; i < 3; ++i) {
            this.diceResults[i] = 0;
        }
        for (int i = 0; i < 8; ++i) {
            this.playerMoney[i] = 0L;
        }
        this.isDiceFinished = false;
        this.isBettingPhase = false;
        this.isTransferPhase = false;
        this.isBetPeriod = false;
        this.isTransferPeriod = false;
        this.hasDiceFinished = false;
        this.payoutsApplied = false;
        this.readyStatus = 0;
        PlayerAccountInfo myAcc = this.getMyAccountInfo();
        if (myAcc != null && myAcc.var_int_a != this.getMasterId()) {
            myAcc.var_boolean_b = false;
        }
        this.winLoseResult = -1;
        this.turnPlayerIdx = -1;
        this.transferSource = -1;
        this.transferDest = -1;
        this.isSelectingSource = true;
        this.selectedSlot = 0;
        this.countdownBet = 0;
        this.countdownTransfer = 0;
        this.diceFinishTime = 0L;
        this.roundStartTime = 0L;
        if (GameCanvas.var_game_GameHelper10_a != null) {
            GameCanvas.var_game_GameHelper10_a.var_boolean_a = false;
        }
        if (GameCanvas.var_game_PopupMenu_a != null) {
            GameCanvas.var_game_PopupMenu_a.var_boolean_a = false;
        }
        GameCanvas.var_game_GameHelper21_a = null;
        ConnectionWatchdog.game_ConnectionWatchdog_a().a(false);
        updateCommands();
    }

    private void saveHistory() {
        if (historyVector.size() >= 10) {
            historyVector.removeElementAt(0);
        }
        long now = System.currentTimeMillis();
        String timeStr = new Timestamp(now).toString().substring(11, 19);
        StringBuilder sb = new StringBuilder(timeStr).append(": ");
        boolean hasAny = false;
        for (int i = 0; i < this.animalNames.length; ++i) {
            if (this.diceCountPerAnimal[i] > 0) {
                if (hasAny) {
                    sb.append(", ");
                }
                sb.append(this.animalNames[i]).append(" x").append(this.diceCountPerAnimal[i]);
                hasAny = true;
            }
        }
        if (hasAny) {
            historyVector.addElement(sb.toString());
        }
    }

    public void showHistory() {
        if (historyVector.isEmpty()) {
            GameCanvas.c("Chưa có lịch sử ván cược Bầu Cua!");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("LỊCH SỬ BẦU CUA:\n");
        for (int i = historyVector.size() - 1; i >= 0; --i) {
            sb.append((String) historyVector.elementAt(i)).append("\n");
        }
        GameCanvas.b(sb.toString());
    }

    public int getMyPlayerIndex() {
        if (this.var_java_util_Vector_a == null) return -1;
        for (int i = 0; i < this.var_java_util_Vector_a.size(); ++i) {
            PlayerAccountInfo p = (PlayerAccountInfo) this.var_java_util_Vector_a.elementAt(i);
            if (p != null && p.var_int_a == TerrainMidlet.myInfo.var_int_a) {
                return i;
            }
        }
        return -1;
    }

    public PlayerAccountInfo getPlayerAt(int idx) {
        if (this.var_java_util_Vector_a != null && idx >= 0 && idx < this.var_java_util_Vector_a.size()) {
            return (PlayerAccountInfo) this.var_java_util_Vector_a.elementAt(idx);
        }
        return null;
    }

    public boolean canInteract() {
        // Chu phong la nha cai: khong dat cuoc / khong ta cuoc (theo chuan projectclientarmy2)
        if (this.getMasterId() == TerrainMidlet.myInfo.var_int_a) {
            return false;
        }
        if (this.isDiceFinished) {
            return false;
        }
        if (this.isBetPeriod || this.isBettingPhase) {
            return true;
        }
        if (this.isTransferPeriod || this.isTransferPhase) {
            if (this.turnPlayerIdx >= 0 && this.var_java_util_Vector_a != null && this.turnPlayerIdx < this.var_java_util_Vector_a.size()) {
                PlayerAccountInfo p = (PlayerAccountInfo) this.var_java_util_Vector_a.elementAt(this.turnPlayerIdx);
                return p != null && p.var_int_a == TerrainMidlet.myInfo.var_int_a;
            }
        }
        return false;
    }

    public boolean hasAnyBet(int pIdx) {
        if (pIdx < 0 || pIdx >= 8) return false;
        for (int i = 0; i < 6; ++i) {
            if (this.playerBets[pIdx][i] > 0) return true;
        }
        return false;
    }

    public void checkReadyStatus() {
        int myIdx = this.getMyPlayerIndex();
        if (this.var_java_util_Vector_a != null && myIdx >= 0 && myIdx < this.var_java_util_Vector_a.size()) {
            PlayerAccountInfo p = (PlayerAccountInfo) this.var_java_util_Vector_a.elementAt(myIdx);
            this.readyStatus = (p != null && p.var_boolean_b) ? 1 : 0;
        } else {
            this.readyStatus = 0;
        }
    }

    private void ensureCommandsInitialized() {
        if (this.menuCommand == null) {
            this.menuCommand = new GameCommand("Menu", new ActionListener180(this));
            this.startCommand = new GameCommand(StringUtils.aS(), new ActionListener096(this));
            this.readyCommand = new GameCommand(StringUtils.bD(), new ActionListener140(this));
            this.betCommand = new GameCommand("Cược", new ActionListenerZoneAction(this, 1));
            this.transferCommand = new GameCommand("Tả", new ActionListenerZoneAction(this, 6));
            this.passCommand = new GameCommand("Bỏ lượt", new ActionListenerZoneAction(this, 3));
        }
    }

    public void updateCommands() {
        boolean isMaster = (this.getMasterId() == TerrainMidlet.myInfo.var_int_a);
        this.ensureCommandsInitialized();
        this.f = this.menuCommand;

        if (this.isDiceFinished || this.hasDiceFinished) {
            this.g = null;
            this.h = null;
        } else if (!this.isBettingPhase && !this.isTransferPhase && !this.isBetPeriod && !this.isTransferPeriod) {
            // Phong cho (dong bo voi BoardScreen): Trai = Menu (co Roi ban trong Menu), Giua = trong, Phai = Bat dau / San sang
            this.g = null;
            if (isMaster) {
                this.h = this.startCommand;
            } else {
                this.checkReadyStatus();
                this.readyCommand.var_java_lang_String_a = (this.readyStatus == 0) ? StringUtils.bD() : StringUtils.aK();
                this.h = this.readyCommand;
            }
        } else if (this.isTransferPhase || this.isTransferPeriod) {
            if (!isMaster && this.turnPlayerIdx == this.getMyPlayerIndex()) {
                this.g = this.hasAnyBet(this.getMyPlayerIndex()) ? this.transferCommand : null;
                this.h = this.passCommand;
            } else {
                this.g = null;
                this.h = null;
            }
        } else if (this.isBettingPhase || this.isBetPeriod) {
            this.g = isMaster ? null : this.betCommand;
            this.h = null;
        } else {
            this.g = null;
            this.h = null;
        }
    }

    private void handleSlotTouch() {
        if (!GameCanvas.var_boolean_c) {
            return;
        }
        int pad = 5;
        int startX = slotStartX();
        int row1Y = slotRow1Y();
        int row2Y = slotRow2Y();
        boolean isMaster = (this.getMasterId() == TerrainMidlet.myInfo.var_int_a);

        for (int i = 0; i < 6; ++i) {
            int col = i % 3;
            int sx = startX + col * (SLOT_W + SLOT_GAP);
            int sy = (i < 3) ? row1Y : row2Y;
            if (GameCanvas.a(sx - pad, sy - pad, SLOT_W + pad * 2, SLOT_W + pad * 2)) {
                GameCanvas.var_boolean_c = false;
                if (isMaster) {
                    if ((this.isBettingPhase || this.isBetPeriod || this.isTransferPhase || this.isTransferPeriod) && !this.isDiceFinished) {
                        GameCanvas.c("Chủ phòng làm cái, không đặt cược!");
                    }
                    return;
                }
                if (!canInteract()) {
                    return;
                }
                this.selectedSlot = i;
                this.onSlotSelected(i);
                return;
            }
        }
    }

    public void onSlotSelected(int slot) {
        if (!canInteract()) {
            return;
        }
        if (this.isBettingPhase || this.isBetPeriod) {
            int totalMyChips = 0;
            for (int i = 0; i < 6; ++i) {
                totalMyChips += this.myBets[i];
            }
            if (totalMyChips >= 6) {
                GameCanvas.c("Mỗi người chỉ được cược tối đa 6 chip mỗi ván!");
                return;
            }
            long requiredXu = (long) (totalMyChips + 1) * this.var_int_lIII1III11I;
            if (requiredXu > TerrainMidlet.myInfo.var_long_c) {
                GameCanvas.c("Bạn không đủ xu để đặt cược thêm!");
                return;
            }
            this.myBets[slot]++;
            // Hien thi chip ngay tren o cua minh
            int myIdx = getMyPlayerIndex();
            if (myIdx >= 0 && myIdx < 8) {
                this.playerBets[myIdx][slot] = this.myBets[slot];
            }
            this.sendBet();
        } else if (this.isTransferPhase || this.isTransferPeriod) {
            int masterId = this.getMasterId();
            if (this.isSelectingSource) {
                boolean hasChips = false;
                for (int i = 0; i < 8; ++i) {
                    PlayerAccountInfo p = getPlayerAt(i);
                    if (p == null || p.var_int_a == -1 || p.var_int_a == masterId || this.playerBets[i][slot] <= 0) continue;
                    hasChips = true;
                    break;
                }
                if (hasChips) {
                    this.transferSource = slot;
                    this.isSelectingSource = false;
                    if (GameCanvas.var_game_GameHelper10_a != null) {
                        GameCanvas.var_game_GameHelper10_a.var_boolean_a = false;
                    }
                    GameCanvas.var_game_GameHelper21_a = null;
                } else {
                    GameCanvas.c("Con vật này không có chip để tả!");
                }
            } else {
                // Dong bo server: cho phep ta cung o neu o do co chip cua nguoi choi khac
                if (slot == this.transferSource) {
                    int myIdx = getMyPlayerIndex();
                    int othersChips = 0;
                    for (int i = 0; i < 8; ++i) {
                        if (i == myIdx) continue;
                        PlayerAccountInfo p = getPlayerAt(i);
                        if (p == null || p.var_int_a == -1 || p.var_int_a == masterId) continue;
                        othersChips += this.playerBets[i][slot];
                    }
                    if (othersChips <= 0) {
                        GameCanvas.c("Ô này không có chip người khác để tả!");
                        return;
                    }
                }
                this.transferDest = slot;
                if (GameCanvas.var_game_GameHelper10_a != null) {
                    GameCanvas.var_game_GameHelper10_a.var_boolean_a = false;
                }
                GameCanvas.var_game_GameHelper21_a = null;
                this.sendTransfer(this.transferSource, this.transferDest);
                this.transferSource = -1;
                this.transferDest = -1;
                this.isSelectingSource = true;
            }
        }
    }

    private void updateTimer() {
        long now = System.currentTimeMillis();
        if (this.hasDiceFinished && this.diceFinishTime > 0L) {
            long diff = now - this.diceFinishTime;
            if (diff >= RESET_DELAY) {
                resetRound();
                return;
            }
        }
        if (!this.isDiceFinished) {
            if (this.roundStartTime == 0L) {
                this.roundStartTime = now;
            }
            long elapsedRound = (now - this.roundStartTime) / 1000L;
            long elapsedState = (now - this.lastStateChangeTime) / 1000L;
            int totalSec = this.timeRemaining / 60;
            this.countdownBet = Math.max(0, totalSec - (int) elapsedRound);
            this.countdownTransfer = Math.max(0, totalSec - (int) elapsedState);
        }
    }

    @Override
    public void a(Graphics graphics) {
        try {
            // 1. Clear background
            graphics.setColor(0);
            graphics.fillRect(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
            graphics.setColor(0, 102, 102);
            graphics.fillRect(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);

            // 2. Bottom wooden panels / border lines
            graphics.setColor(12965614);
            graphics.fillRect(0, GameCanvas.var_int_c - 96, GameCanvas.var_int_b, 45);
            if (imgLine != null && imgLine.getWidth() > 0) {
                for (int n = 0; n < GameCanvas.var_int_b / imgLine.getWidth(); ++n) {
                    DataUtils.a(graphics, imgLine, 0, 16, 33, 8, 0, (n + 1) * 33, GameCanvas.var_int_c - 96, 0);
                }
            }
            graphics.fillRect(0, GameCanvas.var_int_c - 68, GameCanvas.var_int_b, 68);
            graphics.fillRect(0, GameCanvas.var_int_c - 96 - 12, 75, 45);
            graphics.fillRect(GameCanvas.var_int_b - 75, GameCanvas.var_int_c - 96 - 12, 75, 45);
            graphics.setColor(6985149);
            graphics.drawRect(-1, GameCanvas.var_int_c - 96 - 12, 76, 45);
            graphics.drawRect(GameCanvas.var_int_b - 76, GameCanvas.var_int_c - 96 - 12, 76, 45);
            graphics.setColor(9289);
            graphics.drawLine(76, GameCanvas.var_int_c - 96 - 12, 76, GameCanvas.var_int_c - 96 + 33);
            graphics.drawLine(GameCanvas.var_int_b - 77, GameCanvas.var_int_c - 96 - 12, GameCanvas.var_int_b - 77, GameCanvas.var_int_c - 96 + 33);
            if (imgLine != null) {
                for (int n = 0; n < GameCanvas.var_int_b; ++n) {
                    DataUtils.a(graphics, imgLine, 0, 16, 33, 8, 0, n * 33, GameCanvas.var_int_c - 68, 0);
                }
            }
            graphics.setColor(6985149);
            graphics.drawLine(0, GameCanvas.var_int_c - 60, GameCanvas.var_int_b, GameCanvas.var_int_c - 60);
            if (imgLine != null) {
                for (int n = 0; n < 2; ++n) {
                    DataUtils.a(graphics, imgLine, 0, 16, 33, 8, 0, n * 33, GameCanvas.var_int_c - 96 - 20, 0);
                    DataUtils.a(graphics, imgLine, 0, 16, 33, 8, 0, GameCanvas.var_int_b - n * 33, GameCanvas.var_int_c - 96 - 20, 24);
                }
                DataUtils.a(graphics, imgLine, 0, 0, 33, 8, 0, 66, GameCanvas.var_int_c - 96 - 20, 0);
                DataUtils.a(graphics, imgLine, 0, 8, 33, 8, 0, GameCanvas.var_int_b - 66, GameCanvas.var_int_c - 96 - 20, 24);
            }

            int centerX = GameCanvas.var_int_b / 2;
            int top = diceTopY();
            int startX = slotStartX();
            int dicePlateH = DICE_H;
            int row1Y = slotRow1Y();
            int row2Y = slotRow2Y();

            // 3. Center top: 3 xuc xac (chi hien khi quay va hien ket qua; phong cho/dat cuoc/ta/ket thuc khong hien)
            if (imgBauCua != null && this.hasDiceFinished) {
                int frameH = 54;
                int maxFrames = imgBauCua.getHeight() / frameH;
                int diceGap = 8;
                int plateStartX = centerX - (3 * frameH + 2 * diceGap) / 2;
                long now = System.currentTimeMillis();
                long elapsed = now - this.diceFinishTime;

                for (int i = 0; i < 3; ++i) {
                    int dx = plateStartX + i * (frameH + diceGap);
                    int frameIdx;
                    if (elapsed < REVEAL_DELAY_MS) {
                        // Dang quay / lac xuc xac: dung frame 6 va 7 trong baucua.png
                        frameIdx = 6 + (int) ((now / 120L + i) % 2);
                    } else {
                        // Ra ket qua: dung lai o mat ket qua (0..5)
                        frameIdx = this.diceResults[i];
                    }
                    if (frameIdx >= maxFrames) frameIdx = 0;
                    DataUtils.a(graphics, imgBauCua, 0, frameIdx * frameH, frameH, frameH, 0, dx, top, 0);
                }
            }

            // 4. Game status text (nam ngay duoi xuc xac)
            paintGameStatus(graphics, top, dicePlateH, statusTextY());

            // 5. 6 o dat cuoc (hang 1: 0..2, hang 2: 3..5)
            if (imgODat != null) {
                for (int col = 0; col < 3; ++col) {
                    int sx = startX + col * (SLOT_W + SLOT_GAP);
                    drawAnimalSlot(graphics, col, sx, row1Y, SLOT_W);
                }
                for (int col = 0; col < 3; ++col) {
                    int sx = startX + col * (SLOT_W + SLOT_GAP);
                    int slotIdx = col + 3;
                    drawAnimalSlot(graphics, slotIdx, sx, row2Y, SLOT_W);
                }
            }

            // 6. Xoa vung phia duoi truoc khi ve nguoi choi
            graphics.setColor(0, 102, 102);
            graphics.fillRect(0, GameCanvas.var_int_c - 65, GameCanvas.var_int_b, 70);

            // 7. Ve nguoi choi quanh phong
            paintPlayers(graphics);

            // 8. Ve softkeys o duoi cung
            graphics.translate(-graphics.getTranslateX(), -graphics.getTranslateY());
            graphics.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);
            BaseScreen.c(graphics);

            int fontOffset = GameCanvas.var_boolean_d ? 12 : 3;
            if (GameCanvas.var_game_GameHelper21_a == null && (GameCanvas.var_game_GameHelper10_a == null || !GameCanvas.var_game_GameHelper10_a.var_boolean_a)) {
                if (this.f != null) {
                    FontRenderer.a.a(graphics, this.f.var_java_lang_String_a, 5, GameCanvas.var_int_c - FontRenderer.a.a() - fontOffset, 0);
                }
                if (this.g != null) {
                    FontRenderer.a.a(graphics, this.g.var_java_lang_String_a, GameCanvas.var_int_b / 2, GameCanvas.var_int_c - FontRenderer.a.a() - fontOffset, 2);
                }
                if (this.h != null) {
                    FontRenderer.a.a(graphics, this.h.var_java_lang_String_a, GameCanvas.var_int_b - 5, GameCanvas.var_int_c - FontRenderer.a.a() - fontOffset, 1);
                }
            }
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    private void drawAnimalSlot(Graphics graphics, int slotIdx, int sx, int sy, int slotW) {
        // Ve hinh con vat tu odat.png
        if (imgODat != null) {
            DataUtils.a(graphics, imgODat, 0, slotIdx * slotW, slotW, slotW, 0, sx, sy, 0);
        }

        // Vien danh dau o nguon khi dang chon dich ta cuoc
        if ((this.isTransferPhase || this.isTransferPeriod) && !this.isSelectingSource && this.transferSource == slotIdx) {
            graphics.setColor(0xFFFF00);
            graphics.drawRect(sx - 2, sy - 2, slotW + 3, slotW + 3);
            graphics.drawRect(sx - 1, sy - 1, slotW + 1, slotW + 1);
        }

        // Khung o dang chon (mau xanh la noi bat) + mui ten vang chi vao o
        if (canInteract() && this.selectedSlot == slotIdx) {
            graphics.setColor(65280);
            graphics.drawRect(sx - 2, sy - 2, slotW + 3, slotW + 3);
            graphics.drawRect(sx - 1, sy - 1, slotW + 1, slotW + 1);
            graphics.drawRect(sx, sy, slotW - 1, slotW - 1);

            int cx = sx + slotW / 2;
            int arrowTipY = sy + slotW - 1;
            graphics.setColor(0xFFFF00);
            for (int step = 0; step < 3; ++step) {
                int halfW = step + 1;
                graphics.fillRect(cx - halfW, arrowTipY + step, halfW * 2 + 1, 1);
            }
            graphics.fillRect(cx - 1, arrowTipY + 3, 3, 4);
        }

        // Sang vien xanh neu o nay thang
        long elapsed = System.currentTimeMillis() - this.diceFinishTime;
        if (this.isDiceFinished && this.diceCountPerAnimal[slotIdx] > 0 && elapsed >= REVEAL_DELAY_MS) {
            graphics.setColor(65280);
            graphics.drawRect(sx, sy, slotW, slotW);
            graphics.drawRect(sx + 1, sy + 1, slotW - 2, slotW - 2);
            FontRenderer.f.a(graphics, "x" + this.diceCountPerAnimal[slotIdx], sx + slotW / 2, sy + slotW / 2 - 6, 2);
        }

        // Ve chip tren o
        drawChipsOnSlot(graphics, sx, sy, slotW, slotIdx);
    }

    private void drawChipsOnSlot(Graphics graphics, int sx, int sy, int slotW, int slotIdx) {
        int chipX = sx + slotW - 16;
        int chipY = sy + slotW - 16;
        int chipSize = 12;
        int count = 0;
        int masterId = this.getMasterId();

        for (int i = 0; i < 8 && count < 4; ++i) {
            if (this.var_java_util_Vector_a == null || i >= this.var_java_util_Vector_a.size()) continue;
            PlayerAccountInfo p = (PlayerAccountInfo) this.var_java_util_Vector_a.elementAt(i);
            if (p == null || p.var_int_a == -1 || p.var_int_a == masterId) continue;
            int chips = this.playerBets[i][slotIdx];
            if (chips <= 0) continue;

            int cx = chipX - count * chipSize;
            int nonMasterCount = 0;
            for (int k = 0; k <= i; ++k) {
                if (k >= this.var_java_util_Vector_a.size()) continue;
                PlayerAccountInfo p2 = (PlayerAccountInfo) this.var_java_util_Vector_a.elementAt(k);
                if (p2 == null || p2.var_int_a == -1 || p2.var_int_a == masterId) continue;
                if (k == i) break;
                ++nonMasterCount;
            }
            int chipColor = nonMasterCount % 4;

            if (imgChip != null) {
                DataUtils.a(graphics, imgChip, 0, chipColor * chipSize, chipSize, chipSize, 0, cx, chipY, 0);
                graphics.setColor(0);
                FontRenderer.e.a(graphics, String.valueOf(chips), cx + 6, chipY + 8, 2);
            } else {
                int[] colors = new int[]{65280, 0xFFFF00, 0xFF0000, 0xFF00FF};
                graphics.setColor(colors[chipColor]);
                graphics.fillRect(cx, chipY, chipSize, chipSize);
                graphics.setColor(0);
                graphics.drawRect(cx, chipY, chipSize, chipSize);
                FontRenderer.a.a(graphics, String.valueOf(chips), cx + 6, chipY + 8, 2);
            }
            ++count;
        }
    }

    private void paintPlayers(Graphics graphics) {
        if (this.var_java_util_Vector_a == null || this.var_java_util_Vector_a.isEmpty()) return;
        int masterId = this.getMasterId();

        if (BoardScreen.var_byte_b != 7) {
            for (int i = 0; i < 8 && i < this.var_java_util_Vector_a.size(); ++i) {
                PlayerAccountInfo p = (PlayerAccountInfo) this.var_java_util_Vector_a.elementAt(i);
                if (p == null || p.var_int_a == -1) continue;
                boolean isRightSide = i % 2 != 0;
                int px = this.var_int_arr_lIII1III11I[i] + (isRightSide ? -2 : 2);
                int py = this.var_int_arr_llI1lI1Il[i] + (GameCanvas.var_boolean_d ? 8 : 13);
                int dir = isRightSide ? 0 : 2;

                PlayerEntity.a(graphics, p.var_int_a, p.var_byte_a, 5, px, py, dir, p.var_game_EquipSlotSet_a);
                p.a(graphics, px, py, dir);
                if (p.var_javax_microedition_lcdui_Image_a != null) {
                    graphics.drawImage(p.var_javax_microedition_lcdui_Image_a, this.var_int_arr_lIII1III11I[i] - 18, this.var_int_arr_llI1lI1Il[i] - (BaseScreen.var_int_r - 4), 0);
                }
                BoardScreen.a(graphics, p.g, this.var_int_arr_lIII1III11I[i], this.var_int_arr_llI1lI1Il[i] - 21, 3);
                (BoardScreen.var_byte_b != 5 && i % 2 == 0 ? FontRenderer.g : FontRenderer.h).a(graphics, p.var_java_lang_String_a, this.var_int_arr_lIII1III11I[i], this.var_int_arr_llI1lI1Il[i] + 15, 2);

                paintPlayerTotalChips(graphics, i, this.var_int_arr_lIII1III11I[i], this.var_int_arr_llI1lI1Il[i] + 5);
                paintPlayerMoney(graphics, p, this.var_int_arr_lIII1III11I[i], this.var_int_arr_llI1lI1Il[i] + 25);
                paintPlayerStatus(graphics, p, this.var_int_arr_lIII1III11I[i], this.var_int_arr_llI1lI1Il[i], masterId);
            }
        } else {
            for (int i = 0; i < this.var_java_util_Vector_a.size(); ++i) {
                PlayerAccountInfo p = (PlayerAccountInfo) this.var_java_util_Vector_a.elementAt(i);
                if (p == null || p.var_int_a == -1) continue;
                boolean isRightSide = i % 2 != 0;
                int px = this.var_int_arr_lIII1III11I[0] + (isRightSide ? -2 : 2);
                int py = this.var_int_arr_llI1lI1Il[0] + (GameCanvas.var_boolean_d ? 8 : 13);
                int dir = isRightSide ? 0 : 2;

                PlayerEntity.a(graphics, p.var_int_a, p.var_byte_a, 5, px, py, dir, p.var_game_EquipSlotSet_a);
                p.a(graphics, px, py, dir);
                if (p.var_javax_microedition_lcdui_Image_a != null) {
                    graphics.drawImage(p.var_javax_microedition_lcdui_Image_a, this.var_int_arr_lIII1III11I[0] - 18, this.var_int_arr_llI1lI1Il[0] - (BaseScreen.var_int_r - 4), 0);
                }
                BoardScreen.a(graphics, p.g, this.var_int_arr_lIII1III11I[0], this.var_int_arr_llI1lI1Il[0] - 21, 3);
                (i % 2 != 0 ? FontRenderer.h : FontRenderer.g).a(graphics, p.var_java_lang_String_a, this.var_int_arr_lIII1III11I[0], this.var_int_arr_llI1lI1Il[0] + 15, 2);

                paintPlayerTotalChips(graphics, i, this.var_int_arr_lIII1III11I[0], this.var_int_arr_llI1lI1Il[0] + 5);
                paintPlayerMoney(graphics, p, this.var_int_arr_lIII1III11I[0], this.var_int_arr_llI1lI1Il[0] + 25);
                paintPlayerStatus(graphics, p, this.var_int_arr_lIII1III11I[0], this.var_int_arr_llI1lI1Il[0], masterId);
            }
        }
    }

    private void paintPlayerTotalChips(Graphics graphics, int pIdx, int px, int py) {
        if (this.var_java_util_Vector_a == null || pIdx < 0 || pIdx >= this.var_java_util_Vector_a.size()) return;
        PlayerAccountInfo p = (PlayerAccountInfo) this.var_java_util_Vector_a.elementAt(pIdx);
        int masterId = this.getMasterId();
        if (p == null || p.var_int_a == -1 || p.var_int_a == masterId) return;

        int total = 0;
        for (int a = 0; a < 6; ++a) total += this.playerBets[pIdx][a];
        if (total > 0) {
            int nonMasterCount = 0;
            for (int k = 0; k <= pIdx; ++k) {
                if (k >= this.var_java_util_Vector_a.size()) continue;
                PlayerAccountInfo p2 = (PlayerAccountInfo) this.var_java_util_Vector_a.elementAt(k);
                if (p2 == null || p2.var_int_a == -1 || p2.var_int_a == masterId) continue;
                if (k == pIdx) break;
                ++nonMasterCount;
            }
            int chipColor = nonMasterCount % 4;
            int chipSize = 12;
            int cx = px - chipSize / 2;
            if (imgChip != null) {
                DataUtils.a(graphics, imgChip, 0, chipColor * chipSize, chipSize, chipSize, 0, cx, py, 0);
                graphics.setColor(0);
                FontRenderer.e.a(graphics, String.valueOf(total), cx + 6, py + 8, 2);
            } else {
                int[] colors = new int[]{65280, 0xFFFF00, 0xFF0000, 0xFF00FF};
                graphics.setColor(colors[chipColor]);
                graphics.fillRect(cx, py, chipSize, chipSize);
                graphics.setColor(0);
                graphics.drawRect(cx, py, chipSize, chipSize);
                FontRenderer.a.a(graphics, String.valueOf(total), cx + 6, py + 8, 2);
            }
        }
    }

    private void paintPlayerMoney(Graphics graphics, PlayerAccountInfo p, int px, int py) {
        if (p == null || p.var_int_a == -1) return;
        long displayXu = (p.var_int_a == TerrainMidlet.myInfo.var_int_a) ? TerrainMidlet.myInfo.var_long_c : p.var_long_c;
        String mStr = formatMoney(displayXu) + " xu";
        FontRenderer.e.a(graphics, mStr, px, py, 2);
    }

    private void paintPlayerStatus(Graphics graphics, PlayerAccountInfo p, int px, int py, int masterId) {
        if (p == null || p.var_int_a == -1) return;
        if (p.var_int_a == masterId) {
            FontRenderer.e.a(graphics, StringUtils.cB(), px, py - 32, 2); // "Chủ phòng"
        } else {
            if (!(this.isTransferPeriod || this.isBetPeriod)) {
                if (p.var_boolean_b) {
                    FontRenderer.e.a(graphics, "ok", px, py - 32, 2);
                }
            }
        }
    }

    private void paintGameStatus(Graphics graphics, int top, int dicePlateH, int statusY) {
        int centerX = GameCanvas.var_int_b / 2;
        int sy = statusTextY();

        if (this.isDiceFinished) {
            long elapsed = System.currentTimeMillis() - this.diceFinishTime;
            if (elapsed < REVEAL_DELAY_MS) {
                FontRenderer.f.a(graphics, "ĐANG QUAY...", centerX, sy, 2);
            } else {
                long remain = RESET_DELAY - elapsed;
                int sec = remain > 0L ? (int) (remain / 1000L) + 1 : 0;
                String header = (sec > 0 && sec <= 4) ? ("KẾT QUẢ! (" + sec + "s)") : "KẾT QUẢ!";
                FontRenderer.f.a(graphics, header, centerX, sy, 2);
                int myIdx = getMyPlayerIndex();
                if (myIdx >= 0 && this.playerMoney[myIdx] != 0L) {
                    long m = this.playerMoney[myIdx];
                    String resStr = m > 0L ? "Thắng: +" + m + " xu" : "Thua: " + m + " xu";
                    FontRenderer.e.a(graphics, resStr, centerX, sy + 14, 2);
                } else if (sec > 0 && sec <= 4) {
                    FontRenderer.e.a(graphics, "Ván mới sau: " + sec + "s", centerX, sy + 14, 2);
                }
            }
        } else {
            int totalSec = this.timeRemaining / 60;
            if (this.isBetPeriod || this.isBettingPhase) {
                FontRenderer.e.a(graphics, "Giai đoạn cược - " + this.countdownBet + "s", centerX, sy, 2);
            } else if (this.isTransferPeriod || this.isTransferPhase) {
                String transferStr = "Giai đoạn tả - " + this.countdownTransfer + "s";
                if (this.var_java_util_Vector_a != null && this.turnPlayerIdx >= 0 && this.turnPlayerIdx < this.var_java_util_Vector_a.size()) {
                    PlayerAccountInfo p = (PlayerAccountInfo) this.var_java_util_Vector_a.elementAt(this.turnPlayerIdx);
                    if (p != null) {
                        transferStr = "Tả: " + p.var_java_lang_String_a + " - " + this.countdownTransfer + "s";
                    }
                }
                FontRenderer.e.a(graphics, transferStr, centerX, sy, 2);
                if (canInteract() && this.transferSource >= 0) {
                    if (this.transferDest < 0) {
                        FontRenderer.e.a(graphics, "Nguồn: " + animalNames[this.transferSource] + " -> Chọn đích", centerX, sy + 14, 2);
                    } else {
                        FontRenderer.e.a(graphics, "Tả: " + animalNames[this.transferSource] + " -> " + animalNames[this.transferDest], centerX, sy + 14, 2);
                    }
                }
            } else {
                FontRenderer.e.a(graphics, "Thời gian: " + totalSec + "s", centerX, sy, 2);
            }
        }

        // Room fee / bet o duoi hang o cuoc
        if (this.var_int_lIII1III11I != 0) {
            FontRenderer.e.a(graphics, this.var_int_lIII1III11I + " xu", centerX, slotRow2Y() + SLOT_W + 8, 2);
        }
    }

    private String formatMoney(long m) {
        if (m >= 1000000000L) return (m / 1000000000L) + "tỷ";
        if (m >= 1000000L) return (m / 1000000L) + "tr";
        if (m >= 1000L) return (m / 1000L) + "k";
        return String.valueOf(m);
    }

    /** Roi phong: dung Message 15 va quay ve danh sach phong giong BoardScreen va cac room khac. */
    public void exitRoom() {
        boolean isWaitingRoom = !this.isBettingPhase && !this.isBetPeriod
                && !this.isTransferPhase && !this.isTransferPeriod && !this.hasDiceFinished;
        PlayerAccountInfo myAcc = this.getMyAccountInfo();
        if (isWaitingRoom && myAcc != null && myAcc.var_boolean_b && this.getMasterId() != TerrainMidlet.myInfo.var_int_a) {
            GameCanvas.void_a(StringUtils.aR());
            return;
        }
        try {
            ConnectionWatchdog.game_ConnectionWatchdog_a().b();
        } catch (Throwable ignored) {
        }
        if (GameCanvas.var_game_GameHelper10_a != null) {
            GameCanvas.var_game_GameHelper10_a.var_boolean_a = false;
        }
        if (GameCanvas.var_game_PopupMenu_a != null) {
            GameCanvas.var_game_PopupMenu_a.var_boolean_a = false;
        }
        GameCanvas.var_game_GameHelper21_a = null;
        instance = null;
        GameCanvas.var_game_ZoneScreen_a = null;
        BaseScreen.m();
        if (GameHelper05.var_java_util_Vector_a == null) {
            MenuScreen.var_game_MenuScreen_a.b_();
        } else {
            GameHelper05.var_game_GameHelper05_a.b_();
        }
    }

    @Override
    public void void_b() {
        // 1. Xu ly cham o cuoc
        handleSlotTouch();

        // 2. Dieu khien chon o cuoc qua phim
        if ((this.isBettingPhase || this.isTransferPhase || this.isBetPeriod || this.isTransferPeriod) && canInteract()) {
            if (GameCanvas.var_boolean_arr_a[2]) {
                GameCanvas.var_boolean_arr_a[2] = false;
                this.selectedSlot = this.selectedSlot >= 3 ? this.selectedSlot - 3 : this.selectedSlot + 3;
                return;
            }
            if (GameCanvas.var_boolean_arr_a[4]) {
                GameCanvas.var_boolean_arr_a[4] = false;
                --this.selectedSlot;
                if (this.selectedSlot < 0) this.selectedSlot = 5;
                return;
            }
            if (GameCanvas.var_boolean_arr_a[6]) {
                GameCanvas.var_boolean_arr_a[6] = false;
                ++this.selectedSlot;
                if (this.selectedSlot > 5) this.selectedSlot = 0;
                return;
            }
            if (GameCanvas.var_boolean_arr_a[8]) {
                GameCanvas.var_boolean_arr_a[8] = false;
                this.selectedSlot = this.selectedSlot < 3 ? this.selectedSlot + 3 : this.selectedSlot - 3;
                return;
            }
            // Phim 0: bo luot trong giai doan ta cuoc (theo chuan projectclientarmy2)
            if (GameCanvas.var_boolean_arr_a[0] && (this.isTransferPhase || this.isTransferPeriod)) {
                GameCanvas.var_boolean_arr_a[0] = false;
                this.sendPassTurn();
                return;
            }
            // Phim 1..6: dat thang vao o tuong ung
            for (int k = 1; k <= 6; ++k) {
                if (k != 5 && GameCanvas.var_boolean_arr_a[k]) {
                    GameCanvas.var_boolean_arr_a[k] = false;
                    this.selectedSlot = k - 1;
                    onSlotSelected(this.selectedSlot);
                    return;
                }
            }
        }

        // 3. Xu ly Softkey
        // Softkey trai: Menu (phim 12 hoac cham goc duoi trai)
        if ((GameCanvas.var_boolean_arr_a[12] || BaseScreen.boolean_a((byte) 0)) && !GameCanvas.var_boolean_arr_b[5]) {
            GameCanvas.var_boolean_arr_a[12] = false;
            GameCanvas.var_boolean_c = false;
            if (this.f != null && this.f.var_game_IActionListener_a != null) {
                this.f.var_game_IActionListener_a.a();
            }
            return;
        }

        // Softkey giua: Bat dau / San sang / Cuoc / Ta (phim 5 / FIRE / OK hoac cham goc duoi giua)
        if (GameCanvas.var_boolean_arr_a[5] || BaseScreen.boolean_a((byte) 2)) {
            GameCanvas.var_boolean_arr_a[5] = false;
            GameCanvas.var_boolean_c = false;
            if (this.g != null && this.g.var_game_IActionListener_a != null) {
                this.g.var_game_IActionListener_a.a();
            } else if ((this.isBettingPhase || this.isBetPeriod) && canInteract()) {
                onSlotSelected(this.selectedSlot);
            }
            return;
        }

        // Softkey phai: Roi / Bo luot (phim 13 hoac cham goc duoi phai)
        if ((GameCanvas.var_boolean_arr_a[13] || BaseScreen.boolean_a((byte) 1)) && !GameCanvas.var_boolean_arr_b[5]) {
            GameCanvas.var_boolean_arr_a[13] = false;
            GameCanvas.var_boolean_c = false;
            if (this.h != null && this.h.var_game_IActionListener_a != null) {
                this.h.var_game_IActionListener_a.a();
            }
            return;
        }

        BaseScreen.m();
    }

    public static class ActionListenerZoneAction implements IActionListener {
        private final int actionType;
        private final ZoneScreen screen;

        public ActionListenerZoneAction(ZoneScreen screen, int actionType) {
            this.screen = screen;
            this.actionType = actionType;
        }

        @Override
        public void a() {
            switch (this.actionType) {
                case 1:
                    // Cuoc vao o dang chon
                    this.screen.onSlotSelected(this.screen.selectedSlot);
                    break;
                case 3:
                    // Bo luot
                    this.screen.sendPassTurn();
                    break;
                case 6:
                    // Ta cuoc
                    this.screen.executeTransferAction();
                    break;
            }
        }
    }
}
