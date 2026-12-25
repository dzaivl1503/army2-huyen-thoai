package web;

import com.github.xpenatan.gdx.backends.teavm.TeaApplication;
import com.github.xpenatan.gdx.backends.teavm.TeaApplicationConfiguration;
import screen.ScreenManager;

/**
 * Entry point trinh duyet Web (TeaVM) full-viewport kieu play.army2pro.xyz:
 * - Full 100vw x 100vh tu dong co gian theo cua so trinh duyet va toan man hinh
 * - HiDPI physical pixels + tat antialiasing de pixel-art sac net tung diem anh
 */
public class TeaVMLauncher {
    public static void main(String[] args) {
        TeaApplicationConfiguration config = new TeaApplicationConfiguration("canvas");
        config.width = 0;
        config.height = 0;
        config.padHorizontal = 0;
        config.padVertical = 0;
        config.usePhysicalPixels = true;
        config.antialiasing = false;
        config.alpha = false;
        config.stencil = false;
        config.powerPreference = "high-performance";
        config.showDownloadLogs = false;
        config.storagePrefix = "army2_web_";
        config.localStoragePrefix = "army2_rms_";

        new TeaApplication(ScreenManager.instance.gameScreen, config);
    }
}
