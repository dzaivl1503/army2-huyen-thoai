package tab.tab3;

import java.util.Vector;
import javax.microedition.lcdui.Image;

/**
 * Cau noi mong cho Cua hang hop nhat 4 tab (Item | Trang bi | Ngoc | Biet doi).
 * Toan bo luoi vat pham, khung chi tiet, gia ban va mua hang duoc Server ve bang Display List (CMD -75).
 */
public final class UnifiedShopScreen {
    public static final int TAB_ITEM = 0;
    public static final int TAB_EQUIP = 1;
    public static final int TAB_GEM = 2;
    public static final int TAB_CLAN = 3;
    public static final int TAB_COUNT = 4;

    private UnifiedShopScreen() {
    }

    public static boolean isOpen() {
        return ServerUiScreen.isScreenOpen(400);
    }

    public static void resetSession() {
    }

    public static void open(BaseScreen parent, int tab) {
        BaseScreen back = (parent != null) ? parent : GameCanvas.var_game_BaseScreen_a;
        String key = "shop_item";
        if (tab == TAB_EQUIP) key = "shop_equip";
        else if (tab == TAB_GEM) key = "shop_gem";
        else if (tab == TAB_CLAN) key = "shop_clan";
        GameCanvas.d();
        ServerUiScreen.requestOpen(back, key);
    }

    public static void onClanShopLoaded(Vector items) {
    }

    public static void onSpecialShopLoaded(Vector items) {
    }

    public static void onEquipShopLoaded(Vector items) {
    }

    public static void onSpecialIconLoaded(int id, Image img) {
    }
}
