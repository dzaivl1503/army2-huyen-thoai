package tab.tab2;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Bo tao goi tin Login CMD=1 kem khoi mo rong bao mat v2 (0x4153):
 * - Giu nguyen 3 truong dau cua Army2 (username, password, clientVersion)
 * - Noi them platform, clientPro, provider, agent, reserved, screenWidth, deviceFlag,
 *   serverConfigByte, modVersion, fullSignature (64 hex), shortSignature (64 hex),
 *   deviceId, antiTamperMask, classProbeHash.
 */
public final class ArmyLoginBuilder {

    public static final class SignedLoginInfo {
        public final byte[] payload;
        public final int antiTamperMask;
        public final String deviceId;
        public final String chunkHash;
        public final String classProbeHash;
        public final String fullSignature;
        public final String shortSignature;

        SignedLoginInfo(byte[] payload, int antiTamperMask, String deviceId,
                        String chunkHash, String classProbeHash,
                        String fullSignature, String shortSignature) {
            this.payload = payload;
            this.antiTamperMask = antiTamperMask;
            this.deviceId = deviceId;
            this.chunkHash = chunkHash;
            this.classProbeHash = classProbeHash;
            this.fullSignature = fullSignature;
            this.shortSignature = shortSignature;
        }
    }

    private ArmyLoginBuilder() {
    }

    public static SignedLoginInfo buildSignedLogin(String username,
                                                   String password,
                                                   String clientVersion,
                                                   ArmyConnectionState connState,
                                                   byte[] overrideSecretForTest) throws IOException {
        ArmyArchiveLoader arc = ArmyArchiveLoader.getDefault();
        boolean archiveValid = (arc != null && arc.isValid());
        String chunkHash = "";
        boolean chunkOk = true;
        if (connState.getChunkLength() > 0) {
            chunkHash = archiveValid ? arc.hashArchiveChunk(connState.getChunkOffset(), connState.getChunkLength()) : "";
            chunkOk = chunkHash.length() == 64;
        }

        String probePath = connState.getClassProbePath();
        String classProbeHash = "";
        boolean probeOk = true;
        if (probePath != null && probePath.length() > 0) {
            classProbeHash = ArmyDeviceAndTamper.computeProbeHash(probePath);
            probeOk = classProbeHash.length() == 64;
        }

        int antiTamperMask = ArmyDeviceAndTamper.collectAntiTamperBitmask(archiveValid && chunkOk, probeOk);
        String deviceId = ArmyDeviceAndTamper.getDeviceId();
        boolean mobile = ArmyDeviceAndTamper.isMobileEnvironment();
        String platform = mobile ? "MOBILE" : ArmySecurityConfig.getChannelName();
        byte clientPro = 1;
        byte provider = TerrainMidlet.providerId;
        String agent = ArmyDeviceAndTamper.readAgentText();
        byte reserved = 0;
        short screenWidth = (short) (GameCanvas.var_int_b > 0 ? GameCanvas.var_int_b : 320);
        byte deviceFlag = (byte) (mobile ? 1 : 0);
        byte serverConfigByte = (byte) ArmySecurityConfig.transportMode;
        String modVersion = ArmySecurityConfig.MOD_VERSION;

        String fullSig = ArmySecretVault.signLogin(
                overrideSecretForTest, true, connState.getNonce(), username,
                chunkHash, classProbeHash, deviceId, antiTamperMask, clientVersion, modVersion);
        String shortSig = ArmySecretVault.signLogin(
                overrideSecretForTest, false, connState.getNonce(), username,
                chunkHash, classProbeHash, deviceId, antiTamperMask, clientVersion, modVersion);

        // Neu archive/integrity sai va dang bat che do strict: co tinh lam sai chu ky de server tu choi
        if (ArmySecurityConfig.poisonSignatureOnIntegrityFail
                && (antiTamperMask & ArmyDeviceAndTamper.BIT_INTEGRITY_FAIL) != 0) {
            fullSig = "00000000" + fullSig.substring(8);
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);
        // 3 truong Army2 goc
        dos.writeUTF(username == null ? "" : username);
        dos.writeUTF(password == null ? "" : password);
        dos.writeUTF(clientVersion == null ? "" : clientVersion);

        // Khoi mo rong bao mat v2
        dos.writeShort(ArmySecurityConfig.LOGIN_EXT_MAGIC);
        dos.writeUTF(platform);
        dos.writeByte(clientPro);
        dos.writeByte(provider);
        dos.writeUTF(agent);
        dos.writeByte(reserved);
        dos.writeShort(screenWidth);
        dos.writeByte(deviceFlag);
        dos.writeByte(serverConfigByte);
        dos.writeUTF(modVersion);
        dos.writeUTF(fullSig);
        dos.writeUTF(shortSig);
        dos.writeUTF(deviceId);
        dos.writeInt(antiTamperMask);
        dos.writeUTF(classProbeHash);
        dos.flush();

        return new SignedLoginInfo(baos.toByteArray(), antiTamperMask, deviceId, chunkHash, classProbeHash, fullSig, shortSig);
    }
}
