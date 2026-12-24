package tab.tab1;

/**
 * May trang thai ket noi + ma loi ro rang (Phan F) va ngu canh handshake cua phien hien tai.
 */
public final class ArmyConnectionState {

    public static final int DISCONNECTED = 0;
    public static final int CONNECTING_TRANSPORT = 1;
    public static final int UPGRADING_WEBSOCKET = 2;
    public static final int WAITING_HANDSHAKE = 3;
    public static final int READY_TO_LOGIN = 4;
    public static final int LOGGING_IN = 5;
    public static final int CONNECTED = 6;
    public static final int FAILED = 7;

    public static final int ERR_NONE = 0;
    public static final int ERR_CONNECT_HOST = 1;
    public static final int ERR_WS_UPGRADE = 2;
    public static final int ERR_HANDSHAKE_TIMEOUT = 3;
    public static final int ERR_EMPTY_NONCE = 4;
    public static final int ERR_HANDSHAKE_INVALID = 5;
    public static final int ERR_ARCHIVE_ERROR = 6;
    public static final int ERR_SIGNATURE_REJECTED = 7;
    public static final int ERR_BAD_CREDENTIALS = 8;
    public static final int ERR_DISCONNECTED_MID = 9;

    private volatile int state = DISCONNECTED;
    private volatile int lastErrorCode = ERR_NONE;
    private volatile String lastErrorDetail = "";

    // Ngu canh handshake v2 cua phien hien tai (duoc reset moi lan reconnect)
    private volatile boolean handshakeV2 = false;
    private volatile String nonce = "";
    private volatile int chunkOffset = 0;
    private volatile int chunkLength = 0;
    private volatile String classProbePath = "";

    public int getState() { return state; }
    public int getLastErrorCode() { return lastErrorCode; }
    public String getLastErrorDetail() { return lastErrorDetail; }
    public boolean isHandshakeV2() { return handshakeV2; }
    public String getNonce() { return nonce; }
    public int getChunkOffset() { return chunkOffset; }
    public int getChunkLength() { return chunkLength; }
    public String getClassProbePath() { return classProbePath; }

    public synchronized void reset() {
        this.state = DISCONNECTED;
        this.lastErrorCode = ERR_NONE;
        this.lastErrorDetail = "";
        this.handshakeV2 = false;
        this.nonce = "";
        this.chunkOffset = 0;
        this.chunkLength = 0;
        this.classProbePath = "";
    }

    public synchronized void setState(int next) {
        this.state = next;
    }

    public synchronized void fail(int errCode, String detail) {
        this.state = FAILED;
        this.lastErrorCode = errCode;
        this.lastErrorDetail = detail == null ? "" : detail;
    }

    public synchronized void applyHandshakeV2(String nonce, int chunkOffset, int chunkLength, String classProbePath) {
        this.handshakeV2 = true;
        this.nonce = nonce == null ? "" : nonce;
        this.chunkOffset = chunkOffset;
        this.chunkLength = chunkLength;
        this.classProbePath = classProbePath == null ? "" : classProbePath;
        this.state = READY_TO_LOGIN;
        this.lastErrorCode = ERR_NONE;
        this.lastErrorDetail = "";
    }

    public synchronized void applyLegacyHandshake() {
        this.handshakeV2 = false;
        this.nonce = "";
        this.chunkOffset = 0;
        this.chunkLength = 0;
        this.classProbePath = "";
        this.state = READY_TO_LOGIN;
        this.lastErrorCode = ERR_NONE;
        this.lastErrorDetail = "";
    }

    public String getUserErrorMessage() {
        switch (lastErrorCode) {
            case ERR_CONNECT_HOST:
                return "Không thể kết nối tới máy chủ. Vui lòng kiểm tra mạng.";
            case ERR_WS_UPGRADE:
                return "Nâng cấp kết nối WebSocket thất bại.";
            case ERR_HANDSHAKE_TIMEOUT:
                return "Hết thời gian bắt tay bảo mật (6s). Vui lòng thử lại.";
            case ERR_EMPTY_NONCE:
                return "Phiên bắt tay không có mã phiên (nonce rỗng).";
            case ERR_HANDSHAKE_INVALID:
                return "Dữ liệu bắt tay từ máy chủ không hợp lệ.";
            case ERR_ARCHIVE_ERROR:
                return "Tệp tài nguyên game bị lỗi hoặc đã bị thay đổi.";
            case ERR_SIGNATURE_REJECTED:
                return "Chữ ký xác thực hoặc kiểm tra toàn vẹn bị máy chủ từ chối.";
            case ERR_BAD_CREDENTIALS:
                return "Sai tài khoản hoặc mật khẩu.";
            case ERR_DISCONNECTED_MID:
                return "Mất kết nối máy chủ giữa chừng.";
            default:
                return lastErrorDetail != null && lastErrorDetail.length() > 0
                        ? lastErrorDetail : "Lỗi kết nối máy chủ.";
        }
    }

    public static String stateName(int s) {
        switch (s) {
            case DISCONNECTED: return "DISCONNECTED";
            case CONNECTING_TRANSPORT: return "CONNECTING_TRANSPORT";
            case UPGRADING_WEBSOCKET: return "UPGRADING_WEBSOCKET";
            case WAITING_HANDSHAKE: return "WAITING_HANDSHAKE";
            case READY_TO_LOGIN: return "READY_TO_LOGIN";
            case LOGGING_IN: return "LOGGING_IN";
            case CONNECTED: return "CONNECTED";
            case FAILED: return "FAILED";
            default: return "UNKNOWN";
        }
    }
}
