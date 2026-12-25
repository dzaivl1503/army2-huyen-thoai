package javax.microedition.io;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Connector cho ban Web (TeaVM): chuyen socket:// sang WebSocket qua SocketConnection.
 */
public class Connector {
    public static final int READ = 1;
    public static final int WRITE = 2;
    public static final int READ_WRITE = 3;

    public static Connection open(String name) throws IOException {
        return open(name, READ_WRITE, false);
    }

    public static Connection open(String name, int mode) throws IOException {
        return open(name, mode, false);
    }

    public static Connection open(String name, int mode, boolean timeouts) throws IOException {
        if (name == null) {
            throw new IllegalArgumentException("Connection URL cannot be null");
        }
        if (name.startsWith("socket://")) {
            String target = name.substring("socket://".length());
            int colon = target.indexOf(':');
            if (colon <= 0) {
                throw new IllegalArgumentException("Invalid socket URL: " + name);
            }
            String host = target.substring(0, colon);
            int port = Integer.parseInt(target.substring(colon + 1));
            return new SocketConnection(host, port);
        } else if (name.startsWith("http://") || name.startsWith("https://")) {
            return new HttpConnection(name);
        } else if (name.startsWith("sms://")) {
            return new javax.wireless.messaging.MessageConnection() {
                @Override public void close() {}
                @Override public javax.wireless.messaging.Message newMessage(String type) { return null; }
                @Override public javax.wireless.messaging.Message newMessage(String type, String addr) { return null; }
                @Override public void send(javax.wireless.messaging.Message msg) {}
                @Override public javax.wireless.messaging.Message receive() { return null; }
            };
        }
        throw new ConnectionNotFoundException("Protocol not supported: " + name);
    }

    public static InputStream openInputStream(String name) throws IOException {
        Connection c = open(name, READ);
        if (c instanceof InputConnection) {
            return ((InputConnection) c).openInputStream();
        }
        throw new IOException("Cannot open input stream for: " + name);
    }

    public static DataInputStream openDataInputStream(String name) throws IOException {
        return new DataInputStream(openInputStream(name));
    }

    public static OutputStream openOutputStream(String name) throws IOException {
        Connection c = open(name, WRITE);
        if (c instanceof OutputConnection) {
            return ((OutputConnection) c).openOutputStream();
        }
        throw new IOException("Cannot open output stream for: " + name);
    }

    public static DataOutputStream openDataOutputStream(String name) throws IOException {
        return new DataOutputStream(openOutputStream(name));
    }
}
