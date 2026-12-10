package core.net;

import core.coop.Coop;
import core.coop.CoopFeed;
import core.coop.Snapshot;
import core.input.Input;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Đường truyền không có mạng: tự ghép bundle mỗi frame như server sẽ làm — sự kiện đang chờ, rồi phím
 * và lệnh của từng slot theo thứ tự slot (slot của máy lấy từ tin của máy, slot khác từ phím / lệnh
 * test đưa vào qua các hàm tĩnh, như từ máy khác gửi tới).
 *
 * <p>Người vào giữa chừng (test, như server sẽ làm): {@link #capture(int)} chụp snapshot và giữ lại các
 * bundle tiếp theo; {@link #restore()} khôi phục snapshot rồi chạy lại đúng các bundle đó;
 * {@link #resume()} chơi tiếp bình thường.
 */
public final class Loopback implements FeedLink {
    /** Số sự kiện chờ tối đa. */
    private static final int MAX_EVENTS = 16;
    /** Số lệnh chờ tối đa của một slot. */
    private static final int MAX_COMMANDS = 16;

    /** Đường truyền đang dùng (để test đưa phím / sự kiện vào); null khi không dùng. */
    private static Loopback instance;

    private final int slots;
    private int frame;
    private byte[] local;
    private final boolean[][] held;
    private final boolean[][] pressed;
    private final int[][] commands;
    private final int[] commandCounts;
    private final int[] events = new int[MAX_EVENTS * 3];
    private int eventCount;

    /** Không có bundle mới (đã giữ đủ số bundle cần giữ, hoặc đã chạy lại hết): mô phỏng đứng chờ. */
    public static boolean stalled;
    /** Snapshot đã chụp. */
    private static byte[] snapshot;
    /** Bundle đã giữ lại sau snapshot. */
    private static byte[][] kept;
    private static int keptCount;
    /** Đang giữ lại bundle, tới {@link #keepLimit} bundle. */
    private static boolean keeping;
    private static int keepLimit;
    /** Đang chạy lại các bundle đã giữ, tới bundle thứ {@link #replayed}. */
    private static boolean replaying;
    private static int replayed;

    /** Đường truyền cho {@code slots} slot; thành đường truyền test đưa phím / sự kiện vào. */
    public Loopback(int slots) {
        this.slots = slots;
        held = new boolean[slots][Input.KEY_COUNT];
        pressed = new boolean[slots][Input.KEY_COUNT];
        commands = new int[slots][MAX_COMMANDS * 4];
        commandCounts = new int[slots];
        instance = this;
    }

    /** Thôi dùng đường truyền này. */
    public static void release() {
        instance = null;
        stalled = false;
        snapshot = null;
        kept = null;
        keptCount = 0;
        keeping = false;
        keepLimit = 0;
        replaying = false;
        replayed = 0;
    }

    public void send(byte[] message) {
        local = message;
    }

    public byte[] receive() {
        if (replaying || keeping && keptCount >= keepLimit) {
            if (replaying && replayed < keptCount) {
                return kept[replayed++];
            }

            stalled = true;
            return null;
        }

        byte[] bundle = build();
        if (keeping) {
            kept[keptCount++] = bundle;
        }

        return bundle;
    }

    public int backlog() {
        return 0;
    }

    private byte[] build() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        try {
            out.writeInt(frame++);
            out.writeByte(eventCount);
            for (int i = 0; i < eventCount * 3; i += 3) {
                out.writeByte(events[i]);
                out.writeByte(events[i + 1]);
                out.writeInt(events[i + 2]);
            }

            out.writeByte(slots);
            for (int slot = 0; slot < slots; ++slot) {
                out.writeByte(slot);
                if (slot == Coop.me && local != null) {
                    out.write(local);
                } else {
                    LocalInput.writeMessage(out, CoopFeed.keyBits(held[slot]), CoopFeed.keyBits(pressed[slot]), commands[slot], commandCounts[slot]);
                }

                for (int k = 0; k < Input.KEY_COUNT; ++k) {
                    pressed[slot][k] = false;
                }

                commandCounts[slot] = 0;
            }

            out.close();
        } catch (IOException ignored) {
            // Ghi vào bộ nhớ, không lỗi.
        }

        local = null;
        eventCount = 0;
        return bytes.toByteArray();
    }

    // =====================================================================================
    // Test đưa vào (như từ máy khác / từ server)

    /** Nhấn phím {@code code} cho slot {@code slot}; slot của máy thì là bàn phím của máy. */
    public static void keyDown(int slot, int code) {
        if (slot == Coop.me) {
            Input.keyDown(code);
        } else if (instance != null && slot >= 0 && slot < instance.slots) {
            Input.keyDown(instance.held[slot], instance.pressed[slot], code);
        }
    }

    /** Nhả phím {@code code} của slot {@code slot}. */
    public static void keyUp(int slot, int code) {
        if (slot == Coop.me) {
            Input.keyUp(code);
        } else if (instance != null && slot >= 0 && slot < instance.slots) {
            Input.keyUp(instance.held[slot], instance.pressed[slot], code);
        }
    }

    /** Lệnh của slot {@code slot} (như gửi từ máy của người đó); slot của máy thì là lệnh của máy. */
    public static void command(int slot, int type, int a, int b, int c) {
        if (slot == Coop.me) {
            LocalInput.command(type, a, b, c);
        } else if (instance != null && slot >= 0 && slot < instance.slots && instance.commandCounts[slot] < MAX_COMMANDS) {
            int i = instance.commandCounts[slot]++ * 4;
            int[] cmds = instance.commands[slot];
            cmds[i] = type;
            cmds[i + 1] = a;
            cmds[i + 2] = b;
            cmds[i + 3] = c;
        }
    }

    /**
     * Chụp snapshot ngay bây giờ (giữa hai frame) và giữ lại {@code frames} bundle tiếp theo; giữ đủ thì
     * mô phỏng đứng chờ ({@link #stalled}).
     */
    public static void capture(int frames) {
        snapshot = Snapshot.capture();
        kept = new byte[frames][];
        keptCount = 0;
        keeping = true;
        keepLimit = frames;
        replaying = false;
        stalled = frames == 0;
    }

    /** Khôi phục snapshot đã chụp (nạp lại map của nó), rồi chạy lại các bundle đã giữ; hết thì đứng chờ. */
    public static void restore() {
        replaying = true;
        replayed = 0;
        stalled = false;
        if (!Snapshot.restore(snapshot)) {
            replaying = false;
            stalled = true;
        }
    }

    /**
     * Thôi giữ / chạy lại bundle: chơi tiếp bình thường (snapshot và các bundle đã giữ còn đó, để
     * {@link #restore()} được nữa).
     */
    public static void resume() {
        replaying = false;
        keeping = false;
        stalled = false;
        if (instance != null) {
            instance.frame = CoopFeed.frame;
        }
    }

    /** Người chơi vào slot {@code slot}. */
    public static void join(int slot) {
        event(CoopFeed.EVENT_JOIN, slot, 0);
    }

    /** Người chơi slot {@code slot} rời đi. */
    public static void leave(int slot) {
        event(CoopFeed.EVENT_LEAVE, slot, 0);
    }

    /** Thông số thời gian {@code key} (CoopConfig.REVIVE / VOTE / DIALOGUE) là {@code seconds} giây. */
    public static void config(int key, int seconds) {
        event(CoopFeed.EVENT_CONFIG, key, seconds);
    }

    private static void event(int type, int slot, int value) {
        if (instance != null && instance.eventCount < MAX_EVENTS) {
            int i = instance.eventCount++ * 3;
            instance.events[i] = type;
            instance.events[i + 1] = slot;
            instance.events[i + 2] = value;
        }
    }
}
