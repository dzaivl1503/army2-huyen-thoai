package tab.tab1;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import org.teavm.jso.JSBody;
import screen.IGameTab;
import screen.Main;
import screen.ScreenChild;

import javax.microedition.lcdui.Graphics;

/**
 * ArmyTab full-viewport cho Web (TeaVM) kieu play.army2pro.xyz:
 * - Chay TerrainMidlet + RemoteImageManager.bootstrapStartup() trong luong async rieng
 * - Mac dinh AN ban phim ao tren PC man hinh rong (full 100% man hinh game) va BAT tren Mobile doc
 * - Cho phep bat/tat ban phim ao dong bat ky luc nao (F9 hoac nut Phim ao) va tu resize gameCanvas
 */
public class ArmyTab implements Screen, InputProcessor, IGameTab {
    public static ArmyTab instance;
    public GameCanvas gameCanvas;
    public boolean isCreated;
    private volatile boolean bootReady = false;
    private volatile boolean bootStarted = false;
    private volatile String bootError = null;
    private Graphics graphics;
    public ScreenChild screenChild;
    public ArmyKeypad keypad;

    public ArmyTab() {
        instance = this;
    }

    @JSBody(params = {"msg"}, script = "console.log(msg);")
    private static native void jsLog(String msg);

    @JSBody(params = {"text"}, script =
            "var el = document.getElementById('status');"
            + "if (el) { el.textContent = text; el.style.display = text ? 'block' : 'none'; }")
    private static native void setHtmlStatus(String text);

    @JSBody(params = {"text"}, script =
            "var el = document.getElementById('error');"
            + "if (el) { el.textContent = text; }")
    private static native void setHtmlError(String text);

    private int calcGameHeight(int totalH) {
        if (keypad != null && keypad.isVisible) {
            return Math.max(220, totalH - ArmyKeypad.KEYPAD_TOTAL_HEIGHT);
        }
        return Math.max(220, totalH);
    }

    @Override
    public void show() {
        GameCanvas.var_int_safeTop = Main.getSafeTopInset();
        GameCanvas.var_boolean_isIOS = Main.isIOS();
        if (!isCreated) {
            instance = this;
            SpriteBatch batch = new SpriteBatch();
            graphics = new Graphics(batch);
            isCreated = true;
        }
        if (!bootStarted) {
            bootStarted = true;
            setHtmlStatus("Đang kết nối máy chủ & tải tài nguyên...");
            new Thread(() -> {
                try {
                    jsLog("[Army2Web] Dang ket noi WebSocket va tai tai nguyen bao ve...");
                    TerrainMidlet midlet = new TerrainMidlet();
                    midlet.startApp();
                    GameCanvas gc = TerrainMidlet.canvas != null ? TerrainMidlet.canvas : GameCanvas.var_game_GameCanvas_a;
                    if (gc == null) {
                        gc = new GameCanvas();
                    }
                    ArmyKeypad kp = new ArmyKeypad();
                    // Tren PC ngang: an ban phim ao de choi full man hinh rong giong play.army2pro.xyz
                    kp.isVisible = !Main.isDesktopLandscape();
                    this.keypad = kp;

                    int w = Main.getWidth();
                    int h = Main.getHeight();
                    int gameH = calcGameHeight(h);
                    GameCanvas.var_int_b = w;
                    GameCanvas.var_int_c = gameH;
                    GameCanvas.var_int_d = w / 2;
                    GameCanvas.var_int_e = gameH / 2;
                    gc.sizeChanged(w, gameH);
                    kp.updatePosition(w, h);

                    this.gameCanvas = gc;
                    this.bootReady = true;
                    setHtmlStatus("");
                    jsLog("[Army2Web] San sang choi! (" + w + "x" + gameH + ", keypad=" + kp.isVisible + ")");
                } catch (Throwable t) {
                    bootError = String.valueOf(t);
                    setHtmlStatus("");
                    setHtmlError("Không tải được game: " + bootError);
                    jsLog("[Army2Web] Loi khoi dong: " + bootError);
                    t.printStackTrace();
                }
            }, "web-boot").start();
        }
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        if (Main.instance != null && Main.instance.camera != null) {
            Main.instance.camera.position.set(Main.getWidth() / 2f, Main.getHeight() / 2f, 0);
            Main.instance.camera.update();
            this.graphics.graphics.setProjectionMatrix(Main.instance.camera.combined);
        }

        if (!bootReady) {
            return;
        }

        if (screenChild != null && screenChild.isVisible()) {
            screenChild.render();
        } else if (graphics != null) {
            try {
                this.graphics.begin();
                this.graphics.resetTranslate();
                this.graphics.resetClip();
                if (gameCanvas != null) {
                    gameCanvas.paint(this.graphics);
                }
                if (keypad != null && keypad.isVisible) {
                    this.graphics.resetTranslate();
                    this.graphics.resetClip();
                    keypad.paint(this.graphics);
                }
            } catch (Throwable t) {
                t.printStackTrace();
            } finally {
                try {
                    this.graphics.end();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    @Override
    public void resize(int width, int height) {
        if (Main.instance != null && Main.instance.camera != null) {
            Main.instance.camera.setToOrtho(true, width, height);
            Main.instance.camera.position.set(width / 2f, height / 2f, 0);
            Main.instance.camera.update();
        }
        int gameH = calcGameHeight(height);
        GameCanvas.var_int_b = width;
        GameCanvas.var_int_c = gameH;
        GameCanvas.var_int_d = width / 2;
        GameCanvas.var_int_e = gameH / 2;
        GameCanvas.var_int_safeTop = Main.getSafeTopInset();
        GameCanvas.var_boolean_isIOS = Main.isIOS();
        if (gameCanvas != null) {
            gameCanvas.sizeChanged(width, gameH);
        }
        if (keypad != null) {
            keypad.updatePosition(width, height);
        }
        if (screenChild != null && screenChild.isVisible()) {
            screenChild.resize(width, height);
        }
    }

    @Override public void pause() {}
    @Override public void resume() {}
    @Override public void hide() {}
    @Override public void dispose() {}

    @Override
    public void keyPressed(int k) {
        if (bootReady && gameCanvas != null) {
            gameCanvas.keyPressed(k);
        }
    }

    @Override
    public void keyReleased(int k) {
        if (bootReady && gameCanvas != null) {
            gameCanvas.keyReleased(k);
        }
    }

    @Override
    public void pointerPressed(int x, int y) {
        if (!bootReady) return;
        if (keypad != null && keypad.isVisible) {
            int gameH = calcGameHeight(Main.getHeight());
            if (y >= gameH && keypad.onTouchDown(x, y)) {
                return;
            }
        }
        if (gameCanvas != null) {
            gameCanvas.pointerPressed(x, y);
        }
    }

    @Override
    public void pointerReleased(int x, int y) {
        if (!bootReady) return;
        if (keypad != null && keypad.isVisible) {
            if (keypad.onTouchUp(x, y)) {
                return;
            }
        }
        if (gameCanvas != null) {
            gameCanvas.pointerReleased(x, y);
        }
    }

    @Override
    public void pointerDragged(int x, int y) {
        if (!bootReady) return;
        if (keypad != null && keypad.isVisible) {
            if (keypad.onTouchDragged(x, y)) {
                return;
            }
        }
        if (gameCanvas != null) {
            gameCanvas.pointerDragged(x, y);
        }
    }

    @Override public boolean keyDown(int keycode) { return false; }
    @Override public boolean keyUp(int keycode) { return false; }
    @Override public boolean keyTyped(char character) { return false; }
    @Override public boolean touchDown(int screenX, int screenY, int pointer, int button) { return false; }
    @Override public boolean touchUp(int screenX, int screenY, int pointer, int button) { return false; }
    @Override public boolean touchCancelled(int screenX, int screenY, int pointer, int button) { return false; }
    @Override public boolean touchDragged(int screenX, int screenY, int pointer) { return false; }
    @Override public boolean mouseMoved(int screenX, int screenY) { return false; }
    @Override public boolean scrolled(float amountX, float amountY) { return false; }

    @Override
    public void toggleKeypad() {
        if (keypad != null) {
            keypad.isVisible = !keypad.isVisible;
            resize(Main.getWidth(), Main.getHeight());
        }
    }

    @Override
    public String getNick() {
        try {
            return TerrainMidlet.myInfo != null ? TerrainMidlet.myInfo.var_java_lang_String_a : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * Kiem tra dong bo ngay trong su kien cham (touchend/pointerup) xem toa do (x, y)
     * co dang bam trung o nhap lieu (MapEntity / nut chat) khong.
     * Tra ve: -1 (khong phai o nhap), 0 (text), 1 (so), 2 (mat khau).
     * Nho do iOS Safari / Android Chrome co the focus() dong bo vao <input> va bat ban phim ngay lan cham dau.
     */
    public static int hitTestWebInputMode(int x, int y) {
        ArmyTab tab = instance;
        if (tab == null || !tab.bootReady || tab.gameCanvas == null) {
            return -1;
        }
        if (tab.keypad != null && tab.keypad.isVisible) {
            int gameH = tab.calcGameHeight(Main.getHeight());
            if (y >= gameH) {
                return -1;
            }
        }
        try {
            if (GameCanvas.var_game_GameHelper10_a != null && GameCanvas.var_game_GameHelper10_a.var_boolean_a) {
                return -1;
            }
            if (GameCanvas.var_game_PopupMenu_a != null && GameCanvas.var_game_PopupMenu_a.var_boolean_a) {
                return -1;
            }
            // 1. Hop thoai nhap lieu InputScreen (chat the gioi, chat sanh, so luong, doi ten, giftcode, MK cap 2...)
            if (GameCanvas.var_game_GameHelper21_a instanceof InputScreen) {
                MapEntity f = ((InputScreen) GameCanvas.var_game_GameHelper21_a).a;
                if (f != null && x >= f.var_int_a && x <= f.var_int_a + f.var_int_c
                        && y >= f.var_int_b - 5 && y <= f.var_int_b + f.d + 5) {
                    return 0;
                }
                return -1;
            }
            // 2. Man hinh dang nhap (GameSetting)
            if (GameCanvas.var_game_BaseScreen_a instanceof GameSetting) {
                GameSetting gs = (GameSetting) GameCanvas.var_game_BaseScreen_a;
                if (gs.var_byte_a == 3) {
                    MapEntity userField = gs.var_game_MapEntity_a;
                    if (userField != null && userField.var_int_a >= 0 && userField.var_int_c > 0
                            && x >= userField.var_int_a && x <= userField.var_int_a + userField.var_int_c
                            && y >= userField.var_int_b && y <= userField.var_int_b + userField.d) {
                        return 0;
                    }
                    MapEntity passField = gs.var_game_MapEntity_b;
                    if (passField != null && passField.var_int_a >= 0 && passField.var_int_c > 0
                            && x >= passField.var_int_a && x <= passField.var_int_a + passField.var_int_c
                            && y >= passField.var_int_b && y <= passField.var_int_b + passField.d) {
                        return 2;
                    }
                }
                return -1;
            }
            // 3. Phong cho (BoardScreen): icon chat va thanh chat
            if (GameCanvas.var_game_BaseScreen_a instanceof BoardScreen) {
                int hudShift = GameCanvas.iosHudShift();
                if (x >= 30 && x <= 80 && y >= hudShift && y <= hudShift + 50) {
                    return 0;
                }
                MapEntity chatField = BoardScreen.var_game_MapEntity_a;
                if (chatField != null && x >= chatField.var_int_a && x <= chatField.var_int_a + chatField.var_int_c
                        && y >= chatField.var_int_b && y <= chatField.var_int_b + chatField.d) {
                    return 0;
                }
                return -1;
            }
            // 4. Trong tran dau (BattleScreen): nut chat tren HUD
            if (GameCanvas.var_game_BaseScreen_a instanceof BattleScreen) {
                int hudShift = GameCanvas.iosHudShift();
                if (x >= 50 && x <= 100 && y >= hudShift && y <= hudShift + 50) {
                    return 0;
                }
            }
        } catch (Throwable ignored) {
        }
        return -1;
    }

    @Override public int getWidth() { return Main.getWidth(); }
    @Override public int getHeight() { return Main.getHeight(); }
}
