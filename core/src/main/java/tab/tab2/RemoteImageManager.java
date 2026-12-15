package tab.tab2;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.util.Hashtable;
import java.util.Vector;
import javax.microedition.lcdui.Image;

/**
 * Quan ly tai toan bo tai nguyen (anh PNG, pack nhi phan, font, am thanh) da ma hoa tu Server (CMD -80)
 * va cache ma hoa cuc bo qua RecordStore.
 *
 * - Khi mo app: bootstrapStartup() tu dong ket noi Server, xin "__manifest__", chi tai nhung file
 *   chua co hoac khac version voi cache ma hoa RMS, giai ma truc tiep tren RAM.
 * - Khong bao gio ghi file PNG / tai nguyen da giai ma ra o dia.
 * - Cache cuc bo luu duoi ten hash "ri_<hex8>" (khong duoi .png) chua [magic(4)][version(4)][encryptedBytes].
 * - Trong luc chua tai xong (neu goi dong sau khi khoi dong): tra ve placeholder 1x1 trong suot.
 */
public final class RemoteImageManager {

    public static final int CMD_REQUEST_IMAGE = -80;
    public static final String MANIFEST_ID = "__manifest__";

    private static final int MAX_BYTES = 512 * 1024;
    private static final int CACHE_MAGIC = 0x41524931; // "ARI1"
    private static final long LOAD_TIMEOUT_MS = 12000L;
    private static final long RETRY_FAIL_MS = 15000L;
    private static final long RETRY_OFFLINE_MS = 2000L;
    private static final long CONNECT_TIMEOUT_MS = 6000L;
    private static final long MANIFEST_TIMEOUT_MS = 6000L;
    private static final long BATCH_TIMEOUT_MS = 25000L;
    private static final int PIPELINE_WINDOW = 10;

    // Shared stream cipher constants (must match Server ProtectedImageManager)
    private static final int MASTER_K0 = 0x6A3F9B2D;
    private static final int MASTER_K1 = 0xC5E14783;
    private static final int MASTER_K2 = 0x9E3779B9;

    private static final Object LOCK = new Object();
    private static final Hashtable ENTRIES = new Hashtable();
    private static final Vector WORK_QUEUE = new Vector();
    private static Thread workerThread = null;
    private static volatile Image placeholderImage = null;
    private static volatile boolean bootstrapped = false;

    private RemoteImageManager() {
    }

    private static final class Entry {
        final String imageId;
        volatile byte[] rawBytes;
        volatile Image image;
        volatile int version;
        volatile boolean localLoaded;
        volatile boolean requesting;
        volatile boolean synced;
        volatile long requestStartMs;
        volatile long nextRetryMs;

        Entry(String imageId) {
            this.imageId = imageId;
        }
    }

    private static final class BootstrapNetCallback implements INetworkCallback {
        volatile boolean failed = false;

        public void a(Message msg) {
            if (msg == null) {
                return;
            }
            if (msg.a == (byte) CMD_REQUEST_IMAGE) {
                try {
                    DataInputStream dis = msg.java_io_DataInputStream_a();
                    String rImgId = dis.readUTF();
                    byte rStatus = dis.readByte();
                    int rVer = dis.readInt();
                    byte[] rData = null;
                    int rLen = 0;
                    if (rStatus == 2) {
                        rLen = dis.readInt();
                        if (rLen > 0 && rLen <= MAX_BYTES) {
                            rData = new byte[rLen];
                            dis.readFully(rData);
                        } else {
                            rLen = 0;
                        }
                    }
                    onImageReceived(rImgId, rStatus, rVer, rData, rLen);
                } catch (Throwable ignored) {
                }
            }
        }

        public void a() {
            failed = true;
            synchronized (LOCK) {
                LOCK.notifyAll();
            }
        }

        public void b() {
            failed = true;
            synchronized (LOCK) {
                LOCK.notifyAll();
            }
        }

        public void c() {
            synchronized (LOCK) {
                LOCK.notifyAll();
            }
        }
    }

    /**
     * Goi ngay khi mo app (trong TerrainMidlet truoc khi tao GameCanvas).
     * Tu dong ket noi Server -> tai "__manifest__" -> dong bo toan bo tai nguyen vao RAM + cache ma hoa RMS.
     */
    public static void bootstrapStartup(String host, int port) {
        if (bootstrapped) {
            return;
        }
        bootstrapped = true;

        // 1. Doc manifest cuc bo tu RMS (neu da tung tai truoc do)
        Entry manifestEntry = getOrCreateEntry(MANIFEST_ID);
        loadFromEncryptedCache(manifestEntry);
        manifestEntry.localLoaded = true;
        int cachedManifestVer = manifestEntry.version;

        MessageHandler mh = MessageHandler.game_MessageHandler_a();
        INetworkCallback prevCb = mh.var_game_INetworkCallback_a;
        BootstrapNetCallback bootCb = new BootstrapNetCallback();

        boolean connected = false;
        try {
            mh.var_game_INetworkCallback_a = bootCb;
            mh.a(host, port);

            long deadline = System.currentTimeMillis() + CONNECT_TIMEOUT_MS;
            while (!bootCb.failed && !(mh.var_boolean_a && mh.c) && System.currentTimeMillis() < deadline) {
                synchronized (LOCK) {
                    try {
                        LOCK.wait(60L);
                    } catch (InterruptedException ignored) {
                    }
                }
            }
            connected = !bootCb.failed && mh.var_boolean_a && mh.c;

            if (connected) {
                // 2. Xin manifest tu Server kem version dang co trong RMS
                synchronized (LOCK) {
                    manifestEntry.synced = false;
                    manifestEntry.requesting = true;
                    manifestEntry.requestStartMs = System.currentTimeMillis();
                }
                ConnectionWatchdog.game_ConnectionWatchdog_a().requestProtectedImage(MANIFEST_ID, cachedManifestVer);

                long mDeadline = System.currentTimeMillis() + MANIFEST_TIMEOUT_MS;
                while (!bootCb.failed && manifestEntry.requesting && System.currentTimeMillis() < mDeadline) {
                    synchronized (LOCK) {
                        try {
                            LOCK.wait(50L);
                        } catch (InterruptedException ignored) {
                        }
                    }
                }
            }

            // 3. Phan tich manifest (tu Server hoac tu RMS neu offline)
            byte[] manifestBytes = manifestEntry.rawBytes;
            if (manifestBytes != null && manifestBytes.length >= 4) {
                Vector ids = new Vector();
                Vector vers = new Vector();
                parseManifest(manifestBytes, ids, vers);

                Vector toDownload = new Vector();
                for (int i = 0; i < ids.size(); i++) {
                    String path = (String) ids.elementAt(i);
                    int serverVer = ((Integer) vers.elementAt(i)).intValue();
                    Entry e = getOrCreateEntry(path);
                    if (!e.localLoaded) {
                        loadFromEncryptedCache(e);
                        e.localLoaded = true;
                    }
                    if (e.rawBytes != null && e.version == serverVer) {
                        e.synced = true;
                    } else if (connected) {
                        toDownload.addElement(e);
                    }
                }

                // 4. Tai song song (pipelining) tat ca file thieu hoac co version moi
                if (connected && toDownload.size() > 0) {
                    downloadBatch(toDownload, bootCb);
                }
            }
        } catch (Throwable ignored) {
        } finally {
            // Dong ket noi tam va khoi phuc callback goc de luong dang nhap hoat dong binh thuong
            try {
                mh.void_a();
            } catch (Throwable ignored) {
            }
            mh.var_game_INetworkCallback_a = prevCb;
        }
    }

    private static void parseManifest(byte[] manifestBytes, Vector outIds, Vector outVers) {
        try {
            DataInputStream dis = new DataInputStream(new ByteArrayInputStream(manifestBytes));
            int count = dis.readInt();
            if (count < 0 || count > 4096) {
                return;
            }
            for (int i = 0; i < count; i++) {
                String path = dis.readUTF();
                int ver = dis.readInt();
                String norm = normalizeId(path);
                if (norm != null) {
                    outIds.addElement(norm);
                    outVers.addElement(new Integer(ver));
                }
            }
            dis.close();
        } catch (Throwable ignored) {
        }
    }

    private static void downloadBatch(Vector toDownload, BootstrapNetCallback bootCb) {
        int total = toDownload.size();
        int nextSend = 0;
        long deadline = System.currentTimeMillis() + BATCH_TIMEOUT_MS;

        while (!bootCb.failed && System.currentTimeMillis() < deadline) {
            int inFlight = 0;
            int done = 0;
            for (int i = 0; i < total; i++) {
                Entry e = (Entry) toDownload.elementAt(i);
                if (e.synced) {
                    done++;
                } else if (e.requesting) {
                    inFlight++;
                }
            }
            if (done >= total) {
                return;
            }
            while (nextSend < total && inFlight < PIPELINE_WINDOW) {
                Entry e = (Entry) toDownload.elementAt(nextSend++);
                synchronized (LOCK) {
                    e.requesting = true;
                    e.requestStartMs = System.currentTimeMillis();
                }
                ConnectionWatchdog.game_ConnectionWatchdog_a().requestProtectedImage(e.imageId, e.version);
                inFlight++;
            }
            if (nextSend >= total && inFlight == 0) {
                return;
            }
            synchronized (LOCK) {
                try {
                    LOCK.wait(40L);
                } catch (InterruptedException ignored) {
                }
            }
        }
    }

    public static Image getPlaceholder() {
        Image p = placeholderImage;
        if (p == null) {
            try {
                p = Image.createRGBImage(new int[]{0x00000000}, 1, 1, true);
            } catch (Throwable t) {
                try {
                    p = Image.createImage(1, 1);
                } catch (Throwable ignored) {
                }
            }
            placeholderImage = p;
        }
        return p;
    }

    public static String normalizeId(String rawId) {
        if (rawId == null) {
            return null;
        }
        String id = rawId.trim().replace('\\', '/');
        while (id.startsWith("/")) {
            id = id.substring(1);
        }
        if (id.length() == 0 || id.length() > 160) {
            return null;
        }
        return id;
    }

    private static Entry getOrCreateEntry(String id) {
        synchronized (LOCK) {
            Entry e = (Entry) ENTRIES.get(id);
            if (e == null) {
                e = new Entry(id);
                ENTRIES.put(id, e);
            }
            return e;
        }
    }

    /**
     * Mo InputStream tu du lieu da giai ma tren RAM (dung cho font/font, gui/gui, effect/effect, item/item, map/bg, wav, mid).
     * Tra ve null neu khong co (DataUtils se fallback sang resource local cho agent.txt / provider.txt).
     */
    public static InputStream openStream(String rawId) {
        String id = normalizeId(rawId);
        if (id == null || "agent.txt".equals(id) || "provider.txt".equals(id) || "icon.png".equals(id)) {
            return null;
        }
        Entry entry = getOrCreateEntry(id);
        byte[] data = entry.rawBytes;
        if (data == null && !entry.localLoaded) {
            loadFromEncryptedCache(entry);
            synchronized (LOCK) {
                entry.localLoaded = true;
            }
            data = entry.rawBytes;
        }
        if (data != null && data.length > 0) {
            return new ByteArrayInputStream(data);
        }
        return null;
    }

    /**
     * Lay anh theo ID/duong dan (vd: "map/corner.png" hoac "/arrow.png").
     * - Neu da duoc tai trong bootstrapStartup() hoac RMS cache: giai ma & tao Image ngay lap tuc.
     * - Neu chua co: kich hoat worker thread tai bat dong bo tu Server va tra ve placeholder 1x1.
     */
    public static Image getImage(String rawId) {
        String id = normalizeId(rawId);
        if (id == null) {
            return getPlaceholder();
        }
        long now = System.currentTimeMillis();
        Entry entry = getOrCreateEntry(id);

        // Neu da co Image tren RAM -> tra ve ngay
        Image existingImg = entry.image;
        if (existingImg != null) {
            if (!entry.synced && !entry.requesting && now >= entry.nextRetryMs && isSessionReady()) {
                synchronized (LOCK) {
                    if (!entry.synced && !entry.requesting) {
                        entry.requesting = true;
                        entry.requestStartMs = now;
                        enqueueWork(entry);
                    }
                }
            }
            return existingImg;
        }

        // Neu da co rawBytes (tu bootstrapStartup hoac RMS) -> tao Image ngay tren RAM
        byte[] raw = entry.rawBytes;
        if (raw != null && raw.length > 0) {
            Image created = decodeImageFromBytes(raw);
            if (created != null) {
                synchronized (LOCK) {
                    entry.image = created;
                }
                return created;
            }
        }

        // Chua co tren RAM -> kich hoat worker thread doc RMS + xin Server bat dong bo
        boolean shouldEnqueue = false;
        synchronized (LOCK) {
            if (entry.requesting && (now - entry.requestStartMs) >= LOAD_TIMEOUT_MS) {
                entry.requesting = false;
                entry.nextRetryMs = now + RETRY_OFFLINE_MS;
            }
            if (!entry.localLoaded && !entry.requesting) {
                entry.requesting = true;
                entry.requestStartMs = now;
                shouldEnqueue = true;
            } else if (!entry.synced && !entry.requesting && now >= entry.nextRetryMs && isSessionReady()) {
                entry.requesting = true;
                entry.requestStartMs = now;
                shouldEnqueue = true;
            }
        }
        if (shouldEnqueue) {
            enqueueWork(entry);
        }
        Image img = entry.image;
        return img != null ? img : getPlaceholder();
    }

    public static boolean isReady(String rawId) {
        String id = normalizeId(rawId);
        if (id == null) {
            return false;
        }
        synchronized (LOCK) {
            Entry e = (Entry) ENTRIES.get(id);
            return e != null && (e.image != null || e.rawBytes != null);
        }
    }

    /**
     * Goi tu GameHelper01 hoac BootstrapNetCallback khi nhan phan hoi CMD -80 tu Server.
     * status: 0 = not found, 1 = up-to-date, 2 = encrypted payload.
     */
    public static void onImageReceived(String rawId, byte status, int serverVersion, byte[] encData, int encLen) {
        String id = normalizeId(rawId);
        if (id == null) {
            return;
        }

        Entry entry = getOrCreateEntry(id);

        if (status == 1) {
            synchronized (LOCK) {
                entry.synced = true;
                entry.requesting = false;
                if (serverVersion != 0) {
                    entry.version = serverVersion;
                }
                LOCK.notifyAll();
            }
            return;
        }

        if (status != 2 || encData == null || encLen <= 0 || encLen > MAX_BYTES) {
            synchronized (LOCK) {
                entry.requesting = false;
                entry.nextRetryMs = System.currentTimeMillis() + RETRY_FAIL_MS;
                LOCK.notifyAll();
            }
            return;
        }

        byte[] plain = null;
        try {
            plain = decrypt(encData, 0, encLen, id, serverVersion);
        } catch (Throwable ignored) {
            plain = null;
        }

        if (plain == null || plain.length == 0) {
            synchronized (LOCK) {
                entry.requesting = false;
                entry.nextRetryMs = System.currentTimeMillis() + RETRY_FAIL_MS;
                LOCK.notifyAll();
            }
            return;
        }

        Image decodedImg = null;
        if (isPngPath(id)) {
            decodedImg = decodeImageFromBytes(plain);
        }

        synchronized (LOCK) {
            entry.rawBytes = plain;
            if (decodedImg != null) {
                entry.image = decodedImg;
            }
            entry.version = serverVersion;
            entry.localLoaded = true;
            entry.synced = true;
            entry.requesting = false;
            LOCK.notifyAll();
        }

        // Luu ban DA MA HOA (kem version, ten hash, KHONG duoi .png) vao RecordStore
        saveEncryptedCache(id, serverVersion, encData, encLen);
    }

    public static void resetSyncState() {
        synchronized (LOCK) {
            java.util.Enumeration en = ENTRIES.elements();
            while (en.hasMoreElements()) {
                Entry e = (Entry) en.nextElement();
                e.synced = false;
                e.requesting = false;
                e.nextRetryMs = 0L;
            }
        }
    }

    private static boolean isPngPath(String id) {
        return id.endsWith(".png") || id.endsWith(".PNG");
    }

    private static Image decodeImageFromBytes(byte[] plain) {
        try {
            return Image.createImage(plain, 0, plain.length);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean isSessionReady() {
        try {
            MessageHandler mh = MessageHandler.game_MessageHandler_a();
            return mh != null && mh.var_boolean_a && mh.c;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void enqueueWork(Entry entry) {
        synchronized (WORK_QUEUE) {
            if (!WORK_QUEUE.contains(entry)) {
                WORK_QUEUE.addElement(entry);
            }
            if (workerThread == null || !workerThread.isAlive()) {
                workerThread = new Thread(new WorkerRunnable());
                workerThread.start();
            }
            WORK_QUEUE.notifyAll();
        }
    }

    private static final class WorkerRunnable implements Runnable {
        public void run() {
            while (true) {
                Entry entry = null;
                synchronized (WORK_QUEUE) {
                    if (WORK_QUEUE.size() == 0) {
                        try {
                            WORK_QUEUE.wait(5000L);
                        } catch (InterruptedException ignored) {
                        }
                        if (WORK_QUEUE.size() == 0) {
                            workerThread = null;
                            return;
                        }
                    }
                    entry = (Entry) WORK_QUEUE.elementAt(0);
                    WORK_QUEUE.removeElementAt(0);
                }
                if (entry != null) {
                    processEntryAsync(entry);
                }
            }
        }
    }

    private static void processEntryAsync(Entry entry) {
        if (!entry.localLoaded) {
            loadFromEncryptedCache(entry);
            synchronized (LOCK) {
                entry.localLoaded = true;
            }
        }

        if (!entry.synced) {
            if (isSessionReady()) {
                try {
                    ConnectionWatchdog.game_ConnectionWatchdog_a().requestProtectedImage(entry.imageId, entry.version);
                } catch (Throwable ignored) {
                    synchronized (LOCK) {
                        entry.requesting = false;
                        entry.nextRetryMs = System.currentTimeMillis() + RETRY_OFFLINE_MS;
                    }
                }
            } else {
                synchronized (LOCK) {
                    entry.requesting = false;
                    entry.nextRetryMs = System.currentTimeMillis() + RETRY_OFFLINE_MS;
                }
            }
        } else {
            synchronized (LOCK) {
                entry.requesting = false;
            }
        }
    }

    private static void loadFromEncryptedCache(Entry entry) {
        try {
            String storeName = buildStoreName(entry.imageId);
            byte[] raw = DataUtils.byte_arr_a(storeName);
            if (raw == null || raw.length <= 8 || raw.length > MAX_BYTES + 8) {
                return;
            }
            int magic = readIntBE(raw, 0);
            if (magic != CACHE_MAGIC) {
                return;
            }
            int ver = readIntBE(raw, 4);
            int encLen = raw.length - 8;
            byte[] plain = decrypt(raw, 8, encLen, entry.imageId, ver);
            Image img = isPngPath(entry.imageId) ? decodeImageFromBytes(plain) : null;
            synchronized (LOCK) {
                entry.rawBytes = plain;
                if (img != null) {
                    entry.image = img;
                }
                entry.version = ver;
            }
        } catch (Throwable ignored) {
        }
    }

    private static void saveEncryptedCache(String imageId, int version, byte[] encData, int encLen) {
        try {
            byte[] packed = new byte[8 + encLen];
            writeIntBE(packed, 0, CACHE_MAGIC);
            writeIntBE(packed, 4, version);
            System.arraycopy(encData, 0, packed, 8, encLen);
            DataUtils.a(packed, buildStoreName(imageId));
        } catch (Throwable ignored) {
        }
    }

    /**
     * Tao ten RecordStore dang hash "ri_<8 hex>" (khong duoi .png, <= 11 ky tu an toan CLDC/MIDP).
     */
    public static String buildStoreName(String imageId) {
        int h = 0x811C9DC5;
        for (int i = 0; i < imageId.length(); i++) {
            h ^= (imageId.charAt(i) & 0xFF);
            h *= 0x01000193;
        }
        StringBuffer sb = new StringBuffer(11);
        sb.append("ri_");
        for (int shift = 28; shift >= 0; shift -= 4) {
            int nib = (h >>> shift) & 0xF;
            sb.append((char) (nib < 10 ? ('0' + nib) : ('a' + (nib - 10))));
        }
        return sb.toString();
    }

    /**
     * Giai ma mang byte truc tiep tren RAM (khop 100% voi ProtectedImageManager.encrypt ben Server).
     */
    public static byte[] decrypt(byte[] enc, int offset, int length, String imageId, int version) {
        byte[] out = new byte[length];

        int h = MASTER_K0 ^ version;
        for (int i = 0; i < imageId.length(); i++) {
            h = (h * 0x01000193) ^ (imageId.charAt(i) & 0xFFFF);
            h ^= (h >>> 13);
        }
        int state = (h ^ MASTER_K1) + (version * MASTER_K2);
        int saltA = ((h * 0x45D9F3B) ^ MASTER_K2) | 1;
        int saltB = (version * 0x27D4EB2D) ^ MASTER_K1;
        int rot = ((h >>> 24) % 7) + 1;
        int invRot = 8 - rot;

        for (int i = 0; i < length; i++) {
            state ^= (state << 13);
            state ^= (state >>> 17);
            state ^= (state << 5);
            int c = enc[offset + i] & 0xFF;
            int r = (c - ((state >>> 8) & 0xFF)) & 0xFF;
            int x = ((r >>> rot) | (r << invRot)) & 0xFF;
            int mask = (state + i * saltA + saltB) & 0xFF;
            int p = (x ^ mask) & 0xFF;
            out[i] = (byte) p;
            state = (state * 0x45D9F3B) ^ (c << 16) ^ (p << 8) ^ MASTER_K2;
        }
        return out;
    }

    private static int readIntBE(byte[] b, int off) {
        return ((b[off] & 0xFF) << 24)
                | ((b[off + 1] & 0xFF) << 16)
                | ((b[off + 2] & 0xFF) << 8)
                | (b[off + 3] & 0xFF);
    }

    private static void writeIntBE(byte[] b, int off, int v) {
        b[off] = (byte) (v >>> 24);
        b[off + 1] = (byte) (v >>> 16);
        b[off + 2] = (byte) (v >>> 8);
        b[off + 3] = (byte) v;
    }
}
