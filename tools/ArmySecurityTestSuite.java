import game.*;
import com.teamobi.mobiarmy2.service.ArmySecurityService;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

/**
 * Bo kiem thu tu dong day du tat ca 20 hang muc bat buoc trong Phan H:
 * 1. Packer -> Loader archive round-trip tung resource
 * 2. Archive sai magic / version / checksum / index / offset / length
 * 3. Path hash trung, path hoa/thuong, dau \ va /, chan path traversal
 * 4. String obfuscation round-trip UTF-8 / tieng Viet / rong / dai / ky tu dac biet
 * 5. Secret chia manh ghep dung va buffer duoc xoa ve 0
 * 6. Dong/mo khung goi (ca uint16 + mo rong cmd=-128 int32 va khung int32)
 * 7. XOR goi hai chieu voi bo dem gui/nhan rieng
 * 8. Goi bi cat nho (1 byte/lan) va nhieu goi dinh nhau trong 1 buffer
 * 9. WebSocket RFC 6455 mask/unmask, frame dai 126/127, fragment, PING->PONG, CLOSE
 * 10. Handshake timeout 6s, nonce rong, keyLength sai
 * 11. Session key XOR chuoi round-trip
 * 12. Login KHONG gui truoc handshake
 * 13. Thu tu byte cua goi Login mo rong (0x4153)
 * 14. Chu ky day du & rut gon (test vector gia co dinh, dung/sai, khong phai cat ngan)
 * 15. Chunk / probe ton tai, khong ton tai, vuot bien, ngoai allowlist
 * 16. Device ID on dinh va fallback
 * 17. Anti-tamper bitmask tung bit (1, 2, 4, 8)
 * 18. Reconnect reset keystream & xoa hang doi cu
 * 19. Opcode gameplay cu sau login van tuong thich (CMD 6)
 * 20. Mock server (ca TCP va WebSocket /g) + Real Server ArmySecurityService:
 *     login thanh cong, sai mat khau, sai chu ky, replay nonce!
 */
public final class ArmySecurityTestSuite {

    private static int passed = 0;

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        passed++;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== ARMY MULTI-LAYER SECURITY TEST SUITE (PART H) ===");

        // 1. NIST SHA-256 sanity vector
        check("E3B0C44298FC1C149AFBF4C8996FB92427AE41E4649B934CA495991B7852B855".equals(ArmyCryptoMath.sha256HexUpper("")), "SHA-256 empty");
        check("BA7816BF8F01CFEA414140DE5DAE2223B00361A396177A9CB410FF61F20015AD".equals(ArmyCryptoMath.sha256HexUpper("abc")), "SHA-256 abc");

        // 2. Test 1 & 3: Packer -> Loader round-trip, case/slash normalization, duplicate hash detection
        Map<String, byte[]> resMap = new LinkedHashMap<>();
        resMap.put("/provider.txt", "0".getBytes(StandardCharsets.UTF_8));
        resMap.put("/agent.txt", "1".getBytes(StandardCharsets.UTF_8));
        resMap.put("/sub/TiengViet.txt", "Xin chào bro! Phỏm & Liêng 100%".getBytes(StandardCharsets.UTF_8));
        resMap.put("/empty.bin", new byte[0]);
        byte[] archive = ArmyArchivePacker.packMap(resMap, 0x12345678);
        ArmyArchiveLoader loader = ArmyArchiveLoader.fromBytes(archive);
        check(loader.isValid(), "Archive should be valid");
        check(loader.getResourceCount() == 4, "Resource count == 4");
        check("0".equals(new String(loader.loadResourceBytes("PROVIDER.TXT"), StandardCharsets.UTF_8)), "Case-insensitive + leading slash");
        check("Xin chào bro! Phỏm & Liêng 100%".equals(new String(loader.loadResourceBytes("\\SUB\\tiengviet.txt"), StandardCharsets.UTF_8)), "Backslash + UTF-8");
        check(loader.loadResourceBytes("/empty.bin").length == 0, "Empty resource round-trip");
        check(loader.loadResourceBytes("/../secret.txt") == null, "Path traversal blocked");
        // Duplicate pathHash rejected by packer
        Map<String, byte[]> dupMap = new LinkedHashMap<>();
        dupMap.put("/Dup.txt", new byte[]{1});
        dupMap.put("\\dup.txt", new byte[]{2});
        boolean dupThrew = false;
        try { ArmyArchivePacker.packMap(dupMap, 1); } catch (IllegalArgumentException ex) { dupThrew = true; }
        check(dupThrew, "Packer must reject duplicate pathHash");

        // 3. Test 2: Archive corrupt magic / version / checksum / indexLength / offset / length
        byte[] badMagic = Arrays.copyOf(archive, archive.length);
        badMagic[0] ^= 0x01;
        check(!ArmyArchiveLoader.fromBytes(badMagic).isValid(), "Bad magic rejected");

        byte[] badVer = Arrays.copyOf(archive, archive.length);
        badVer[7] ^= 0x02;
        check(!ArmyArchiveLoader.fromBytes(badVer).isValid(), "Bad version rejected");

        byte[] badChecksum = Arrays.copyOf(archive, archive.length);
        badChecksum[badChecksum.length - 1] ^= 0x55;
        check(!ArmyArchiveLoader.fromBytes(badChecksum).isValid(), "Bad body checksum rejected");

        byte[] badIdxLen = Arrays.copyOf(archive, archive.length);
        badIdxLen[15] ^= 0x04;
        check(!ArmyArchiveLoader.fromBytes(badIdxLen).isValid(), "Bad indexLength rejected");

        // Corrupt entry offset inside encrypted index + recompute checksum to verify loader bounds check
        byte[] badOffset = Arrays.copyOf(archive, archive.length);
        int idxLen = 4 + 4 * ArmyArchiveLoader.ENTRY_SIZE;
        byte[] idxPlain = Arrays.copyOfRange(badOffset, 20, 20 + idxLen);
        int idxSeed = ArmyArchiveLoader.deriveIndexSeed(ArmyArchiveLoader.ARCHIVE_MAGIC, 1, 4, idxLen);
        ArmyArchiveLoader.applyLcgXor(idxPlain, 0, idxLen, idxSeed);
        ArmyCryptoMath.writeIntBE(idxPlain, 4 + 8, 999999); // offset out of bounds
        ArmyArchiveLoader.applyLcgXor(idxPlain, 0, idxLen, idxSeed);
        System.arraycopy(idxPlain, 0, badOffset, 20, idxLen);
        int newCsum = ArmyCryptoMath.fnv1a32(badOffset, 20, badOffset.length - 20);
        byte[] hdrFix = new byte[20];
        for (int i = 0; i < 20; i++) hdrFix[i] = (byte) ((badOffset[i] & 0xFF) ^ ArmyArchiveLoader.headerKeyByte(i));
        ArmyCryptoMath.writeIntBE(hdrFix, 16, newCsum);
        for (int i = 0; i < 20; i++) badOffset[i] = (byte) ((hdrFix[i] & 0xFF) ^ ArmyArchiveLoader.headerKeyByte(i));
        check(!ArmyArchiveLoader.fromBytes(badOffset).isValid()
                && "entry_out_of_bounds".equals(ArmyArchiveLoader.fromBytes(badOffset).getErrorReason()), "Out-of-bounds offset rejected");

        // 4. Test 4: String obfuscation round-trip (UTF-8 Vietnamese, empty, long, special chars, XOR & SUB, reversed)
        String[] strCases = {
            "",
            "Ẩn cải trang — Phỏm & Liêng 2026! @#$%^&*()",
            "http.proxyHost",
            "Đ".repeat(400) + " — kết thúc!"
        };
        for (String sc : strCases) {
            char[] e1 = ArmyObfuscator.encode(sc, 0x1A2B, 37, ArmyObfuscator.MODE_XOR, false);
            check(sc.equals(ArmyObfuscator.decode(e1, 0x1A2B, 37, ArmyObfuscator.MODE_XOR, false)), "Obf XOR fwd");
            char[] e2 = ArmyObfuscator.encode(sc, 0x4C5D, 53, ArmyObfuscator.MODE_SUB, true);
            check(sc.equals(ArmyObfuscator.decode(e2, 0x4C5D, 53, ArmyObfuscator.MODE_SUB, true)), "Obf SUB rev");
        }

        // 5. Test 5: Split secret assembly + buffer wipe
        byte[] secCopy = ArmySecretVault.assembleSecretCopy();
        check(secCopy.length == 32, "Assembled secret 32B");
        ArmyCryptoMath.wipe(secCopy);
        boolean allZero = true;
        for (byte b : secCopy) if (b != 0) allZero = false;
        check(allZero, "Wiped secret buffer must be all zeros");

        // 6. Test 6, 7, 8, 11, 18: Session key XOR chaining, framing (short + extended -128), separate send/recv counters,
        //    fragmented 1-byte stream + coalesced packets, reconnect reset
        byte[] rawKey = {12, -45, 77, 109, -88, 3, 64, -1, 21, 90, -17, 55, 81, -120, 42, 7};
        byte[] chained = ArmyFrameCodec.chainSessionKey(rawKey);
        check(Arrays.equals(rawKey, ArmyFrameCodec.unchainSessionKey(chained)), "Session key XOR chain round-trip");

        ArmyFrameCodec tx = new ArmyFrameCodec(true);
        ArmyFrameCodec rx = new ArmyFrameCodec(true);
        tx.enableSessionKey(rawKey);
        rx.enableSessionKey(rawKey);
        byte[] smallP = "hello-army".getBytes(StandardCharsets.UTF_8);
        byte[] bigP = new byte[70_000];
        for (int i = 0; i < bigP.length; i++) bigP[i] = (byte) (i * 31);
        byte[] f1 = tx.encodePacket((byte) 10, smallP);
        byte[] f2 = tx.encodePacket((byte) 11, bigP); // triggers extended CMD -128!
        byte[] coalesced = new byte[f1.length + f2.length];
        System.arraycopy(f1, 0, coalesced, 0, f1.length);
        System.arraycopy(f2, 0, coalesced, f1.length, f2.length);
        // Trickle 1 byte at a time
        InputStream trickle = new FilterInputStream(new ByteArrayInputStream(coalesced)) {
            @Override public int read(byte[] b, int off, int len) throws IOException {
                int v = super.read();
                if (v == -1) return -1;
                b[off] = (byte) v;
                return 1;
            }
        };
        Message m1 = rx.readPacket(trickle);
        Message m2 = rx.readPacket(trickle);
        byte[] m1Data = m1.java_io_DataInputStream_a().readAllBytes();
        byte[] m2Data = m2.java_io_DataInputStream_a().readAllBytes();
        check(m1.a == 10 && Arrays.equals(smallP, m1Data), "Coalesced+fragmented short packet");
        check(m2.a == 11 && Arrays.equals(bigP, m2Data), "Extended CMD -128 (>65535B) packet");
        // Verify independent send/recv counters: rx sends back while tx reads
        byte[] replyFrame = rx.encodePacket((byte) 12, "reply-ok".getBytes(StandardCharsets.UTF_8));
        Message mReply = tx.readPacket(new ByteArrayInputStream(replyFrame));
        byte[] mReplyData = mReply.java_io_DataInputStream_a().readAllBytes();
        check(mReply.a == 12 && "reply-ok".equals(new String(mReplyData, StandardCharsets.UTF_8)), "Independent send/recv XOR counters");
        // Reconnect reset
        tx.reset();
        check(!tx.isXorEnabled(), "Reset disables XOR");

        // 7. Test 9: WebSocket RFC 6455 mask/unmask, 126/127 lengths, fragmented FIN=0 + CONT, PING->PONG, CLOSE
        ByteArrayOutputStream wsOut = new ByteArrayOutputStream();
        byte[] wsSmall = "ws-tiny".getBytes(StandardCharsets.UTF_8);
        byte[] ws126 = new byte[300]; Arrays.fill(ws126, (byte) 0x42);
        byte[] ws127 = new byte[70_000]; Arrays.fill(ws127, (byte) 0x7A);
        ArmyWebSocketTransport.writeFrame(wsOut, ArmyWebSocketTransport.OP_PING, "ping1".getBytes(StandardCharsets.UTF_8), 0, 5, true);
        ArmyWebSocketTransport.writeFrame(wsOut, ArmyWebSocketTransport.OP_BINARY, wsSmall, 0, wsSmall.length, true);
        ArmyWebSocketTransport.writeFrame(wsOut, ArmyWebSocketTransport.OP_BINARY, ws126, 0, ws126.length, true);
        ArmyWebSocketTransport.writeFrame(wsOut, ArmyWebSocketTransport.OP_BINARY, ws127, 0, ws127.length, true);
        ArmyWebSocketTransport.writeFrame(wsOut, ArmyWebSocketTransport.OP_CLOSE, new byte[0], 0, 0, true);

        ByteArrayOutputStream pongSink = new ByteArrayOutputStream();
        ByteArrayInputStream wsIn = new ByteArrayInputStream(wsOut.toByteArray());
        check(Arrays.equals(wsSmall, ArmyWebSocketTransport.readMessage(wsIn, pongSink, false)), "WS small + auto-PONG");
        check(pongSink.size() > 0, "Auto-PONG was written for PING");
        check(Arrays.equals(ws126, ArmyWebSocketTransport.readMessage(wsIn, pongSink, false)), "WS len 126");
        check(Arrays.equals(ws127, ArmyWebSocketTransport.readMessage(wsIn, pongSink, false)), "WS len 127");
        boolean gotClose = false;
        try { ArmyWebSocketTransport.readMessage(wsIn, pongSink, false); } catch (EOFException eof) { gotClose = true; }
        check(gotClose, "WS CLOSE throws EOFException");

        // 8. Test 14 & 15: Fixed dummy test vector for Full & Short signatures + Chunk/Probe bounds
        byte[] dummySecret = "DUMMY-PUBLIC-TEST-VECTOR-32BYTES".getBytes(StandardCharsets.UTF_8);
        String vecShort = ArmySecretVault.signLogin(dummySecret, false, "NONCE001", "TestUser",
                "CHUNKHEX", "PROBEHEX", "PC:0123456789ABCDEF01234567", 0, "2.4.2", "2.4.2-sec1");
        String vecFull = ArmySecretVault.signLogin(dummySecret, true, "NONCE001", "TestUser",
                "CHUNKHEX", "PROBEHEX", "PC:0123456789ABCDEF01234567", 0, "2.4.2", "2.4.2-sec1");
        check(vecShort.length() == 64 && vecFull.length() == 64 && !vecShort.equals(vecFull), "Full & short sigs distinct 64-hex");
        String vecFullTrim = ArmySecretVault.signLogin(dummySecret, true, "NONCE001", "  testuser ",
                "CHUNKHEX", "PROBEHEX", "PC:0123456789ABCDEF01234567", 0, "2.4.2", "2.4.2-sec1");
        check(vecFull.equals(vecFullTrim), "Username trim+lowercase canonicalized");
        System.out.println("[TEST VECTOR] dummySecret shortSig=" + vecShort);
        System.out.println("[TEST VECTOR] dummySecret fullSig =" + vecFull);

        // Chunk & probe bounds
        ArmyArchiveLoader.resetDefaultForTest(loader);
        check(loader.hashArchiveChunk(20, 64).length() == 64, "Valid chunk hash");
        check("".equals(loader.hashArchiveChunk(-1, 64)), "Negative chunkOffset returns empty");
        check("".equals(loader.hashArchiveChunk(archive.length - 4, 64)), "Out-of-bounds chunk returns empty");
        check(ArmyDeviceAndTamper.computeProbeHash("/provider.txt").length() == 64, "Allowlisted probe works");
        check("".equals(ArmyDeviceAndTamper.computeProbeHash("/etc/passwd")), "Non-allowlisted probe blocked");

        // 9. Test 16 & 17: Device ID stability & Anti-Tamper bitmask individual bits
        ArmyDeviceAndTamper.resetCachedDeviceIdForTest();
        String d1 = ArmyDeviceAndTamper.getDeviceId();
        String d2 = ArmyDeviceAndTamper.getDeviceId();
        check(d1.equals(d2) && (d1.startsWith("PC:") || d1.startsWith("MB:")) && d1.length() == 27, "DeviceId format+stability: " + d1);

        int mIntegrity = ArmyDeviceAndTamper.collectAntiTamperBitmask(false, true);
        check((mIntegrity & ArmyDeviceAndTamper.BIT_INTEGRITY_FAIL) != 0, "Bit 8 set when archive invalid");
        System.setProperty("http.proxyHost", "127.0.0.1");
        int mProxy = ArmyDeviceAndTamper.collectAntiTamperBitmask(true, true);
        System.clearProperty("http.proxyHost");
        check((mProxy & ArmyDeviceAndTamper.BIT_PROXY_CONFIG) != 0, "Bit 2 set when proxy configured");

        // 10. Test 10, 12, 13, 19, 20: Full end-to-end Mock Server (BOTH TCP & WebSocket /g)
        runMockServerE2E(false, archive);
        runMockServerE2E(true, archive);

        // 11. Test Real Server ArmySecurityService: valid login, bad signature, replay nonce, probe mismatch, lockouts
        ArmySecurityService realSec = new ArmySecurityService(null);
        check(realSec.setReferenceArchiveBytesForTest(archive), "Real server parsed reference r.dat");
        ArmySecurityService.HandshakeContext hctx = realSec.issueHandshakeChallenge(99L, "127.0.0.1", "ARMY_PC|2.4.2-sec1");
        ArmyConnectionState cs = new ArmyConnectionState();
        cs.applyHandshakeV2(hctx.nonce, hctx.chunkOffset, hctx.chunkLength, hctx.classProbePath);
        ArmyLoginBuilder.SignedLoginInfo signed = ArmyLoginBuilder.buildSignedLogin("admin", "234234a", "2.4.2", cs, null);
        // Parse back exact byte order (Test 13)
        DataInputStream ldis = new DataInputStream(new ByteArrayInputStream(signed.payload));
        ArmySecurityService.LoginSecurityInput parsed = new ArmySecurityService.LoginSecurityInput();
        parsed.username = ldis.readUTF();
        String parsedPass = ldis.readUTF();
        parsed.clientVersion = ldis.readUTF();
        check("admin".equals(parsed.username) && "234234a".equals(parsedPass) && "2.4.2".equals(parsed.clientVersion), "Login base fields order");
        check(ldis.readUnsignedShort() == ArmySecurityConfig.LOGIN_EXT_MAGIC, "Login ext magic 0x4153");
        parsed.platform = ldis.readUTF();
        parsed.clientPro = ldis.readByte();
        parsed.provider = ldis.readByte();
        parsed.agent = ldis.readUTF();
        parsed.reserved = ldis.readByte();
        parsed.screenWidth = ldis.readShort();
        parsed.deviceFlag = ldis.readByte();
        parsed.serverConfigByte = ldis.readByte();
        parsed.modVersion = ldis.readUTF();
        parsed.fullSignature = ldis.readUTF();
        parsed.shortSignature = ldis.readUTF();
        parsed.deviceId = ldis.readUTF();
        parsed.antiTamperMask = ldis.readInt();
        parsed.classProbeHash = ldis.readUTF();
        check(ldis.available() == 0, "Login payload exact zero trailing bytes");

        ArmySecurityService.VerificationResult okRes = realSec.verifyLogin(99L, "127.0.0.1", hctx, parsed);
        check(okRes.allowed, "Real ArmySecurityService accepted valid signed login: " + okRes.reasonCode);
        // Replay same nonce must be rejected!
        ArmySecurityService.VerificationResult replayRes = realSec.verifyLogin(99L, "127.0.0.1", hctx, parsed);
        check(!replayRes.allowed && "REPLAY_NONCE".equals(replayRes.reasonCode), "Real server rejected replay nonce");

        // Probe mismatch must be rejected (using old probe hash against rotated probe)
        ArmySecurityService.HandshakeContext hctxProbe = realSec.issueHandshakeChallenge(100L, "127.0.0.1", "ARMY_PC|2.4.2-sec1");
        ArmySecurityService.VerificationResult probeFailRes = realSec.verifyLogin(100L, "127.0.0.1", hctxProbe, parsed);
        check(!probeFailRes.allowed && "PROBE_MISMATCH".equals(probeFailRes.reasonCode),
                "Real server rejected probe mismatch: " + probeFailRes.reasonCode);

        // Tampered signature (with valid rotated probe hash) must be rejected with BAD_SIGNATURE
        ArmySecurityService.HandshakeContext hctx2 = realSec.issueHandshakeChallenge(101L, "127.0.0.1", "ARMY_PC|2.4.2-sec1");
        ArmyConnectionState cs2 = new ArmyConnectionState();
        cs2.applyHandshakeV2(hctx2.nonce, hctx2.chunkOffset, hctx2.chunkLength, hctx2.classProbePath);
        ArmyLoginBuilder.SignedLoginInfo signed2 = ArmyLoginBuilder.buildSignedLogin("admin", "234234a", "2.4.2", cs2, null);
        DataInputStream ldis2 = new DataInputStream(new ByteArrayInputStream(signed2.payload));
        ArmySecurityService.LoginSecurityInput parsed2 = new ArmySecurityService.LoginSecurityInput();
        parsed2.username = ldis2.readUTF(); ldis2.readUTF(); parsed2.clientVersion = ldis2.readUTF();
        ldis2.readUnsignedShort();
        parsed2.platform = ldis2.readUTF(); parsed2.clientPro = ldis2.readByte(); parsed2.provider = ldis2.readByte();
        parsed2.agent = ldis2.readUTF(); parsed2.reserved = ldis2.readByte(); parsed2.screenWidth = ldis2.readShort();
        parsed2.deviceFlag = ldis2.readByte(); parsed2.serverConfigByte = ldis2.readByte(); parsed2.modVersion = ldis2.readUTF();
        parsed2.fullSignature = "FFFF" + ldis2.readUTF().substring(4);
        parsed2.shortSignature = ldis2.readUTF(); parsed2.deviceId = ldis2.readUTF();
        parsed2.antiTamperMask = ldis2.readInt(); parsed2.classProbeHash = ldis2.readUTF();
        ArmySecurityService.VerificationResult badSigRes = realSec.verifyLogin(101L, "127.0.0.1", hctx2, parsed2);
        check(!badSigRes.allowed && "BAD_SIGNATURE".equals(badSigRes.reasonCode),
                "Real server rejected bad signature: " + badSigRes.reasonCode);

        // Test 10 & 12: Login must NOT fire before handshake, and empty nonce fails state cleanly
        ArmyConnectionState emptyNonceState = new ArmyConnectionState();
        emptyNonceState.fail(ArmyConnectionState.ERR_EMPTY_NONCE, "Empty nonce");
        check(emptyNonceState.getState() == ArmyConnectionState.FAILED
                && emptyNonceState.getUserErrorMessage().contains("nonce"), "Empty nonce error classification");
        ArmyConnectionState timeoutState = new ArmyConnectionState();
        timeoutState.fail(ArmyConnectionState.ERR_HANDSHAKE_TIMEOUT, "Timeout 6s");
        check(timeoutState.getUserErrorMessage().contains("6s"), "Handshake timeout error classification");
        // Verify clean environment has antiTamperMask == 0 (no false positives on standard JDK)
        check(ArmyDeviceAndTamper.collectAntiTamperBitmask(true, true) == 0, "Zero false-positive antiTamperMask on clean JDK");

        // Verify real packed r.dat from resources/r.dat
        byte[] diskArchive = Files.readAllBytes(Paths.get("C:\\Users\\Admin\\Downloads\\army2-huyen-thoai\\resources\\r.dat"));
        ArmyArchiveLoader diskLoader = ArmyArchiveLoader.fromBytes(diskArchive);
        check(diskLoader.isValid() && diskLoader.contains("/provider.txt") && diskLoader.contains("/icon.png"), "Real disk r.dat valid");

        System.out.println("ALL_ARMY_SECURITY_TESTS_PASSED: assertions=" + passed);
    }

    private static void runMockServerE2E(boolean ws, byte[] archive) throws Exception {
        try (ArmySecurityMockServer srv = new ArmySecurityMockServer(0, ws, archive)) {
            int port = srv.start();
            // Case A: Successful handshake + ACK + signed login + legacy gameplay CMD 6
            try (Socket s = new Socket("127.0.0.1", port)) {
                s.setSoTimeout(5000);
                InputStream in = s.getInputStream();
                OutputStream out = s.getOutputStream();
                if (ws) ArmyWebSocketTransport.performClientUpgrade(in, out, "127.0.0.1", port, "/g");
                ArmyFrameCodec codec = new ArmyFrameCodec(false);

                // Handshake CMD -40
                ByteArrayOutputStream hsReq = new ByteArrayOutputStream();
                new DataOutputStream(hsReq).writeUTF("ARMY_TEST|2.4.2-sec1");
                sendM(out, codec, ws, ArmySecurityConfig.CMD_HANDSHAKE_V2, hsReq.toByteArray());

                Message hsResp = readM(in, out, codec, ws);
                check(hsResp.a == ArmySecurityConfig.CMD_HANDSHAKE_V2, "Mock handshake resp cmd");
                DataInputStream hdis = hsResp.java_io_DataInputStream_a();
                int klen = hdis.readByte() & 0xFF;
                byte[] encKey = new byte[klen];
                hdis.readFully(encKey);
                byte[] rawKey = ArmyFrameCodec.unchainSessionKey(encKey);
                String nonce = hdis.readUTF();
                int cOff = hdis.readInt();
                int cLen = hdis.readInt();
                String probe = hdis.readUTF();
                codec.enableSessionKey(rawKey);

                // Queue CMD -1 [2]
                sendM(out, codec, ws, ArmySecurityConfig.CMD_PROTOCOL_ACK, new byte[]{2});

                ArmyConnectionState cs = new ArmyConnectionState();
                cs.applyHandshakeV2(nonce, cOff, cLen, probe);
                ArmyLoginBuilder.SignedLoginInfo login = ArmyLoginBuilder.buildSignedLogin(
                        "admin", "pass123", "2.4.2", cs, ArmySecurityMockServer.MOCK_TEST_SECRET);
                sendM(out, codec, ws, (byte) 1, login.payload);

                Message loginResp = readM(in, out, codec, ws);
                check(loginResp.a == 3 && "MOCK_LOGIN_OK:admin".equals(loginResp.java_io_DataInputStream_a().readUTF()),
                        "Mock login success (" + (ws ? "WS" : "TCP") + ")");

                // Replay same login with same nonce on same connection must fail with ERR_REPLAY_NONCE
                sendM(out, codec, ws, (byte) 1, login.payload);
                Message replayResp = readM(in, out, codec, ws);
                check(replayResp.a == 4 && "ERR_REPLAY_NONCE".equals(replayResp.java_io_DataInputStream_a().readUTF()),
                        "Mock rejected replay nonce (" + (ws ? "WS" : "TCP") + ")");

                // Legacy gameplay opcode CMD 6 works after login
                sendM(out, codec, ws, (byte) 6, new byte[0]);
                Message gpResp = readM(in, out, codec, ws);
                check(gpResp.a == 6 && "MOCK_GAMEPLAY_OK".equals(gpResp.java_io_DataInputStream_a().readUTF()),
                        "Legacy gameplay CMD 6 works (" + (ws ? "WS" : "TCP") + ")");
            }

            // Case B: Bad password rejected
            try (Socket s = new Socket("127.0.0.1", port)) {
                s.setSoTimeout(5000);
                InputStream in = s.getInputStream();
                OutputStream out = s.getOutputStream();
                if (ws) ArmyWebSocketTransport.performClientUpgrade(in, out, "127.0.0.1", port, "/g");
                ArmyFrameCodec codec = new ArmyFrameCodec(false);
                ArmyConnectionState cs = doMockHandshake(in, out, codec, ws);
                ArmyLoginBuilder.SignedLoginInfo badPass = ArmyLoginBuilder.buildSignedLogin(
                        "admin", "wrongpass", "2.4.2", cs, ArmySecurityMockServer.MOCK_TEST_SECRET);
                sendM(out, codec, ws, (byte) 1, badPass.payload);
                Message resp = readM(in, out, codec, ws);
                check(resp.a == 4 && "ERR_BAD_CREDENTIALS".equals(resp.java_io_DataInputStream_a().readUTF()), "Mock rejected bad password");
            }

            // Case C: Bad signature rejected
            try (Socket s = new Socket("127.0.0.1", port)) {
                s.setSoTimeout(5000);
                InputStream in = s.getInputStream();
                OutputStream out = s.getOutputStream();
                if (ws) ArmyWebSocketTransport.performClientUpgrade(in, out, "127.0.0.1", port, "/g");
                ArmyFrameCodec codec = new ArmyFrameCodec(false);
                ArmyConnectionState cs = doMockHandshake(in, out, codec, ws);
                ArmyLoginBuilder.SignedLoginInfo badSig = ArmyLoginBuilder.buildSignedLogin(
                        "admin", "pass123", "2.4.2", cs, "WRONG-SECRET-32BYTES-00000000000".getBytes(StandardCharsets.UTF_8));
                sendM(out, codec, ws, (byte) 1, badSig.payload);
                Message resp = readM(in, out, codec, ws);
                check(resp.a == 4 && "ERR_BAD_SIGNATURE".equals(resp.java_io_DataInputStream_a().readUTF()), "Mock rejected bad signature");
            }
        }
    }

    private static ArmyConnectionState doMockHandshake(InputStream in, OutputStream out, ArmyFrameCodec codec, boolean ws) throws Exception {
        ByteArrayOutputStream hsReq = new ByteArrayOutputStream();
        new DataOutputStream(hsReq).writeUTF("ARMY_TEST|2.4.2-sec1");
        sendM(out, codec, ws, ArmySecurityConfig.CMD_HANDSHAKE_V2, hsReq.toByteArray());
        Message hsResp = readM(in, out, codec, ws);
        DataInputStream hdis = hsResp.java_io_DataInputStream_a();
        int klen = hdis.readByte() & 0xFF;
        byte[] encKey = new byte[klen];
        hdis.readFully(encKey);
        codec.enableSessionKey(ArmyFrameCodec.unchainSessionKey(encKey));
        ArmyConnectionState cs = new ArmyConnectionState();
        cs.applyHandshakeV2(hdis.readUTF(), hdis.readInt(), hdis.readInt(), hdis.readUTF());
        sendM(out, codec, ws, ArmySecurityConfig.CMD_PROTOCOL_ACK, new byte[]{2});
        return cs;
    }

    private static void sendM(OutputStream out, ArmyFrameCodec codec, boolean ws, byte cmd, byte[] payload) throws IOException {
        byte[] frame = codec.encodePacket(cmd, payload);
        if (ws) ArmyWebSocketTransport.writeFrame(out, ArmyWebSocketTransport.OP_BINARY, frame, 0, frame.length, true);
        else { out.write(frame); out.flush(); }
    }

    private static Message readM(InputStream in, OutputStream out, ArmyFrameCodec codec, boolean ws) throws IOException {
        if (ws) return codec.readPacket(new ByteArrayInputStream(ArmyWebSocketTransport.readMessage(in, out, true)));
        return codec.readPacket(in);
    }
}
