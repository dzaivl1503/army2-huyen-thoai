/*
 * Dong "Test captcha" trong man hinh cai dat (ModAutoForm) de chay che do test 3 dang captcha
 * khi chua co server. 0 = tat, 1 = luoi, 2 = keo hinh, 3 = xoay.
 */
package tab.tab2;

public final class SettingCaptchaTest73 extends SettingChoiceItem {

    public SettingCaptchaTest73() {
        super("Test captcha", 0, 4);
    }

    public final void a() {
        CaptchaTest73.start(this.a);
    }
}
