package screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.viewport.StretchViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import lib.LibGDXFloatingButton;
import lib.MapKey;
import lib.NetRequest;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * LibGDX ApplicationListener full-viewport kieu play.army2pro.xyz:
 * - PC ngang (landscape): scale pixel nguyen 2x/3x sac net toan cua so, mac dinh an ban phim ao
 *   de choi full man hinh rong (bam F9 hoac nut Phim ao de bat/tat bat ky luc nao).
 * - Mobile / doc (portrait): rong ao ~390px + tu dong bat ban phim ao cam ung.
 * - Toa do chuot/cam ung tinh truc tiep bang canvas.getBoundingClientRect() -> chinh xac 100%.
 */
public class Main extends Game {
    public static Main instance;
    public InputMultiplexer inputMultiplexer;
    private MyInputProcessor inputProcessor;
    private static int WIDTH = 640;
    private static int HEIGHT = 360;
    public static final int KEYPAD_TOTAL_HEIGHT = 300;
    public static NetRequest netRequest;
    public IMainTab screen;

    public OrthographicCamera camera;
    public Viewport viewport;
    public LibGDXFloatingButton floatingButton;
    public static Thread renderThread;
    private static tab.tab1.ArmyArchiveLoader coreArchive;
    private static int safeTopInset = 0;
    private static boolean pointerHooked = false;

    @JSFunctor
    public interface PointerCb extends JSObject {
        void call(int type, float nx, float ny);
    }

    @JSFunctor
    public interface VoidCb extends JSObject {
        void call();
    }

    @JSFunctor
    public interface HitTestCb extends JSObject {
        int call(float nx, float ny);
    }

    @JSBody(script = "return !!window.army2InputOpen;")
    public static native boolean isWebInputOpen();

    @JSBody(script = "return window.innerWidth || 1280;")
    public static native int getCssWidth();

    @JSBody(script = "return window.innerHeight || 720;")
    public static native int getCssHeight();

    @JSBody(script = "return ('ontouchstart' in window) || (navigator.maxTouchPoints > 0);")
    public static native boolean isTouchDevice();

    @JSBody(params = {"cb"}, script =
            "window.army2ToggleKeypad = function() { cb(); };")
    private static native void exposeToggleKeypad(VoidCb cb);

    @JSBody(params = {"cb", "hitTestCb"}, script =
            "var c = document.getElementById('canvas');"
            + "if (!c) return;"
            + "var down = false;"
            + "var lastTouchNorm = null;"
            + "function normXY(clientX, clientY) {"
            + "  var r = c.getBoundingClientRect();"
            + "  if (r.width <= 0 || r.height <= 0) return null;"
            + "  var nx = (clientX - r.left) / r.width;"
            + "  var ny = (clientY - r.top) / r.height;"
            + "  if (nx < 0) nx = 0; else if (nx > 1) nx = 1;"
            + "  if (ny < 0) ny = 0; else if (ny > 1) ny = 1;"
            + "  return [nx, ny];"
            + "}"
            + "function norm(ev) { return normXY(ev.clientX, ev.clientY); }"
            + "function tryPrime(p) {"
            + "  if (!p || window.army2InputOpen) return;"
            + "  try {"
            + "    var mode = hitTestCb(p[0], p[1]);"
            + "    if (mode >= 0 && typeof window.army2PrimeInput === 'function') {"
            + "      window.army2PrimeInput(mode);"
            + "    }"
            + "  } catch(e) {}"
            + "}"
            + "c.addEventListener('pointerdown', function(ev) {"
            + "  if (window.army2InputOpen) return;"
            + "  if (ev.pointerType === 'mouse' && ev.button !== 0) return;"
            + "  c.focus();"
            + "  down = true;"
            + "  try { c.setPointerCapture(ev.pointerId); } catch(e) {}"
            + "  var p = norm(ev);"
            + "  if (p) {"
            + "    lastTouchNorm = p;"
            + "    cb(0, p[0], p[1]);"
            + "  }"
            + "});"
            + "c.addEventListener('pointermove', function(ev) {"
            + "  if (!down || window.army2InputOpen) return;"
            + "  var p = norm(ev);"
            + "  if (p) {"
            + "    lastTouchNorm = p;"
            + "    cb(1, p[0], p[1]);"
            + "  }"
            + "});"
            + "function endPtr(ev) {"
            + "  if (!down) return;"
            + "  down = false;"
            + "  try { c.releasePointerCapture(ev.pointerId); } catch(e) {}"
            + "  var p = norm(ev);"
            + "  if (p) {"
            + "    lastTouchNorm = p;"
            + "    if (ev.type === 'pointerup') tryPrime(p);"
            + "    cb(2, p[0], p[1]);"
            + "  }"
            + "}"
            + "c.addEventListener('pointerup', endPtr);"
            + "c.addEventListener('pointercancel', endPtr);"
            + "c.addEventListener('touchend', function(ev) {"
            + "  if (window.army2InputOpen) return;"
            + "  var t = (ev.changedTouches && ev.changedTouches.length > 0) ? ev.changedTouches[0] : null;"
            + "  var p = t ? normXY(t.clientX, t.clientY) : lastTouchNorm;"
            + "  if (p) tryPrime(p);"
            + "}, {passive: true});")
    private static native void hookPointerEvents(PointerCb cb, HitTestCb hitTestCb);

    public static int getSafeTopInset() {
        return safeTopInset;
    }

    public static boolean isIOS() {
        return false;
    }

    /** Tra ve true neu dang chay giao dien ngang PC (full widescreen, khong can ban phim ao). */
    public static boolean isDesktopLandscape() {
        int cw = getCssWidth();
        int ch = getCssHeight();
        return cw >= 768 && cw >= ch;
    }

    public static void updateVirtualSize(int screenWidth, int screenHeight) {
        int cssW = getCssWidth();
        int cssH = getCssHeight();
        if (cssW <= 0) cssW = screenWidth;
        if (cssH <= 0) cssH = screenHeight;
        if (cssW <= 0 || cssH <= 0) {
            WIDTH = 640;
            HEIGHT = 360;
            return;
        }

        if (cssW >= 768 && cssW >= cssH) {
            // PC Widescreen full-viewport: scale pixel nguyen (2x tren 1080p/768p, 3x tren 4K)
            // -> sprite & chu 100% sac net (khong le pixel), rong thoai mai nhu play.army2pro.xyz
            int scale = 2;
            if (cssH >= 1200) scale = 3;
            else if (cssH < 520) scale = 1;
            WIDTH = Math.max(420, Math.round((float) cssW / scale));
            HEIGHT = Math.max(260, Math.round((float) cssH / scale));
        } else {
            // Mobile / cua so doc: rong ao 390px giong APK/IPA chuan
            float targetWidth = 390.0f;
            float aspect = (float) cssH / (float) cssW;
            WIDTH = Math.round(targetWidth);
            HEIGHT = Math.max(520, Math.min(860, Math.round(targetWidth * aspect)));
        }
    }

    public static boolean isRenderThread() {
        return true;
    }

    @Override
    public void create() {
        renderThread = Thread.currentThread();
        instance = this;
        netRequest = new NetRequest();

        int pWidth = Gdx.graphics.getWidth();
        int pHeight = Gdx.graphics.getHeight();
        if (pWidth <= 0) pWidth = getCssWidth();
        if (pHeight <= 0) pHeight = getCssHeight();
        updateVirtualSize(pWidth, pHeight);

        this.camera = new OrthographicCamera();
        this.camera.setToOrtho(true, WIDTH, HEIGHT);
        this.viewport = new StretchViewport(WIDTH, HEIGHT, camera);
        this.viewport.update(pWidth, pHeight, true);
        this.camera.setToOrtho(true, WIDTH, HEIGHT);
        this.camera.position.set(WIDTH / 2f, HEIGHT / 2f, 0);
        this.camera.update();

        MapKey.load();
        initEncryptedArchive();
        floatingButton = null;

        exposeToggleKeypad(() -> ScreenManager.instance.toggleKeypad());

        if (!pointerHooked) {
            pointerHooked = true;
            hookPointerEvents((type, nx, ny) -> {
                IMainTab sc = this.screen;
                if (sc == null) return;
                int x = Math.round(nx * WIDTH);
                int y = Math.round(ny * HEIGHT);
                if (type == 0) {
                    sc.pointerPressed(x, y);
                } else if (type == 1) {
                    sc.pointerDragged(x, y);
                } else {
                    sc.pointerReleased(x, y);
                }
            }, (nx, ny) -> {
                int x = Math.round(nx * WIDTH);
                int y = Math.round(ny * HEIGHT);
                return tab.tab1.ArmyTab.hitTestWebInputMode(x, y);
            });
        }

        ScreenManager.instance.switchToTab(0);
    }

    private static void initEncryptedArchive() {
        byte[] raw = null;
        try {
            if (Gdx.files != null && Gdx.files.internal("r.dat").exists()) {
                raw = Gdx.files.internal("r.dat").readBytes();
            } else if (Gdx.files != null && Gdx.files.classpath("r.dat").exists()) {
                raw = Gdx.files.classpath("r.dat").readBytes();
            }
        } catch (Throwable ignored) {
        }
        if (raw == null) {
            try (InputStream is = Main.class.getResourceAsStream("/r.dat")) {
                if (is != null) {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    byte[] buf = new byte[4096];
                    int r;
                    while ((r = is.read(buf)) > 0) baos.write(buf, 0, r);
                    raw = baos.toByteArray();
                }
            } catch (Throwable ignored) {
            }
        }
        if (raw != null && raw.length > 0) {
            coreArchive = tab.tab1.ArmyArchiveLoader.initFromBytes(raw);
        } else {
            coreArchive = tab.tab1.ArmyArchiveLoader.getDefault();
        }
    }

    public static byte[] getEncryptedAssetBytes(String path) {
        if (path == null || path.isEmpty()) return null;
        tab.tab1.ArmyArchiveLoader arc = coreArchive;
        if (arc == null) {
            arc = tab.tab1.ArmyArchiveLoader.getDefault();
            coreArchive = arc;
        }
        if (arc != null && arc.isValid()) {
            return arc.loadResourceBytes(path);
        }
        return null;
    }

    public static Texture loadTextureFromArchiveOrFiles(String path) {
        if (path == null || path.isEmpty()) return null;
        try {
            byte[] data = getEncryptedAssetBytes(path);
            if (data != null && data.length > 0) {
                Pixmap pm = new Pixmap(data, 0, data.length);
                Texture tex = new Texture(pm);
                tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                pm.dispose();
                return tex;
            }
        } catch (Throwable ignored) {
        }
        String clean = path.startsWith("/") ? path.substring(1) : path;
        try {
            if (Gdx.files != null && Gdx.files.internal(clean).exists()) {
                Texture tex = new Texture(Gdx.files.internal(clean));
                tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                return tex;
            }
            if (Gdx.files != null && Gdx.files.classpath(clean).exists()) {
                Texture tex = new Texture(Gdx.files.classpath(clean));
                tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                return tex;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public InputStream getResourceAsStream(String path) {
        if (path == null) return null;
        tab.tab1.ArmyArchiveLoader arc = coreArchive;
        if (arc != null && arc.isValid()) {
            InputStream packed = arc.openResourceStream(path);
            if (packed != null) {
                return packed;
            }
        }
        if (path.startsWith("/")) {
            path = path.substring(1);
        }
        try {
            if (Gdx.files != null && Gdx.files.internal(path).exists()) {
                return Gdx.files.internal(path).read();
            }
            if (Gdx.files != null && Gdx.files.classpath(path).exists()) {
                return Gdx.files.classpath(path).read();
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public String readResource(String resourcePath) {
        try (InputStream isLoad = getResourceAsStream(resourcePath)) {
            if (isLoad != null) {
                return readStream(isLoad);
            }
        } catch (IOException ignored) {
        }
        return "";
    }

    public static String readStream(InputStream inputStream) throws IOException {
        StringBuilder sb = new StringBuilder();
        byte[] buffer = new byte[1024];
        int bytesRead;
        while ((bytesRead = inputStream.read(buffer)) != -1) {
            sb.append(new String(buffer, 0, bytesRead, StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    public static int getWidth() {
        return WIDTH;
    }

    public static int getHeight() {
        return HEIGHT;
    }

    @Override
    public void render() {
        if (viewport != null) {
            viewport.apply(false);
        }
        if (getScreen() != null) {
            getScreen().render(Gdx.graphics.getDeltaTime());
        }
    }

    public void initaliseInputProcessors() {
        this.inputMultiplexer = new InputMultiplexer();
        Gdx.input.setInputProcessor(this.inputMultiplexer);
        this.inputProcessor = new MyInputProcessor();
        this.inputMultiplexer.addProcessor(this.inputProcessor);
    }

    @Override
    public void dispose() {
        if (getScreen() != null) {
            getScreen().dispose();
        }
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;
        updateVirtualSize(width, height);
        if (viewport != null) {
            viewport.setWorldSize(WIDTH, HEIGHT);
            viewport.update(width, height, true);
        }
        if (camera != null) {
            camera.setToOrtho(true, WIDTH, HEIGHT);
            camera.position.set(WIDTH / 2f, HEIGHT / 2f, 0);
            camera.update();
        }
        if (getScreen() != null) {
            getScreen().resize(WIDTH, HEIGHT);
        }
    }

    @Override
    public void pause() {
        if (getScreen() != null) {
            getScreen().pause();
        }
    }

    @Override
    public void resume() {
        if (getScreen() != null) {
            getScreen().resume();
        }
    }

    private int mapWebKey(int keycode) {
        if (keycode == Input.Keys.ESCAPE) return -7;
        return MapKey.map(keycode);
    }

    public class MyInputProcessor implements InputProcessor {
        @Override
        public boolean keyDown(int keycode) {
            if (isWebInputOpen()) {
                return false;
            }
            if (keycode == Input.Keys.F9) {
                ScreenManager.instance.toggleKeypad();
                return true;
            }
            if (screen == null) return false;
            int k = mapWebKey(keycode);
            if (k != 0) {
                screen.keyPressed(k);
                return true;
            }
            return false;
        }

        @Override
        public boolean keyUp(int keycode) {
            if (isWebInputOpen()) {
                return false;
            }
            if (screen == null) return false;
            int k = mapWebKey(keycode);
            if (k != 0) {
                screen.keyReleased(k);
                return true;
            }
            return false;
        }

        @Override
        public boolean keyTyped(char character) {
            if (isWebInputOpen()) {
                return false;
            }
            if (screen == null) return false;
            if (character >= 32 && character < 127) {
                boolean handledByKeyDown = (character >= 'a' && character <= 'z')
                        || (character >= 'A' && character <= 'Z')
                        || (character >= '0' && character <= '9')
                        || character == ' ' || character == '.' || character == '-' || character == '_';
                if (!handledByKeyDown) {
                    screen.keyPressed(character);
                    screen.keyReleased(character);
                    return true;
                }
            }
            return false;
        }

        @Override public boolean touchDown(int screenX, int screenY, int pointer, int button) { return false; }
        @Override public boolean touchUp(int screenX, int screenY, int pointer, int button) { return false; }
        @Override public boolean touchCancelled(int screenX, int screenY, int pointer, int button) { return false; }
        @Override public boolean touchDragged(int screenX, int screenY, int pointer) { return false; }
        @Override public boolean mouseMoved(int screenX, int screenY) { return false; }
        @Override public boolean scrolled(float amountX, float amountY) { return false; }
    }
}
