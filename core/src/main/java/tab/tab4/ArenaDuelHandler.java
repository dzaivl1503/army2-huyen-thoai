package tab.tab4;

import java.io.DataInputStream;
import java.util.Vector;

/**
 * Xu ly Thach Dau Loi Dai 1v1 va che do Xem Tran (Spectator) (Cmd = -84).
 */
public final class ArenaDuelHandler {
    public static final int CMD_ARENA_DUEL = -84;

    public static final byte C2S_CHALLENGE = 1;
    public static final byte C2S_ACCEPT = 2;
    public static final byte C2S_DECLINE = 3;
    public static final byte C2S_LIST_MATCHES = 4;
    public static final byte C2S_WATCH_MATCH = 5;
    public static final byte C2S_STOP_WATCH = 6;

    public static final byte S2C_INVITE = 1;
    public static final byte S2C_COUNTDOWN = 2;
    public static final byte S2C_MATCH_LIST = 3;
    public static final byte S2C_SPECTATE_START = 4;
    public static final byte S2C_SPECTATE_END = 5;

    public static volatile boolean isArenaDuel;
    public static volatile long countdownEndMs;
    public static volatile String countdownTitle = "";

    public static volatile boolean isSpectating;
    public static volatile String spectateTitle = "";
    public static volatile String spectateP1 = "";
    public static volatile String spectateP2 = "";

    private ArenaDuelHandler() {
    }

    public static void resetSession() {
        isArenaDuel = false;
        countdownEndMs = 0L;
        countdownTitle = "";
        isSpectating = false;
        spectateTitle = "";
        spectateP1 = "";
        spectateP2 = "";
    }

    public static boolean isCountdownActive() {
        return isArenaDuel && countdownEndMs > System.currentTimeMillis();
    }

    public static int getRemainingCountdownSeconds() {
        long rem = countdownEndMs - System.currentTimeMillis();
        if (rem <= 0L) {
            return 0;
        }
        return (int)((rem + 999L) / 1000L);
    }

    public static void openChallengeDialog() {
        GameCanvas.var_game_InputScreen_a.a("Nhập tên người thách đấu:", new IActionListener() {
            public void a() {
                String rawName = GameCanvas.var_game_InputScreen_a.a.java_lang_String_a();
                GameCanvas.d();
                if (rawName == null || rawName.trim().length() == 0) {
                    GameCanvas.void_a("Vui lòng nhập tên người chơi.");
                    return;
                }
                final String targetName = rawName.trim();
                openBetInputDialog(targetName);
            }
        }, new IActionListener() {
            public void a() {
                GameCanvas.d();
            }
        }, 0);
        GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_InputScreen_a;
    }

    private static void openBetInputDialog(final String targetName) {
        GameCanvas.var_game_InputScreen_a.a("Nh\u1eadp s\u1ed1 xu kh\u00f4ng kh\u00f3a c\u01b0\u1ee3c v\u1edbi " + targetName + ":", new IActionListener() {
            public void a() {
                String rawXu = GameCanvas.var_game_InputScreen_a.a.java_lang_String_a();
                GameCanvas.d();
                long betXu = parseLongXu(rawXu);
                if (betXu < 0L) {
                    GameCanvas.void_a("S\u1ed1 xu kh\u00f4ng h\u1ee3p l\u1ec7.");
                    return;
                }
                if (TerrainMidlet.myInfo != null && TerrainMidlet.myInfo.var_long_c < betXu) {
                    GameCanvas.void_a("B\u1ea1n kh\u00f4ng \u0111\u1ee7 xu (kh\u00f4ng kh\u00f3a) \u0111\u1ec3 \u0111\u1eb7t c\u01b0\u1ee3c m\u1ee9c n\u00e0y.");
                    return;
                }
                ConnectionWatchdog.game_ConnectionWatchdog_a().sendArenaChallenge(targetName, betXu);
                GameCanvas.void_a(StringUtils.ds());
            }
        }, new IActionListener() {
            public void a() {
                GameCanvas.d();
            }
        }, 1);
        GameCanvas.var_game_GameHelper21_a = GameCanvas.var_game_InputScreen_a;
    }

    public static void requestMatchList() {
        ConnectionWatchdog.game_ConnectionWatchdog_a().sendArenaListMatches();
        GameCanvas.void_a(StringUtils.ds());
    }

    public static void exitSpectate(boolean notifyServer) {
        boolean wasSpectating = isSpectating;
        isSpectating = false;
        isArenaDuel = false;
        countdownEndMs = 0L;
        spectateTitle = "";
        spectateP1 = "";
        spectateP2 = "";
        if (notifyServer && wasSpectating) {
            ConnectionWatchdog.game_ConnectionWatchdog_a().sendArenaStopWatch();
        }
        BattleScreen.var_boolean_f = false;
        BattleScreen.var_java_lang_String_a = "";
        GameHelper01.a = false;
        Object lock = GameHelper01.b;
        synchronized (lock) {
            GameHelper01.b.notifyAll();
        }
        if (BattleManager.var_game_PlayerEntity_arr_a != null) {
            for (int i = 0; i < BattleManager.var_game_PlayerEntity_arr_a.length; ++i) {
                BattleManager.var_game_PlayerEntity_arr_a[i] = null;
            }
        }
        BattleScreen.e();
        if (MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.b_();
        }
    }

    public static void returnToTownAfterDuel() {
        isArenaDuel = false;
        isSpectating = false;
        countdownEndMs = 0L;
        countdownTitle = "";
        spectateTitle = "";
        spectateP1 = "";
        spectateP2 = "";
        BattleScreen.var_java_lang_String_a = "";
        GameHelper01.a = false;
        Object lock = GameHelper01.b;
        synchronized (lock) {
            GameHelper01.b.notifyAll();
        }
        if (BattleManager.var_game_PlayerEntity_arr_a != null) {
            for (int i = 0; i < BattleManager.var_game_PlayerEntity_arr_a.length; ++i) {
                BattleManager.var_game_PlayerEntity_arr_a[i] = null;
            }
        }
        BattleScreen.e();
        if (MenuScreen.var_game_MenuScreen_a != null) {
            MenuScreen.var_game_MenuScreen_a.b_();
        }
    }

    public static void handleMessage(Message msg) {
        if (msg == null) {
            return;
        }
        try {
            DataInputStream in = msg.java_io_DataInputStream_a();
            if (in == null) {
                return;
            }
            byte sub = in.readByte();
            switch (sub) {
                case S2C_INVITE: {
                    final int duelId = in.readInt();
                    String challengerName = in.readUTF();
                    int challengerLv = in.readInt();
                    long betXu = in.readLong();
                    String prompt = challengerName + " (Lv." + challengerLv + ") mu\u1ed1n th\u00e1ch \u0111\u1ea5u L\u00f4i \u0110\u00e0i c\u01b0\u1ee3c "
                            + formatXu(betXu) + " xu (kh\u00f4ng kh\u00f3a). \u0110\u1ed3ng \u00fd?";
                    GameCanvas.a(prompt, new IActionListener() {
                        public void a() {
                            GameCanvas.d();
                            ConnectionWatchdog.game_ConnectionWatchdog_a().sendArenaAccept(duelId);
                        }
                    }, new IActionListener() {
                        public void a() {
                            GameCanvas.d();
                            ConnectionWatchdog.game_ConnectionWatchdog_a().sendArenaDecline(duelId);
                        }
                    });
                    return;
                }
                case S2C_COUNTDOWN: {
                    in.readInt(); // duelId
                    int remainSec = in.readShort();
                    String p1 = in.readUTF();
                    String p2 = in.readUTF();
                    long betXu = in.readLong();
                    if (remainSec > 0) {
                        isArenaDuel = true;
                        isSpectating = false;
                        BoardScreen.var_byte_b = 3;
                        countdownEndMs = System.currentTimeMillis() + (long)remainSec * 1000L;
                        countdownTitle = p1 + " vs " + p2 + " (" + formatXu(betXu) + " xu)";
                    } else if (remainSec == 0) {
                        isArenaDuel = true;
                        countdownEndMs = 0L;
                    } else {
                        isArenaDuel = false;
                        countdownEndMs = 0L;
                        countdownTitle = "";
                    }
                    return;
                }
                case S2C_MATCH_LIST: {
                    GameCanvas.d();
                    int count = in.readUnsignedShort();
                    if (count == 0) {
                        GameCanvas.void_a("Hiện chưa có trận thách đấu Lôi Đài nào.");
                        return;
                    }
                    Vector cmds = new Vector();
                    for (int i = 0; i < count; ++i) {
                        final int duelId = in.readInt();
                        String p1 = in.readUTF();
                        in.readInt(); // p1Lv
                        String p2 = in.readUTF();
                        in.readInt(); // p2Lv
                        long betXu = in.readLong();
                        byte status = in.readByte();
                        int remainSec = in.readShort();
                        int specCount = in.readShort();
                        String prefix = (status == 1) ? "[Đấu] " : ("[Chờ " + remainSec + "s] ");
                        String label = prefix + p1 + " vs " + p2 + " (" + formatXu(betXu) + " xu)";
                        if (specCount > 0) {
                            label = label + " [" + specCount + " xem]";
                        }
                        cmds.addElement(new GameCommand(label, new IActionListener() {
                            public void a() {
                                ConnectionWatchdog.game_ConnectionWatchdog_a().sendArenaWatchMatch(duelId);
                            }
                        }));
                    }
                    GameCanvas.var_game_GameHelper10_a.a(cmds, 2);
                    return;
                }
                case S2C_SPECTATE_START: {
                    in.readInt(); // duelId
                    String p1 = in.readUTF();
                    String p2 = in.readUTF();
                    long betXu = in.readLong();
                    boolean fighting = in.readByte() != 0;
                    spectateP1 = p1 != null ? p1 : "";
                    spectateP2 = p2 != null ? p2 : "";
                    spectateTitle = spectateP1 + " vs " + spectateP2 + " (" + formatXu(betXu) + " xu)";
                    if (fighting) {
                        isSpectating = true;
                        isArenaDuel = false;
                        BattleScreen.var_byte_b = -1;
                        BoardScreen.var_byte_b = 3;
                        if (BattleManager.var_int_a < 8) {
                            BattleManager.var_int_a = 8;
                        }
                    }
                    return;
                }
                case S2C_SPECTATE_END: {
                    String reason = in.readUTF();
                    boolean needReturn = isSpectating || isArenaDuel
                            || GameCanvas.var_game_BaseScreen_a == BattleScreen.var_game_BattleScreen_a
                            || GameCanvas.var_game_BaseScreen_a == BoardScreen.var_game_BoardScreen_a;
                    if (needReturn) {
                        returnToTownAfterDuel();
                    } else {
                        resetSession();
                    }
                    if (reason != null && reason.length() > 0) {
                        GameCanvas.void_a(reason);
                    }
                    return;
                }
            }
        } catch (Throwable t) {
            // Bo qua goi tin loi
        }
    }

    private static long parseLongXu(String raw) {
        if (raw == null) {
            return -1L;
        }
        StringBuffer sb = new StringBuffer();
        for (int i = 0; i < raw.length(); ++i) {
            char ch = raw.charAt(i);
            if (ch >= '0' && ch <= '9') {
                sb.append(ch);
            } else if (ch == '.' || ch == ',' || ch == ' ') {
                continue;
            } else {
                return -1L;
            }
        }
        if (sb.length() == 0) {
            return -1L;
        }
        try {
            return Long.parseLong(sb.toString());
        } catch (Throwable t) {
            return -1L;
        }
    }

    public static String formatXu(long value) {
        if (value == 0L) {
            return "0";
        }
        boolean neg = value < 0L;
        String s = String.valueOf(neg ? -value : value);
        StringBuffer sb = new StringBuffer();
        int len = s.length();
        for (int i = 0; i < len; ++i) {
            if (i > 0 && (len - i) % 3 == 0) {
                sb.append('.');
            }
            sb.append(s.charAt(i));
        }
        return neg ? ("-" + sb.toString()) : sb.toString();
    }
}
