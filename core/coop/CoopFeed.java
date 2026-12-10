package core.coop;

import core.input.Input;
import core.net.FeedLink;
import core.net.LocalInput;
import core.net.Loopback;
import core.story.Cutscene;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;

/**
 * Dòng frame của phiên chơi nhiều người (lockstep): mọi thứ đi vào mô phỏng — phím, lệnh, người vào /
 * rời, thông số thời gian, kết quả bỏ phiếu — chỉ đến từ bundle của từng frame, giống hệt nhau trên mọi
 * máy, nên mọi máy chạy ra cùng một trạng thái. Kể cả phím của chính máy này cũng đi vòng qua bundle.
 *
 * <p>Định dạng (DataOutputStream, byte cao trước), dùng chung với server:
 * <pre>
 * tin của một máy (máy → server, mỗi frame):
 *   short held, short pressed     bit k = phím chỉ số k (Input.KEY_*) đang giữ / vừa nhấn
 *   byte n, n x (byte type, int a, int b, int c)      lệnh (CoopCommands.*)
 * bundle (server → mọi máy, mỗi frame):
 *   int frame                     số thứ tự frame, từ 0
 *   byte n, n x (byte type, byte slot, int value)     sự kiện EVENT_*, chạy trước
 *   byte n, n x (byte slot, tin của máy slot đó)      theo thứ tự slot tăng dần
 * </pre>
 * Phím mềm trái (menu của máy) không bao giờ đi vào mô phỏng.
 */
public final class CoopFeed {
    /** Người chơi vào slot. */
    public static final int EVENT_JOIN = 1;
    /** Người chơi rời slot. */
    public static final int EVENT_LEAVE = 2;
    /** Thông số thời gian: slot là khóa (CoopConfig.REVIVE / VOTE / DIALOGUE), value là số giây. */
    public static final int EVENT_CONFIG = 3;
    /** Kết quả bỏ phiếu (bước 2g): slot là mã cuộc bỏ phiếu, value là kết quả. */
    public static final int EVENT_VOTE = 4;

    /** Số bundle đã chạy (frame mô phỏng tiếp theo). */
    public static int frame;
    /** Bundle đã nhận, chờ chạy ở frame mô phỏng tới. */
    private static byte[] bundle;
    /** Tin của máy cho frame đang chờ đã được gửi. */
    private static boolean sent;
    /** Đường truyền. */
    private static FeedLink link;

    private CoopFeed() {
    }

    /** Bắt đầu: dùng đường truyền {@code feedLink}, hoặc {@link Loopback} khi null. */
    static void start(FeedLink feedLink, int slots) {
        link = feedLink != null ? feedLink : new Loopback(slots);
        frame = 0;
        bundle = null;
        sent = false;
    }

    static void stop() {
        link = null;
        bundle = null;
        sent = false;
        frame = 0;
        LocalInput.clear();
        Loopback.release();
    }

    /**
     * Đã có bundle cho frame mô phỏng tới chưa (gửi tin của máy nếu chưa gửi). Chưa có thì frame này
     * không mô phỏng (game vẫn vẽ và nhận phím).
     */
    public static boolean ready() {
        if (bundle == null) {
            if (!sent) {
                link.send(LocalInput.message());
                sent = true;
            }

            bundle = link.receive();
            while (bundle != null && bundleFrame(bundle) < frame) {
                // Bundle của frame đã có trong snapshot vừa khôi phục: bỏ.
                bundle = link.receive();
            }

            if (bundle != null) {
                sent = false;
            }
        }

        return bundle != null;
    }

    /**
     * Chạy bundle đã nhận (đầu frame mô phỏng): sự kiện, rồi phím và lệnh của từng slot. Trả về true nếu
     * một lệnh vừa bắt đầu chuyển map (các lệnh sau nó bị bỏ); khi đó frame mô phỏng dừng ở đây.
     */
    public static boolean apply() {
        byte[] data = bundle;
        bundle = null;
        if (data == null) {
            return false;
        }

        boolean mapChanged = false;
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
        try {
            in.readInt();
            ++frame;
            int events = in.readUnsignedByte();
            for (int i = 0; i < events; ++i) {
                applyEvent(in.readUnsignedByte(), in.readUnsignedByte(), in.readInt());
            }

            int inputs = in.readUnsignedByte();
            for (int i = 0; i < inputs; ++i) {
                int slot = in.readUnsignedByte();
                int held = in.readUnsignedShort();
                int pressed = in.readUnsignedShort();
                boolean valid = slot < PlayerSlots.count && PlayerSlots.present[slot];
                if (valid) {
                    setKeys(slot, held, pressed);
                }

                int commands = in.readUnsignedByte();
                for (int c = 0; c < commands; ++c) {
                    int type = in.readUnsignedByte();
                    int a = in.readInt();
                    int b = in.readInt();
                    int v = in.readInt();
                    if (valid && !mapChanged) {
                        mapChanged = CoopCommands.run(slot, type, a, b, v);
                    }
                }
            }
        } catch (IOException e) {
            // Bundle hỏng: phần còn lại bị bỏ (mạng ở bước sau kiểm tra trước khi gửi tới đây).
        }

        PlayerSlots.select(Coop.anchor);
        return mapChanged;
    }

    /** Còn bundle đã nhận chờ chạy (máy chạy chậm hơn server): nên chạy bù thêm frame. */
    public static boolean behind() {
        return link != null && link.backlog() > 0;
    }

    /** Số thứ tự frame ghi ở đầu bundle. */
    private static int bundleFrame(byte[] data) {
        return (data[0] & 0xFF) << 24 | (data[1] & 0xFF) << 16 | (data[2] & 0xFF) << 8 | data[3] & 0xFF;
    }

    private static void applyEvent(int type, int slot, int value) {
        switch (type) {
            case EVENT_JOIN:
                Coop.join(slot);
                break;
            case EVENT_LEAVE:
                Coop.leave(slot);
                break;
            case EVENT_CONFIG:
                CoopConfig.set(slot, value);
                break;
            default:
                // EVENT_VOTE: bước 2g.
                break;
        }
    }

    /**
     * Phím của slot {@code slot} cho frame này: phím đang giữ thay hẳn, phím vừa nhấn được thêm vào (giữ
     * tới khi code gốc đọc và xóa, như bàn phím khi chơi đơn); nhả phím mũi tên thì xóa luôn "vừa nhấn"
     * của nó (như {@link Input#keyUp}). Trong cutscene chỉ nhận phím bắn (như bàn phím khi chơi đơn), các
     * phím khác giữ nguyên để kịch bản cutscene tự nhấn / nhả.
     */
    private static void setKeys(int slot, int heldBits, int pressedBits) {
        boolean[] held = PlayerSlots.held[slot];
        boolean[] pressed = PlayerSlots.pressed[slot];
        boolean cutscene = Cutscene.playing;
        for (int k = 0; k < Input.KEY_COUNT; ++k) {
            if (k == Input.KEY_SOFT_LEFT || cutscene && k != Input.KEY_FIRE) {
                continue;
            }

            boolean nowHeld = (heldBits >> k & 1) != 0;
            if (held[k] && !nowHeld && isArrow(k)) {
                pressed[k] = false;
            }

            held[k] = nowHeld;
            if ((pressedBits >> k & 1) != 0) {
                pressed[k] = true;
            }
        }
    }

    private static boolean isArrow(int key) {
        return key == Input.KEY_UP || key == Input.KEY_DOWN || key == Input.KEY_LEFT || key == Input.KEY_RIGHT;
    }

    /** Bit theo chỉ số phím của bộ phím {@code keys}, trừ phím mềm trái. */
    public static int keyBits(boolean[] keys) {
        int bits = 0;
        for (int k = 0; k < Input.KEY_COUNT; ++k) {
            if (keys[k] && k != Input.KEY_SOFT_LEFT) {
                bits |= 1 << k;
            }
        }

        return bits;
    }

    /** Trạng thái mô phỏng trong snapshot ({@link Snapshot}): cùng một danh sách để ghi và đọc. */
    public static void snapshot(Snapshot s) {
        frame = s.i(frame);
    }
}
