package tab.tab3;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import javax.microedition.io.SocketConnection;

/**
 * Lop ket noi mang chinh cua Client Army2, nang cap kien truc nhieu lop:
 * - State machine 8 trang thai + ma loi phan loai ro rang (ArmyConnectionState)
 * - Ho tro TCP tho hoac WebSocket RFC 6455 (GET /g + mask 4 byte ngau nhien tung frame)
 * - Bat tay CMD -40 (channel|modVersion -> session key XOR chuoi + nonce + chunk/probe)
 * - Timeout bat tay 6 giay, xoa sach hang doi phien cu khi mat ket noi/reconnect
 * - Ma hoa XOR phien hai chieu voi bo dem gui/nhan doc lap
 * - Chi ky va gui CMD 1 Login SAU KHI bat tay CMD -40 thanh cong & da gui CMD -1 [2]
 */
public final class MessageHandler
implements IServerListener {
    private static MessageHandler var_game_MessageHandler_l1l111Il1II;
    private DataOutputStream var_java_io_DataOutputStream_l1l111Il1II;
    public DataInputStream var_java_io_DataInputStream_a;
    public INetworkCallback var_game_INetworkCallback_a;
    private SocketConnection var_javax_microedition_io_SocketConnection_l1l111Il1II;
    public boolean var_boolean_a;
    public boolean b;
    private final GameHelper46 var_game_GameHelper46_l1l111Il1II = new GameHelper46(this);
    private Thread var_java_lang_Thread_l11ll11Il1I;
    public Thread var_java_lang_Thread_a;
    private int var_int_l11ll11Il1I;
    public int var_int_a;
    boolean c;
    public byte[] var_byte_arr_a = null;
    private byte var_byte_l1l111Il1II;
    private byte var_byte_l11ll11Il1I;
    public static boolean d;

    // Trang thai & bao mat phien Army v2
    public final ArmyConnectionState connState = new ArmyConnectionState();
    volatile boolean useWebSocket = false;
    private volatile String pendingLoginUser = null;
    private volatile String pendingLoginPass = null;
    private volatile String pendingLoginVer = null;

    public static MessageHandler game_MessageHandler_a() {
        return var_game_MessageHandler_l1l111Il1II;
    }

    public final void a(String string, int n) {
        if (!this.var_boolean_a && !this.b) {
            this.c = false;
            this.var_byte_l1l111Il1II = 0;
            this.var_byte_l11ll11Il1I = 0;
            this.var_game_GameHelper46_l1l111Il1II.clearQueue();
            this.connState.reset();
            this.connState.setState(ArmyConnectionState.CONNECTING_TRANSPORT);
            this.var_javax_microedition_io_SocketConnection_l1l111Il1II = null;
            this.var_java_lang_Thread_l11ll11Il1I = new Thread(new GameHelper38(this, string, n));
            this.var_java_lang_Thread_l11ll11Il1I.start();
        }
    }

    public final void a(Message message) {
        this.var_game_GameHelper46_l1l111Il1II.a(message);
    }

    /**
     * Dang ky thong tin login cho phien hien tai.
     * Khong bao gio gui CMD 1 truoc khi bat tay CMD -40 hoan tat va co nonce hop le!
     */
    public final synchronized void queueProtectedLogin(String username, String password, String version) {
        this.pendingLoginUser = username;
        this.pendingLoginPass = password;
        this.pendingLoginVer = version;
        if (this.c && this.connState.getState() == ArmyConnectionState.READY_TO_LOGIN) {
            this.flushPendingLoginLocked();
        }
    }

    final synchronized void flushPendingLoginLocked() {
        if (this.pendingLoginUser == null || !this.c) {
            return;
        }
        String u = this.pendingLoginUser;
        String p = this.pendingLoginPass;
        String v = this.pendingLoginVer;
        this.pendingLoginUser = null;
        this.pendingLoginPass = null;
        this.pendingLoginVer = null;

        try {
            if (this.connState.isHandshakeV2()) {
                if (this.connState.getNonce() == null || this.connState.getNonce().length() == 0) {
                    this.failConnection(ArmyConnectionState.ERR_EMPTY_NONCE, "Empty nonce before login");
                    return;
                }
                ArmyLoginBuilder.SignedLoginInfo info = ArmyLoginBuilder.buildSignedLogin(u, p, v, this.connState, null);
                this.connState.setState(ArmyConnectionState.LOGGING_IN);
                Message m = new Message((byte) 1);
                m.java_io_DataOutputStream_a().write(info.payload, 0, info.payload.length);
                this.var_game_GameHelper46_l1l111Il1II.a(m);
            } else {
                // Legacy fallback neu server cu tra CMD -27
                this.connState.setState(ArmyConnectionState.LOGGING_IN);
                Message m = new Message(1);
                m.java_io_DataOutputStream_a().writeUTF(u);
                m.java_io_DataOutputStream_a().writeUTF(p);
                m.java_io_DataOutputStream_a().writeUTF(v);
                this.var_game_GameHelper46_l1l111Il1II.a(m);
            }
        } catch (Exception e) {
            this.failConnection(ArmyConnectionState.ERR_ARCHIVE_ERROR, "Login build failed");
        }
    }

    final void failConnection(int errCode, String detail) {
        this.connState.fail(errCode, detail);
        this.II1IlllIl11();
        if (this.var_game_INetworkCallback_a != null) {
            this.var_game_INetworkCallback_a.a();
        }
    }

    synchronized void sendRawFrame(byte[] frame) throws IOException {
        OutputStream out = this.var_java_io_DataOutputStream_l1l111Il1II;
        if (out == null) throw new IOException("Output stream closed");
        if (this.useWebSocket) {
            ArmyWebSocketTransport.writeFrame(out, ArmyWebSocketTransport.OP_BINARY, frame, 0, frame.length, true);
        } else {
            out.write(frame);
            out.flush();
        }
    }

    private synchronized void II1IlllIl11(Message message) {
        if (message == null || this.var_java_io_DataOutputStream_l1l111Il1II == null) {
            return;
        }
        byte[] byArray = message.byte_arr_a();
        try {
            int payloadLen = byArray != null ? byArray.length : 0;
            if (payloadLen < 0 || payloadLen > ArmySecurityConfig.MAX_PACKET_SIZE) {
                return;
            }
            byte[] frame = new byte[5 + payloadLen];
            frame[0] = this.c ? this.I1I1Il1lIII1(message.a) : message.a;
            if (this.c) {
                frame[1] = this.I1I1Il1lIII1((byte) (payloadLen >>> 24));
                frame[2] = this.I1I1Il1lIII1((byte) (payloadLen >>> 16));
                frame[3] = this.I1I1Il1lIII1((byte) (payloadLen >>> 8));
                frame[4] = this.I1I1Il1lIII1((byte) payloadLen);
                for (int i = 0; i < payloadLen; ++i) {
                    frame[5 + i] = this.I1I1Il1lIII1(byArray[i]);
                }
            } else {
                frame[1] = (byte) (payloadLen >>> 24);
                frame[2] = (byte) (payloadLen >>> 16);
                frame[3] = (byte) (payloadLen >>> 8);
                frame[4] = (byte) payloadLen;
                if (payloadLen > 0) {
                    System.arraycopy(byArray, 0, frame, 5, payloadLen);
                }
            }
            this.sendRawFrame(frame);
            this.var_int_l11ll11Il1I += frame.length;
        } catch (Exception exception) {
            // Loi ghi mang -> luong doc se don sach ket noi
        }
    }

    private byte I1I1Il1lIII1(byte by) {
        byte[] byArray = this.var_byte_arr_a;
        byte by2 = this.var_byte_l11ll11Il1I;
        this.var_byte_l11ll11Il1I = (byte)(by2 + 1);
        by = (byte)(byArray[by2] & 0xFF ^ by & 0xFF);
        if (this.var_byte_l11ll11Il1I >= this.var_byte_arr_a.length) {
            this.var_byte_l11ll11Il1I = (byte)(this.var_byte_l11ll11Il1I % this.var_byte_arr_a.length);
        }
        return by;
    }

    public final void void_a() {
        this.II1IlllIl11();
    }

    private void II1IlllIl11() {
        ArmyCryptoMath.wipe(this.var_byte_arr_a);
        this.var_byte_arr_a = null;
        this.var_byte_l1l111Il1II = 0;
        this.var_byte_l11ll11Il1I = 0;
        this.c = false;
        this.useWebSocket = false;
        this.pendingLoginUser = null;
        this.pendingLoginPass = null;
        this.pendingLoginVer = null;
        this.var_game_GameHelper46_l1l111Il1II.clearQueue();
        try {
            this.var_boolean_a = false;
            this.b = false;
            if (this.var_javax_microedition_io_SocketConnection_l1l111Il1II != null) {
                this.var_javax_microedition_io_SocketConnection_l1l111Il1II.close();
                this.var_javax_microedition_io_SocketConnection_l1l111Il1II = null;
            }
            if (this.var_java_io_DataOutputStream_l1l111Il1II != null) {
                this.var_java_io_DataOutputStream_l1l111Il1II.close();
                this.var_java_io_DataOutputStream_l1l111Il1II = null;
            }
            if (this.var_java_io_DataInputStream_a != null) {
                this.var_java_io_DataInputStream_a.close();
                this.var_java_io_DataInputStream_a = null;
            }
            this.var_java_lang_Thread_a = null;
            if (this.connState.getState() != ArmyConnectionState.FAILED) {
                this.connState.setState(ArmyConnectionState.DISCONNECTED);
            }
            return;
        } catch (Exception exception) {
            return;
        }
    }

    static SocketConnection javax_microedition_io_SocketConnection_a(MessageHandler messageHandler) {
        return messageHandler.var_javax_microedition_io_SocketConnection_l1l111Il1II;
    }

    static void a(MessageHandler messageHandler, SocketConnection socketConnection) {
        messageHandler.var_javax_microedition_io_SocketConnection_l1l111Il1II = socketConnection;
    }

    static void a(MessageHandler messageHandler, DataOutputStream dataOutputStream) {
        messageHandler.var_java_io_DataOutputStream_l1l111Il1II = dataOutputStream;
    }

    static DataOutputStream getOut(MessageHandler messageHandler) {
        return messageHandler.var_java_io_DataOutputStream_l1l111Il1II;
    }

    static GameHelper46 game_GameHelper46_a(MessageHandler messageHandler) {
        return messageHandler.var_game_GameHelper46_l1l111Il1II;
    }

    static void a(MessageHandler messageHandler, Message message) {
        messageHandler.II1IlllIl11(message);
    }

    static void void_a(MessageHandler messageHandler) {
        messageHandler.II1IlllIl11();
    }

    static byte a(MessageHandler messageHandler, byte by) {
        byte[] byArray = messageHandler.var_byte_arr_a;
        byte by2 = messageHandler.var_byte_l1l111Il1II;
        messageHandler.var_byte_l1l111Il1II = (byte)(by2 + 1);
        by = (byte)(byArray[by2] & 0xFF ^ by & 0xFF);
        if (messageHandler.var_byte_l1l111Il1II >= messageHandler.var_byte_arr_a.length) {
            messageHandler.var_byte_l1l111Il1II = (byte)(messageHandler.var_byte_l1l111Il1II % messageHandler.var_byte_arr_a.length);
        }
        return by;
    }

    static {
        var_game_MessageHandler_l1l111Il1II = new MessageHandler();
    }
}
