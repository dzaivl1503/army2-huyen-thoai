package tab.tab6;

/**
 * Cau noi mong cho Sanh "ĐÁNH BÀI" (Phom / Lieng / Bau Cua / Poker).
 * Toan bo nen Avatar, khung 9-slice, icon game va mo ta duoc Server ve bang Display List (CMD -75).
 */
public final class CardGameHubScreen {
    public static final String TITLE = "ĐÁNH BÀI";

    private CardGameHubScreen() {
    }

    public static void open(BaseScreen back) {
        BaseScreen parent = (back != null) ? back : GameCanvas.var_game_BaseScreen_a;
        ServerUiScreen.requestOpen(parent, "card_hub");
    }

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

    static int menuIndex(String[] labels) {
        if (labels == null) {
            return -1;
        }
        for (int i = 0; i < labels.length; ++i) {
            if (TITLE.equals(labels[i])) {
                return i;
            }
        }
        return -1;
    }

    static boolean isMenuIndex(String[] labels, int idx) {
        return idx >= 0 && idx == menuIndex(labels);
    }
}
