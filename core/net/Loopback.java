package core.net;

import core.coop.Coop;
import core.coop.CoopFeed;
import core.input.Input;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Đường truyền không có mạng: tự ghép bundle mỗi frame như server sẽ làm — sự kiện đang chờ, rồi phím
 * và lệnh của từng slot theo thứ tự slot (slot của máy lấy từ tin của máy, slot khác từ phím / lệnh
 * test đưa vào qua các hàm tĩnh, như từ máy khác gửi tới).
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
    }

    public void send(byte[] message) {
        local = message;
    }

    public byte[] receive() {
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
