package tab.tab1;

/**
 * Luu tru IP, Port va URL server duoi dang mang byte da ma hoa XorShift32 + CBC feedback.
 * Khong co chuoi IP hay so port tho nao ton tai trong bytecode hoac Constant Pool.
 */
public final class EndpointVault {

    private static final byte[] ENC_HOST = {
        -99, -111, 31, -15, 37, -12, 89, 83, -37, 86, -66, -68
    };
    private static final byte[] ENC_SV_URL = {
        19, -84, 42, 70, 2, 40, -12, -98, -60, -37, 51, -88, 110, -35, 119,
        18, -125, 120, -106, 37, 110, 117, 109, 94, 124, 100
    };

    private static final int SEED_HOST = 0x5A3C91E7;
    private static final int SEED_SV_URL = 0x3D8F4B21;
    private static final int PORT_A = 0x4C91A32F;
    private static final int PORT_B = 0x53AA6B21;
    private static final int PORT_C = 0x1F3B7D55;

    private static volatile String cachedHost = null;
    private static volatile String cachedSvUrl = null;

    private EndpointVault() {
    }

    // Che do test local: bat LOCAL_TEST = true de ket noi 127.0.0.1:14444
    // Doi thanh false khi build ban production dung IP/Port goc ben duoi.
    private static final boolean LOCAL_TEST = false;
    private static final String LOCAL_HOST = "127.0.0.1";
    private static final int LOCAL_PORT = 14444;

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
