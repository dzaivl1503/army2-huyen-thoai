package tab.tab3;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;

final class GameHelper15
implements Runnable {
    private MessageHandler I1Il11IIl;

    GameHelper15(MessageHandler messageHandler) {
        this.I1Il11IIl = messageHandler;
    }

    private static void readFullyStrict(InputStream in, byte[] dst, int len) throws IOException {
        int got = 0;
        while (got < len) {
            int n = in.read(dst, got, len - got);
            if (n == -1) throw new EOFException("Socket EOF");
            got += n;
        }
    }

    private Message readOneMessageFromStream(InputStream in) throws IOException {
        int rawCmd = in.read();
        if (rawCmd == -1) throw new EOFException("Socket EOF");
        byte cmd = (byte) rawCmd;
        if (this.I1Il11IIl.c) {
            cmd = MessageHandler.a(this.I1Il11IIl, cmd);
        }

        byte[] payload;
        if (cmd == 90) {
            byte[] lb = new byte[4];
            readFullyStrict(in, lb, 4);
            int len = ArmyCryptoMath.readIntBE(lb, 0);
            if (len < 0 || len > ArmySecurityConfig.MAX_PACKET_SIZE) {
                throw new IOException("Invalid raw len: " + len);
            }
            payload = new byte[len];
            if (len > 0) readFullyStrict(in, payload, len);
            this.I1Il11IIl.var_int_a += len + 5;
        } else {
            byte[] lb = new byte[4];
            readFullyStrict(in, lb, 4);
            int len;
            if (this.I1Il11IIl.c) {
                int b1 = MessageHandler.a(this.I1Il11IIl, lb[0]) & 0xFF;
                int b2 = MessageHandler.a(this.I1Il11IIl, lb[1]) & 0xFF;
                int b3 = MessageHandler.a(this.I1Il11IIl, lb[2]) & 0xFF;
                int b4 = MessageHandler.a(this.I1Il11IIl, lb[3]) & 0xFF;
                len = (b1 << 24) | (b2 << 16) | (b3 << 8) | b4;
            } else {
                len = ArmyCryptoMath.readIntBE(lb, 0);
            }
            if (len < 0 || len > ArmySecurityConfig.MAX_PACKET_SIZE) {
                throw new IOException("Invalid packet len: " + len);
            }
            payload = new byte[len];
            if (len > 0) {
                readFullyStrict(in, payload, len);
                if (this.I1Il11IIl.c) {
                    for (int i = 0; i < payload.length; ++i) {
                        payload[i] = MessageHandler.a(this.I1Il11IIl, payload[i]);
                    }
                }
            }
            this.I1Il11IIl.var_int_a += len + 5;
        }
        return new Message(cmd, payload);
    }

    public final void run() {
        try {
            while (this.I1Il11IIl.var_boolean_a) {
                if (this.I1Il11IIl.useWebSocket) {
                    byte[] wsPayload = ArmyWebSocketTransport.readMessage(
                            this.I1Il11IIl.var_java_io_DataInputStream_a,
                            MessageHandler.getOut(this.I1Il11IIl),
                            true);
                    ByteArrayInputStream bais = new ByteArrayInputStream(wsPayload);
                    while (bais.available() > 0 && this.I1Il11IIl.var_boolean_a) {
                        Message m = readOneMessageFromStream(bais);
                        dispatchIncoming(m);
                    }
                } else {
                    Message m = readOneMessageFromStream(this.I1Il11IIl.var_java_io_DataInputStream_a);
                    dispatchIncoming(m);
                }
            }
        } catch (Exception ignored) {
        }
        if (this.I1Il11IIl.var_boolean_a) {
            if (this.I1Il11IIl.connState.getState() != ArmyConnectionState.FAILED) {
                this.I1Il11IIl.connState.fail(ArmyConnectionState.ERR_DISCONNECTED_MID, "Disconnected");
            }
            if (this.I1Il11IIl.var_game_INetworkCallback_a != null) {
                this.I1Il11IIl.var_game_INetworkCallback_a.b();
            }
            if (MessageHandler.javax_microedition_io_SocketConnection_a(this.I1Il11IIl) != null) {
                MessageHandler.void_a(this.I1Il11IIl);
            }
        }
    }

    private void dispatchIncoming(Message message) {
        if (message == null) return;
        try {
            if (message.a == ArmySecurityConfig.CMD_HANDSHAKE_V2 && !this.I1Il11IIl.c) {
                this.handleHandshakeV2(message);
                return;
            }
            if (message.a == -27 && !this.I1Il11IIl.c) {
                this.handleLegacyKey(message);
                return;
            }
            if (message.a == 3) {
                this.I1Il11IIl.connState.setState(ArmyConnectionState.CONNECTED);
            }
            if (this.I1Il11IIl.var_game_INetworkCallback_a != null) {
                this.I1Il11IIl.var_game_INetworkCallback_a.a(message);
            }
        } catch (Exception ignored) {
        }
    }

    private void handleHandshakeV2(Message msg) {
        try {
            DataInputStream dis = msg.java_io_DataInputStream_a();
            int keyLen = dis.readByte() & 0xFF;
            if (keyLen < 16 || keyLen > 64) {
                this.I1Il11IIl.failConnection(ArmyConnectionState.ERR_HANDSHAKE_INVALID, "Invalid keyLength");
                return;
            }
            byte[] encKey = new byte[keyLen];
            dis.readFully(encKey);
            byte[] rawKey = ArmyFrameCodec.unchainSessionKey(encKey);
            ArmyCryptoMath.wipe(encKey);

            String nonce = dis.readUTF();
            int chunkOffset = dis.readInt();
            int chunkLength = dis.readInt();
            String classProbePath = dis.readUTF();

            if (nonce == null || nonce.trim().length() == 0) {
                ArmyCryptoMath.wipe(rawKey);
                this.I1Il11IIl.failConnection(ArmyConnectionState.ERR_EMPTY_NONCE, "Empty nonce");
                return;
            }
            if (chunkOffset < 0 || chunkLength < 0 || chunkLength > 65536) {
                ArmyCryptoMath.wipe(rawKey);
                this.I1Il11IIl.failConnection(ArmyConnectionState.ERR_HANDSHAKE_INVALID, "Invalid chunk bounds");
                return;
            }
            if (classProbePath != null && classProbePath.length() > 0 && !ArmySecurityConfig.isAllowedProbePath(classProbePath)) {
                ArmyCryptoMath.wipe(rawKey);
                this.I1Il11IIl.failConnection(ArmyConnectionState.ERR_HANDSHAKE_INVALID, "Probe path outside allowlist");
                return;
            }

            // Chi bat XOR phien sau khi validate thanh cong toan bo handshake
            this.I1Il11IIl.var_byte_arr_a = rawKey;
            this.I1Il11IIl.c = true;
            this.I1Il11IIl.connState.applyHandshakeV2(nonce, chunkOffset, chunkLength, classProbePath);

            // Xep hang CMD -1 payload [2] truoc khi gui Login CMD 1 (Phan D)
            Message ack = new Message(ArmySecurityConfig.CMD_PROTOCOL_ACK);
            ack.java_io_DataOutputStream_a().writeByte(ArmySecurityConfig.PROTOCOL_ACK_MODE);
            MessageHandler.game_GameHelper46_a(this.I1Il11IIl).a(ack);

            // Gui goi Login da ky neu nguoi choi da bam Dang nhap
            this.I1Il11IIl.flushPendingLoginLocked();
        } catch (IOException e) {
            this.I1Il11IIl.failConnection(ArmyConnectionState.ERR_HANDSHAKE_INVALID, "Malformed handshake");
        }
    }

    private void handleLegacyKey(Message object) {
        try {
            DataInputStream dis = object.java_io_DataInputStream_a();
            int n2 = dis.readByte() & 0xFF;
            if (n2 < 8 || n2 > 64) {
                this.I1Il11IIl.failConnection(ArmyConnectionState.ERR_HANDSHAKE_INVALID, "Invalid legacy keyLen");
                return;
            }
            byte[] encKey = new byte[n2];
            dis.readFully(encKey);
            this.I1Il11IIl.var_byte_arr_a = ArmyFrameCodec.unchainSessionKey(encKey);
            ArmyCryptoMath.wipe(encKey);
            this.I1Il11IIl.c = true;
            this.I1Il11IIl.connState.applyLegacyHandshake();
            this.I1Il11IIl.flushPendingLoginLocked();
        } catch (IOException e) {
            this.I1Il11IIl.failConnection(ArmyConnectionState.ERR_HANDSHAKE_INVALID, "Legacy key error");
        }
    }
}
