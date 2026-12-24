package tab.tab2;

/**
 * Cau noi mong cho Hoan chuyen Pet.
 * Toan bo giao dien & xu ly chuyen hoa Pet duoc Server ve bang Display List (CMD -75).
 */
public final class PetConvertScreen {

    private PetConvertScreen() {
    }

    public static boolean isOpen() {
        return ServerUiScreen.isBlacksmithOverlayOpen();
    }

    public static void resetSession() {
    }

    public static void onConvertConfig(byte mode, long cost) {
    }

    public static void openFromBlacksmith(BaseScreen parent) {
        BaseScreen back = (parent != null) ? parent : GameCanvas.var_game_BaseScreen_a;
        GameCanvas.d();
        ConnectionWatchdog cw = ConnectionWatchdog.game_ConnectionWatchdog_a();
        if (cw != null) {
            cw.sendTradeBlacksmithBusy(true);
            cw.sendPetOpen(false);
            cw.sendPetRequestAssets();
        }
        ServerUiScreen.requestOpen(back, "pet_convert");
    }

    public static void onPetDataUpdated() {
        ServerUiScreen.notifyInventoryChanged();
    }

    public static void onConvertResult(boolean success, String message) {
    }
}
