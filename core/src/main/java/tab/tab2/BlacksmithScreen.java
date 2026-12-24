package tab.tab2;

/**
 * Cau noi mong cho 4 che do Tho ren (Dap do / Duc lo / Dich chuyen / Tinh luyen).
 * Toan bo ma ve khung modal, luoi nguyen lieu 6x3, tinh ty le va xu ly da chuyen 100% len Server (CMD -75).
 */
public final class BlacksmithScreen {

    private BlacksmithScreen() {
    }

    public static boolean isOpen() {
        return ServerUiScreen.isBlacksmithOverlayOpen();
    }

    public static void resetSession() {
    }

    private static void openMode(BaseScreen parent, String key) {
        BaseScreen back = (parent != null) ? parent : GameCanvas.var_game_BaseScreen_a;
        GameCanvas.d();
        ConnectionWatchdog cw = ConnectionWatchdog.game_ConnectionWatchdog_a();
        if (cw != null) {
            cw.sendTradeBlacksmithBusy(true);
        }
        ServerUiScreen.requestOpen(back, key);
    }

    public static void openUpgrade(BaseScreen parent) {
        openMode(parent, "bs_upgrade");
    }

    public static void openPunch(BaseScreen parent) {
        openMode(parent, "bs_punch");
    }

    public static void openTransfer(BaseScreen parent) {
        openMode(parent, "bs_transfer");
    }

    public static void openRefine(BaseScreen parent) {
        openMode(parent, "bs_refine");
    }

    public static void onInventoryUpdated() {
        ServerUiScreen.notifyInventoryChanged();
    }

    public static void onPunchInfo(int xu, int luong, double rate, byte maxSlots, GameHelper43[] reqs) {
    }

    public static void onPunchResult(boolean ok, String msg) {
    }

    public static void onRefineInfo(boolean valid, byte refLv, byte refBase, byte refTotal,
                                    byte statIdx, byte maxPct, short trItemId, short trNeed,
                                    short rfItemId, short rfNeed, int rfXu, int rfLuong,
                                    byte rfRate, byte rfStep, int[] totals) {
    }

    public static void onRefineActionResult(byte action, boolean ok, byte refLv, byte refBase,
                                            byte refTotal, String msg, int[] totals) {
    }

    public static void onUpgradeResult(boolean ok, byte newLv, String msg) {
    }
}
