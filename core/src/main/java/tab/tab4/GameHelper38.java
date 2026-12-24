package tab.tab4;

import javax.microedition.io.Connector;
import javax.microedition.io.SocketConnection;

final class GameHelper38
implements Runnable {
    private final String var_java_lang_String_lll1ll1l1;
    private final int var_int_lll1ll1l1;
    final MessageHandler a;

    GameHelper38(MessageHandler messageHandler, String string, int n) {
        this.a = messageHandler;
        this.var_java_lang_String_lll1ll1l1 = string;
        this.var_int_lll1ll1l1 = n;
    }

    public final void run() {
        MessageHandler.d = false;
        this.a.b = true;
        this.a.var_boolean_a = true;
        this.a.connState.setState(ArmyConnectionState.CONNECTING_TRANSPORT);
        new Thread(new ConnectRetryTask(this)).start();
        Thread.currentThread().setPriority(1);

        try {
            int port = this.var_int_lll1ll1l1;
            String host = this.var_java_lang_String_lll1ll1l1;
            SocketConnection sc = (SocketConnection) Connector.open("socket://" + host + ":" + port);
            MessageHandler.a(this.a, sc);
            MessageHandler.a(this.a, sc.openDataOutputStream());
            this.a.var_java_io_DataInputStream_a = sc.openDataInputStream();

            // Neu cau hinh dung WebSocket: gui HTTP Upgrade GET /g truoc khi bat tay
            boolean ws = (ArmySecurityConfig.transportMode == ArmySecurityConfig.TRANSPORT_WEBSOCKET);
            if (ws) {
                this.a.connState.setState(ArmyConnectionState.UPGRADING_WEBSOCKET);
                try {
                    ArmyWebSocketTransport.performClientUpgrade(
                            this.a.var_java_io_DataInputStream_a,
                            MessageHandler.getOut(this.a),
                            host, port, ArmySecurityConfig.getWsPath());
                    this.a.useWebSocket = true;
                } catch (Exception wsEx) {
                    this.a.failConnection(ArmyConnectionState.ERR_WS_UPGRADE, "WS upgrade failed");
                    return;
                }
            } else {
                this.a.useWebSocket = false;
            }

            new Thread(MessageHandler.game_GameHelper46_a(this.a)).start();
            this.a.var_java_lang_Thread_a = new Thread(new GameHelper15(this.a));
            this.a.var_java_lang_Thread_a.start();

            // Gui goi bat tay bao mat chua XOR: CMD -40 ("<channel>|<modVersion>")
            this.a.connState.setState(ArmyConnectionState.WAITING_HANDSHAKE);
            Message hs = new Message(ArmySecurityConfig.CMD_HANDSHAKE_V2);
            hs.java_io_DataOutputStream_a().writeUTF(
                    ArmySecurityConfig.getChannelName() + "|" + ArmySecurityConfig.MOD_VERSION);
            MessageHandler.a(this.a, hs);

            // Watchdog timeout bat tay 6 giay (Phan C3 & F)
            final MessageHandler mhRef = this.a;
            new Thread(new Runnable() {
                public final void run() {
                    try {
                        Thread.sleep(ArmySecurityConfig.HANDSHAKE_TIMEOUT_MS);
                    } catch (InterruptedException ignored) {
                    }
                    if (mhRef.var_boolean_a && !mhRef.c
                            && mhRef.connState.getState() == ArmyConnectionState.WAITING_HANDSHAKE) {
                        MessageHandler.d = true;
                        mhRef.failConnection(ArmyConnectionState.ERR_HANDSHAKE_TIMEOUT, "Handshake timeout 6s");
                    }
                }
            }).start();

            this.a.b = false;
            if (this.a.var_game_INetworkCallback_a != null) {
                this.a.var_game_INetworkCallback_a.c();
            }
        } catch (Exception exception) {
            try {
                Thread.sleep(300L);
            } catch (InterruptedException ignored) {
            }
            if (!MessageHandler.d) {
                this.a.failConnection(ArmyConnectionState.ERR_CONNECT_HOST, "Connect failed");
            }
        }
    }
}
