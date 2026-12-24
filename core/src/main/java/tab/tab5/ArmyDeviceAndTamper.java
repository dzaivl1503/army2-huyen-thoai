package tab.tab5;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Random;

/**
 * Phan E & D2:
 * - Device ID on dinh dang "PC:<24hex>" hoac "MB:<24hex>" (tu thuoc tinh he dieu hanh + seed luu RMS)
 * - Anti-tamper bitmask:
 *     bit 1 (0x01): dau vet debugger / javaagent / JDWP / injector
 *     bit 2 (0x02): cau hinh proxy HTTP / HTTPS / SOCKS
 *     bit 4 (0x04): nap duoc lop framework can thiep
 *     bit 8 (0x08): archive/resource khong khop kiem tra toan ven
 * - Integrity probe (chunk archive + class/resource trong allowlist, bam SHA-256 hex viet hoa)
 */
public final class ArmyDeviceAndTamper {

    public static final int BIT_DEBUGGER_AGENT = 1;
    public static final int BIT_PROXY_CONFIG = 2;
    public static final int BIT_HOOK_FRAMEWORK = 4;
    public static final int BIT_INTEGRITY_FAIL = 8;

    private static volatile String cachedDeviceId = null;

    private ArmyDeviceAndTamper() {
    }

    private static String safeProp(String key) {
        try {
            String v = System.getProperty(key);
            return v == null ? "" : v.trim();
        } catch (Throwable t) {
            return "";
        }
    }

    public static boolean isMobileEnvironment() {
        String os = safeProp(ArmySecurityConfig.propOsName()).toLowerCase();
        String me = safeProp(ArmySecurityConfig.propMePlatform()).toLowerCase();
        if (os.indexOf("android") >= 0 || os.indexOf("ios") >= 0 || os.indexOf("iphone") >= 0) {
            return true;
        }
        if (me.length() > 0 && me.indexOf("microemu") < 0 && me.indexOf("sun") < 0 && me.indexOf("wtk") < 0) {
            return true;
        }
        return false;
    }

    /** Tao hoac lay Device ID on dinh: "PC:<24hex>" hoac "MB:<24hex>". */
    public static synchronized String getDeviceId() {
        if (cachedDeviceId != null) {
            return cachedDeviceId;
        }
        String prefix = isMobileEnvironment() ? "MB:" : "PC:";
        String osName = safeProp(ArmySecurityConfig.propOsName());
        String osArch = safeProp(ArmySecurityConfig.propOsArch());
        String userDir = normalizeDir(safeProp(ArmySecurityConfig.propUserDir()));
        String mePlat = safeProp(ArmySecurityConfig.propMePlatform());
        String installSeed = getOrCreateInstallSeed();

        String fingerprint = prefix + "|" + osName + "|" + osArch + "|" + userDir + "|" + mePlat + "|" + installSeed;
        String hash = ArmyCryptoMath.sha256HexUpper(fingerprint);
        cachedDeviceId = prefix + hash.substring(0, 24);
        return cachedDeviceId;
    }

    public static synchronized void resetCachedDeviceIdForTest() {
        cachedDeviceId = null;
    }

    private static String normalizeDir(String dir) {
        if (dir == null || dir.length() == 0) return "";
        return dir.replace('\\', '/').toLowerCase();
    }

    private static String getOrCreateInstallSeed() {
        try {
            String key = ArmySecurityConfig.rmsDeviceSeedKey();
            String saved = DataUtils.java_lang_String_a(key);
            if (saved != null && saved.length() >= 16) {
                return saved;
            }
            Random r = new Random(System.currentTimeMillis() ^ ArmyDeviceAndTamper.class.hashCode());
            byte[] raw = new byte[12];
            for (int i = 0; i < raw.length; ++i) {
                raw[i] = (byte) r.nextInt();
            }
            String hex = ArmyCryptoMath.toHexUpper(raw);
            DataUtils.a(key, hex);
            return hex;
        } catch (Throwable t) {
            return "FALLBACK-" + ArmyCryptoMath.toHexUpper(ArmyCryptoMath.sha256(
                    ArmyCryptoMath.utf8Bytes(safeProp(ArmySecurityConfig.propOsName()) + "|" + safeProp(ArmySecurityConfig.propMePlatform())), 0,
                    ArmyCryptoMath.utf8Bytes(safeProp(ArmySecurityConfig.propOsName()) + "|" + safeProp(ArmySecurityConfig.propMePlatform())).length)).substring(0, 16);
        }
    }

    /** Thu thap anti-tamper bitmask (chi bao cao co, khong tu khoa tai khoan). */
    public static int collectAntiTamperBitmask(boolean archiveValid, boolean probeOk) {
        int mask = 0;
        if (detectDebuggerOrAgent()) {
            mask |= BIT_DEBUGGER_AGENT;
        }
        if (detectProxyConfig()) {
            mask |= BIT_PROXY_CONFIG;
        }
        if (detectHookFramework()) {
            mask |= BIT_HOOK_FRAMEWORK;
        }
        if (!archiveValid || !probeOk) {
            mask |= BIT_INTEGRITY_FAIL;
        }
        return mask;
    }

    public static boolean detectDebuggerOrAgent() {
        String cmd = safeProp(ArmySecurityConfig.propSunCmd()).toLowerCase();
        String cp = safeProp(ArmySecurityConfig.propClassPath()).toLowerCase();
        String[] tok = ArmySecurityConfig.getDebuggerTokens();
        if (cmd.indexOf(tok[0]) >= 0 || cmd.indexOf(tok[1]) >= 0 || cmd.indexOf(tok[2]) >= 0) {
            return true;
        }
        if (cp.indexOf(tok[2]) >= 0 || cp.indexOf(tok[3]) >= 0 || cp.indexOf(tok[4]) >= 0) {
            return true;
        }
        return false;
    }

    public static boolean detectProxyConfig() {
        String h1 = safeProp(ArmySecurityConfig.propHttpProxy());
        String h2 = safeProp(ArmySecurityConfig.propHttpsProxy());
        String h3 = safeProp(ArmySecurityConfig.propSocksProxy());
        return h1.length() > 0 || h2.length() > 0 || h3.length() > 0;
    }

    public static boolean detectHookFramework() {
        String[] classes = ArmySecurityConfig.getHookClassNames();
        for (int i = 0; i < classes.length; ++i) {
            try {
                Class.forName(classes[i]);
                return true;
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    /**
     * Bam SHA-256 cua class/resource trong allowlist (khong bao gio doc file tuy y ngoai game).
     * Tra ve "" neu khong nam trong allowlist hoac khong doc duoc.
     */
    public static String computeProbeHash(String classProbePath) {
        if (!ArmySecurityConfig.isAllowedProbePath(classProbePath)) {
            return "";
        }
        // Uu tien doc tu archive r.dat neu co
        ArmyArchiveLoader arc = ArmyArchiveLoader.getDefault();
        if (arc != null && arc.isValid() && arc.contains(classProbePath)) {
            byte[] data = arc.loadResourceBytes(classProbePath);
            if (data != null && data.length > 0) {
                String h = ArmyCryptoMath.sha256HexUpper(data, 0, data.length);
                ArmyCryptoMath.wipe(data);
                return h;
            }
        }
        // Fallback: doc class/resource trong classpath game (chuan allowlist)
        InputStream is = null;
        try {
            is = ArmyDeviceAndTamper.class.getResourceAsStream(classProbePath);
            if (is == null) return "";
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[2048];
            int total = 0;
            int n;
            while ((n = is.read(buf)) > 0) {
                total += n;
                if (total > 512 * 1024) return "";
                baos.write(buf, 0, n);
            }
            byte[] all = baos.toByteArray();
            String h = ArmyCryptoMath.sha256HexUpper(all, 0, all.length);
            ArmyCryptoMath.wipe(all);
            return h;
        } catch (Throwable t) {
            return "";
        } finally {
            if (is != null) {
                try { is.close(); } catch (Throwable ignored) {}
            }
        }
    }

    public static String readAgentText() {
        InputStream is = null;
        try {
            is = DataUtils.java_io_InputStream_a("/agent.txt");
            if (is == null) return "0";
            byte[] buf = new byte[32];
            int n = is.read(buf);
            if (n <= 0) return "0";
            return new String(buf, 0, n, "UTF-8").trim();
        } catch (Throwable t) {
            return "0";
        } finally {
            if (is != null) {
                try { is.close(); } catch (Throwable ignored) {}
            }
        }
    }
}
