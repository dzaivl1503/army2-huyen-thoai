package tab.tab6;

/**
 * Quan ly secret Army tu sinh rieng, chia thanh 4 manh byte da XOR theo cap so cong khac nhau.
 * Thu tu ghep khong nam hien nhien theo ten bien; chi ghep tam trong RAM luc ky SHA-256
 * va ghi de toan bo bo dem bang 0 ngay sau khi ky xong (finally).
 *
 * Luu y kien truc: secret nhung trong client chi la lop gay kho tinh, KHONG phai bi mat tuyet doi.
 * Server luon phai kiem tra nonce dung 1 lan, thoi han, replay, rate-limit va quyen tai khoan.
 */
public final class ArmySecretVault {

    // 4 manh secret 8 byte (tong 32 byte secret Army v1, tu sinh rieng cho du an nay)
    // Thu tu ghep thuc te: [SHARD_M2 (0..7)] [SHARD_M0 (8..15)] [SHARD_M3 (16..23)] [SHARD_M1 (24..31)]
    private static final byte[] SHARD_M0 = new byte[]{
        (byte) 0x1F, (byte) 0xE5, (byte) 0x2D, (byte) 0x62, (byte) 0xF0, (byte) 0x23, (byte) 0xD4, (byte) 0xEF
    };
    private static final byte[] SHARD_M1 = new byte[]{
        (byte) 0xD4, (byte) 0xEB, (byte) 0x13, (byte) 0xA0, (byte) 0x80, (byte) 0x68, (byte) 0xF2, (byte) 0xD6
    };
    private static final byte[] SHARD_M2 = new byte[]{
        (byte) 0xD8, (byte) 0x29, (byte) 0x13, (byte) 0x4F, (byte) 0xB1, (byte) 0x00, (byte) 0x91, (byte) 0x44
    };
    private static final byte[] SHARD_M3 = new byte[]{
        (byte) 0xE3, (byte) 0x7D, (byte) 0xF3, (byte) 0xD5, (byte) 0xC0, (byte) 0xC9, (byte) 0x1A, (byte) 0xDC
    };

    private ArmySecretVault() {
    }

    /**
     * Ghep secret 32 byte vao bo dem moi. Nguoi goi BAT BUOC phai goi ArmyCryptoMath.wipe(secret)
     * trong khoi finally ngay sau khi su dung!
     */
    public static byte[] assembleSecretCopy() {
        byte[] out = new byte[32];
        byte[] tmp = new byte[8];
        try {
            // State machine + opaque predicate de lam kho doc tinh
            int st = 3;
            int guard = 0;
            while (st != 0 && guard < 12) {
                ++guard;
                int opaque = ((guard * guard + guard) & 1); // luon == 0
                if (st == 3 && opaque == 0) {
                    decodeShard(SHARD_M2, 0x56, 0x15, tmp);
                    System.arraycopy(tmp, 0, out, 0, 8);
                    st = 7;
                } else if (st == 7) {
                    decodeShard(SHARD_M0, 0xEF, 0x11, tmp);
                    System.arraycopy(tmp, 0, out, 8, 8);
                    st = 11;
                } else if (st == 11) {
                    decodeShard(SHARD_M3, 0xE6, 0x51, tmp);
                    System.arraycopy(tmp, 0, out, 16, 8);
                    st = 5;
                } else if (st == 5) {
                    decodeShard(SHARD_M1, 0x32, 0x1B, tmp);
                    System.arraycopy(tmp, 0, out, 24, 8);
                    st = 0;
                }
            }
            return out;
        } finally {
            ArmyCryptoMath.wipe(tmp);
        }
    }

    private static void decodeShard(byte[] shard, int base, int stride, byte[] dest) {
        for (int i = 0; i < 8; ++i) {
            int mask = (base + i * stride) & 0xFF;
            dest[i] = (byte) ((shard[i] & 0xFF) ^ mask);
        }
    }

    /**
     * Tinh chu ky login Army (SHA-256 hex 64 ky tu viet hoa):
     *   full = true:  SHA256(secret || "|F|" || H(secret) || "|" || H(nonce) || "|" || H(normUser) || "|" || chunkHash || "|" || auxHash || "|" || clientVer || "|" || modVer)
     *   full = false: SHA256(secret || "|S|" || H(secret) || "|" || H(nonce) || "|" || H(normUser) || "|" || modVer)
     *
     * Toan bo secret va bo dem trung gian duoc ghi de bang 0 truoc khi ham tra ve.
     */
    public static String signLogin(byte[] overrideSecretForTest,
                                   boolean full,
                                   String nonce,
                                   String username,
                                   String chunkHash,
                                   String classProbeHash,
                                   String deviceId,
                                   int antiTamperMask,
                                   String clientVersion,
                                   String modVersion) {
        byte[] secret = null;
        byte[] payload = null;
        byte[] combined = null;
        try {
            if (overrideSecretForTest != null) {
                secret = new byte[overrideSecretForTest.length];
                System.arraycopy(overrideSecretForTest, 0, secret, 0, overrideSecretForTest.length);
            } else {
                secret = assembleSecretCopy();
            }

            String secretHash = ArmyCryptoMath.sha256HexUpper(secret, 0, secret.length);
            String safeNonce = nonce == null ? "" : nonce;
            String normUser = username == null ? "" : username.trim().toLowerCase();
            String nonceHash = ArmyCryptoMath.sha256HexUpper(safeNonce);
            String userHash = ArmyCryptoMath.sha256HexUpper(normUser);
            String safeMod = modVersion == null ? "" : modVersion;

            String suffix;
            if (full) {
                String safeChunk = chunkHash == null ? "" : chunkHash;
                String safeProbe = classProbeHash == null ? "" : classProbeHash;
                String safeDev = deviceId == null ? "" : deviceId;
                String safeVer = clientVersion == null ? "" : clientVersion;
                String auxHash = ArmyCryptoMath.sha256HexUpper(safeProbe + "|" + safeDev + "|" + antiTamperMask);
                suffix = "|F|" + secretHash + "|" + nonceHash + "|" + userHash
                        + "|" + safeChunk + "|" + auxHash + "|" + safeVer + "|" + safeMod;
            } else {
                suffix = "|S|" + secretHash + "|" + nonceHash + "|" + userHash + "|" + safeMod;
            }

            payload = ArmyCryptoMath.utf8Bytes(suffix);
            combined = new byte[secret.length + payload.length];
            System.arraycopy(secret, 0, combined, 0, secret.length);
            System.arraycopy(payload, 0, combined, secret.length, payload.length);

            return ArmyCryptoMath.sha256HexUpper(combined, 0, combined.length);
        } finally {
            ArmyCryptoMath.wipe(secret);
            ArmyCryptoMath.wipe(payload);
            ArmyCryptoMath.wipe(combined);
        }
    }
}
