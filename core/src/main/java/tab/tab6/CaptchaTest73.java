/*
 * Che do test captcha: tu tao 3 goi tin GIA LAP dang 1 (luoi), dang 3 (keo hinh), dang 6 (xoay),
 * roi day qua dung ham CaptchaClient73.receive() nhu goi tin that tu server.
 *
 * Chi dung de kiem tra ve hinh + thu thao tac + dong goi dap an khi CHUA co server.
 * Khong sinh captcha that, khong cham diem, khong quyet dinh khoa tai khoan.
 * Dap an client gui di duoc bat lai va hien thanh dong thong bao de xem lai.
 */
package tab.tab6;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public final class CaptchaTest73 {

    private static final int W = 120;
    private static final int H = 150;
    private static final int CELL = 30;
    private static final int GAP = 3;

    private static boolean capturing;
    private static String lastSent = "";

    private CaptchaTest73() {
    }

    /* form: 0 = tat test, 1 = luoi, 2 = keo hinh, 3 = xoay */
    public static void start(int form) {
        if (form <= 0) {
            capturing = false;
            feed(reply(0, "Đã tắt test captcha"));
            return;
        }
        capturing = true;
        lastSent = "";
        try {
            feed(boss(true));
            feed(packet(form));
        } catch (IOException iOException) {
            System.out.println("[captcha-test] loi goi tin: " + iOException.getMessage());
        }
    }

    public static boolean isCapturing() {
        return capturing;
    }

    private static void feed(byte[] byArray) {
        try {
            CaptchaClient73.receive(new DataInputStream(new ByteArrayInputStream(byArray)));
        } catch (IOException iOException) {
            System.out.println("[captcha-test] goi tin bi bo qua: " + iOException.getMessage());
        }
    }

    /* Goi boi CaptchaNative73.send khi dang o che do test: khong gui len server. */
    public static void onSend(byte[] byArray) {
        lastSent = describe(byArray);
        System.out.println("[captcha-test] da gui: " + lastSent);
        feed(reply(3, lastSent));
    }

    /* Giai ma goi dap an de xem client dong goi dung dinh dang hay khong. */
    private static String describe(byte[] byArray) {
        try {
            DataInputStream dataInputStream = new DataInputStream(new ByteArrayInputStream(byArray));
            int version = dataInputStream.readUnsignedByte();
            int n = dataInputStream.readUnsignedByte();
            if (n == 0) {
                int w = dataInputStream.readUnsignedShort();
                int h = dataInputStream.readUnsignedShort();
                return "viewport " + w + 'x' + h + " (v" + version + ')';
            }
            if (n == 1) {
                String nonce = dataInputStream.readUTF();
                int kind = dataInputStream.readUnsignedByte();
                if (kind == 4) {
                    int x = dataInputStream.readUnsignedShort();
                    int y = dataInputStream.readUnsignedShort();
                    return "keo nonce=" + nonce + " tam=" + x + ',' + y;
                }
                if (kind == 1) {
                    int rotation = dataInputStream.readUnsignedByte();
                    return "xoay nonce=" + nonce + " goc=" + rotation;
                }
                int used = dataInputStream.readUnsignedByte();
                StringBuffer stringBuffer = new StringBuffer();
                for (int i = 0; i < used; ++i) {
                    if (i > 0) {
                        stringBuffer.append(',');
                    }
                    stringBuffer.append(dataInputStream.readUnsignedByte());
                }
                return "luoi nonce=" + nonce + " chon " + used + " o [" + stringBuffer + ']';
            }
            if (n == 2) {
                return "doi hinh nonce=" + dataInputStream.readUTF();
            }
            if (n == 3) {
                return "dong captcha";
            }
            return "ma la " + n;
        } catch (Exception exception) {
            return "khong doc duoc (" + byArray.length + " byte)";
        }
    }

    /* ---------------- goi tin gia lap ---------------- */

    private static byte[] packet(int form) throws IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(byteArrayOutputStream);
        out.writeByte(2);
        out.writeByte(1);
        out.writeUTF("test-" + form + '-' + System.currentTimeMillis());
        out.writeLong(System.currentTimeMillis() + 60000L);
        out.writeByte(form == 1 ? 1 : (form == 2 ? 3 : 6));
        int[] geometry = geometry(form);
        for (int i = 0; i < 22; ++i) {
            out.writeShort(geometry[i]);
        }
        out.writeByte(3);
        out.writeByte(form == 1 ? 3 : 1);
        out.writeByte(form == 1 ? 4 : 1);
        out.writeByte(0);
        byte[] main = png(form == 1 ? imageGrid() : (form == 2 ? imageDrag() : imageRotate()), W, H);
        out.writeInt(main.length);
        out.write(main, 0, main.length);
        if (form == 1) {
            out.writeBoolean(false);
        } else {
            out.writeBoolean(true);
            int[] drag = form == 2
                    ? new int[]{60, 40, CELL, 12, 12, 78, 60}
                    : new int[]{45, 60, CELL, 6, 6, 84, 6};
            for (int i = 0; i < 7; ++i) {
                out.writeShort(drag[i]);
            }
            byte[] pieceImage = form == 2 ? png(imagePiece(), CELL, CELL) : png(imageStrip(), CELL, CELL * 8);
            out.writeInt(pieceImage.length);
            out.write(pieceImage, 0, pieceImage.length);
        }
        out.flush();
        return byteArrayOutputStream.toByteArray();
    }

    private static int[] geometry(int form) {
        int[] g = new int[22];
        g[0] = W;
        g[1] = H;
        g[2] = 12;
        g[3] = 6;
        g[4] = CELL;
        g[5] = GAP;
        g[6] = W / 2;
        g[7] = 104;
        g[8] = form == 1 ? 0 : 118;
        g[9] = 4;
        g[10] = 134;
        g[11] = 36;
        g[12] = 14;
        g[13] = 42;
        g[14] = 134;
        g[15] = 36;
        g[16] = 14;
        g[17] = 80;
        g[18] = 134;
        g[19] = 36;
        g[20] = 14;
        g[21] = 10;
        return g;
    }

    /* Goi bao dang o trong / ngoai phong boss. */
    private static byte[] boss(boolean inRoom) {
        return new byte[]{2, 3, (byte) (inRoom ? 1 : 0)};
    }

    /* code 3 = server da nhan, khong khoa, chi hien dong thong bao */
    private static byte[] reply(int code, String string) {
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(byteArrayOutputStream);
            out.writeByte(2);
            out.writeByte(2);
            out.writeByte(code);
            out.writeUTF(string);
            out.flush();
            return byteArrayOutputStream.toByteArray();
        } catch (IOException iOException) {
            return new byte[]{2, 2, (byte) code, 0, 0};
        }
    }

    /* ---------------- ve anh gia (chi de test) ---------------- */

    private static final int BG = 0;
    private static final int CELL_A = 1;
    private static final int CELL_B = 4;
    private static final int LINE = 2;
    private static final int ACCENT = 3;
    private static final int WHITE = 5;

    private static final int[][] PALETTE = {
        {242, 246, 250}, {191, 214, 239}, {18, 56, 108}, {255, 170, 60},
        {143, 180, 217}, {255, 255, 255}
    };

    private static byte[] imageGrid() {
        byte[] idx = new byte[W * H];
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 3; ++j) {
                int x = 12 + i * (CELL + GAP);
                int y = 6 + j * (CELL + GAP);
                box(idx, W, H, x, y, CELL, CELL, LINE);
                fill(idx, W, H, x + 2, y + 2, CELL - 4, CELL - 4, (i + j) % 2 == 0 ? CELL_A : CELL_B);
                fill(idx, W, H, x + 6, y + 6, CELL - 12, CELL - 12, ACCENT);
            }
        }
        buttons(idx);
        return idx;
    }

    private static byte[] imageDrag() {
        byte[] idx = new byte[W * H];
        for (int i = 0; i < 3; ++i) {
            int x = 12 + i * (CELL + GAP);
            box(idx, W, H, x, 6, CELL, CELL, LINE);
            fill(idx, W, H, x + 1, 7, CELL - 2, CELL - 2, WHITE);
            fill(idx, W, H, x + 1, 7, CELL - 2, 2, LINE);
        }
        for (int i = 0; i < 4; ++i) {
            fill(idx, W, H, 60, 40 + i * 8, CELL, 2, LINE);
        }
        buttons(idx);
        return idx;
    }

    private static byte[] imageRotate() {
        byte[] idx = new byte[W * H];
        box(idx, W, H, 6, 6, CELL, CELL, LINE);
        fill(idx, W, H, 8, 8, CELL - 4, CELL - 4, CELL_A);
        fill(idx, W, H, 16, 12, 4, CELL - 12, LINE);
        box(idx, W, H, 84, 6, CELL, CELL, LINE);
        fill(idx, W, H, 86, 8, CELL - 4, CELL - 4, CELL_B);
        fill(idx, W, H, 100, 12, 4, CELL - 12, LINE);
        box(idx, W, H, 45, 60, CELL, CELL, LINE);
        fill(idx, W, H, 47, 62, CELL - 4, CELL - 4, WHITE);
        buttons(idx);
        return idx;
    }

    private static byte[] imagePiece() {
        byte[] idx = new byte[CELL * CELL];
        box(idx, CELL, CELL, 0, 0, CELL, CELL, LINE);
        fill(idx, CELL, CELL, 2, 2, CELL - 4, CELL - 4, ACCENT);
        fill(idx, CELL, CELL, 6, 6, CELL - 12, CELL - 12, WHITE);
        return idx;
    }

    /* 8 khung xoay xep doc: khung thu k co mui ten chi huong k*45 do */
    private static byte[] imageStrip() {
        byte[] idx = new byte[CELL * CELL * 8];
        int[][] dirs = {
            {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}
        };
        int cx = CELL / 2;
        int cy = CELL / 2;
        for (int k = 0; k < 8; ++k) {
            byte[] frame = new byte[CELL * CELL];
            box(frame, CELL, CELL, 0, 0, CELL, CELL, LINE);
            fill(frame, CELL, CELL, 2, 2, CELL - 4, CELL - 4, CELL_A);
            for (int t = 2; t <= CELL / 2 - 2; ++t) {
                fill(frame, CELL, CELL, cx + dirs[k][0] * t - 1, cy + dirs[k][1] * t - 1, 3, 3, LINE);
            }
            fill(frame, CELL, CELL, cx - 1, cy - 1, 3, 3, ACCENT);
            System.arraycopy(frame, 0, idx, k * CELL * CELL, frame.length);
        }
        return idx;
    }

    private static void buttons(byte[] idx) {
        int[] xs = {4, 42, 80};
        for (int i = 0; i < 3; ++i) {
            box(idx, W, H, xs[i], 134, 36, 14, LINE);
            fill(idx, W, H, xs[i] + 2, 136, 32, 10, i == 1 ? ACCENT : CELL_A);
            fill(idx, W, H, xs[i] + 6, 140, 24, 2, LINE);
        }
    }

    private static void fill(byte[] idx, int w, int h, int x, int y, int rw, int rh, int c) {
        for (int j = 0; j < rh; ++j) {
            int row = y + j;
            if (row < 0 || row >= h) {
                continue;
            }
            for (int i = 0; i < rw; ++i) {
                int col = x + i;
                if (col < 0 || col >= w) {
                    continue;
                }
                idx[row * w + col] = (byte) c;
            }
        }
    }

    private static void box(byte[] idx, int w, int h, int x, int y, int rw, int rh, int c) {
        fill(idx, w, h, x, y, rw, 1, c);
        fill(idx, w, h, x, y + rh - 1, rw, 1, c);
        fill(idx, w, h, x, y, 1, rh, c);
        fill(idx, w, h, x + rw - 1, y, 1, rh, c);
    }

    private static byte[] png(byte[] idx, int w, int h) {
        byte[] raw = new byte[(w + 1) * h];
        for (int y = 0; y < h; ++y) {
            raw[y * (w + 1)] = 0;
            for (int x = 0; x < w; ++x) {
                raw[y * (w + 1) + x + 1] = idx[y * w + x];
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(137);
        out.write(80);
        out.write(78);
        out.write(71);
        out.write(13);
        out.write(10);
        out.write(26);
        out.write(10);
        byte[] ihdr = new byte[13];
        putInt(ihdr, 0, w);
        putInt(ihdr, 4, h);
        ihdr[8] = 8;
        ihdr[9] = 3;
        ihdr[10] = 0;
        ihdr[11] = 0;
        ihdr[12] = 0;
        chunk(out, new byte[]{73, 72, 68, 82}, ihdr);
        byte[] plte = new byte[PALETTE.length * 3];
        for (int i = 0; i < PALETTE.length; ++i) {
            plte[i * 3] = (byte) PALETTE[i][0];
            plte[i * 3 + 1] = (byte) PALETTE[i][1];
            plte[i * 3 + 2] = (byte) PALETTE[i][2];
        }
        chunk(out, new byte[]{80, 76, 84, 69}, plte);
        chunk(out, new byte[]{73, 68, 65, 84}, zlibStored(raw));
        chunk(out, new byte[]{73, 69, 78, 68}, new byte[0]);
        return out.toByteArray();
    }

    private static void chunk(ByteArrayOutputStream out, byte[] type, byte[] data) {
        writeInt(out, data.length);
        out.write(type, 0, 4);
        out.write(data, 0, data.length);
        writeInt(out, crc32(type, data));
    }

    private static void writeInt(ByteArrayOutputStream out, int n) {
        out.write(n >>> 24 & 0xFF);
        out.write(n >>> 16 & 0xFF);
        out.write(n >>> 8 & 0xFF);
        out.write(n & 0xFF);
    }

    private static void putInt(byte[] byArray, int off, int n) {
        byArray[off] = (byte) (n >>> 24);
        byArray[off + 1] = (byte) (n >>> 16);
        byArray[off + 2] = (byte) (n >>> 8);
        byArray[off + 3] = (byte) n;
    }

    /* zlib voi deflate "stored" (khong nen) - chay duoc tren CLDC, khong can java.util.zip */
    private static byte[] zlibStored(byte[] raw) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(0x78);
        out.write(0x01);
        int pos = 0;
        while (true) {
            int len = raw.length - pos;
            if (len > 60000) {
                len = 60000;
            }
            boolean last = pos + len >= raw.length;
            out.write(last ? 1 : 0);
            out.write(len & 0xFF);
            out.write(len >>> 8 & 0xFF);
            int nlen = ~len & 0xFFFF;
            out.write(nlen & 0xFF);
            out.write(nlen >>> 8 & 0xFF);
            if (len > 0) {
                out.write(raw, pos, len);
            }
            pos += len;
            if (last) {
                break;
            }
        }
        long adler = adler32(raw);
        out.write((int) (adler >>> 24) & 0xFF);
        out.write((int) (adler >>> 16) & 0xFF);
        out.write((int) (adler >>> 8) & 0xFF);
        out.write((int) adler & 0xFF);
        return out.toByteArray();
    }

    private static long adler32(byte[] byArray) {
        long a = 1L;
        long b = 0L;
        for (int i = 0; i < byArray.length; ++i) {
            a = (a + (byArray[i] & 0xFF)) % 65521L;
            b = (b + a) % 65521L;
        }
        return b << 16 | a;
    }

    private static int crc32(byte[] type, byte[] data) {
        int crc = -1;
        for (int i = 0; i < 4; ++i) {
            crc = crcTable[(crc ^ type[i]) & 0xFF] ^ crc >>> 8;
        }
        for (int i = 0; i < data.length; ++i) {
            crc = crcTable[(crc ^ data[i]) & 0xFF] ^ crc >>> 8;
        }
        return ~crc;
    }

    private static final int[] crcTable = new int[256];

    static {
        for (int n = 0; n < 256; ++n) {
            int c = n;
            for (int k = 0; k < 8; ++k) {
                c = (c & 1) != 0 ? 0xEDB88320 ^ c >>> 1 : c >>> 1;
            }
            crcTable[n] = c;
        }
    }
}
