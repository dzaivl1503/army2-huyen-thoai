package tab.tab3;

import java.util.Vector;
import javax.microedition.lcdui.Image;

/**
 * Cau noi mong cho man hinh Che do (Cong thuc).
 * Toan bo danh sach cong thuc, nguyen lieu, icon & che tao duoc Server ve bang Display List (CMD -75).
 */
public final class FormulaCraftScreen {

    private FormulaCraftScreen() {
    }

    public static boolean isOpen() {
        return ServerUiScreen.isBlacksmithOverlayOpen();
    }

    public static boolean isCraftingBusy() {
        return false;
    }

    public static void resetSession() {
    }

    public static void openFromBlacksmith(BaseScreen parent) {
        BaseScreen back = (parent != null) ? parent : GameCanvas.var_game_BaseScreen_a;
        GameCanvas.d();
        ConnectionWatchdog cw = ConnectionWatchdog.game_ConnectionWatchdog_a();
        if (cw != null) {
            cw.sendTradeBlacksmithBusy(true);
        }
        ServerUiScreen.requestOpen(back, "formula_craft");
    }

    public static void openWithFormulas(BaseScreen returnTo, short materialId, Vector formulas) {
        openFromBlacksmith(returnTo);
    }

    public static boolean onCraftResult(boolean ok, String msg) {
        ServerUiScreen.notifyInventoryChanged();
        return false;
    }

    public static void onMaterialIconLoaded(byte type, int id, Image img) {
    }
}
