package core.net;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Vector;
import javax.microedition.io.Connector;
import javax.microedition.io.StreamConnection;

/**
 * Kết nối TCP tới server chơi nhiều người (repo Ninja-School-SV). Mỗi gói: {@code int length, byte type,
 * payload} ({@code length} tính cả byte type). Một thread đọc gói vào hàng đợi nhận, một thread gửi
 * gói trong hàng đợi gửi (và gửi PING khi im lặng lâu), nên vòng lặp game không bao giờ chờ mạng.
 *
 * <p>Là đường truyền frame ({@link FeedLink}) khi đang chơi: tin của máy đi thành gói {@link #C_INPUT};
 * {@link #receive()} trả về bundle tiếp theo, các gói điều khiển trước nó được {@link NetSession} xử lý.
 */
public final class NetLink implements FeedLink {
    /**
     * Phiên bản giao thức (server từ chối máy khác phiên bản). Tăng khi định dạng snapshot / bundle đổi
     * (2: snapshot có trạng thái bỏ phiếu và lời thoại).
     */
    public static final int VERSION = 2;

    // Máy → server
    public static final int C_HELLO = 1;
    public static final int C_INPUT = 2;
    public static final int C_HASH = 3;
    public static final int C_SNAPSHOT = 4;
    public static final int C_SAVE = 5;
    public static final int C_BYE = 6;
    public static final int C_PING = 7;

    // Server → máy
    public static final int S_WELCOME = 1;
    public static final int S_REJECT = 2;
    public static final int S_BUNDLE = 3;
    public static final int S_SNAPSHOT = 4;
    public static final int S_SNAPSHOT_REQUEST = 5;
    public static final int S_PLAYERS = 6;
    public static final int S_NEW_GAME = 7;

    /** Độ dài gói nhận tối đa (snapshot / save). */
    private static final int MAX_PACKET = 2 * 1024 * 1024;
    /** Gửi PING nếu không gửi gì trong khoảng này (ms); server ngắt máy im lặng quá 20 giây. */
    private static final long PING_MS = 5000L;

    private StreamConnection connection;
    private DataInputStream in;
    private DataOutputStream out;
    /** Gói đã nhận, theo thứ tự: {@link Packet}. */
    private final Vector inbox = new Vector();
    /** Số bundle đang có trong {@link #inbox}. */
    private int bundles;
    /** Gói chờ gửi (đã đóng khung). */
    private final Vector outbox = new Vector();
    private volatile boolean closed;
    /** Kết nối hỏng / bị đóng từ phía server. */
    private volatile boolean failed;
    /** Thời điểm nhận gói gần nhất (ms). */
    private volatile long lastReceived;

    /** Một gói đã nhận. */
    static final class Packet {
        final int type;
        final byte[] data;

        Packet(int type, byte[] data) {
            this.type = type;
            this.data = data;
        }
    }

    private NetLink() {
    }

    /** Mở kết nối tới {@code host:port} (chặn tới khi kết nối xong; gọi ở thread riêng). */
    static NetLink open(String host, int port) throws IOException {
        final NetLink link = new NetLink();
        link.connection = (StreamConnection) Connector.open("socket://" + host + ":" + port, Connector.READ_WRITE, true);
        link.in = link.connection.openDataInputStream();
        link.out = link.connection.openDataOutputStream();
        link.lastReceived = System.currentTimeMillis();
        new Thread(new Runnable() {
            public void run() {
                link.readLoop();
            }
        }).start();
        new Thread(new Runnable() {
            public void run() {
                link.writeLoop();
            }
        }).start();
        return link;
    }

    private void readLoop() {
        try {
            while (!closed) {
                int length = in.readInt();
                if (length < 1 || length > MAX_PACKET) {
                    throw new IOException("bad length " + length);
                }

                int type = in.readUnsignedByte();
                byte[] data = new byte[length - 1];
                in.readFully(data);
                lastReceived = System.currentTimeMillis();
                synchronized (inbox) {
                    inbox.addElement(new Packet(type, data));
                    if (type == S_BUNDLE) {
                        ++bundles;
                    }
                }
            }
        } catch (Exception e) {
            failed = true;
        }
    }

    /** Gửi lần lượt các gói chờ; đóng kết nối thì gửi nốt các gói còn lại rồi đóng hẳn. */
    private void writeLoop() {
        try {
            long lastSent = System.currentTimeMillis();
            while (true) {
                byte[] packet = null;
                boolean more = false;
                synchronized (outbox) {
                    if (outbox.isEmpty() && !closed) {
                        outbox.wait(1000L);
                    }

                    if (!outbox.isEmpty()) {
                        packet = (byte[]) outbox.elementAt(0);
                        outbox.removeElementAt(0);
                        more = !outbox.isEmpty();
                    }
                }

                long now = System.currentTimeMillis();
                if (packet == null) {
                    if (closed) {
                        break;
                    }

                    if (now - lastSent < PING_MS) {
                        continue;
                    }

                    packet = frame(C_PING, null);
                }

                out.write(packet);
                if (!more) {
                    out.flush();
                }

                lastSent = now;
            }
        } catch (Exception e) {
            failed = true;
        } finally {
            closeStreams();
        }
    }

    private void closeStreams() {
        try {
            in.close();
        } catch (Exception ignored) {
            // Đang đóng.
        }

        try {
            out.close();
        } catch (Exception ignored) {
            // Đang đóng.
        }

        try {
            connection.close();
        } catch (Exception ignored) {
            // Đang đóng.
        }
    }

    /** Gói hoàn chỉnh: length, type, payload. */
    private static byte[] frame(int type, byte[] payload) {
        int n = payload == null ? 0 : payload.length;
        byte[] p = new byte[5 + n];
        int length = n + 1;
        p[0] = (byte) (length >>> 24);
        p[1] = (byte) (length >>> 16);
        p[2] = (byte) (length >>> 8);
        p[3] = (byte) length;
        p[4] = (byte) type;
        if (n > 0) {
            System.arraycopy(payload, 0, p, 5, n);
        }

        return p;
    }

    /** Gửi gói {@code type} (không chặn). */
    void sendPacket(int type, byte[] payload) {
        if (closed) {
            return;
        }

        byte[] packet = frame(type, payload);
        synchronized (outbox) {
            if (closed) {
                return;
            }

            outbox.addElement(packet);
            outbox.notify();
        }
    }

    /** Gói nhận tiếp theo (bỏ khỏi hàng đợi), null nếu chưa có. */
    Packet poll() {
        synchronized (inbox) {
            if (inbox.isEmpty()) {
                return null;
            }

            Packet p = (Packet) inbox.elementAt(0);
            inbox.removeElementAt(0);
            if (p.type == S_BUNDLE) {
                --bundles;
            }

            return p;
        }
    }

    /** Gói nhận tiếp theo là bundle (hoặc chưa có gói nào). */
    boolean bundleFirst() {
        synchronized (inbox) {
            return inbox.isEmpty() || ((Packet) inbox.elementAt(0)).type == S_BUNDLE;
        }
    }

    /** Kết nối đã hỏng. */
    boolean failed() {
        return failed && !closed;
    }

    /** Số ms từ lúc nhận gói gần nhất. */
    long silentMs() {
        return System.currentTimeMillis() - lastReceived;
    }

    /**
     * Đóng kết nối (không chặn): gói {@code lastType} (nếu > 0, vd. {@link #C_BYE}) được gửi sau các
     * gói đang chờ, rồi thread gửi đóng hẳn kết nối.
     */
    void close(int lastType) {
        if (closed) {
            return;
        }

        synchronized (outbox) {
            closed = true;
            if (lastType > 0) {
                outbox.addElement(frame(lastType, null));
            }

            outbox.notify();
        }
    }

    // =====================================================================================
    // FeedLink

    public void send(byte[] message) {
        sendPacket(C_INPUT, message);
    }

    public byte[] receive() {
        return NetSession.nextBundle(this);
    }

    public int backlog() {
        synchronized (inbox) {
            return bundles;
        }
    }
}
