package javax.microedition.io;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Int8Array;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayDeque;

/**
 * WebSocket-backed SocketConnection cho ban Web (TeaVM).
 * Chuyen doi 1:1 khung Binary WebSocket <-> InputStream/OutputStream cho MessageHandler.
 */
public class SocketConnection implements StreamConnection {
    public static final byte DELAY = 0;
    public static final byte LINGER = 1;
    public static final byte KEEPALIVE = 2;
    public static final byte RCVBUF = 3;
    public static final byte SNDBUF = 4;

    @JSFunctor
    public interface OpenCb extends JSObject {
        void call();
    }

    @JSFunctor
    public interface DataCb extends JSObject {
        void call(Int8Array bytes);
    }

    @JSFunctor
    public interface CloseCb extends JSObject {
        void call(String reason);
    }

    private final String host;
    private final int port;
    private JSObject ws;
    private volatile boolean opened = false;
    private volatile boolean closed = false;
    private volatile String closeError = null;

    private final ArrayDeque<byte[]> rxQueue = new ArrayDeque<>();
    private byte[] currentChunk = null;
    private int currentPos = 0;

    private final InputStream inStream;
    private final OutputStream outStream;

    public SocketConnection(String host, int port) throws IOException {
        this.host = host;
        this.port = port;
        int wsPort = port + 1;
        String wsUrl = resolveWsUrl(host, wsPort);
        logConsole("[WebSocket] Dang ket noi toi " + wsUrl + " ...");

        this.ws = createWebSocket(wsUrl,
                () -> {
                    opened = true;
                    logConsole("[WebSocket] Da ket noi thanh cong: " + wsUrl);
                },
                (Int8Array arr) -> {
                    int len = arr.getLength();
                    if (len <= 0) return;
                    byte[] copy = new byte[len];
                    for (int i = 0; i < len; i++) {
                        copy[i] = arr.get(i);
                    }
                    synchronized (rxQueue) {
                        rxQueue.addLast(copy);
                    }
                },
                (String reason) -> {
                    closed = true;
                    if (closeError == null) {
                        closeError = reason;
                    }
                    logConsole("[WebSocket] Dong ket noi: " + reason);
                });

        // Cho WebSocket onopen (toi da 10 giay), nhuong CPU cho JS event loop moi 10ms
        long deadline = System.currentTimeMillis() + 10000L;
        while (!opened && !closed && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(10L);
            } catch (InterruptedException ignored) {
                break;
            }
        }
        if (!opened) {
            closeQuietly();
            throw new IOException("Khong ket noi duoc WebSocket toi " + wsUrl
                    + (closeError != null ? " (" + closeError + ")" : " (timeout)"));
        }

        this.inStream = new WsInputStream();
        this.outStream = new WsOutputStream();
    }

    @JSBody(params = {"host", "wsPort"}, script =
            "if (window.ARMY2_CONFIG && window.ARMY2_CONFIG.websocketUrl && window.ARMY2_CONFIG.websocketUrl.length > 0) {"
            + "  return window.ARMY2_CONFIG.websocketUrl;"
            + "}"
            + "if (window.ARMY_WS_URL && window.ARMY_WS_URL.length > 0) return window.ARMY_WS_URL;"
            + "var sp = new URLSearchParams(window.location.search);"
            + "var q = sp.get('ws');"
            + "if (q && q.length > 0) return q;"
            + "var locHost = window.location.hostname;"
            + "if (locHost === '127.0.0.1' || locHost === 'localhost') {"
            + "  return 'ws://' + locHost + ':' + wsPort;"
            + "}"
            + "if (window.location.protocol === 'https:') {"
            + "  return 'wss://' + window.location.host + '/army2-socket';"
            + "}"
            + "return 'ws://' + host + ':' + wsPort;")
    private static native String resolveWsUrl(String host, int wsPort);

    @JSBody(params = {"url", "onOpen", "onData", "onClose"}, script =
            "try {"
            + "  var s = new WebSocket(url);"
            + "  s.binaryType = 'arraybuffer';"
            + "  s.onopen = function() { onOpen(); };"
            + "  s.onmessage = function(ev) {"
            + "    if (ev.data instanceof ArrayBuffer) {"
            + "      onData(new Int8Array(ev.data));"
            + "    }"
            + "  };"
            + "  s.onerror = function() { onClose('ws_error'); };"
            + "  s.onclose = function(ev) { onClose('code_' + (ev ? ev.code : 0)); };"
            + "  return s;"
            + "} catch (e) {"
            + "  onClose('js_err_' + e);"
            + "  return null;"
            + "}")
    private static native JSObject createWebSocket(String url, OpenCb onOpen, DataCb onData, CloseCb onClose);

    @JSBody(params = {"ws", "arr"}, script =
            "if (ws && ws.readyState === 1) { ws.send(arr); }")
    private static native void sendBytes(JSObject ws, Int8Array arr);

    @JSBody(params = {"ws"}, script =
            "try { if (ws && (ws.readyState === 0 || ws.readyState === 1)) ws.close(); } catch(e) {}")
    private static native void closeJsWs(JSObject ws);

    @JSBody(params = {"msg"}, script = "console.log(msg);")
    private static native void logConsole(String msg);

    public String getAddress() { return host; }
    public String getLocalAddress() { return "127.0.0.1"; }
    public int getPort() { return port; }
    public int getLocalPort() { return 0; }
    public void setSocketOption(byte option, int value) {}
    public int getSocketOption(byte option) { return 0; }

    @Override
    public InputStream openInputStream() {
        return inStream;
    }

    @Override
    public DataInputStream openDataInputStream() {
        return new DataInputStream(inStream);
    }

    @Override
    public OutputStream openOutputStream() {
        return outStream;
    }

    @Override
    public DataOutputStream openDataOutputStream() {
        return new DataOutputStream(outStream);
    }

    private void closeQuietly() {
        closed = true;
        if (ws != null) {
            closeJsWs(ws);
            ws = null;
        }
    }

    @Override
    public void close() {
        closeQuietly();
    }

    private final class WsInputStream extends InputStream {
        private boolean ensureChunk() throws IOException {
            while (currentChunk == null || currentPos >= currentChunk.length) {
                synchronized (rxQueue) {
                    currentChunk = rxQueue.pollFirst();
                    currentPos = 0;
                }
                if (currentChunk != null && currentChunk.length > 0) {
                    return true;
                }
                if (closed) {
                    return false;
                }
                try {
                    Thread.sleep(2L);
                } catch (InterruptedException e) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public int read() throws IOException {
            if (!ensureChunk()) return -1;
            return currentChunk[currentPos++] & 0xFF;
        }

        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            if (len <= 0) return 0;
            if (!ensureChunk()) return -1;
            int avail = currentChunk.length - currentPos;
            int n = Math.min(len, avail);
            System.arraycopy(currentChunk, currentPos, b, off, n);
            currentPos += n;
            return n;
        }

        @Override
        public int available() {
            int sum = (currentChunk != null ? currentChunk.length - currentPos : 0);
            synchronized (rxQueue) {
                for (byte[] c : rxQueue) sum += c.length;
            }
            return sum;
        }

        @Override
        public void close() {
            closeQuietly();
        }
    }

    private final class WsOutputStream extends OutputStream {
        @Override
        public void write(int b) throws IOException {
            write(new byte[]{(byte) b}, 0, 1);
        }

        @Override
        public void write(byte[] b, int off, int len) throws IOException {
            if (closed || ws == null) throw new IOException("WebSocket closed");
            if (len <= 0) return;
            Int8Array arr = Int8Array.create(len);
            for (int i = 0; i < len; i++) {
                arr.set(i, b[off + i]);
            }
            sendBytes(ws, arr);
        }

        @Override
        public void flush() {}

        @Override
        public void close() {
            closeQuietly();
        }
    }
}
