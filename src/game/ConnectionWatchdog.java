/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  javax.microedition.lcdui.Image
 */
package game;

import game.BattleScreen;
import game.GameCanvas;
import game.IServerListener;
import game.Message;
import game.PlayerEntity;
import game.ServerManager;
import game.ShopScreen;
import javax.microedition.lcdui.Image;

public final class ConnectionWatchdog {
    private IServerListener var_game_IServerListener_l11llllI;
    private static ConnectionWatchdog var_game_ConnectionWatchdog_l11llllI;

    public final void a(IServerListener iServerListener) {
        this.var_game_IServerListener_l11llllI = iServerListener;
    }

    public static ConnectionWatchdog game_ConnectionWatchdog_a() {
        if (var_game_ConnectionWatchdog_l11llllI == null) {
            var_game_ConnectionWatchdog_l11llllI = new ConnectionWatchdog();
        }
        return var_game_ConnectionWatchdog_l11llllI;
    }

    public final void a(String string, String string2, String string3) {
        if (this.var_game_IServerListener_l11llllI instanceof MessageHandler) {
            ((MessageHandler) this.var_game_IServerListener_l11llllI).queueProtectedLogin(string, string2, string3);
            return;
        }
        Message message = new Message(1);
        try {
            message.java_io_DataOutputStream_a().writeUTF(string);
            message.java_io_DataOutputStream_a().writeUTF(string2);
            message.java_io_DataOutputStream_a().writeUTF(string3);
            this.var_game_IServerListener_l11llllI.a(message);
            message.void_a();
        } catch (Exception exception) {
        }
    }

    public final void void_a() {
        Message message = new Message(6);
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void a(byte by) {
        Message message = new Message(7);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void a(byte by, byte by2, String string) {
        Message message = new Message(8);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            message.java_io_DataOutputStream_a().writeByte(by2);
            message.java_io_DataOutputStream_a().writeUTF(string);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void a(String string) {
        Message message = new Message(54);
        try {
            message.java_io_DataOutputStream_a().writeUTF(string);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void b() {
        Message message = new Message(15);
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void a(boolean bl) {
        Message message = new Message(16);
        try {
            message.java_io_DataOutputStream_a().writeBoolean(bl);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void a(int n) {
        Message message = new Message(19);
        try {
            message.java_io_DataOutputStream_a().writeInt(n);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void b(String string) {
        Message message = new Message(18);
        try {
            message.java_io_DataOutputStream_a().writeUTF(string);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void c(String string) {
        Message message = new Message(9);
        try {
            message.java_io_DataOutputStream_a().writeUTF(string);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void b(int n) {
        Message message = new Message(11);
        try {
            message.java_io_DataOutputStream_a().writeInt(n);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void b(byte by) {
        Message message = new Message(28);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void c(int n) {
        Message message = new Message(30);
        try {
            message.java_io_DataOutputStream_a().writeByte(n);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void a(String string, String string2) {
        Message message = new Message(121);
        try {
            message.java_io_DataOutputStream_a().writeUTF(string);
            message.java_io_DataOutputStream_a().writeUTF(string2);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void c() {
        Message message = new Message(29);
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void d(String string) {
        Message message = new Message(36);
        try {
            message.java_io_DataOutputStream_a().writeUTF(string);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void d(int n) {
        Message message = new Message(32);
        try {
            message.java_io_DataOutputStream_a().writeInt(n);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void e(int n) {
        Message message = new Message(33);
        try {
            message.java_io_DataOutputStream_a().writeInt(n);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void a(int n, String string) {
        Message message = new Message(5);
        try {
            message.java_io_DataOutputStream_a().writeInt(n);
            message.java_io_DataOutputStream_a().writeUTF(string);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void d() {
        Message message = new Message(42);
        try {
            message.java_io_DataOutputStream_a().writeInt(0);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void c(byte by) {
        Message message = new Message(58);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void a(byte by, String string) {
        Message message = new Message(122);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            if (by == 1) {
                message.java_io_DataOutputStream_a().writeUTF(string);
            }
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void d(byte by) {
        Message message = new Message(83);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void b(String string, String string2, String string3) {
        Message message = new Message(77);
        try {
            message.java_io_DataOutputStream_a().writeUTF(string);
            message.java_io_DataOutputStream_a().writeUTF(string2);
            message.java_io_DataOutputStream_a().writeUTF(string3);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void e() {
        Message message = new Message(20);
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void e(byte by) {
        Message message = new Message(75);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void f() {
        Message message = new Message(-6);
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void a(byte n, int[] nArray, int[] nArray2) {
        Message message = new Message(79);
        try {
            message.java_io_DataOutputStream_a().writeByte(n);
            System.out.println("[bv] Remove bull id=" + n);
            for (int i = 0; i < n; ++i) {
                System.out.println("[bv] x= " + nArray[i] + " y=" + nArray2[i]);
                message.java_io_DataOutputStream_a().writeInt(nArray[i]);
                message.java_io_DataOutputStream_a().writeInt(nArray2[i]);
            }
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void a(short s, short s2) {
        if (!BattleScreen.var_boolean_f) {
            Message message = new Message(21);
            try {
                message.java_io_DataOutputStream_a().writeShort(s);
                message.java_io_DataOutputStream_a().writeShort(s2);
            }
            catch (Exception exception) {}
            this.var_game_IServerListener_l11llllI.a(message);
            message.void_a();
        }
    }

    public final void a(byte by, short s, short s2, short s3, byte by2, byte by3, byte by4) {
        Message message = new Message(84);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            message.java_io_DataOutputStream_a().writeShort(s);
            message.java_io_DataOutputStream_a().writeShort(s2);
            message.java_io_DataOutputStream_a().writeShort(s3);
            message.java_io_DataOutputStream_a().writeByte(by2);
            if (ShopScreen.b(by)) {
                message.java_io_DataOutputStream_a().writeByte(by3);
            }
            message.java_io_DataOutputStream_a().writeByte(by4);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
        new StringBuffer("[bv] SendWait_Fire bull: ").append(by).append(" nShoot: ").append(by4).append(" force2= ").append(by3);
    }

    public final void b(byte by, short s, short s2, short s3, byte by2, byte by3, byte by4) {
        Message message = new Message(22);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            message.java_io_DataOutputStream_a().writeShort(s);
            message.java_io_DataOutputStream_a().writeShort(s2);
            message.java_io_DataOutputStream_a().writeShort(s3);
            message.java_io_DataOutputStream_a().writeByte(by2);
            if (ShopScreen.b(by)) {
                message.java_io_DataOutputStream_a().writeByte(by3);
            }
            message.java_io_DataOutputStream_a().writeByte(by4);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
        new StringBuffer("[bv] SendWait_Fire bull: ").append(by).append(" nShoot: ").append(by4).append(" force2= ").append(by3).append(" X= ").append(s).append(" Y= ").append(s2);
    }

    public final void g() {
        if (!BattleScreen.var_boolean_f) {
            Message message = new Message(23);
            this.var_game_IServerListener_l11llllI.a(message);
            message.void_a();
        }
    }

    public final void b(short s, short s2) {
        if (!BattleScreen.var_boolean_f && !PlayerEntity.var_boolean_c) {
            Message message = new Message(53);
            try {
                message.java_io_DataOutputStream_a().writeShort(s);
                message.java_io_DataOutputStream_a().writeShort(s2);
            }
            catch (Exception exception) {}
            this.var_game_IServerListener_l11llllI.a(message);
            message.void_a();
        }
    }

    public final void a(boolean bl, int n) {
        Message message = new Message(78);
        try {
            message.java_io_DataOutputStream_a().writeBoolean(bl);
            message.java_io_DataOutputStream_a().writeInt(n);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void h() {
        if (!BattleScreen.var_boolean_f) {
            Message message = new Message(49);
            this.var_game_IServerListener_l11llllI.a(message);
            message.void_a();
        }
    }

    public final void f(byte by) {
        if (!BattleScreen.var_boolean_f) {
            Message message = new Message(26);
            try {
                message.java_io_DataOutputStream_a().writeByte(by);
            }
            catch (Exception exception) {}
            this.var_game_IServerListener_l11llllI.a(message);
            message.void_a();
        }
    }

    public final void a(int[] nArray) {
        int n;
        Message message = new Message(68);
        try {
            for (n = 0; n < nArray.length; ++n) {
                message.java_io_DataOutputStream_a().writeByte(nArray[n]);
            }
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
        System.out.print("[bv] SendM changeGun lent=" + nArray.length + " data=");
        for (n = 0; n < nArray.length; ++n) {
            System.out.print(" " + nArray[n] + ",");
        }
        System.out.println();
    }

    public final void g(byte by) {
        Message message = new Message(69);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void i() {
        Message message = new Message(71);
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void j() {
        Message message = new Message(-4);
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void f(int n) {
        Message message = new Message(56);
        try {
            message.java_io_DataOutputStream_a().writeByte(n);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void g(int n) {
        Message message = new Message(34);
        try {
            message.java_io_DataOutputStream_a().writeInt(n);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void b(String string, String string2) {
        Message message = new Message(81);
        try {
            message.java_io_DataOutputStream_a().writeUTF(string);
            message.java_io_DataOutputStream_a().writeUTF(string2);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void a(byte by, byte by2, int n) {
        Message message = new Message(72);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            message.java_io_DataOutputStream_a().writeByte(by2);
            message.java_io_DataOutputStream_a().writeInt(n);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void a(byte by, byte by2) {
        Message message = new Message(74);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            message.java_io_DataOutputStream_a().writeByte(by2);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void e(String string) {
        Message message = new Message(127);
        try {
            message.java_io_DataOutputStream_a().writeUTF(string);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void k() {
        Message message = new Message(-26);
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void b(byte by, byte by2) {
        Message message = new Message(90);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            message.java_io_DataOutputStream_a().writeByte(by2);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void a(short[] sArray) {
        int[] arr = new int[]{sArray[0], sArray[1], sArray[2], sArray[3], sArray[4]};
        this.sendAddPoints(arr);
    }

    public final void sendAddPoints(int[] sArray) {
        Message message = new Message(98);
        try {
            message.java_io_DataOutputStream_a().writeInt(sArray[0]);
            message.java_io_DataOutputStream_a().writeInt(sArray[1]);
            message.java_io_DataOutputStream_a().writeInt(sArray[2]);
            message.java_io_DataOutputStream_a().writeInt(sArray[3]);
            message.java_io_DataOutputStream_a().writeInt(sArray[4]);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void b(int[] nArray) {
        Message message = new Message(102);
        try {
            for (int i = 0; i < nArray.length; ++i) {
                message.java_io_DataOutputStream_a().writeInt(nArray[i]);
                new StringBuffer("[bv] qweqwdasdsad= ").append(nArray[i]);
            }
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void l() {
        Message message = new Message(103);
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void a(byte by, int[] nArray, short s, byte by2) {
        Message message = new Message(104);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            if (by == 1) {
                message.java_io_DataOutputStream_a().writeByte(nArray.length);
                for (int i = 0; i < nArray.length; ++i) {
                    message.java_io_DataOutputStream_a().writeInt(nArray[i]);
                }
            }
            if (by == 0) {
                message.java_io_DataOutputStream_a().writeShort(s);
                message.java_io_DataOutputStream_a().writeByte(by2);
            }
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void h(byte by) {
        Message message = new Message(110);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void m() {
        Message message = new Message(99);
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void n() {
        Message message = new Message(114);
        System.out.println(System.getProperty("microedition.platform"));
        try {
            message.java_io_DataOutputStream_a().writeUTF(System.getProperty("microedition.platform"));
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void a(byte by, int n) {
        Message message = new Message(-2);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            message.java_io_DataOutputStream_a().writeInt(n);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void i(byte by) {
        Message message = new Message(116);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void a(short s) {
        if (s != 0 && s != -1) {
            if (GameCanvas.var_game_GameHelper08_a.boolean_a(s)) {
                Image image = GameCanvas.var_game_GameHelper08_a.javax_microedition_lcdui_Image_a(s);
                ServerManager.a(s, image);
                return;
            }
            Message message = new Message(115);
            try {
                message.java_io_DataOutputStream_a().writeShort(s);
            }
            catch (Exception exception) {}
            this.var_game_IServerListener_l11llllI.a(message);
        }
    }

    public final void b(short s) {
        Message message = new Message(117);
        try {
            message.java_io_DataOutputStream_a().writeShort(s);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void a(byte by, short s) {
        Message message = new Message(118);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            message.java_io_DataOutputStream_a().writeShort(s);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void j(byte by) {
        Message message = new Message(120);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    /** Xin 1 trang aura: index = (k - 1) * 9 + p, 0..26. */
    public final void requestAuraPage(int index) {
        Message message = new Message(-91);
        try {
            message.java_io_DataOutputStream_a().writeByte(index);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    /** Xin anh bao mat da ma hoa tu Server (CMD -80). */
    public final void requestProtectedImage(String imageId, int cachedVersion) {
        Message message = new Message(RemoteImageManager.CMD_REQUEST_IMAGE);
        try {
            message.java_io_DataOutputStream_a().writeUTF(imageId);
            message.java_io_DataOutputStream_a().writeInt(cachedVersion);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void changeAuraColor(byte color) {
        Message message = new Message(-90);
        try {
            message.java_io_DataOutputStream_a().writeByte(color);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void sendHideDisguise(boolean hide) {
        Message message = new Message(-78);
        try {
            message.java_io_DataOutputStream_a().writeBoolean(hide);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void setIngameName(String name) {
        Message message = new Message(-101);
        try {
            message.java_io_DataOutputStream_a().writeUTF(name);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void sendSellPin(String pin) {
        Message message = new Message(-97);
        try {
            message.java_io_DataOutputStream_a().writeUTF(pin);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void a(byte by, short s, byte by2) {
        System.out.println("[bv] get material icon " + s);
        Message message = new Message(126);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            message.java_io_DataOutputStream_a().writeShort(s);
            if (by == 3) {
                message.java_io_DataOutputStream_a().writeByte(by2);
            }
            if (by == 4) {
                message.java_io_DataOutputStream_a().writeByte(by2);
            }
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void b(byte by, byte by2, byte by3) {
        Message message = new Message(-18);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            message.java_io_DataOutputStream_a().writeByte(by2);
            if (by2 == 2) {
                message.java_io_DataOutputStream_a().writeByte(by3);
            }
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void a(byte by, byte by2, int[] nArray, byte[] byArray) {
        Message message = new Message(17);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            if (by == 0) {
                message.java_io_DataOutputStream_a().writeByte(by2);
                for (by = 0; by < by2; by = (byte)(by + 1)) {
                    message.java_io_DataOutputStream_a().writeInt(nArray[by]);
                    message.java_io_DataOutputStream_a().writeByte(byArray[by]);
                    new StringBuffer("[bv] ID= ").append(nArray[by]);
                }
            }
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void a(byte by, byte by2, short s, int qty) {
        Message message = new Message(-3);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            if (by == 1) {
                message.java_io_DataOutputStream_a().writeByte(by2);
                message.java_io_DataOutputStream_a().writeInt(s);
                message.java_io_DataOutputStream_a().writeInt(qty);
            }
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void a(byte by, byte by2, short s, byte by3) {
        this.a(by, by2, s, (int)(by3 & 0xFF));
    }

    public final void o() {
        Message message = new Message(-4);
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void p() {
        Message message = new Message(-19);
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void c(byte by, byte by2, byte by3) {
        Message message = new Message(-12);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            if (by == 1) {
                message.java_io_DataOutputStream_a().writeByte(by2);
                message.java_io_DataOutputStream_a().writeByte(by3);
            }
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
    }

    public final void b(byte by, int n) {
        Message message = new Message(-14);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            message.java_io_DataOutputStream_a().writeByte(n);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void k(byte by) {
        Message message = new Message(-17);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void c(byte by, byte by2) {
        Message message = new Message(-23);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            if (by == 1) {
                message.java_io_DataOutputStream_a().writeByte(by2);
            }
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void c(byte by, int n) {
        new StringBuffer("[bv] Gop tien ").append(by).append(" soluong= ").append(n);
        Message message = new Message(-21);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            message.java_io_DataOutputStream_a().writeInt(n);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void d(byte by, int n) {
        Message message = new Message(-25);
        try {
            message.java_io_DataOutputStream_a().writeByte(by);
            message.java_io_DataOutputStream_a().writeInt(n);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void h(int n) {
        Message message = new Message(13);
        try {
            message.java_io_DataOutputStream_a().writeByte(0);
            message.java_io_DataOutputStream_a().writeInt(n);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void i(int n) {
        Message message = new Message(13);
        try {
            message.java_io_DataOutputStream_a().writeByte(1);
            message.java_io_DataOutputStream_a().writeInt(n);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendRefineInfo(int equipKey) {
        Message message = new Message(13);
        try {
            message.java_io_DataOutputStream_a().writeByte(2);
            message.java_io_DataOutputStream_a().writeInt(equipKey);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendTransferEquip(int equipKey) {
        Message message = new Message(13);
        try {
            message.java_io_DataOutputStream_a().writeByte(3);
            message.java_io_DataOutputStream_a().writeInt(equipKey);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendRefineEquip(int equipKey) {
        Message message = new Message(13);
        try {
            message.java_io_DataOutputStream_a().writeByte(4);
            message.java_io_DataOutputStream_a().writeInt(equipKey);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendConvertEquip(byte tier, int srcKey, int dstKey) {
        Message message = new Message(13);
        try {
            message.java_io_DataOutputStream_a().writeByte(5);
            message.java_io_DataOutputStream_a().writeByte(tier);
            message.java_io_DataOutputStream_a().writeInt(srcKey);
            message.java_io_DataOutputStream_a().writeInt(dstKey);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendConvertEquipConfigRequest() {
        Message message = new Message(13);
        try {
            message.java_io_DataOutputStream_a().writeByte(6);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void a(int n, int[] nArray, int[] nArray2, int n2) {
        Message message = new Message(44);
        try {
            message.java_io_DataOutputStream_a().writeByte(1);
            message.java_io_DataOutputStream_a().writeInt(n);
            n = nArray != null ? nArray.length : 0;
            message.java_io_DataOutputStream_a().writeByte(n);
            for (int i = 0; i < n; ++i) {
                message.java_io_DataOutputStream_a().writeInt(nArray[i]);
                message.java_io_DataOutputStream_a().writeInt(nArray2[i]);
            }
            message.java_io_DataOutputStream_a().writeInt(n2);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void c(short s) {
        Message message = new Message(61);
        try {
            message.java_io_DataOutputStream_a().writeShort(s);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    /**
     * Vong Xoay May Man: dat cuoc.
     * short magic 22354, byte version 2, byte type 1, long round, long nonce, long amount.
     */
    public final void sendLuckyWheelBet(long round, long nonce, long amount) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)LuckyWheelHandler.CMD_WHEEL);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)LuckyWheelHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(2);
            message.java_io_DataOutputStream_a().writeByte(1);
            message.java_io_DataOutputStream_a().writeLong(round);
            message.java_io_DataOutputStream_a().writeLong(nonce);
            message.java_io_DataOutputStream_a().writeLong(amount);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    /**
     * Vong Xoay May Man: poll trang thai.
     * short magic 22354, byte version 2, byte type 0, int page.
     */
    public final void sendLuckyWheelPoll(int page) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)LuckyWheelHandler.CMD_WHEEL);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)LuckyWheelHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(2);
            message.java_io_DataOutputStream_a().writeByte(0);
            message.java_io_DataOutputStream_a().writeInt(page);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    /**
     * Tai Xiu: poll trang thai.
     * short magic 21592, byte version 1, byte type 0.
     */
    public final void sendTaiXiuPoll() {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TaiXiuHandler.CMD_TAI_XIU);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TaiXiuHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TaiXiuHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(0);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    /**
     * Tai Xiu: dat cuoc.
     * short magic 21592, byte version 1, byte type 1, long round, long nonce, byte side, long amount.
     */
    public final void sendTaiXiuBet(long round, long nonce, byte side, long amount) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TaiXiuHandler.CMD_TAI_XIU);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TaiXiuHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TaiXiuHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(1);
            message.java_io_DataOutputStream_a().writeLong(round);
            message.java_io_DataOutputStream_a().writeLong(nonce);
            message.java_io_DataOutputStream_a().writeByte(side);
            message.java_io_DataOutputStream_a().writeLong(amount);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    /**
     * Tai Xiu: admin dieu khien cau (type 2).
     * short magic 21592, byte version 1, byte type 2, long targetRound, long nonce, byte op, byte d1, byte d2, byte d3.
     */
    public final void sendTaiXiuAdmin(long targetRound, long nonce, byte op, byte d1, byte d2, byte d3) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TaiXiuHandler.CMD_TAI_XIU);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TaiXiuHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TaiXiuHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(2);
            message.java_io_DataOutputStream_a().writeLong(targetRound);
            message.java_io_DataOutputStream_a().writeLong(nonce);
            message.java_io_DataOutputStream_a().writeByte(op);
            message.java_io_DataOutputStream_a().writeByte(d1);
            message.java_io_DataOutputStream_a().writeByte(d2);
            message.java_io_DataOutputStream_a().writeByte(d3);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    private Message createPhomMessage(int sub) throws Exception {
        Message message = new Message((byte)PhomHandler.CMD_PHOM);
        message.java_io_DataOutputStream_a().writeShort((short)PhomHandler.MAGIC);
        message.java_io_DataOutputStream_a().writeByte(PhomHandler.VERSION);
        message.java_io_DataOutputStream_a().writeByte(sub);
        return message;
    }

    private void dispatchPhomMessage(Message message) {
        if (this.var_game_IServerListener_l11llllI == null || message == null) {
            return;
        }
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendPhomRoomList() {
        try { this.dispatchPhomMessage(this.createPhomMessage(PhomHandler.C2S_REQ_ROOMS)); } catch (Exception e) {}
    }

    public final void sendPhomBoardList(byte roomId) {
        try {
            Message m = this.createPhomMessage(PhomHandler.C2S_REQ_BOARDS);
            m.java_io_DataOutputStream_a().writeByte(roomId);
            this.dispatchPhomMessage(m);
        } catch (Exception e) {}
    }

    public final void sendPhomJoinBoard(byte roomId, byte boardId, String password) {
        try {
            Message m = this.createPhomMessage(PhomHandler.C2S_JOIN_BOARD);
            m.java_io_DataOutputStream_a().writeByte(roomId);
            m.java_io_DataOutputStream_a().writeByte(boardId);
            m.java_io_DataOutputStream_a().writeUTF(password != null ? password : "");
            this.dispatchPhomMessage(m);
        } catch (Exception e) {}
    }

    public final void sendPhomJoinAny(byte roomId) {
        try {
            Message m = this.createPhomMessage(PhomHandler.C2S_JOIN_ANY);
            m.java_io_DataOutputStream_a().writeByte(roomId);
            this.dispatchPhomMessage(m);
        } catch (Exception e) {}
    }

    public final void sendPhomLeave() {
        try { this.dispatchPhomMessage(this.createPhomMessage(PhomHandler.C2S_LEAVE_BOARD)); } catch (Exception e) {}
    }

    public final void sendPhomReady(boolean ready) {
        try {
            Message m = this.createPhomMessage(PhomHandler.C2S_READY);
            m.java_io_DataOutputStream_a().writeBoolean(ready);
            this.dispatchPhomMessage(m);
        } catch (Exception e) {}
    }

    public final void sendPhomSetMoney(long betXu) {
        try {
            Message m = this.createPhomMessage(PhomHandler.C2S_SET_MONEY);
            m.java_io_DataOutputStream_a().writeLong(betXu);
            this.dispatchPhomMessage(m);
        } catch (Exception e) {}
    }

    public final void sendPhomSetPassword(String pass) {
        try {
            Message m = this.createPhomMessage(PhomHandler.C2S_SET_PASSWORD);
            m.java_io_DataOutputStream_a().writeUTF(pass != null ? pass : "");
            this.dispatchPhomMessage(m);
        } catch (Exception e) {}
    }

    public final void sendPhomKick(int targetUserId) {
        try {
            Message m = this.createPhomMessage(PhomHandler.C2S_KICK);
            m.java_io_DataOutputStream_a().writeInt(targetUserId);
            this.dispatchPhomMessage(m);
        } catch (Exception e) {}
    }

    public final void sendPhomStart() {
        try { this.dispatchPhomMessage(this.createPhomMessage(PhomHandler.C2S_START_GAME)); } catch (Exception e) {}
    }

    public final void sendPhomChat(String text) {
        try {
            Message m = this.createPhomMessage(PhomHandler.C2S_CHAT);
            m.java_io_DataOutputStream_a().writeUTF(text != null ? text : "");
            this.dispatchPhomMessage(m);
        } catch (Exception e) {}
    }

    public final void sendPhomDraw() {
        try { this.dispatchPhomMessage(this.createPhomMessage(PhomHandler.C2S_DRAW)); } catch (Exception e) {}
    }

    public final void sendPhomEat(byte[] partnerCards) {
        try {
            Message m = this.createPhomMessage(PhomHandler.C2S_EAT);
            int len = partnerCards != null ? partnerCards.length : 0;
            m.java_io_DataOutputStream_a().writeByte(len);
            for (int i = 0; i < len; ++i) {
                m.java_io_DataOutputStream_a().writeByte(partnerCards[i]);
            }
            this.dispatchPhomMessage(m);
        } catch (Exception e) {}
    }

    public final void sendPhomDiscard(byte cardId) {
        try {
            Message m = this.createPhomMessage(PhomHandler.C2S_DISCARD);
            m.java_io_DataOutputStream_a().writeByte(cardId);
            this.dispatchPhomMessage(m);
        } catch (Exception e) {}
    }

    public final void sendPhomLower(byte[] groupedCards) {
        try {
            Message m = this.createPhomMessage(PhomHandler.C2S_LOWER_PHOM);
            int len = groupedCards != null ? groupedCards.length : 0;
            m.java_io_DataOutputStream_a().writeByte(len);
            for (int i = 0; i < len; ++i) {
                m.java_io_DataOutputStream_a().writeByte(groupedCards[i]);
            }
            this.dispatchPhomMessage(m);
        } catch (Exception e) {}
    }

    public final void sendPhomSendCard(byte cardId, byte targetSeat, byte targetPhomIdx) {
        try {
            Message m = this.createPhomMessage(PhomHandler.C2S_SEND_CARD);
            m.java_io_DataOutputStream_a().writeByte(cardId);
            m.java_io_DataOutputStream_a().writeByte(targetSeat);
            m.java_io_DataOutputStream_a().writeByte(targetPhomIdx);
            this.dispatchPhomMessage(m);
        } catch (Exception e) {}
    }

    private Message createLiengMessage(int subCmd) throws java.io.IOException {
        Message message = new Message((byte)LiengHandler.CMD_LIENG);
        message.java_io_DataOutputStream_a().writeShort((short)LiengHandler.MAGIC);
        message.java_io_DataOutputStream_a().writeByte(LiengHandler.VERSION);
        message.java_io_DataOutputStream_a().writeByte(subCmd);
        return message;
    }

    private void dispatchLiengMessage(Message message) {
        if (this.var_game_IServerListener_l11llllI == null || message == null) return;
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendLiengRoomList() {
        try { this.dispatchLiengMessage(this.createLiengMessage(LiengHandler.C2S_REQ_ROOMS)); } catch (Exception e) {}
    }

    public final void sendLiengBoardList(byte roomId) {
        try {
            Message m = this.createLiengMessage(LiengHandler.C2S_REQ_BOARDS);
            m.java_io_DataOutputStream_a().writeByte(roomId);
            this.dispatchLiengMessage(m);
        } catch (Exception e) {}
    }

    public final void sendLiengJoinBoard(byte roomId, byte boardId, String password) {
        try {
            Message m = this.createLiengMessage(LiengHandler.C2S_JOIN_BOARD);
            m.java_io_DataOutputStream_a().writeByte(roomId);
            m.java_io_DataOutputStream_a().writeByte(boardId);
            m.java_io_DataOutputStream_a().writeUTF(password != null ? password : "");
            this.dispatchLiengMessage(m);
        } catch (Exception e) {}
    }

    public final void sendLiengJoinAny(byte roomId) {
        try {
            Message m = this.createLiengMessage(LiengHandler.C2S_JOIN_ANY);
            m.java_io_DataOutputStream_a().writeByte(roomId);
            this.dispatchLiengMessage(m);
        } catch (Exception e) {}
    }

    public final void sendLiengLeave() {
        try { this.dispatchLiengMessage(this.createLiengMessage(LiengHandler.C2S_LEAVE_BOARD)); } catch (Exception e) {}
    }

    public final void sendLiengReady(boolean ready) {
        try {
            Message m = this.createLiengMessage(LiengHandler.C2S_READY);
            m.java_io_DataOutputStream_a().writeBoolean(ready);
            this.dispatchLiengMessage(m);
        } catch (Exception e) {}
    }

    public final void sendLiengSetMoney(long betXu) {
        try {
            Message m = this.createLiengMessage(LiengHandler.C2S_SET_MONEY);
            m.java_io_DataOutputStream_a().writeLong(betXu);
            this.dispatchLiengMessage(m);
        } catch (Exception e) {}
    }

    public final void sendLiengSetPassword(String pass) {
        try {
            Message m = this.createLiengMessage(LiengHandler.C2S_SET_PASSWORD);
            m.java_io_DataOutputStream_a().writeUTF(pass != null ? pass : "");
            this.dispatchLiengMessage(m);
        } catch (Exception e) {}
    }

    public final void sendLiengKick(int targetUserId) {
        try {
            Message m = this.createLiengMessage(LiengHandler.C2S_KICK);
            m.java_io_DataOutputStream_a().writeInt(targetUserId);
            this.dispatchLiengMessage(m);
        } catch (Exception e) {}
    }

    public final void sendLiengStart() {
        try { this.dispatchLiengMessage(this.createLiengMessage(LiengHandler.C2S_START_GAME)); } catch (Exception e) {}
    }

    public final void sendLiengChat(String text) {
        try {
            Message m = this.createLiengMessage(LiengHandler.C2S_CHAT);
            m.java_io_DataOutputStream_a().writeUTF(text != null ? text : "");
            this.dispatchLiengMessage(m);
        } catch (Exception e) {}
    }

    public final void sendLiengFold() {
        try { this.dispatchLiengMessage(this.createLiengMessage(LiengHandler.C2S_FOLD)); } catch (Exception e) {}
    }

    public final void sendLiengCall() {
        try { this.dispatchLiengMessage(this.createLiengMessage(LiengHandler.C2S_CALL)); } catch (Exception e) {}
    }

    public final void sendLiengRaise(long raiseExtraXu) {
        try {
            Message m = this.createLiengMessage(LiengHandler.C2S_RAISE);
            m.java_io_DataOutputStream_a().writeLong(raiseExtraXu);
            this.dispatchLiengMessage(m);
        } catch (Exception e) {}
    }

    public final void sendLiengAllIn() {
        try { this.dispatchLiengMessage(this.createLiengMessage(LiengHandler.C2S_ALL_IN)); } catch (Exception e) {}
    }

    private Message createServerUiMessage(int subCmd) throws java.io.IOException {
        Message m = new Message((byte) ServerUiHandler.CMD_SERVER_UI);
        m.java_io_DataOutputStream_a().writeShort(ServerUiHandler.MAGIC);
        m.java_io_DataOutputStream_a().writeByte(ServerUiHandler.VERSION);
        m.java_io_DataOutputStream_a().writeByte(subCmd);
        return m;
    }

    public final void sendServerUiOpen(String screenKey) {
        if (this.var_game_IServerListener_l11llllI == null) return;
        try {
            Message m = this.createServerUiMessage(ServerUiHandler.C2S_OPEN);
            m.java_io_DataOutputStream_a().writeUTF(screenKey != null ? screenKey : "hub");
            m.java_io_DataOutputStream_a().writeShort(GameCanvas.var_int_b);
            m.java_io_DataOutputStream_a().writeShort(GameCanvas.var_int_c);
            this.var_game_IServerListener_l11llllI.a(m);
            m.void_a();
        } catch (Exception e) {}
    }

    public final void sendServerUiAction(short screenId, short actionId, String payload) {
        if (this.var_game_IServerListener_l11llllI == null) return;
        try {
            Message m = this.createServerUiMessage(ServerUiHandler.C2S_ACTION);
            m.java_io_DataOutputStream_a().writeShort(screenId);
            m.java_io_DataOutputStream_a().writeShort(actionId);
            m.java_io_DataOutputStream_a().writeUTF(payload != null ? payload : "");
            m.java_io_DataOutputStream_a().writeShort(GameCanvas.var_int_b);
            m.java_io_DataOutputStream_a().writeShort(GameCanvas.var_int_c);
            this.var_game_IServerListener_l11llllI.a(m);
            m.void_a();
        } catch (Exception e) {}
    }

    public final void sendServerUiClose(short screenId) {
        if (this.var_game_IServerListener_l11llllI == null) return;
        try {
            Message m = this.createServerUiMessage(ServerUiHandler.C2S_CLOSE);
            m.java_io_DataOutputStream_a().writeShort(screenId);
            this.var_game_IServerListener_l11llllI.a(m);
            m.void_a();
        } catch (Exception e) {}
    }

    public final void sendTownEnter(byte zoneId) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TownLobbyHandler.CMD_TOWN);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TownLobbyHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TownLobbyHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(TownLobbyHandler.C2S_ENTER);
            message.java_io_DataOutputStream_a().writeByte(zoneId);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendTownMove(short x, short y, byte dir, byte moving) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TownLobbyHandler.CMD_TOWN);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TownLobbyHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TownLobbyHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(TownLobbyHandler.C2S_MOVE);
            message.java_io_DataOutputStream_a().writeShort(x);
            message.java_io_DataOutputStream_a().writeShort(y);
            message.java_io_DataOutputStream_a().writeByte(dir);
            message.java_io_DataOutputStream_a().writeByte(moving);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendTownChat(String text) {
        if (this.var_game_IServerListener_l11llllI == null || text == null) {
            return;
        }
        Message message = new Message((byte)TownLobbyHandler.CMD_TOWN);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TownLobbyHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TownLobbyHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(TownLobbyHandler.C2S_CHAT);
            message.java_io_DataOutputStream_a().writeUTF(text);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendTownLeave() {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TownLobbyHandler.CMD_TOWN);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TownLobbyHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TownLobbyHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(TownLobbyHandler.C2S_LEAVE);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendTownSwitchZone(byte targetZoneId) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TownLobbyHandler.CMD_TOWN);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TownLobbyHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TownLobbyHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(TownLobbyHandler.C2S_SWITCH_ZONE);
            message.java_io_DataOutputStream_a().writeByte(targetZoneId);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendTownRequestAssets(int wantMask) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TownLobbyHandler.CMD_TOWN);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TownLobbyHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TownLobbyHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(TownLobbyHandler.C2S_REQ_ASSETS);
            message.java_io_DataOutputStream_a().writeInt(wantMask);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendTownNpcAction(short npcId, short menuIndex, String action, String param) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TownLobbyHandler.CMD_TOWN);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TownLobbyHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TownLobbyHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(TownLobbyHandler.C2S_NPC_ACTION);
            message.java_io_DataOutputStream_a().writeShort(npcId);
            message.java_io_DataOutputStream_a().writeShort(menuIndex);
            message.java_io_DataOutputStream_a().writeUTF(action != null ? action : "");
            message.java_io_DataOutputStream_a().writeUTF(param != null ? param : "");
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendTownChangeMap(byte targetMapId, byte portalId) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TownLobbyHandler.CMD_TOWN);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TownLobbyHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TownLobbyHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(TownLobbyHandler.C2S_CHANGE_MAP);
            message.java_io_DataOutputStream_a().writeByte(targetMapId);
            message.java_io_DataOutputStream_a().writeByte(portalId);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendArenaChallenge(String targetName, long betXu) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)ArenaDuelHandler.CMD_ARENA_DUEL);
        try {
            message.java_io_DataOutputStream_a().writeByte(ArenaDuelHandler.C2S_CHALLENGE);
            message.java_io_DataOutputStream_a().writeUTF(targetName != null ? targetName : "");
            message.java_io_DataOutputStream_a().writeLong(betXu);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendArenaAccept(int duelId) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)ArenaDuelHandler.CMD_ARENA_DUEL);
        try {
            message.java_io_DataOutputStream_a().writeByte(ArenaDuelHandler.C2S_ACCEPT);
            message.java_io_DataOutputStream_a().writeInt(duelId);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendArenaDecline(int duelId) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)ArenaDuelHandler.CMD_ARENA_DUEL);
        try {
            message.java_io_DataOutputStream_a().writeByte(ArenaDuelHandler.C2S_DECLINE);
            message.java_io_DataOutputStream_a().writeInt(duelId);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendArenaListMatches() {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)ArenaDuelHandler.CMD_ARENA_DUEL);
        try {
            message.java_io_DataOutputStream_a().writeByte(ArenaDuelHandler.C2S_LIST_MATCHES);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendArenaWatchMatch(int duelId) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)ArenaDuelHandler.CMD_ARENA_DUEL);
        try {
            message.java_io_DataOutputStream_a().writeByte(ArenaDuelHandler.C2S_WATCH_MATCH);
            message.java_io_DataOutputStream_a().writeInt(duelId);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendArenaStopWatch() {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)ArenaDuelHandler.CMD_ARENA_DUEL);
        try {
            message.java_io_DataOutputStream_a().writeByte(ArenaDuelHandler.C2S_STOP_WATCH);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendFlipCardOpen() {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)FlipCardHandler.CMD_FLIP_CARD);
        try {
            message.java_io_DataOutputStream_a().writeByte(FlipCardHandler.C2S_OPEN);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendFlipCardPick(byte cardIndex) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)FlipCardHandler.CMD_FLIP_CARD);
        try {
            message.java_io_DataOutputStream_a().writeByte(FlipCardHandler.C2S_FLIP);
            message.java_io_DataOutputStream_a().writeByte(cardIndex);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendExpeditionFlip(int sessionId, byte cardIndex) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)FlipCardHandler.CMD_FLIP_CARD);
        try {
            message.java_io_DataOutputStream_a().writeByte(FlipCardHandler.C2S_EXP_FLIP);
            message.java_io_DataOutputStream_a().writeInt(sessionId);
            message.java_io_DataOutputStream_a().writeByte(cardIndex);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendInspectPlayerEquip(int userId) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)-86);
        try {
            message.java_io_DataOutputStream_a().writeInt(userId);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendTradeInvite(int targetUserId) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TradeHandler.CMD_TRADE);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TradeHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TradeHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(TradeHandler.C2S_INVITE);
            message.java_io_DataOutputStream_a().writeInt(targetUserId);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendTradeAccept(int inviterUserId) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TradeHandler.CMD_TRADE);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TradeHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TradeHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(TradeHandler.C2S_ACCEPT);
            message.java_io_DataOutputStream_a().writeInt(inviterUserId);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendTradeDecline(int inviterUserId) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TradeHandler.CMD_TRADE);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TradeHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TradeHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(TradeHandler.C2S_DECLINE);
            message.java_io_DataOutputStream_a().writeInt(inviterUserId);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendTradeOffer(int subCmd, long xuOffer, java.util.Vector offerItems) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TradeHandler.CMD_TRADE);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TradeHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TradeHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(subCmd);
            message.java_io_DataOutputStream_a().writeLong(xuOffer);
            int count = offerItems != null ? offerItems.size() : 0;
            if (count > 12) count = 12;
            message.java_io_DataOutputStream_a().writeByte(count);
            for (int i = 0; i < count; ++i) {
                TradeHandler.TradeSlotItem slot = (TradeHandler.TradeSlotItem) offerItems.elementAt(i);
                message.java_io_DataOutputStream_a().writeByte(slot.kind);
                message.java_io_DataOutputStream_a().writeInt(slot.idOrKey);
                message.java_io_DataOutputStream_a().writeInt(slot.quantity);
            }
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendTradeConfirm() {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TradeHandler.CMD_TRADE);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TradeHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TradeHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(TradeHandler.C2S_CONFIRM);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendTradeCancel() {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TradeHandler.CMD_TRADE);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TradeHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TradeHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(TradeHandler.C2S_CANCEL);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendTradeStep(int step) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TradeHandler.CMD_TRADE);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TradeHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TradeHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(TradeHandler.C2S_SET_STEP);
            message.java_io_DataOutputStream_a().writeByte(step);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendTradeBlacksmithBusy(boolean busy) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)TradeHandler.CMD_TRADE);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)TradeHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(TradeHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(TradeHandler.C2S_SET_BLACKSMITH_BUSY);
            message.java_io_DataOutputStream_a().writeByte(busy ? 1 : 0);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendWorldChatSync() {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)WorldChatHandler.CMD_WORLD_CHAT);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)WorldChatHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(WorldChatHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(WorldChatHandler.C2S_SYNC);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendWorldChatText(byte channel, byte msgType, String text) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)WorldChatHandler.CMD_WORLD_CHAT);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)WorldChatHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(WorldChatHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(WorldChatHandler.C2S_SEND);
            message.java_io_DataOutputStream_a().writeByte(channel);
            message.java_io_DataOutputStream_a().writeByte(msgType);
            message.java_io_DataOutputStream_a().writeUTF(text != null ? text : "");
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendWorldChatItem(byte channel, ItemTemplate it) {
        if (this.var_game_IServerListener_l11llllI == null || it == null) {
            return;
        }
        Message message = new Message((byte)WorldChatHandler.CMD_WORLD_CHAT);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)WorldChatHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(WorldChatHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(WorldChatHandler.C2S_SEND);
            message.java_io_DataOutputStream_a().writeByte(channel);
            message.java_io_DataOutputStream_a().writeByte(WorldChatHandler.TYPE_ITEM);
            message.java_io_DataOutputStream_a().writeUTF("");
            message.java_io_DataOutputStream_a().writeByte(it.var_boolean_d ? 1 : 0);
            message.java_io_DataOutputStream_a().writeShort(it.var_boolean_d ? it.var_short_a : it.var_short_b);
            message.java_io_DataOutputStream_a().writeByte(it.var_boolean_d ? 0 : it.h);
            message.java_io_DataOutputStream_a().writeUTF(it.var_java_lang_String_a != null ? it.var_java_lang_String_a : "");
            String desc = it.var_boolean_d
                    ? (it.var_java_lang_String_b != null ? it.var_java_lang_String_b : "")
                    : it.java_lang_String_a();
            message.java_io_DataOutputStream_a().writeUTF(desc != null ? desc : "");
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendWorldChatPm(String targetName, String text) {
        if (this.var_game_IServerListener_l11llllI == null) {
            return;
        }
        Message message = new Message((byte)WorldChatHandler.CMD_WORLD_CHAT);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)WorldChatHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(WorldChatHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(WorldChatHandler.C2S_SEND_PM);
            message.java_io_DataOutputStream_a().writeUTF(targetName != null ? targetName : "");
            message.java_io_DataOutputStream_a().writeUTF(text != null ? text : "");
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendWorldChatVoice(byte channel, String pmTargetName, byte durationSec, byte[] voiceData) {
        if (this.var_game_IServerListener_l11llllI == null || voiceData == null || voiceData.length == 0) {
            return;
        }
        Message message = new Message((byte)WorldChatHandler.CMD_WORLD_CHAT);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)WorldChatHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(WorldChatHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(WorldChatHandler.C2S_SEND_VOICE);
            message.java_io_DataOutputStream_a().writeByte(channel);
            message.java_io_DataOutputStream_a().writeUTF(pmTargetName != null ? pmTargetName : "");
            message.java_io_DataOutputStream_a().writeByte(durationSec);
            message.java_io_DataOutputStream_a().writeInt(voiceData.length);
            message.java_io_DataOutputStream_a().write(voiceData);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void requestWorldChatVoice(int voiceId) {
        if (this.var_game_IServerListener_l11llllI == null || voiceId <= 0) {
            return;
        }
        Message message = new Message((byte)WorldChatHandler.CMD_WORLD_CHAT);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)WorldChatHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(WorldChatHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(WorldChatHandler.C2S_GET_VOICE);
            message.java_io_DataOutputStream_a().writeInt(voiceId);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendLiveVoiceFrame(byte scope, short seq, byte[] adpcmFrame) {
        if (this.var_game_IServerListener_l11llllI == null || adpcmFrame == null || adpcmFrame.length == 0) {
            return;
        }
        Message message = new Message((byte)LiveVoiceManager.CMD_LIVE_VOICE);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)LiveVoiceManager.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(LiveVoiceManager.VERSION);
            message.java_io_DataOutputStream_a().writeByte(LiveVoiceManager.SUB_AUDIO_FRAME);
            message.java_io_DataOutputStream_a().writeByte(scope);
            message.java_io_DataOutputStream_a().writeShort(seq);
            message.java_io_DataOutputStream_a().writeShort(adpcmFrame.length);
            message.java_io_DataOutputStream_a().write(adpcmFrame);
        }
        catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendPetOpen(boolean openUi) {
        if (this.var_game_IServerListener_l11llllI == null) return;
        Message message = new Message((byte)PetHandler.CMD_PET);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)PetHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.C2S_OPEN);
            message.java_io_DataOutputStream_a().writeByte(openUi ? 1 : 0);
        } catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendPetCraftBox() {
        if (this.var_game_IServerListener_l11llllI == null) return;
        Message message = new Message((byte)PetHandler.CMD_PET);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)PetHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.C2S_CRAFT_PET_BOX);
        } catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendPetOpenBox() {
        if (this.var_game_IServerListener_l11llllI == null) return;
        Message message = new Message((byte)PetHandler.CMD_PET);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)PetHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.C2S_OPEN_PET_BOX);
        } catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendPetRelease(int petUid) {
        if (this.var_game_IServerListener_l11llllI == null) return;
        Message message = new Message((byte)PetHandler.CMD_PET);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)PetHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.C2S_RELEASE_PET);
            message.java_io_DataOutputStream_a().writeInt(petUid);
        } catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendPetEquip(int petUid) {
        if (this.var_game_IServerListener_l11llllI == null) return;
        Message message = new Message((byte)PetHandler.CMD_PET);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)PetHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.C2S_EQUIP_PET);
            message.java_io_DataOutputStream_a().writeInt(petUid);
        } catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendPetUpgrade(int petUid) {
        sendPetUpgrade(petUid, 1);
    }

    public final void sendPetUpgrade(int petUid, int steps) {
        if (this.var_game_IServerListener_l11llllI == null) return;
        Message message = new Message((byte)PetHandler.CMD_PET);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)PetHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.C2S_UPGRADE_PET);
            message.java_io_DataOutputStream_a().writeInt(petUid);
            message.java_io_DataOutputStream_a().writeByte(steps < 1 ? 1 : (steps > 100 ? 100 : steps));
        } catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendPetBuyEquip(byte equipTemplateId) {
        if (this.var_game_IServerListener_l11llllI == null) return;
        Message message = new Message((byte)PetHandler.CMD_PET);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)PetHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.C2S_BUY_EQUIP);
            message.java_io_DataOutputStream_a().writeByte(equipTemplateId);
        } catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendPetEquipItem(int petUid, byte slot, int equipUid) {
        if (this.var_game_IServerListener_l11llllI == null) return;
        Message message = new Message((byte)PetHandler.CMD_PET);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)PetHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.C2S_EQUIP_ITEM);
            message.java_io_DataOutputStream_a().writeInt(petUid);
            message.java_io_DataOutputStream_a().writeByte(slot);
            message.java_io_DataOutputStream_a().writeInt(equipUid);
        } catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendPetUpgradeEquip(int equipUid) {
        if (this.var_game_IServerListener_l11llllI == null) return;
        Message message = new Message((byte)PetHandler.CMD_PET);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)PetHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.C2S_UPGRADE_EQUIP);
            message.java_io_DataOutputStream_a().writeInt(equipUid);
        } catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendPetSellEquip(int equipUid) {
        if (this.var_game_IServerListener_l11llllI == null) return;
        Message message = new Message((byte)PetHandler.CMD_PET);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)PetHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.C2S_SELL_EQUIP);
            message.java_io_DataOutputStream_a().writeInt(equipUid);
        } catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendPetRequestAssets() {
        if (this.var_game_IServerListener_l11llllI == null) return;
        Message message = new Message((byte)PetHandler.CMD_PET);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)PetHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.C2S_REQ_ASSETS);
        } catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendPetEvolve(int petUid) {
        if (this.var_game_IServerListener_l11llllI == null) return;
        Message message = new Message((byte)PetHandler.CMD_PET);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)PetHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.C2S_EVOLVE_PET);
            message.java_io_DataOutputStream_a().writeInt(petUid);
        } catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }

    public final void sendPetConvert(int srcUid, int dstUid) {
        if (this.var_game_IServerListener_l11llllI == null) return;
        Message message = new Message((byte)PetHandler.CMD_PET);
        try {
            message.java_io_DataOutputStream_a().writeShort((short)PetHandler.MAGIC);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.VERSION);
            message.java_io_DataOutputStream_a().writeByte(PetHandler.C2S_CONVERT_PET);
            message.java_io_DataOutputStream_a().writeInt(srcUid);
            message.java_io_DataOutputStream_a().writeInt(dstUid);
        } catch (Exception exception) {}
        this.var_game_IServerListener_l11llllI.a(message);
        message.void_a();
    }
}

