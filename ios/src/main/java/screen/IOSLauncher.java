package screen;

import com.badlogic.gdx.backends.iosrobovm.IOSApplication;
import com.badlogic.gdx.backends.iosrobovm.IOSApplicationConfiguration;
import org.robovm.apple.foundation.NSAutoreleasePool;
import org.robovm.apple.uikit.UIApplication;
import org.robovm.apple.uikit.UISceneConfiguration;
import org.robovm.apple.uikit.UISceneConnectionOptions;
import org.robovm.apple.uikit.UISceneSession;
import org.robovm.objc.ObjCClass;

/**
 * Launches the iOS (RoboVM) application for Army 2.
 */
public class IOSLauncher extends IOSApplication.Delegate {
    private static volatile IOSApplication activeApp;
    private static volatile IOSLauncher activeDelegate;

    public static IOSApplication getActiveApp() {
        return activeApp;
    }

    public static IOSLauncher getActiveDelegate() {
        return activeDelegate;
    }

    @Override
    public IOSApplication createApplication() {
        IOSApplicationConfiguration configuration = new IOSApplicationConfiguration();
        configuration.preferredFramesPerSecond = 60;
        IOSApplication app = new IOSApplication(ScreenManager.instance.gameScreen, configuration);
        activeDelegate = this;
        activeApp = app;
        return app;
    }

    @Override
    public UISceneConfiguration getConfigurationForConnectingSceneSession(
            UIApplication application,
            UISceneSession connectingSceneSession,
            UISceneConnectionOptions options) {
        UISceneConfiguration config = new UISceneConfiguration("Default Configuration", connectingSceneSession.getRole());
        config.setDelegateClass(ArmySceneDelegate.class);
        return config;
    }

    public static void main(String[] argv) {
        NSAutoreleasePool pool = new NSAutoreleasePool();
        ObjCClass.getByType(ArmySceneDelegate.class);
        UIApplication.main(argv, null, IOSLauncher.class);
        pool.close();
    }
}
