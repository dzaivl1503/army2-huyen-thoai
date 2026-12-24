import game.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;

/**
 * Mock Server local kiem thu day du luong bao mat Army (Phan G):
 * - Ho tro ca TCP tho va WebSocket /g (RFC 6455) tuy cau hinh
 * - Nhan CMD -40 ("<channel>|<modVersion>"), sinh session key + nonce ngau nhien, tra key XOR chuoi + chunk + probe
 * - Giai XOR goi tin sau handshake bang bo dem nhan rieng
 * - Nhan CMD -1 payload [2]
 * - Parse du goi Login CMD 1 (KHONG in password, secret hay session key ra log!)
 * - Kiem tra chu ky day du & rut gon bang test secret rieng, kiem tra nonce dung 1 lan / het han / replay
 * - Tra ket qua login thanh cong (CMD 3) / that bai (CMD 4) va echo gameplay opcode (CMD 6) de test tuong thich.
 *
 * Chay CLI:
 *   java -cp <cp> ArmySecurityMockServer <port> <tcp|ws> <r.dat path>
 */
public final class ArmySecurityMockServer implements AutoCloseable {

    public static final byte[] MOCK_TEST_SECRET = "ARMY-MOCK-ONLY-TEST-SECRET-32B!!".getBytes(StandardCharsets.UTF_8);

    private final int port;
    private final boolean webSocketMode;
    private final byte[] archiveBytes;
    private final ArmyArchiveLoader refArchive;
    private final SecureRandom rng = new SecureRandom();
    private final Map<String, String> validAccounts = new ConcurrentHashMap<>();
    private final Map<String, Long> activeNonces = new ConcurrentHashMap<>();
    private final Set<String> consumedNonces = ConcurrentHashMap.newKeySet();

    private ServerSocket serverSocket;
    private volatile boolean running;
    private Thread acceptThread;

    public ArmySecurityMockServer(int port, boolean webSocketMode, byte[] archiveBytes) {
        this.port = port;
        this.webSocketMode = webSocketMode;
        this.archiveBytes = archiveBytes;
        this.refArchive = archiveBytes != null ? ArmyArchiveLoader.fromBytes(archiveBytes) : null;
        this.validAccounts.put("admin", "pass123");
        this.validAccounts.put("tester", "secret456");
    }

    public void addAccount(String user, String pass) {
        validAccounts.put(user.trim().toLowerCase(Locale.ROOT), pass);
    }

    public int start() throws IOException {
        this.serverSocket = new ServerSocket(this.port, 50, InetAddress.getByName("127.0.0.1"));
        this.running = true;
        this.acceptThread = new Thread(() -> {
            while (running) {
                try {
                    Socket sock = serverSocket.accept();
                    Thread t = new Thread(() -> handleClient(sock), "MockClient");
                    t.setDaemon(true);
                    t.start();
                } catch (IOException e) {
                    if (running) {
                        System.err.println("[MockServer] accept error: " + e.getMessage());
                    }
                }
            }
        }, "ArmySecurityMockServer-Accept");
        this.acceptThread.setDaemon(true);
        this.acceptThread.start();
        return this.serverSocket.getLocalPort();
    }

    public int getBoundPort() {
        return serverSocket != null ? serverSocket.getLocalPort() : port;
    }

    @Override
    public void close() {
        running = false;
        if (serverSocket != null) {
            try { serverSocket.close(); } catch (IOException ignored) {}
        }
    }

    private void handleClient(Socket sock) {
        try (Socket s = sock) {
            s.setSoTimeout(10_000);
            InputStream in = s.getInputStream();
            OutputStream out = s.getOutputStream();

            if (webSocketMode) {
                performServerWsUpgrade(in, out);
            }

            ArmyFrameCodec codec = new ArmyFrameCodec(false);
            String issuedNonce = null;
            int issuedChunkOff = 0;
            int issuedChunkLen = 0;
            String issuedProbe = "/provider.txt";
            boolean acked = false;
            boolean loggedIn = false;

            while (running) {
                Message msg = readTransportMessage(in, out, codec);
                if (msg == null) break;

                if (msg.a == ArmySecurityConfig.CMD_HANDSHAKE_V2 && !codec.isXorEnabled()) {
                    DataInputStream dis = msg.java_io_DataInputStream_a();
                    String tag = dis.available() > 0 ? dis.readUTF() : "";
                    if (!tag.contains("|")) {
                        sendLoginFail(out, codec, "BAD_CHANNEL_TAG");
                        break;
                    }
                    byte[] rawKey = new byte[16];
                    rng.nextBytes(rawKey);
                    byte[] chained = ArmyFrameCodec.chainSessionKey(rawKey);
                    byte[] nonceBytes = new byte[16];
                    rng.nextBytes(nonceBytes);
                    issuedNonce = ArmyCryptoMath.toHexUpper(nonceBytes);
                    activeNonces.put(issuedNonce, System.currentTimeMillis() + 30_000L);

                    if (archiveBytes != null && archiveBytes.length >= 128) {
                        issuedChunkLen = 64;
                        issuedChunkOff = Math.min(32, archiveBytes.length - issuedChunkLen);
                    }

                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    DataOutputStream dos = new DataOutputStream(baos);
                    dos.writeByte(chained.length);
                    dos.write(chained);
                    dos.writeUTF(issuedNonce);
                    dos.writeInt(issuedChunkOff);
                    dos.writeInt(issuedChunkLen);
                    dos.writeUTF(issuedProbe);
                    dos.flush();

                    sendTransportMessage(out, codec, ArmySecurityConfig.CMD_HANDSHAKE_V2, baos.toByteArray());
                    codec.enableSessionKey(rawKey);
                    ArmyCryptoMath.wipe(rawKey);
                    continue;
                }

                if (!codec.isXorEnabled()) {
                    break;
                }

                if (msg.a == ArmySecurityConfig.CMD_PROTOCOL_ACK) {
                    DataInputStream ackIn = msg.java_io_DataInputStream_a();
                    if (ackIn != null && ackIn.available() >= 1 && ackIn.readByte() == ArmySecurityConfig.PROTOCOL_ACK_MODE) {
                        acked = true;
                    }
                    continue;
                }

                if (msg.a == 1) {
                    handleMockLogin(out, codec, msg, issuedNonce, issuedChunkOff, issuedChunkLen, issuedProbe, acked);
                    loggedIn = true;
                    continue;
                }

                // Opcode gameplay cu sau login (vd CMD 6 ROOM_LIST) van hoat dong binh thuong
                if (loggedIn && msg.a == 6) {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    DataOutputStream dos = new DataOutputStream(baos);
                    dos.writeUTF("MOCK_GAMEPLAY_OK");
                    dos.flush();
                    sendTransportMessage(out, codec, (byte) 6, baos.toByteArray());
                }
            }
        } catch (EOFException ignored) {
        } catch (Exception e) {
            if (running) {
                System.err.println("[MockServer] client session ended: " + e.getMessage());
            }
        }
    }

    private void handleMockLogin(OutputStream out, ArmyFrameCodec codec, Message msg,
                                 String issuedNonce, int chunkOff, int chunkLen, String probePath,
                                 boolean acked) throws Exception {
        DataInputStream dis = msg.java_io_DataInputStream_a();
        String user = dis.readUTF().trim();
        String pass = dis.readUTF().trim();
        String clientVer = dis.readUTF().trim();

        if (!acked) {
            sendLoginFail(out, codec, "ERR_NO_PROTOCOL_ACK");
            return;
        }
        if (dis.available() < 2 || dis.readUnsignedShort() != ArmySecurityConfig.LOGIN_EXT_MAGIC) {
            sendLoginFail(out, codec, "ERR_MISSING_EXT");
            return;
        }
        String platform = dis.readUTF();
        byte clientPro = dis.readByte();
        byte provider = dis.readByte();
        String agent = dis.readUTF();
        byte reserved = dis.readByte();
        short screenW = dis.readShort();
        byte deviceFlag = dis.readByte();
        byte cfgByte = dis.readByte();
        String modVer = dis.readUTF();
        String fullSig = dis.readUTF();
        String shortSig = dis.readUTF();
        String deviceId = dis.readUTF();
        int antiTamperMask = dis.readInt();
        String classProbeHash = dis.readUTF();

        // Kiem tra replay / het han nonce
        if (issuedNonce == null || consumedNonces.contains(issuedNonce)) {
            sendLoginFail(out, codec, "ERR_REPLAY_NONCE");
            return;
        }
        Long exp = activeNonces.remove(issuedNonce);
        if (exp == null || System.currentTimeMillis() > exp) {
            sendLoginFail(out, codec, "ERR_EXPIRED_NONCE");
            return;
        }
        consumedNonces.add(issuedNonce);

        String expectedChunkHash = (refArchive != null && chunkLen > 0)
                ? refArchive.hashArchiveChunk(chunkOff, chunkLen) : "";
        String expectedShort = ArmySecretVault.signLogin(MOCK_TEST_SECRET, false, issuedNonce, user,
                expectedChunkHash, classProbeHash, deviceId, antiTamperMask, clientVer, modVer);
        String expectedFull = ArmySecretVault.signLogin(MOCK_TEST_SECRET, true, issuedNonce, user,
                expectedChunkHash, classProbeHash, deviceId, antiTamperMask, clientVer, modVer);

        if (!ArmyCryptoMath.constantTimeEquals(expectedShort, shortSig)
                || !ArmyCryptoMath.constantTimeEquals(expectedFull, fullSig)) {
            sendLoginFail(out, codec, "ERR_BAD_SIGNATURE");
            return;
        }

        String normUser = user.toLowerCase(Locale.ROOT);
        String expectedPass = validAccounts.get(normUser);
        if (expectedPass == null || !expectedPass.equals(pass)) {
            sendLoginFail(out, codec, "ERR_BAD_CREDENTIALS");
            return;
        }

        // Khong log password/secret/session key!
        System.out.println("[MockServer] LOGIN OK user=" + normUser + " platform=" + platform
                + " dev=" + deviceId + " mask=" + antiTamperMask + " screen=" + screenW
                + " pro=" + clientPro + " prov=" + provider + " agent=" + agent
                + " res=" + reserved + " devFlag=" + deviceFlag + " cfg=" + cfgByte);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);
        dos.writeUTF("MOCK_LOGIN_OK:" + normUser);
        dos.flush();
        sendTransportMessage(out, codec, (byte) 3, baos.toByteArray());
    }

    private void sendLoginFail(OutputStream out, ArmyFrameCodec codec, String code) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);
        dos.writeUTF(code);
        dos.flush();
        sendTransportMessage(out, codec, (byte) 4, baos.toByteArray());
    }

    private Message readTransportMessage(InputStream in, OutputStream out, ArmyFrameCodec codec) throws IOException {
        if (webSocketMode) {
            byte[] wsData = ArmyWebSocketTransport.readMessage(in, out, false);
            return codec.readPacket(new ByteArrayInputStream(wsData));
        }
        return codec.readPacket(in);
    }

    private void sendTransportMessage(OutputStream out, ArmyFrameCodec codec, byte cmd, byte[] payload) throws IOException {
        byte[] frame = codec.encodePacket(cmd, payload);
        if (webSocketMode) {
            ArmyWebSocketTransport.writeFrame(out, ArmyWebSocketTransport.OP_BINARY, frame, 0, frame.length, false);
        } else {
            out.write(frame);
            out.flush();
        }
    }

    private static void performServerWsUpgrade(InputStream in, OutputStream out) throws IOException {
        ByteArrayOutputStream hdr = new ByteArrayOutputStream();
        int matched = 0;
        while (matched < 4) {
            int b = in.read();
            if (b == -1) throw new EOFException("WS client closed during upgrade");
            hdr.write(b);
            if ((matched == 0 && b == '\r') || (matched == 1 && b == '\n')
                    || (matched == 2 && b == '\r') || (matched == 3 && b == '\n')) {
                matched++;
            } else {
                matched = (b == '\r') ? 1 : 0;
            }
        }
        String req = hdr.toString(StandardCharsets.UTF_8);
        if (!req.startsWith("GET /g ")) {
            out.write("HTTP/1.1 404 Not Found\r\n\r\n".getBytes(StandardCharsets.UTF_8));
            out.flush();
            throw new IOException("Bad WS path");
        }
        String wsKey = "";
        for (String line : req.split("\r\n")) {
            if (line.toLowerCase(Locale.ROOT).startsWith("sec-websocket-key:")) {
                wsKey = line.substring(line.indexOf(':') + 1).trim();
            }
        }
        String accept;
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            byte[] dig = sha1.digest((wsKey + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").getBytes(StandardCharsets.UTF_8));
            accept = Base64.getEncoder().encodeToString(dig);
        } catch (Exception e) {
            throw new IOException(e);
        }
        String resp = "HTTP/1.1 101 Switching Protocols\r\n"
                + "Upgrade: websocket\r\n"
                + "Connection: Upgrade\r\n"
                + "Sec-WebSocket-Accept: " + accept + "\r\n\r\n";
        out.write(resp.getBytes(StandardCharsets.UTF_8));
        out.flush();
    }

    public static void main(String[] args) throws Exception {
        int port = args.length >= 1 ? Integer.parseInt(args[0]) : 19229;
        boolean ws = args.length >= 2 && "ws".equalsIgnoreCase(args[1]);
        byte[] arc = args.length >= 3 ? java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(args[2])) : null;
        try (ArmySecurityMockServer srv = new ArmySecurityMockServer(port, ws, arc)) {
            int bound = srv.start();
            System.out.println("[ArmySecurityMockServer] Listening on 127.0.0.1:" + bound + " mode=" + (ws ? "WS /g" : "TCP"));
            Thread.sleep(Long.MAX_VALUE);
        }
    }
}
