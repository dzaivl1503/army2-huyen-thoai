/*
 * Cau noi mang cho captcha: gui goi len server va bao client co duoc phep ve captcha hay khong.
 * Port tu CaptchaNative73 cua client tham chieu (ban J2ME goc dung lop native).
 * Chi gom 2 viec: send(byte[]) va visible().
 */
package tab.tab1;

import java.io.DataOutputStream;
import java.io.IOException;

public final class CaptchaNative73 {

    /* Lenh captcha (server -> client va client -> server dung chung ma nay). */
    public static final int CMD = -123;

    private CaptchaNative73() {
    }

    /* Gui nguyen goi tin captcha da dong goi san (byte dau tien la version = 2). */
    public static void send(byte[] byArray) throws IOException {
        if (byArray == null || byArray.length == 0) {
            throw new IOException("Captcha packet");
        }
        if (CaptchaTest73.isCapturing()) {
            CaptchaTest73.onSend(byArray);
            return;
        }
        Message message = new Message(CMD);
        DataOutputStream dataOutputStream = message.java_io_DataOutputStream_a();
        dataOutputStream.write(byArray, 0, byArray.length);
        dataOutputStream.flush();
        MessageHandler.game_MessageHandler_a().a(message);
        message.void_a();
    }

    /* Client co duoc ve captcha khong (khong ve khi dang co hop thoai / menu noi len). */
    public static boolean visible() {
        if (GameCanvas.var_game_GameHelper21_a != null) {
            return false;
        }
        if (GameCanvas.var_game_PopupMenu_a != null && GameCanvas.var_game_PopupMenu_a.var_boolean_a) {
            return false;
        }
        return true;
    }
}
