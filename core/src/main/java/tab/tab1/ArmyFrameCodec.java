package tab.tab1;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Lop ma hoa XOR phien (bo dem gui/nhan doc lap), boc/mo khoa phien XOR chuoi
 * va dong/mo khung goi tin (ho tro ca khung uint16 + mo rong cmd=-128 int32 va khung int32 Army2).
 */
public final class ArmyFrameCodec {

    private byte[] sessionKey = null;
    private int curW = 0;
    private int curR = 0;
    private boolean xorEnabled = false;
    private boolean useCompactShortHeader = false;

    public ArmyFrameCodec(boolean useCompactShortHeader) {
        this.useCompactShortHeader = useCompactShortHeader;
    }

    public synchronized void reset() {
        ArmyCryptoMath.wipe(this.sessionKey);
        this.sessionKey = null;
        this.curW = 0;
        this.curR = 0;
        this.xorEnabled = false;
    }

    public synchronized void enableSessionKey(byte[] rawKey) {
        if (rawKey == null || rawKey.length < 16 || rawKey.length > 64) {
            throw new IllegalArgumentException("Invalid session key length");
        }
        this.sessionKey = new byte[rawKey.length];
        System.arraycopy(rawKey, 0, this.sessionKey, 0, rawKey.length);
        this.curW = 0;
        this.curR = 0;
        this.xorEnabled = true;
    }

    public boolean isXorEnabled() {
        return xorEnabled;
    }

    /** Boc khoa phien bang XOR chuoi (Server gui): enc[0]=raw[0], enc[i]=raw[i] ^ raw[i-1]. */
    public static byte[] chainSessionKey(byte[] rawKey) {
        if (rawKey == null || rawKey.length == 0) return new byte[0];
        byte[] enc = new byte[rawKey.length];
        enc[0] = rawKey[0];
        for (int i = 1; i < rawKey.length; ++i) {
            enc[i] = (byte) ((rawKey[i] & 0xFF) ^ (rawKey[i - 1] & 0xFF));
        }
        return enc;
    }

    /** Mo khoa phien bang XOR chuoi (Client nhan): raw[0]=enc[0], raw[i]=enc[i] ^ raw[i-1]. */
    public static byte[] unchainSessionKey(byte[] encKey) {
        if (encKey == null || encKey.length == 0) return new byte[0];
        byte[] raw = new byte[encKey.length];
        raw[0] = encKey[0];
        for (int i = 1; i < encKey.length; ++i) {
            raw[i] = (byte) ((encKey[i] & 0xFF) ^ (raw[i - 1] & 0xFF));
        }
        return raw;
    }

    public byte xorWriteByte(byte b) {
        if (!xorEnabled || sessionKey == null) return b;
        byte out = (byte) ((sessionKey[curW++] & 0xFF) ^ (b & 0xFF));
        if (curW >= sessionKey.length) curW = 0;
        return out;
    }

    public byte xorReadByte(byte b) {
        if (!xorEnabled || sessionKey == null) return b;
        byte out = (byte) ((sessionKey[curR++] & 0xFF) ^ (b & 0xFF));
        if (curR >= sessionKey.length) curR = 0;
        return out;
    }

    /** Dong 1 Message thanh mang byte khung da XOR (neu xorEnabled). */
    public synchronized byte[] encodePacket(byte cmd, byte[] payload) throws IOException {
        int len = payload != null ? payload.length : 0;
        if (len < 0 || len > ArmySecurityConfig.MAX_PACKET_SIZE) {
            throw new IOException("Packet payload too large: " + len);
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream(len + 6);
        if (useCompactShortHeader) {
            if (len > 0xFFFF) {
                // Mo rong: cmd = -128 -> realCmd (1B) + length (int32) + payload
                baos.write(xorWriteByte(ArmySecurityConfig.CMD_EXTENDED_LEN));
                baos.write(xorWriteByte(cmd));
                baos.write(xorWriteByte((byte) (len >>> 24)));
                baos.write(xorWriteByte((byte) (len >>> 16)));
                baos.write(xorWriteByte((byte) (len >>> 8)));
                baos.write(xorWriteByte((byte) len));
            } else {
                baos.write(xorWriteByte(cmd));
                baos.write(xorWriteByte((byte) (len >>> 8)));
                baos.write(xorWriteByte((byte) len));
            }
        } else {
            // Khung int32 tuong thich Army2
            baos.write(xorWriteByte(cmd));
            if (cmd == 90 && xorEnabled) {
                baos.write((len >>> 24) & 0xFF);
                baos.write((len >>> 16) & 0xFF);
                baos.write((len >>> 8) & 0xFF);
                baos.write(len & 0xFF);
                if (len > 0) baos.write(payload, 0, len);
                return baos.toByteArray();
            }
            baos.write(xorWriteByte((byte) (len >>> 24)));
            baos.write(xorWriteByte((byte) (len >>> 16)));
            baos.write(xorWriteByte((byte) (len >>> 8)));
            baos.write(xorWriteByte((byte) len));
        }

        if (len > 0) {
            for (int i = 0; i < len; ++i) {
                baos.write(xorWriteByte(payload[i]));
            }
        }
        return baos.toByteArray();
    }

    public void writePacket(OutputStream out, byte cmd, byte[] payload) throws IOException {
        byte[] frame = encodePacket(cmd, payload);
        out.write(frame);
        out.flush();
    }

    /** Doc 1 Message tu InputStream (tu xu ly luong bi cat nho hoac nhieu goi dinh nhau). */
    public Message readPacket(InputStream in) throws IOException {
        int b0 = in.read();
        if (b0 == -1) throw new EOFException("Stream closed");
        byte cmd = xorReadByte((byte) b0);
        int len;
        if (useCompactShortHeader) {
            if (cmd == ArmySecurityConfig.CMD_EXTENDED_LEN) {
                cmd = xorReadByte(readByteStrict(in));
                int l0 = xorReadByte(readByteStrict(in)) & 0xFF;
                int l1 = xorReadByte(readByteStrict(in)) & 0xFF;
                int l2 = xorReadByte(readByteStrict(in)) & 0xFF;
                int l3 = xorReadByte(readByteStrict(in)) & 0xFF;
                len = (l0 << 24) | (l1 << 16) | (l2 << 8) | l3;
            } else {
                int hi = xorReadByte(readByteStrict(in)) & 0xFF;
                int lo = xorReadByte(readByteStrict(in)) & 0xFF;
                len = (hi << 8) | lo;
            }
        } else if (cmd == 90 && xorEnabled) {
            int l0 = readByteStrict(in) & 0xFF;
            int l1 = readByteStrict(in) & 0xFF;
            int l2 = readByteStrict(in) & 0xFF;
            int l3 = readByteStrict(in) & 0xFF;
            len = (l0 << 24) | (l1 << 16) | (l2 << 8) | l3;
            if (len < 0 || len > ArmySecurityConfig.MAX_PACKET_SIZE) {
                throw new IOException("Invalid raw packet length: " + len);
            }
            byte[] data = new byte[len];
            readFully(in, data, 0, len);
            return new Message(cmd, data);
        } else {
            int l0 = xorReadByte(readByteStrict(in)) & 0xFF;
            int l1 = xorReadByte(readByteStrict(in)) & 0xFF;
            int l2 = xorReadByte(readByteStrict(in)) & 0xFF;
            int l3 = xorReadByte(readByteStrict(in)) & 0xFF;
            len = (l0 << 24) | (l1 << 16) | (l2 << 8) | l3;
        }

        if (len < 0 || len > ArmySecurityConfig.MAX_PACKET_SIZE) {
            throw new IOException("Invalid packet length: " + len);
        }
        byte[] data = new byte[len];
        if (len > 0) {
            readFully(in, data, 0, len);
            if (xorEnabled) {
                for (int i = 0; i < len; ++i) {
                    data[i] = xorReadByte(data[i]);
                }
            }
        }
        return new Message(cmd, data);
    }

    private static byte readByteStrict(InputStream in) throws IOException {
        int v = in.read();
        if (v == -1) throw new EOFException("Unexpected EOF");
        return (byte) v;
    }

    private static void readFully(InputStream in, byte[] dst, int off, int len) throws IOException {
        int got = 0;
        while (got < len) {
            int n = in.read(dst, off + got, len - got);
            if (n == -1) throw new EOFException("Unexpected EOF");
            got += n;
        }
    }
}
