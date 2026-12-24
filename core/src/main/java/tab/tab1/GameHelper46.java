package tab.tab1;

import java.util.Vector;

final class GameHelper46
implements Runnable {
    private final Vector var_java_util_Vector_lIllllIll1;
    private MessageHandler var_game_MessageHandler_lIllllIll1;

    public GameHelper46(MessageHandler messageHandler) {
        this.var_game_MessageHandler_lIllllIll1 = messageHandler;
        this.var_java_util_Vector_lIllllIll1 = new Vector();
    }

    public final synchronized void a(Message message) {
        if (message != null) {
            this.var_java_util_Vector_lIllllIll1.addElement(message);
        }
    }

    public final synchronized void clearQueue() {
        this.var_java_util_Vector_lIllllIll1.removeAllElements();
    }

    private synchronized Message pollNext() {
        if (this.var_java_util_Vector_lIllllIll1.size() == 0) {
            return null;
        }
        Message m = (Message) this.var_java_util_Vector_lIllllIll1.elementAt(0);
        this.var_java_util_Vector_lIllllIll1.removeElementAt(0);
        return m;
    }

    public final void run() {
        try {
            while (this.var_game_MessageHandler_lIllllIll1.var_boolean_a) {
                if (this.var_game_MessageHandler_lIllllIll1.c) {
                    Message next;
                    while (this.var_game_MessageHandler_lIllllIll1.var_boolean_a
                            && this.var_game_MessageHandler_lIllllIll1.c
                            && (next = this.pollNext()) != null) {
                        MessageHandler.a(this.var_game_MessageHandler_lIllllIll1, next);
                    }
                }
                try {
                    Thread.sleep(10L);
                } catch (InterruptedException ignored) {
                }
            }
        } catch (Exception ignored) {
        }
    }
}
