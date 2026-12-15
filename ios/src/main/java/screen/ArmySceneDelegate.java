package screen;

import com.badlogic.gdx.backends.iosrobovm.IOSApplication;
import org.robovm.apple.coregraphics.CGRect;
import org.robovm.apple.uikit.UIApplication;
import org.robovm.apple.uikit.UIScene;
import org.robovm.apple.uikit.UISceneConnectionOptions;
import org.robovm.apple.uikit.UISceneSession;
import org.robovm.apple.uikit.UIViewController;
import org.robovm.apple.uikit.UIWindow;
import org.robovm.apple.uikit.UIWindowScene;
import org.robovm.apple.uikit.UIWindowSceneDelegateAdapter;
import org.robovm.objc.annotation.CustomClass;

/**
 * UIScene lifecycle delegate required by iOS 27 SDK to attach the LibGDX UIWindow
 * to the active UIWindowScene and forward scene lifecycle events.
 */
@CustomClass(value = "ArmySceneDelegate", preload = true)
public class ArmySceneDelegate extends UIWindowSceneDelegateAdapter {
    private UIWindow window;

    @Override
    public UIWindow getWindow() {
        return this.window;
    }

    @Override
    public void setWindow(UIWindow window) {
        this.window = window;
    }

    @Override
    public void willConnect(UIScene scene, UISceneSession session, UISceneConnectionOptions connectionOptions) {
        if (!(scene instanceof UIWindowScene)) {
            return;
        }
        UIWindowScene windowScene = (UIWindowScene) scene;
        IOSApplication app = IOSLauncher.getActiveApp();
        if (app == null) {
            return;
        }

        UIWindow appWindow = app.getUIWindow();
        UIViewController rootController = app.getUIViewController();
        CGRect bounds = windowScene.getCoordinateSpace().getBounds();

        if (appWindow != null) {
            appWindow.setWindowScene(windowScene);
            appWindow.setFrame(bounds);
            if (rootController != null) {
                if (appWindow.getRootViewController() == null) {
                    appWindow.setRootViewController(rootController);
                }
                if (rootController.getView() != null) {
                    rootController.getView().setFrame(bounds);
                    rootController.getView().setNeedsLayout();
                    rootController.getView().layoutIfNeeded();
                }
            }
            this.window = appWindow;
            appWindow.makeKeyAndVisible();
            appWindow.layoutIfNeeded();
        } else {
            UIWindow created = new UIWindow(windowScene);
            created.setFrame(bounds);
            if (rootController != null) {
                created.setRootViewController(rootController);
                if (rootController.getView() != null) {
                    rootController.getView().setFrame(bounds);
                }
            }
            this.window = created;
            created.makeKeyAndVisible();
            created.layoutIfNeeded();
        }
    }

    @Override
    public void sceneDidBecomeActive(UIScene scene) {
        IOSLauncher delegate = IOSLauncher.getActiveDelegate();
        if (delegate != null) {
            delegate.didBecomeActive(UIApplication.getSharedApplication());
        }
    }

    @Override
    public void sceneWillEnterForeground(UIScene scene) {
        IOSLauncher delegate = IOSLauncher.getActiveDelegate();
        if (delegate != null) {
            delegate.willEnterForeground(UIApplication.getSharedApplication());
        }
    }

    @Override
    public void sceneWillResignActive(UIScene scene) {
        IOSLauncher delegate = IOSLauncher.getActiveDelegate();
        if (delegate != null) {
            delegate.willResignActive(UIApplication.getSharedApplication());
        }
    }
}
