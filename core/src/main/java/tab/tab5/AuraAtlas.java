package tab.tab5;

import javax.microedition.lcdui.Image;

/**
 * Cache toi da 12 trang atlas aura + xin anh tu server qua ket noi game.
 *
 * Client gui command GET_AURA_PAGE (-91) voi index = (k - 1) * 9 + p.
 * Server tra lai: byte index, int length, byte[] PNG.
 * Khong tai tren luong ve: getPage() chi gui yeu cau va tra null cho frame do.
 * Trang p4 duoc to tim MOT LAN khi dua vao cache.
 */
public final class AuraAtlas {

    private static final int MAX_PAGES = 12;
    private static final long RETRY_MS = 60000L;
    private static final long LOAD_TIMEOUT_MS = 15000L;
    private static final int MAX_BYTES = 1024 * 1024;

    private static final int STATE_EMPTY = 0;
    private static final int STATE_LOADING = 1;
    private static final int STATE_READY = 2;
    private static final int STATE_FAILED = 3;

    private static final Page[] PAGES = new Page[27];
    private static final Object LOCK = PAGES;

    private static int readyCount = 0;

    private AuraAtlas() {
    }

    /**
     * Tra ve anh trang atlas da cache, hoac null neu chua san sang.
     * Lan goi dau se gui yeu cau tai ngam, khong block luong ve.
     */
    public static Image getPage(int k, int p) {
        if (k < 1 || k > 3 || p < 0 || p > 8) {
            return null;
        }
        int index = (k - 1) * 9 + p;
        long now = System.currentTimeMillis();

        synchronized (LOCK) {
            Page page = PAGES[index];
            if (page != null && page.state == STATE_READY && page.image != null) {
                page.lastUse = now;
                return page.image;
            }
            if (page != null) {
                if (page.state == STATE_LOADING) {
                    if (now - page.loadStart >= LOAD_TIMEOUT_MS) {
                        page.state = STATE_FAILED;
                        page.retryAt = now + RETRY_MS;
                    }
                    return null;
                }
                if (page.state == STATE_FAILED && now < page.retryAt) {
                    return null;
                }
            } else {
                page = new Page(k, p);
                PAGES[index] = page;
            }
            page.state = STATE_LOADING;
            page.loadStart = now;
            page.retryAt = 0L;
        }

        request(index);
        return null;
    }

    /**
     * Nhan anh tu server (goi tu handler command -91, chay tren network thread).
     * length <= 0 nghia la server khong co file -> danh dau loi.
     */
    public static void onPageReceived(int index, byte[] data, int length) {
        if (index < 0 || index >= PAGES.length) {
            return;
        }
        if (length <= 0 || data == null || length > MAX_BYTES) {
            markFailed(index);
            return;
        }

        Image image = null;
        try {
            image = Image.createImage(data, 0, length);
            if (image != null && index % 9 == 4) {
                Image tinted = AuraUpgrade.tintPurple(image);
                if (tinted != null) {
                    image = tinted;
                }
            }
        } catch (Throwable ignored) {
            image = null;
        }

        synchronized (LOCK) {
            Page page = PAGES[index];
            if (page == null || page.state != STATE_LOADING) {
                return;
            }
            if (image == null) {
                page.state = STATE_FAILED;
                page.retryAt = System.currentTimeMillis() + RETRY_MS;
                return;
            }
            page.image = image;
            page.state = STATE_READY;
            page.lastUse = System.currentTimeMillis();
            readyCount++;
            trimLocked(index);
        }
    }

    /** Xoa cache (dung khi thoat game / doi server). */
    public static void reset() {
        synchronized (LOCK) {
            for (int i = 0; i < PAGES.length; i++) {
                if (PAGES[i] != null) {
                    PAGES[i].image = null;
                }
                PAGES[i] = null;
            }
            readyCount = 0;
        }
    }

    /** So trang dang co trong cache (chi trang da tai xong). */
    public static int cachedCount() {
        synchronized (LOCK) {
            return readyCount;
        }
    }

    private static void request(int index) {
        try {
            ConnectionWatchdog.game_ConnectionWatchdog_a().requestAuraPage(index);
        } catch (Throwable ignored) {
            markFailed(index);
        }
    }

    private static void markFailed(int index) {
        synchronized (LOCK) {
            Page page = PAGES[index];
            if (page == null || page.state != STATE_LOADING) {
                return;
            }
            page.state = STATE_FAILED;
            page.retryAt = System.currentTimeMillis() + RETRY_MS;
        }
    }

    /** Loai trang it dung nhat khi cache vuot 12 trang. */
    private static void trimLocked(int keepIndex) {
        while (readyCount > MAX_PAGES) {
            int victim = -1;
            long oldest = Long.MAX_VALUE;
            for (int i = 0; i < PAGES.length; i++) {
                Page page = PAGES[i];
                if (i == keepIndex || page == null || page.state != STATE_READY || page.image == null) {
                    continue;
                }
                if (page.lastUse < oldest) {
                    oldest = page.lastUse;
                    victim = i;
                }
            }
            if (victim < 0) {
                return;
            }
            PAGES[victim].image = null;
            PAGES[victim].state = STATE_EMPTY;
            PAGES[victim].lastUse = 0L;
            readyCount--;
        }
    }

    private static final class Page {
        final int k;
        final int p;
        int state;
        Image image;
        long lastUse;
        long loadStart;
        long retryAt;

        Page(int k, int p) {
            this.k = k;
            this.p = p;
            this.state = STATE_EMPTY;
        }
    }
}
