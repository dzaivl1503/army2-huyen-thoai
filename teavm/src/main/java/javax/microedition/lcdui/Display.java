package javax.microedition.lcdui;

import com.badlogic.gdx.Gdx;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

import javax.microedition.midlet.MIDlet;

/**
 * Display ban Web (TeaVM):
 * - Goi truc tiep HTML input overlay (#army2-input-overlay / window.army2OpenInput)
 *   de bat ban phim ao tren dien thoai (iOS Safari, Android Chrome) va PC.
 * - Khong boc Gdx.app.postRunnable de giu nguyen tinh dong bo va ket noi muot voi
 *   co che prime focus trong user gesture.
 */
public class Display {
    private static Display instance;
    private Displayable currentDisplayable;

    @JSFunctor
    public interface OkCb extends JSObject {
        void call(String text);
    }

    @JSFunctor
    public interface CancelCb extends JSObject {
        void call();
    }

    @JSBody(params = {"title", "initial", "maxLen", "mode", "onOk", "onCancel"}, script =
            "if (typeof window.army2OpenInput === 'function') {"
            + "  window.army2OpenInput(title, initial, maxLen, mode, onOk, onCancel);"
            + "  return true;"
            + "}"
            + "return false;")
    private static native boolean jsOpenInput(String title, String initial, int maxLen, int mode,
                                              OkCb onOk, CancelCb onCancel);

    @JSBody(params = {"title", "initial"}, script =
            "var r = window.prompt(title || 'Nhập nội dung', initial || '');"
            + "return r;")
    private static native String jsPromptFallback(String title, String initial);

    @JSBody(params = {"duration"}, script =
            "try { if (navigator && navigator.vibrate) navigator.vibrate(duration); } catch(e) {}")
    private static native void jsVibrate(int duration);

    public static Display getDisplay(MIDlet m) {
        if (instance == null) {
            instance = new Display();
        }
        return instance;
    }

    public void setCurrent(Displayable nextDisplayable) {
        this.currentDisplayable = nextDisplayable;
        if (nextDisplayable instanceof TextBox) {
            final TextBox textBox = (TextBox) nextDisplayable;
            String title = textBox.getTitle();
            int constraints = textBox.getConstraints();
            int mode = 0;
            if ((constraints & TextBox.PASSWORD) != 0) {
                mode = 2;
            } else if ((constraints & TextBox.NUMERIC) != 0 || (constraints & TextBox.PHONENUMBER) != 0) {
                mode = 1;
            }
            if (title == null || title.trim().isEmpty()) {
                if (mode == 2) {
                    title = "Nhập mật khẩu";
                } else if (mode == 1) {
                    title = "Nhập số";
                } else {
                    title = "Nhập nội dung";
                }
            }
            String initial = textBox.getString();
            if (initial == null) initial = "";
            int maxLen = textBox.getMaxSize();
            if (maxLen <= 0) maxLen = 500;

            boolean opened = false;
            try {
                opened = jsOpenInput(title, initial, maxLen, mode,
                        text -> {
                            String safe = text != null ? text : "";
                            textBox.setString(safe);
                            CommandListener cl = textBox.getCommandListener();
                            if (cl != null) {
                                cl.commandAction(new Command("OK", Command.OK, 0), textBox);
                            }
                        },
                        () -> {
                            CommandListener cl = textBox.getCommandListener();
                            if (cl != null) {
                                cl.commandAction(new Command("Cancel", Command.CANCEL, 0), textBox);
                            }
                        });
            } catch (Throwable ignored) {
            }

            if (!opened) {
                try {
                    String res = jsPromptFallback(title, initial);
                    CommandListener cl = textBox.getCommandListener();
                    if (res != null) {
                        textBox.setString(res);
                        if (cl != null) {
                            cl.commandAction(new Command("OK", Command.OK, 0), textBox);
                        }
                    } else if (cl != null) {
                        cl.commandAction(new Command("Cancel", Command.CANCEL, 0), textBox);
                    }
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public Displayable getCurrent() {
        return currentDisplayable;
    }

    public void vibrate(int duration) {
        try {
            jsVibrate(duration);
        } catch (Throwable ignored) {
        }
    }

    public void callSerially(Runnable r) {
        if (r != null) {
            if (Gdx.app != null) {
                Gdx.app.postRunnable(r);
            } else {
                r.run();
            }
        }
    }

    public boolean isColor() { return true; }
    public int numColors() { return 65536; }
    public int numAlphaLevels() { return 256; }
}
