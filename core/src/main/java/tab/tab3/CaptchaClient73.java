/*
 * Captcha client - port tu CaptchaClient73.java cua client tham chieu.
 *
 * Nguyen tac: server lo toan bo (chon dang captcha, sinh anh, dat vi tri luoi / nut / chu,
 * cham dap an, dem lan sai, khoa tai khoan). Client chi:
 *   - doc goi tin server gui (receive),
 *   - ve lai dung nhung gi server da gui (paint),
 *   - thu thao tac nguoi choi (key / pressed / dragged / lifted),
 *   - gui dap an tho len server (send).
 * Client KHONG sinh anh, KHONG tu tinh toa do luoi / nut, KHONG cham diem.
 */
package tab.tab3;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

public final class CaptchaClient73 {

    private static final long BLINK_MS = 450L;
    private static final long REPLY_TIMEOUT_MS = 10000L;
    private static final long LOCK_NOTICE_MS = 15000L;

    private static boolean active;
    private static boolean waiting;
    private static boolean bossRoom;
    private static Image image;
    private static Image piece;
    private static String nonce = "";
    private static String notice = "";
    private static String lockReason = "";
    private static long expires;
    private static long waitSince;
    private static long lockSince;
    private static long blinkSince;
    private static int[] geometry;
    private static int[] dragGeometry;
    private static int[] selected = new int[8];
    private static int used;
    private static int focus;
    private static int offsetX;
    private static int offsetY;
    private static int down = -1;
    private static int lastKey = -10000;
    private static int type = 1;
    private static int required = 4;
    private static int failureCount;
    private static int dragX;
    private static int dragY;
    private static int grabX;
    private static int grabY;
    private static int rotation;
    private static int rotationX;
    private static boolean dragging;
    private static boolean placed;
    private static boolean rotationTouch;
    private static boolean rotationMoved;

    private CaptchaClient73() {
    }

    public static boolean showing() {
        return active && bossRoom && CaptchaNative73.visible();
    }

    private static boolean grid() {
        return type == 1 || type == 2 || type == 4;
    }

    private static boolean movable() {
        return type == 3 || type == 5;
    }

    private static boolean selected(int n) {
        for (int i = 0; i < used; ++i) {
            if (selected[i] == n) {
                return true;
            }
        }
        return false;
    }

    private static void focus(int n) {
        if (focus != n) {
            focus = n;
            blinkSince = System.currentTimeMillis();
        }
    }

    /*
     * Dòng trạng thái kết nối: nếu tài khoản vừa bị khóa captcha thì hiện lý do khóa
     * trong 15 giây, sau đó trả lại dòng trạng thái cũ.
     * (Bản tham chiếu xóa lockReason ngay lần đọc đầu nên chỉ hiện được 1 lần - ở đây giữ đủ 15 giây.)
     */
    public static String connectionText(String string) {
        if (lockReason.length() > 0) {
            if (System.currentTimeMillis() - lockSince < LOCK_NOTICE_MS) {
                return lockReason;
            }
            lockReason = "";
        }
        return string;
    }

    /* Nhan goi tin captcha tu server. Goi tin hong -> nem IOException, router bo qua. */
    public static synchronized void receive(DataInputStream dataInputStream) throws IOException {
        int version = dataInputStream.readUnsignedByte();
        if (version != 1 && version != 2) {
            return;
        }
        int sub = dataInputStream.readUnsignedByte();
        if (sub == 3) {
            bossRoom = dataInputStream.readBoolean();
            if (!bossRoom) {
                close();
            }
            return;
        }
        if (sub == 0) {
            if (bossRoom) {
                viewport();
            }
            return;
        }
        if (sub == 2) {
            int code = dataInputStream.readUnsignedByte();
            notice = dataInputStream.readUTF();
            waiting = false;
            if (code == 0 || code == 1 || code == 2) {
                if (code == 2) {
                    lockReason = notice;
                    lockSince = System.currentTimeMillis();
                }
                close();
                if (code == 2) {
                    LNative52.alert(notice);
                }
            }
            return;
        }
        if (sub != 1 || !bossRoom) {
            return;
        }
        String newNonce = dataInputStream.readUTF();
        long newExpires = dataInputStream.readLong();
        int newType = version >= 2 ? dataInputStream.readUnsignedByte() : 1;
        int[] newGeometry = new int[22];
        for (int i = 0; i < 22; ++i) {
            newGeometry[i] = dataInputStream.readUnsignedShort();
        }
        int cols = dataInputStream.readUnsignedByte();
        int rows = dataInputStream.readUnsignedByte();
        int need = dataInputStream.readUnsignedByte();
        int failures = dataInputStream.readUnsignedByte();
        int imageLen = dataInputStream.readInt();
        boolean isGrid = newType == 1 || newType == 2 || newType == 4;
        boolean isMovable = newType == 3 || newType == 5 || newType == 6;
        if (newType < 1 || newType > 6 || cols != 3) {
            throw new IOException("Captcha packet");
        }
        if (rows != (isGrid ? 3 : 1)) {
            throw new IOException("Captcha packet");
        }
        if (newType == 1 && need != 4) {
            throw new IOException("Captcha packet");
        }
        if (newType == 2 && need != 2 && need != 3) {
            throw new IOException("Captcha packet");
        }
        if (newType == 4 && (need < 1 || need > 8)) {
            throw new IOException("Captcha packet");
        }
        if (isMovable && need != 1) {
            throw new IOException("Captcha packet");
        }
        if (imageLen < 1 || imageLen > 24000) {
            throw new IOException("Captcha packet");
        }
        if (newGeometry[0] < 1 || newGeometry[0] > 480 || newGeometry[1] < 1 || newGeometry[1] > 640 || newGeometry[4] < 1) {
            throw new IOException("Captcha geometry");
        }
        if ((isGrid || newType == 3) && (newGeometry[2] + newGeometry[4] * 3 + newGeometry[5] * 2 > newGeometry[0]
                || newGeometry[3] + newGeometry[4] * rows + newGeometry[5] * (rows - 1) > newGeometry[1])) {
            throw new IOException("Captcha grid");
        }
        byte[] imageData = new byte[imageLen];
        dataInputStream.readFully(imageData);
        Image newImage = Image.createImage(imageData, 0, imageLen);
        if (newImage == null || newImage.getWidth() != newGeometry[0] || newImage.getHeight() != newGeometry[1]) {
            throw new IOException("Captcha image");
        }
        Image newPiece = null;
        int[] newDrag = null;
        boolean hasPiece = version >= 2 && dataInputStream.readBoolean();
        if (hasPiece) {
            newDrag = new int[7];
            for (int i = 0; i < 7; ++i) {
                newDrag[i] = dataInputStream.readUnsignedShort();
            }
            int pieceLen = dataInputStream.readInt();
            if (pieceLen < 1 || pieceLen > (newType == 6 ? 24000 : 4096)) {
                throw new IOException("Captcha piece");
            }
            byte[] pieceData = new byte[pieceLen];
            dataInputStream.readFully(pieceData);
            newPiece = Image.createImage(pieceData, 0, pieceLen);
            if (newPiece == null) {
                throw new IOException("Captcha piece");
            }
            if (newDrag[2] < 1 || newDrag[2] > 96
                    || newPiece.getWidth() != newDrag[2]
                    || newPiece.getHeight() != newDrag[2] * (newType == 6 ? 8 : 1)
                    || newDrag[0] + newDrag[2] > newGeometry[0]
                    || newDrag[1] + newDrag[2] > newGeometry[1]) {
                throw new IOException("Captcha piece geometry");
            }
            if (newType != 6 && (newDrag[3] > newDrag[5] || newDrag[4] > newDrag[6]
                    || newDrag[5] + newDrag[2] > newGeometry[0]
                    || newDrag[6] + newDrag[2] > newGeometry[1])) {
                throw new IOException("Captcha movement geometry");
            }
            if (newType == 6 && (newDrag[3] + newGeometry[4] > newGeometry[0]
                    || newDrag[5] + newGeometry[4] > newGeometry[0]
                    || newDrag[4] + newGeometry[4] > newGeometry[1]
                    || newDrag[6] + newGeometry[4] > newGeometry[1])) {
                throw new IOException("Captcha rotation controls");
            }
        }
        if (isMovable != hasPiece) {
            throw new IOException("Captcha mode");
        }
        image = newImage;
        piece = newPiece;
        geometry = newGeometry;
        dragGeometry = newDrag;
        nonce = newNonce;
        expires = newExpires;
        type = newType;
        required = need;
        failureCount = failures;
        used = 0;
        focus = 0;
        down = -1;
        lastKey = -10000;
        waiting = false;
        active = true;
        dragging = false;
        placed = false;
        rotation = 0;
        rotationTouch = false;
        rotationMoved = false;
        lockReason = "";
        blinkSince = System.currentTimeMillis();
        if (isMovable) {
            dragX = newDrag[0];
            dragY = newDrag[1];
        }
        offsetX = (LNative52.width() - newGeometry[0]) / 2;
        offsetY = (LNative52.height() - newGeometry[1]) / 2;
        notice = failures > 0 ? "Đã sai " + failures + "/3 lần"
                : (type == 6 ? "Trái/phải hoặc vuốt để xoay"
                : (movable() ? "Giữ, kéo hình rồi xác nhận"
                : (type == 4 ? "Chọn đúng theo câu hỏi ở trên" : "Chọn đủ " + required + " hình rồi xác nhận")));
        LNative52.clearKeys();
    }

    /* Dong goi dap an tho gui len server. */
    private static void send(int n) throws IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        DataOutputStream dataOutputStream = new DataOutputStream(byteArrayOutputStream);
        dataOutputStream.writeByte(2);
        dataOutputStream.writeByte(n);
        if (n == 0) {
            dataOutputStream.writeShort(LNative52.width());
            dataOutputStream.writeShort(LNative52.height());
        } else if (n == 1) {
            dataOutputStream.writeUTF(nonce);
            if (movable()) {
                dataOutputStream.writeByte(4);
                dataOutputStream.writeShort(dragX + dragGeometry[2] / 2);
                dataOutputStream.writeShort(dragY + dragGeometry[2] / 2);
            } else if (type == 6) {
                dataOutputStream.writeByte(1);
                dataOutputStream.writeByte(rotation);
            } else {
                dataOutputStream.writeByte(used);
                for (int i = 0; i < used; ++i) {
                    dataOutputStream.writeByte(selected[i]);
                }
            }
        } else if (n == 2) {
            dataOutputStream.writeUTF(nonce);
        }
        dataOutputStream.flush();
        CaptchaNative73.send(byteArrayOutputStream.toByteArray());
    }

    private static void viewport() {
        try {
            send(0);
        } catch (IOException iOException) {
            LNative52.alert("Chưa gửi được yêu cầu captcha.");
        }
    }

    private static void close() {
        active = false;
        image = null;
        piece = null;
        geometry = null;
        dragGeometry = null;
        used = 0;
        waiting = false;
        dragging = false;
        placed = false;
        rotationTouch = false;
        down = -1;
        lastKey = -10000;
        LNative52.clearKeys();
    }

    private static void choose(int n) {
        focus(n);
        if (waiting) {
            return;
        }
        blinkSince = System.currentTimeMillis();
        for (int i = 0; i < used; ++i) {
            if (selected[i] != n) {
                continue;
            }
            --used;
            for (int j = i; j < used; ++j) {
                selected[j] = selected[j + 1];
            }
            return;
        }
        if (used >= required) {
            notice = "Đã chọn đủ. Xóa để chọn lại.";
            return;
        }
        selected[used] = n;
        ++used;
        notice = used == required ? "Bấm Xác nhận để kiểm tra"
                : (type == 1 ? "Chọn tiếp theo thứ tự ở trên"
                : (type == 4 ? "Chọn theo câu hỏi ở trên" : "Chọn các hình giống nhau"));
    }

    private static void clear() {
        if (waiting) {
            return;
        }
        used = 0;
        blinkSince = System.currentTimeMillis();
        placed = false;
        dragging = false;
        rotation = 0;
        if (movable()) {
            dragX = dragGeometry[0];
            dragY = dragGeometry[1];
        }
        notice = "Đã đặt lại";
    }

    private static void refresh() {
        if (waiting) {
            return;
        }
        try {
            send(2);
            waiting = true;
            waitSince = System.currentTimeMillis();
            notice = "Đang đổi hình...";
        } catch (IOException iOException) {
            notice = "Chưa gửi được. Thử lại nhé.";
        }
    }

    private static void confirm() {
        if (waiting) {
            return;
        }
        if (movable() ? !placed : grid() && used != required) {
            notice = movable() ? "Kéo hình vào chỗ đúng rồi xác nhận" : "Cần chọn đủ " + required + " hình";
            return;
        }
        try {
            send(1);
            waiting = true;
            waitSince = System.currentTimeMillis();
            notice = "Đang kiểm tra...";
        } catch (IOException iOException) {
            notice = "Chưa gửi được. Thử lại nhé.";
        }
    }

    private static void turn(int n) {
        if (waiting) {
            return;
        }
        rotation = (rotation + n + 8) % 8;
        notice = "Xoay cho khớp mẫu rồi xác nhận";
    }

    private static String fit(String string, int n) {
        while (string.length() > 0 && LNative52.textWidth(string, 0) > n) {
            string = string.substring(0, string.length() - 1);
        }
        return string;
    }

    /* Ve captcha. Tra ve true neu da ve. */
    public static synchronized boolean paint(Graphics graphics, int n, int n2) {
        if (!showing() || image == null || geometry == null) {
            return false;
        }
        if (waiting && System.currentTimeMillis() - waitSince > REPLY_TIMEOUT_MS) {
            waiting = false;
            notice = "Chưa có phản hồi. Bấm Đổi hình.";
        }
        offsetX = (n - geometry[0]) / 2;
        offsetY = (n2 - geometry[1]) / 2;
        graphics.translate(-graphics.getTranslateX(), -graphics.getTranslateY());
        graphics.setClip(0, 0, n, n2);
        graphics.drawImage(image, offsetX, offsetY, 20);
        int cell = geometry[4];
        int gap = geometry[5];
        int x0 = offsetX + geometry[2];
        int y0 = offsetY + geometry[3];
        boolean lit = (System.currentTimeMillis() - blinkSince) / BLINK_MS % 2L == 0L;
        if (movable()) {
            graphics.drawImage(piece, offsetX + dragX, offsetY + dragY, 20);
            bright(graphics, offsetX + dragX, offsetY + dragY, dragGeometry[2]);
        } else if (type == 6) {
            int px = offsetX + dragGeometry[0];
            int py = offsetY + dragGeometry[1];
            int size = dragGeometry[2];
            graphics.drawRegion(piece, 0, rotation * size, size, size, 0, px, py, 20);
            bright(graphics, px, py, size);
        } else {
            int fx = x0 + focus % 3 * (cell + gap);
            int fy = y0 + focus / 3 * (cell + gap);
            if (type != 2 || (!selected(focus) && lit)) {
                bright(graphics, fx, fy, cell);
            }
        }
        for (int i = 0; i < used; ++i) {
            int idx = selected[i];
            int cx = x0 + idx % 3 * (cell + gap);
            int cy = y0 + idx / 3 * (cell + gap);
            if (type == 2 && !lit) {
                graphics.setColor(13097456);
                graphics.fillRect(cx + 2, cy + 2, Math.max(1, cell - 4), Math.max(1, cell - 4));
            }
            graphics.setColor(2549372);
            graphics.drawRect(cx, cy, cell - 1, cell - 1);
            graphics.drawRect(cx + 1, cy + 1, cell - 3, cell - 3);
            graphics.setColor(1194092);
            int badge = Math.max(8, Math.min(cell / 2, geometry[21] + 2));
            graphics.fillRect(cx + cell - badge, cy, badge, badge);
            LNative52.text(graphics, type == 1 ? Integer.toString(i + 1) : "+",
                    cx + cell - badge / 2, cy, 2, 1);
        }
        String status = type == 6 ? "Trái / Phải để xoay"
                : (movable() ? (placed ? "Đã thả hình" : "Giữ và kéo hình")
                : "Đã chọn: " + used + '/' + required);
        if (geometry[8] == 0) {
            if (waiting) {
                status = "Đang chờ...";
            }
            if (failureCount > 0) {
                status = "Sai " + failureCount + "/3 - "
                        + (type == 6 ? rotation : (movable() ? (placed ? 1 : 0) : used))
                        + '/' + (type == 6 ? 8 : required);
            }
        }
        LNative52.text(graphics, status, offsetX + geometry[6], offsetY + geometry[7], 2, 0);
        if (geometry[8] > 0) {
            LNative52.text(graphics, fit(notice, geometry[0] - 12), n / 2, offsetY + geometry[8], 2, 0);
        }
        return true;
    }

    public static synchronized boolean key(int n) {
        if (!showing()) {
            return false;
        }
        if (lastKey == n) {
            return true;
        }
        lastKey = n;
        if (type == 6 && (n == -3 || n == 52)) {
            turn(-1);
            return true;
        }
        if (type == 6 && (n == -4 || n == 54 || n == -5 || n == 10 || n == 13)) {
            turn(1);
            return true;
        }
        if (movable() && (n == -1 || n == -2 || n == -3 || n == -4)) {
            if (!waiting) {
                moveDrag(dragX + (n == -3 ? -4 : (n == -4 ? 4 : 0)),
                        dragY + (n == -1 ? -4 : (n == -2 ? 4 : 0)));
                placed = true;
            }
            return true;
        }
        if (grid() && n >= 49 && n <= 57) {
            choose(n - 49);
            return true;
        }
        if (n == 48 || n == -6) {
            confirm();
            return true;
        }
        if (n == 42) {
            clear();
            return true;
        }
        if (n == 35) {
            refresh();
            return true;
        }
        if (grid()) {
            if (n == -1) {
                focus((focus + 6) % 9);
                return true;
            }
            if (n == -2) {
                focus((focus + 3) % 9);
                return true;
            }
            if (n == -3) {
                focus((focus + 8) % 9);
                return true;
            }
            if (n == -4) {
                focus((focus + 1) % 9);
                return true;
            }
        }
        if (n == -5 || n == 10 || n == 13) {
            if (movable()) {
                if (!waiting) {
                    placed = true;
                }
                return true;
            }
            if (grid()) {
                choose(focus);
                return true;
            }
        }
        if (n == -7 || n == 27) {
            if (used > 0 || placed || rotation != 0) {
                clear();
            } else {
                try {
                    send(3);
                } catch (IOException iOException) {
                    // dong captcha thi khong can bao loi gui
                }
                close();
            }
            return true;
        }
        return true;
    }

    public static synchronized boolean released(int n) {
        if (!showing()) {
            return false;
        }
        lastKey = -10000;
        return true;
    }

    /* Vung cham nao dang duoi toa do man hinh: 0..8 o luoi, 10..12 nut, 20/21 xoay, -1 khong co. */
    private static int hit(int n, int n2) {
        if (geometry == null) {
            return -1;
        }
        n -= offsetX;
        n2 -= offsetY;
        int cell = geometry[4];
        int step = cell + geometry[5];
        if (grid()) {
            for (int i = 0; i < 9; ++i) {
                int x = geometry[2] + i % 3 * step;
                int y = geometry[3] + i / 3 * step;
                if (n < x || n >= x + cell || n2 < y || n2 >= y + cell) {
                    continue;
                }
                return i;
            }
        }
        if (type == 6 && dragGeometry != null) {
            for (int i = 0; i < 2; ++i) {
                int b = 3 + i * 2;
                if (n < dragGeometry[b] || n >= dragGeometry[b] + cell
                        || n2 < dragGeometry[b + 1] || n2 >= dragGeometry[b + 1] + cell) {
                    continue;
                }
                return 20 + i;
            }
        }
        for (int i = 0; i < 3; ++i) {
            int b = 9 + i * 4;
            if (n >= geometry[b] && n < geometry[b] + geometry[b + 2]
                    && n2 >= geometry[b + 1] && n2 < geometry[b + 1] + geometry[b + 3]) {
                return 10 + i;
            }
        }
        return -1;
    }

    private static void bright(Graphics graphics, int n, int n2, int n3) {
        graphics.setColor(0xFF2020);
        graphics.drawRect(n - 3, n2 - 3, n3 + 5, n3 + 5);
        graphics.drawRect(n - 2, n2 - 2, n3 + 3, n3 + 3);
        graphics.setColor(0xFF7373);
        graphics.drawRect(n - 1, n2 - 1, n3 + 1, n3 + 1);
    }

    private static void moveDrag(int n, int n2) {
        dragX = Math.max(dragGeometry[3], Math.min(dragGeometry[5], n));
        dragY = Math.max(dragGeometry[4], Math.min(dragGeometry[6], n2));
    }

    public static synchronized boolean pressed(int n, int n2) {
        if (!showing()) {
            return false;
        }
        down = hit(n, n2);
        rotationTouch = false;
        rotationMoved = false;
        if (movable() && !waiting
                && n >= offsetX + dragX && n < offsetX + dragX + dragGeometry[2]
                && n2 >= offsetY + dragY && n2 < offsetY + dragY + dragGeometry[2]) {
            dragging = true;
            grabX = n - offsetX - dragX;
            grabY = n2 - offsetY - dragY;
            down = -1;
        } else if (type == 6 && !waiting && dragGeometry != null
                && n >= offsetX + dragGeometry[0] && n < offsetX + dragGeometry[0] + dragGeometry[2]
                && n2 >= offsetY + dragGeometry[1] && n2 < offsetY + dragGeometry[1] + dragGeometry[2]) {
            rotationTouch = true;
            rotationX = n;
            down = -1;
        } else if (grid() && down >= 0 && down <= 8) {
            focus(down);
        }
        return true;
    }

    public static synchronized boolean dragged(int n, int n2) {
        if (!showing()) {
            return false;
        }
        if (dragging && !waiting) {
            moveDrag(n - offsetX - grabX, n2 - offsetY - grabY);
            return true;
        }
        if (rotationTouch && !waiting) {
            if (Math.abs(n - rotationX) >= 10) {
                turn(n > rotationX ? 1 : -1);
                rotationX = n;
                rotationMoved = true;
            }
            return true;
        }
        if (hit(n, n2) != down) {
            down = -1;
        }
        return true;
    }

    public static synchronized boolean lifted(int n, int n2) {
        if (!showing()) {
            return false;
        }
        if (dragging) {
            if (!waiting) {
                moveDrag(n - offsetX - grabX, n2 - offsetY - grabY);
                placed = true;
                notice = "Đã thả hình. Bấm Xác nhận.";
            }
            dragging = false;
            down = -1;
            return true;
        }
        if (rotationTouch) {
            if (!rotationMoved) {
                turn(1);
            }
            rotationTouch = false;
            down = -1;
            return true;
        }
        int region = hit(n, n2);
        if (region == down) {
            if (region >= 0 && region <= 8 && grid()) {
                choose(region);
            } else if (region == 10) {
                clear();
            } else if (region == 11) {
                confirm();
            } else if (region == 12) {
                refresh();
            } else if (region == 20) {
                turn(-1);
            } else if (region == 21) {
                turn(1);
            }
        }
        down = -1;
        return true;
    }
}
