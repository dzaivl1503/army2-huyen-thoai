package tab.tab1;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Bo dong/mo khung WebSocket RFC 6455 thuan Java (tuong thich CLDC-1.1 / J2ME / LibGDX):
 * - HTTP Upgrade: GET <path> HTTP/1.1 -> kiem tra 101 Switching Protocols
 * - Frame client->server BAT BUOC mask 4 byte ngau nhien tung frame (RFC 6455)
 * - Ho tro payload length < 126, 126 (uint16), 127 (uint64)
 * - Ho tro frame cat nho (FIN=0 + continuation 0x00), nhieu frame dinh nhau, PING->PONG, PONG, CLOSE
 * - Kiem tra gioi han MAX_FRAME_SIZE truoc khi cap phat bo nho
 */
public final class ArmyWebSocketTransport {

    public static final int OP_CONT = 0x00;
    public static final int OP_TEXT = 0x01;
    public static final int OP_BINARY = 0x02;
    public static final int OP_CLOSE = 0x08;
    public static final int OP_PING = 0x09;
    public static final int OP_PONG = 0x0A;

    private static final String B64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
    private static int maskRngState = 0x5EED1234 ^ (int) System.currentTimeMillis();

    private ArmyWebSocketTransport() {
    }

    private static synchronized byte[] nextRandomBytes(int len) {
        byte[] out = new byte[len];
        maskRngState ^= (int) System.currentTimeMillis();
        maskRngState ^= (out.hashCode() * 0x9E3779B9);
        for (int i = 0; i < len; ++i) {
            maskRngState = maskRngState * 1664525 + 1013904223;
            out[i] = (byte) ((maskRngState >>> 16) ^ (maskRngState >>> 8));
        }
        return out;
    }

    public static String base64Encode(byte[] data) {
        StringBuffer sb = new StringBuffer(((data.length + 2) / 3) * 4);
        int i = 0;
        while (i < data.length) {
            int b0 = data[i++] & 0xFF;
            int b1 = (i < data.length) ? (data[i++] & 0xFF) : -1;
            int b2 = (i < data.length) ? (data[i++] & 0xFF) : -1;
            sb.append(B64.charAt(b0 >>> 2));
            sb.append(B64.charAt(((b0 & 0x03) << 4) | (b1 >= 0 ? (b1 >>> 4) : 0)));
            sb.append(b1 >= 0 ? B64.charAt(((b1 & 0x0F) << 2) | (b2 >= 0 ? (b2 >>> 6) : 0)) : '=');
            sb.append(b2 >= 0 ? B64.charAt(b2 & 0x3F) : '=');
        }
        return sb.toString();
    }

    /** Thuc hien HTTP Upgrade GET /g va xac nhan 101 Switching Protocols. */
    public static void performClientUpgrade(InputStream in, OutputStream out, String host, int port, String path) throws IOException {
        if (path == null || path.length() == 0) {
            path = ArmySecurityConfig.getWsPath();
        }
        String wsKey = base64Encode(nextRandomBytes(16));
        String req = "GET " + path + " HTTP/1.1\r\n"
                + "Host: " + host + ":" + port + "\r\n"
                + "Upgrade: websocket\r\n"
                + "Connection: Upgrade\r\n"
                + "Sec-WebSocket-Key: " + wsKey + "\r\n"
                + "Sec-WebSocket-Version: 13\r\n\r\n";
        out.write(ArmyCryptoMath.utf8Bytes(req));
        out.flush();

        // Doc header phan hoi cho den \r\n\r\n (gioi han 8KB)
        ByteArrayOutputStream hdrBuf = new ByteArrayOutputStream();
        int matched = 0;
        while (matched < 4) {
            int b = in.read();
            if (b == -1) {
                throw new IOException("WS upgrade EOF");
            }
            hdrBuf.write(b);
            if (hdrBuf.size() > 8192) {
                throw new IOException("WS upgrade header too large");
            }
            if ((matched == 0 && b == '\r')
                    || (matched == 1 && b == '\n')
                    || (matched == 2 && b == '\r')
                    || (matched == 3 && b == '\n')) {
                ++matched;
            } else {
                matched = (b == '\r') ? 1 : 0;
            }
        }
        String resp = new String(hdrBuf.toByteArray(), "UTF-8");
        int nl = resp.indexOf('\n');
        String statusLine = (nl > 0) ? resp.substring(0, nl) : resp;
        if (statusLine.indexOf(" 101") < 0) {
            throw new IOException("WS upgrade rejected: " + statusLine.trim());
        }
    }

    /** Ghi 1 frame WebSocket. clientMasked=true cho client->server (mask 4 byte ngau nhien). */
    public static void writeFrame(OutputStream out, int opcode, byte[] payload, int off, int len, boolean clientMasked) throws IOException {
        if (len < 0 || len > ArmySecurityConfig.MAX_FRAME_SIZE) {
            throw new IOException("WS frame length out of bounds: " + len);
        }
        out.write(0x80 | (opcode & 0x0F));
        int maskBit = clientMasked ? 0x80 : 0x00;
        if (len < 126) {
            out.write(maskBit | len);
        } else if (len <= 0xFFFF) {
            out.write(maskBit | 126);
            out.write((len >>> 8) & 0xFF);
            out.write(len & 0xFF);
        } else {
            out.write(maskBit | 127);
            out.write(0); out.write(0); out.write(0); out.write(0);
            out.write((len >>> 24) & 0xFF);
            out.write((len >>> 16) & 0xFF);
            out.write((len >>> 8) & 0xFF);
            out.write(len & 0xFF);
        }

        if (clientMasked) {
            byte[] mask = nextRandomBytes(4);
            out.write(mask);
            byte[] masked = new byte[len];
            for (int i = 0; i < len; ++i) {
                masked[i] = (byte) ((payload[off + i] & 0xFF) ^ (mask[i & 3] & 0xFF));
            }
            if (len > 0) out.write(masked);
        } else if (len > 0) {
            out.write(payload, off, len);
        }
        out.flush();
    }

    /**
     * Doc mot thong diep WebSocket hoan chinh (tu ghep cac fragment FIN=0 + OP_CONT).
     * Tu dong tra PONG khi nhan PING; nem EOFException khi nhan CLOSE.
     */
    public static byte[] readMessage(InputStream in, OutputStream outForPong, boolean respondMaskedPong) throws IOException {
        ByteArrayOutputStream assembled = null;
        while (true) {
            int b0 = in.read();
            if (b0 == -1) throw new EOFException("WS stream closed");
            int b1 = in.read();
            if (b1 == -1) throw new EOFException("WS stream closed");

            boolean fin = (b0 & 0x80) != 0;
            int opcode = b0 & 0x0F;
            boolean masked = (b1 & 0x80) != 0;
            long len = b1 & 0x7F;
            if (len == 126) {
                int h = readByteStrict(in);
                int l = readByteStrict(in);
                len = ((h & 0xFF) << 8) | (l & 0xFF);
            } else if (len == 127) {
                long acc = 0L;
                for (int i = 0; i < 8; ++i) {
                    acc = (acc << 8) | (readByteStrict(in) & 0xFFL);
                }
                len = acc;
            }
            if (len < 0 || len > ArmySecurityConfig.MAX_FRAME_SIZE) {
                throw new IOException("WS frame exceeds limit: " + len);
            }

            byte[] mask = null;
            if (masked) {
                mask = new byte[4];
                readFully(in, mask, 0, 4);
            }
            byte[] data = new byte[(int) len];
            if (len > 0) {
                readFully(in, data, 0, (int) len);
                if (masked) {
                    for (int i = 0; i < data.length; ++i) {
                        data[i] = (byte) ((data[i] & 0xFF) ^ (mask[i & 3] & 0xFF));
                    }
                }
            }

            if (opcode == OP_PING) {
                if (outForPong != null) {
                    writeFrame(outForPong, OP_PONG, data, 0, data.length, respondMaskedPong);
                }
                continue;
            }
            if (opcode == OP_PONG) {
                continue;
            }
            if (opcode == OP_CLOSE) {
                throw new EOFException("WS CLOSE received");
            }

            if (opcode == OP_BINARY || opcode == OP_TEXT) {
                if (fin && assembled == null) {
                    return data;
                }
                if (assembled == null) {
                    assembled = new ByteArrayOutputStream();
                }
                assembled.write(data, 0, data.length);
                if (assembled.size() > ArmySecurityConfig.MAX_FRAME_SIZE) {
                    throw new IOException("WS fragmented message exceeds limit");
                }
                if (fin) {
                    return assembled.toByteArray();
                }
            } else if (opcode == OP_CONT) {
                if (assembled == null) {
                    throw new IOException("Unexpected WS continuation frame");
                }
                assembled.write(data, 0, data.length);
                if (assembled.size() > ArmySecurityConfig.MAX_FRAME_SIZE) {
                    throw new IOException("WS fragmented message exceeds limit");
                }
                if (fin) {
                    return assembled.toByteArray();
                }
            }
        }
    }

    private static int readByteStrict(InputStream in) throws IOException {
        int v = in.read();
        if (v == -1) throw new EOFException("WS unexpected EOF");
        return v;
    }

    private static void readFully(InputStream in, byte[] dst, int off, int len) throws IOException {
        int got = 0;
        while (got < len) {
            int n = in.read(dst, off + got, len - got);
            if (n == -1) throw new EOFException("WS unexpected EOF");
            got += n;
        }
    }
}
