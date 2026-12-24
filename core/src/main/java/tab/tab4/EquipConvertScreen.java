package tab.tab4;

/**
 * Cau noi mong cho man hinh Hoan chuyen trang bi.
 * Toan bo bo cuc, ma ve khung, luoi o trang bi, quy tac kiem tra va thuc thi
 * da chuyen 100% len Server (ServerConvertUi -> Display List CMD -75).
 */
public final class EquipConvertScreen {

    private EquipConvertScreen() {
    }

    public static boolean isOpen() {
        return ServerUiScreen.isBlacksmithOverlayOpen();
    }

    public static void resetSession() {
    }

    public static void onConvertConfig(byte mode, long cost0, long cost1, long cost2) {
        // Server tu tinh va ve truc tiep phi/che do tren Display List
    }

    public static void openFromBlacksmith(BaseScreen parent) {
        BaseScreen back = (parent != null) ? parent : GameCanvas.var_game_BaseScreen_a;
        GameCanvas.d();
        ConnectionWatchdog cw = ConnectionWatchdog.game_ConnectionWatchdog_a();
        if (cw != null) {
            cw.sendTradeBlacksmithBusy(true);
        }
        ServerUiScreen.requestOpen(back, "convert");
    }

    public static void onInventoryUpdated() {
        ServerUiScreen.notifyInventoryChanged();
    }

    public static void onConvertResult(boolean success, String message) {
    }
}
