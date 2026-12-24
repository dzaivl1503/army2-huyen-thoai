package tab.tab3;

/**
 * Cau hinh cac lop bao ve client Army va chuoi nhay cam da tien ma hoa thanh mang char[]
 * bang ArmyStringObfGen (khong de chuoi nhay cam nguyen van trong Constant Pool).
 */
public final class ArmySecurityConfig {

    public static final int TRANSPORT_TCP = 0;
    public static final int TRANSPORT_WEBSOCKET = 1;

    public static final byte CMD_HANDSHAKE_V2 = -40;
    public static final byte CMD_PROTOCOL_ACK = -1;
    public static final byte PROTOCOL_ACK_MODE = 2;
    public static final byte CMD_EXTENDED_LEN = -128;
    public static final short LOGIN_EXT_MAGIC = 0x4153;

    public static final long HANDSHAKE_TIMEOUT_MS = 6000L;
    public static final int MAX_PACKET_SIZE = 2 * 1024 * 1024;
    public static final int MAX_FRAME_SIZE = 2 * 1024 * 1024;

    public static volatile int transportMode = TRANSPORT_TCP;
    public static volatile boolean poisonSignatureOnIntegrityFail = true;

    // Tu dong doi thanh true khi generate_tabs.ps1 dong bo sang LibGDX (an toan sau ProGuard -repackageclasses)
    private static final boolean IS_LIBGDX_TAB = true;

    // Nhom 1 (seed=0x2B41, step=17, MODE_XOR, rev=false)
    private static final char[] ENC_WS_PATH = new char[]{0x2B6E, 0x2B35};

    // Nhom 2 (seed=0x51C3, step=29, MODE_SUB, rev=true)
    private static final char[] ENC_PROP_HTTP_PROXY = new char[]{
        0x5237, 0x5253, 0x526C, 0x5262, 0x52B0, 0x52CC, 0x52E0, 0x5300,
        0x531B, 0x52F6, 0x5355, 0x5376, 0x5393, 0x53A4
    };
    private static final char[] ENC_PROP_HTTPS_PROXY = new char[]{
        0x5237, 0x5253, 0x526C, 0x5262, 0x52B0, 0x52CC, 0x52E0, 0x5300,
        0x531B, 0x52F6, 0x5358, 0x5372, 0x5393, 0x53B0, 0x53C1
    };
    private static final char[] ENC_PROP_SOCKS_PROXY = new char[]{
        0x5237, 0x5253, 0x526C, 0x5262, 0x52B0, 0x52CC, 0x52E0, 0x5300,
        0x52FB, 0x533B, 0x5350, 0x5365, 0x538E, 0x53AF
    };

    // Nhom 3 (seed=0x739D, step=43, MODE_XOR, rev=true)
    private static final char[] ENC_PROP_SUN_CMD = new char[]{
        0x73F9, 0x73A6, 0x7392, 0x7473, 0x7424, 0x741B, 0x74FC, 0x74E4,
        0x7494, 0x7556, 0x752A, 0x751C, 0x758F, 0x75A2, 0x7582, 0x7651
    };
    private static final char[] ENC_PROP_CLASSPATH = new char[]{
        0x73F5, 0x73BC, 0x7392, 0x746E, 0x7467, 0x7407, 0x74EC, 0x74AB,
        0x7499, 0x7543, 0x7565, 0x7517, 0x75D7, 0x75AD, 0x759D
    };
    private static final char[] ENC_PROP_OS_NAME = new char[]{
        0x73F8, 0x73A5, 0x7392, 0x7470, 0x7467, 0x7407, 0x74F0
    };
    private static final char[] ENC_PROP_OS_ARCH = new char[]{
        0x73F5, 0x73AB, 0x7381, 0x747F, 0x7467, 0x7407, 0x74F0
    };
    private static final char[] ENC_PROP_USER_DIR = new char[]{
        0x73EF, 0x73A1, 0x7397, 0x7430, 0x743B, 0x7411, 0x74EC, 0x74BF
    };
    private static final char[] ENC_PROP_ME_PLAT = new char[]{
        0x73F0, 0x73BA, 0x739C, 0x7478, 0x743D, 0x7415, 0x74F3, 0x74BA,
        0x74DB, 0x754E, 0x7524, 0x751F, 0x75D5, 0x75A5, 0x7593, 0x7647,
        0x7622, 0x760A, 0x76C0, 0x76A7, 0x7694
    };

    // Nhom 4 (seed=0x3E17, step=31, MODE_SUB, rev=false)
    private static final char[][] ENC_HOOK_CLASSES = new char[][]{
        new char[]{
            0x3E7B, 0x3E9B, 0x3E83, 0x3EE6, 0x3F02, 0x3F14, 0x3F47, 0x3F1E,
            0x3F70, 0x3F9C, 0x3FB1, 0x3FDE, 0x3FFA, 0x4013, 0x402D, 0x4016,
            0x407F, 0x4096, 0x40B4, 0x40D7, 0x40E8, 0x4106, 0x40EF, 0x4138,
            0x416F, 0x418D, 0x41B0, 0x41C1, 0x41DF, 0x41DC, 0x422B, 0x4241,
            0x425B, 0x427D, 0x429A
        },
        new char[]{
            0x3E7A, 0x3EA5, 0x3EC2, 0x3EA2, 0x3F06, 0x3F13, 0x3F46, 0x3F62,
            0x3F78, 0x3F99, 0x3F7B, 0x3FDF, 0x4000, 0x400C, 0x403C, 0x405C,
            0x4079, 0x4087, 0x40B9, 0x40C9, 0x40B1, 0x40EF, 0x4114
        },
        new char[]{
            0x3E85, 0x3E9B, 0x3EC9, 0x3EA2, 0x3EF5, 0x3F2B, 0x3F45, 0x3F55,
            0x3F71, 0x3FA3, 0x3FB1, 0x3FD0, 0x4004, 0x3FD8, 0x402A, 0x404F,
            0x406C, 0x4094, 0x40B9, 0x4092, 0x40C5, 0x411B, 0x4135, 0x4145,
            0x4141, 0x4193, 0x41A1, 0x41C0, 0x41F4, 0x41DB, 0x4220, 0x423D,
            0x4265, 0x428A
        },
        new char[]{
            0x3E89, 0x3E9B, 0x3E83, 0x3EDA, 0x3F05, 0x3F1B, 0x3F35, 0x3F51,
            0x3F3D, 0x3F75, 0x3FAE, 0x3FD0, 0x3FF2, 0x400F, 0x403D
        }
    };

    // Nhom 5 (seed=0x6A2F, step=19, MODE_XOR, rev=false): allowlist probe trong r.dat (ben vung qua ProGuard)
    private static final char[][] ENC_PROBE_ALLOWLIST = new char[][]{
        new char[]{0x6A00, 0x6A32, 0x6A27, 0x6A07, 0x6A0D, 0x6AE7, 0x6AC5, 0x6AD1, 0x6AB5, 0x6AF4, 0x6A99, 0x6B78, 0x6B67},
        new char[]{0x6A00, 0x6A23, 0x6A32, 0x6A0D, 0x6A15, 0x6AFA, 0x6A8F, 0x6AC0, 0x6ABF, 0x6AAE},
        new char[]{0x6A00, 0x6A2B, 0x6A36, 0x6A07, 0x6A15, 0x6AA0, 0x6AD1, 0x6ADA, 0x6AA0},
        new char[]{0x6A00, 0x6A2F, 0x6A30, 0x6A06, 0x6A0E, 0x6AA0, 0x6AD1, 0x6ADA, 0x6AA0},
        new char[]{0x6A00, 0x6A25, 0x6A20, 0x6A01, 0x6A54, 0x6AE9, 0x6AD4, 0x6ADD, 0x6AA9, 0x6ABF, 0x6A9A},
        new char[]{0x6A00, 0x6A31, 0x6A3E, 0x6A01, 0x6A15, 0x6AA1, 0x6AD2, 0x6ADF, 0x6AAE, 0x6AB4, 0x6AC3, 0x6B70, 0x6B7D, 0x6B41}
    };

    // Nhom 6 (seed=0x4C55, step=23, MODE_SUB, rev=true)
    private static final char[] ENC_ARCHIVE_PATH = new char[]{0x4CC9, 0x4CCD, 0x4CE7, 0x4CC8, 0x4D23, 0x4CF7};
    private static final char[] ENC_MOD_VERSION = new char[]{0x4C86, 0x4CCF, 0x4CE8, 0x4D0D, 0x4CDE, 0x4CFA, 0x4D0D, 0x4D2A, 0x4D3B, 0x4D56};
    private static final char[] ENC_CHANNEL_PC = new char[]{0x4C98, 0x4CBC, 0x4CE2, 0x4CF3, 0x4CFE, 0x4D1A, 0x4D20};
    private static final char[] ENC_CHANNEL_J2ME = new char[]{0x4C9A, 0x4CB9, 0x4CB5, 0x4CE4, 0x4D10, 0x4D21, 0x4D2C, 0x4D48, 0x4D4E};

    // Nhom 7 (seed=0x8F13, step=37, MODE_XOR, rev=true)
    private static final char[][] ENC_DEBUG_TOKENS = new char[][]{
        new char[]{0x8F63, 0x8F4F, 0x8F39, 0x8FE8},
        new char[]{0x8F67, 0x8F56, 0x8F38, 0x8FE5, 0x8FC6, 0x8FAD, 0x8F87, 0x9077, 0x9051},
        new char[]{0x8F72, 0x8F5C, 0x8F34, 0x8FF0, 0x8FC1},
        new char[]{0x8F77, 0x8F5D, 0x8F2E, 0x8FED, 0x8FD7, 0x8FB4},
        new char[]{0x8F63, 0x8F4A, 0x8F28, 0x8FE0}
    };
    private static final char[] ENC_RMS_DEV_SEED = new char[]{
        0x8F77, 0x8F5D, 0x8F38, 0x8FF1, 0x8FF8, 0x8FBA, 0x8F94, 0x9072,
        0x9064, 0x9019, 0x90E8, 0x90D8, 0x90AE
    };

    public static final String MOD_VERSION = ArmyObfuscator.decode(ENC_MOD_VERSION, 0x4C55, 23, ArmyObfuscator.MODE_SUB, true);

    private ArmySecurityConfig() {
    }

    public static String getWsPath() {
        return ArmyObfuscator.decode(ENC_WS_PATH, 0x2B41, 17, ArmyObfuscator.MODE_XOR, false);
    }

    public static String archiveResourcePath() {
        return ArmyObfuscator.decode(ENC_ARCHIVE_PATH, 0x4C55, 23, ArmyObfuscator.MODE_SUB, true);
    }

    public static String rmsDeviceSeedKey() {
        return ArmyObfuscator.decode(ENC_RMS_DEV_SEED, 0x8F13, 37, ArmyObfuscator.MODE_XOR, true);
    }

    public static String propHttpProxy() {
        return ArmyObfuscator.decode(ENC_PROP_HTTP_PROXY, 0x51C3, 29, ArmyObfuscator.MODE_SUB, true);
    }

    public static String propHttpsProxy() {
        return ArmyObfuscator.decode(ENC_PROP_HTTPS_PROXY, 0x51C3, 29, ArmyObfuscator.MODE_SUB, true);
    }

    public static String propSocksProxy() {
        return ArmyObfuscator.decode(ENC_PROP_SOCKS_PROXY, 0x51C3, 29, ArmyObfuscator.MODE_SUB, true);
    }

    public static String propSunCmd() {
        return ArmyObfuscator.decode(ENC_PROP_SUN_CMD, 0x739D, 43, ArmyObfuscator.MODE_XOR, true);
    }

    public static String propClassPath() {
        return ArmyObfuscator.decode(ENC_PROP_CLASSPATH, 0x739D, 43, ArmyObfuscator.MODE_XOR, true);
    }

    public static String propOsName() {
        return ArmyObfuscator.decode(ENC_PROP_OS_NAME, 0x739D, 43, ArmyObfuscator.MODE_XOR, true);
    }

    public static String propOsArch() {
        return ArmyObfuscator.decode(ENC_PROP_OS_ARCH, 0x739D, 43, ArmyObfuscator.MODE_XOR, true);
    }

    public static String propUserDir() {
        return ArmyObfuscator.decode(ENC_PROP_USER_DIR, 0x739D, 43, ArmyObfuscator.MODE_XOR, true);
    }

    public static String propMePlatform() {
        return ArmyObfuscator.decode(ENC_PROP_ME_PLAT, 0x739D, 43, ArmyObfuscator.MODE_XOR, true);
    }

    public static String[] getHookClassNames() {
        String[] out = new String[ENC_HOOK_CLASSES.length];
        for (int i = 0; i < ENC_HOOK_CLASSES.length; ++i) {
            out[i] = ArmyObfuscator.decode(ENC_HOOK_CLASSES[i], 0x3E17, 31, ArmyObfuscator.MODE_SUB, false);
        }
        return out;
    }

    public static String[] getDebuggerTokens() {
        String[] out = new String[ENC_DEBUG_TOKENS.length];
        for (int i = 0; i < ENC_DEBUG_TOKENS.length; ++i) {
            out[i] = ArmyObfuscator.decode(ENC_DEBUG_TOKENS[i], 0x8F13, 37, ArmyObfuscator.MODE_XOR, true);
        }
        return out;
    }

    public static boolean isAllowedProbePath(String path) {
        if (path == null || path.length() == 0) return false;
        if (path.indexOf("..") >= 0 || path.indexOf('\\') >= 0) return false;
        for (int i = 0; i < ENC_PROBE_ALLOWLIST.length; ++i) {
            String allowed = ArmyObfuscator.decode(ENC_PROBE_ALLOWLIST[i], 0x6A2F, 19, ArmyObfuscator.MODE_XOR, false);
            if (allowed.equals(path)) return true;
        }
        return false;
    }

    public static String getChannelName() {
        if (IS_LIBGDX_TAB) {
            return ArmyObfuscator.decode(ENC_CHANNEL_PC, 0x4C55, 23, ArmyObfuscator.MODE_SUB, true);
        }
        return ArmyObfuscator.decode(ENC_CHANNEL_J2ME, 0x4C55, 23, ArmyObfuscator.MODE_SUB, true);
    }
}
