package tab.tab3;

/**
 * Cau noi mong cho Minigame Lat Hinh 3x3.
 * Toan bo khung modal, luoi 9 the, icon phan thuong va ket qua duoc Server ve bang Display List (CMD -75).
 */
public final class FlipCardScreen {

    private FlipCardScreen() {
    }

    public static void requestOpen() {
        ServerUiScreen.requestOpen(GameCanvas.var_game_BaseScreen_a, "flip_card");
    }

    public static void openFromServer(int costLuong) {
        ServerUiScreen.requestOpen(GameCanvas.var_game_BaseScreen_a, "flip_card");
    }

    public static void onFlipResult(byte pickedIdx, long remainLuong, String summary, FlipCardHandler.CardInfo[] serverCards) {
        if (summary != null && summary.length() > 0) {
            ServerUiScreen.onServerToast(0xFFD54F, summary);
        }
    }

    public static void onFlipError(String err) {
        if (err != null && err.length() > 0) {
            ServerUiScreen.onServerToast(0xFF6B6B, err);
        }
    }

    public static void resetSession() {
    }
}
