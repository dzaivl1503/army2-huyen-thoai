package tab.tab5;

/**
 * Luu tru IP, Port va URL server duoi dang mang byte da ma hoa XorShift32 + CBC feedback.
 * Khong co chuoi IP hay so port tho nao ton tai trong bytecode hoac Constant Pool.
 */
public final class EndpointVault {

    private static final byte[] ENC_HOST = {
        -45, 87, -10, 30, -28, 81, 43, -124, -85, 103, 95, -21, -118, 15
    };
    private static final byte[] ENC_SV_URL = {
        118, -21, 28, 60, -100, -63, -80, -111, -13, -70, 78, -125, 80, -9, 125,
        -72, -11, 35, -35, -121, 4, 60, 78, 58, -30, -111, -112, 90
    };

    private static final int SEED_HOST = 0x5521E84F;
    private static final int SEED_SV_URL = 0xF7DF2BC4;
    private static final int PORT_A = 0x6A06D737;
    private static final int PORT_B = 0x535004AD;
    private static final int PORT_C = 0x395688E1;

    private static volatile String cachedHost = null;
    private static volatile String cachedSvUrl = null;

    private EndpointVault() {
    }

    // Che do test local: bat LOCAL_TEST = true de ket noi 127.0.0.1:19129
    // Doi thanh false khi build ban production dung IP/Port goc ben duoi.
    private static final boolean LOCAL_TEST = false;
    private static final String LOCAL_HOST = "127.0.0.1";
    private static final int LOCAL_PORT = 19129;

    public static String getHost() {
        if (LOCAL_TEST) {
            return LOCAL_HOST;
        }
        String h = cachedHost;
        if (h == null) {
            h = decode(ENC_HOST, SEED_HOST);
            cachedHost = h;
        }
        return h;
    }

    public static int getPort() {
        if (LOCAL_TEST) {
            return LOCAL_PORT;
        }
        return (PORT_A ^ PORT_B) - PORT_C;
    }

    public static String getHostPort() {
        return getHost() + ":" + getPort();
    }

    public static String getSvUrl() {
        String u = cachedSvUrl;
        if (u == null) {
            u = decode(ENC_SV_URL, SEED_SV_URL);
            cachedSvUrl = u;
        }
        return u;
    }

    private static String decode(byte[] enc, int seed) {
        int st = seed;
        char[] out = new char[enc.length];
        for (int i = 0; i < enc.length; i++) {
            st ^= (st << 13);
            st ^= (st >>> 17);
            st ^= (st << 5);
            int mask = (st + i * 0x5B + 0xA7) & 0xFF;
            int b = enc[i] & 0xFF;
            out[i] = (char) ((b ^ mask) & 0xFF);
            st = (st * 0x45D9F3B) ^ (b << 8) ^ (i * 131);
        }
        return new String(out);
    }
}
