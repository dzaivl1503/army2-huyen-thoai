package javax.microedition.io;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * HttpConnection nhe cho Web (TeaVM) — tranh CORS khi client doc danh sach server.
 */
public class HttpConnection implements ContentConnection {
    public static final String GET = "GET";
    public static final String POST = "POST";
    public static final String HEAD = "HEAD";
    public static final int HTTP_OK = 200;
    public static final int HTTP_CREATED = 201;
    public static final int HTTP_ACCEPTED = 202;
    public static final int HTTP_NO_CONTENT = 204;
    public static final int HTTP_MOVED_PERM = 301;
    public static final int HTTP_MOVED_TEMP = 302;
    public static final int HTTP_NOT_MODIFIED = 304;
    public static final int HTTP_BAD_REQUEST = 400;
    public static final int HTTP_UNAUTHORIZED = 401;
    public static final int HTTP_FORBIDDEN = 403;
    public static final int HTTP_NOT_FOUND = 404;
    public static final int HTTP_INTERNAL_ERROR = 500;

    private final String url;
    private final byte[] body;

    public HttpConnection(String url) {
        this.url = url;
        String fallback = "Army2:127.0.0.1:19129";
        this.body = fallback.getBytes(StandardCharsets.UTF_8);
    }

    public String getURL() { return url; }
    public void setRequestMethod(String method) {}
    public void setRequestProperty(String key, String value) {}
    public int getResponseCode() { return HTTP_OK; }
    public String getResponseMessage() { return "OK"; }
    public String getHeaderField(String name) { return null; }
    @Override public String getType() { return "text/plain"; }
    @Override public String getEncoding() { return "UTF-8"; }
    @Override public long getLength() { return body.length; }
    @Override public InputStream openInputStream() { return new ByteArrayInputStream(body); }
    @Override public DataInputStream openDataInputStream() { return new DataInputStream(openInputStream()); }
    @Override public OutputStream openOutputStream() { return new ByteArrayOutputStream(); }
    @Override public DataOutputStream openDataOutputStream() { return new DataOutputStream(openOutputStream()); }
    @Override public void close() throws IOException {}
}
