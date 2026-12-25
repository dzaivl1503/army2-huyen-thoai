package screen;

import com.badlogic.gdx.Gdx;

/**
 * ScreenManager ban Web: chi dung duy nhat tab1 de toi uu dung luong JS/WASM va FPS 60 muot ma.
 */
public class ScreenManager {
    public static final int TAB_COUNT = 1;
    public static ScreenManager instance = new ScreenManager();
    public Main gameScreen = new Main();

    private IGameTab mainTab;
    private int activeTab = -1;

    public int getActiveTab() {
        return activeTab;
    }

    public IGameTab getTab(int index) {
        return index == 0 ? mainTab : null;
    }

    public void switchToTab(int currentTab) {
        if (Main.isRenderThread()) {
            switchTab(0);
        } else {
            Gdx.app.postRunnable(() -> switchTab(0));
        }
    }

    public void toggleKeypad() {
        if (mainTab != null) {
            mainTab.toggleKeypad();
        }
    }

    private void switchTab(int idx) {
        if (mainTab == null) {
            mainTab = new tab.tab1.ArmyTab();
        }
        if (activeTab == 0) {
            return;
        }
        Main app = Main.instance != null ? Main.instance : gameScreen;
        activeTab = 0;
        if (app != null) {
            app.screen = mainTab;
            app.setScreen(mainTab);
            app.initaliseInputProcessors();
            mainTab.resize(Main.getWidth(), Main.getHeight());
        }
    }
}
