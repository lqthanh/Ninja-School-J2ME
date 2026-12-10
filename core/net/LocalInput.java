package core.net;

import core.coop.CoopFeed;
import core.input.Input;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Tin của máy này gửi đi mỗi frame: phím của bàn phím máy (đang giữ / vừa nhấn, trừ phím mềm trái là
 * phím menu của máy) và lệnh từ giao diện của máy ({@link core.coop.CoopCommands}). Phím chỉ đi vào mô
 * phỏng qua bundle, kể cả phím của chính máy này.
 */
public final class LocalInput {
    /** Số lệnh tối đa trong một tin; thêm nữa thì bỏ. */
    private static final int MAX_COMMANDS = 16;

    /** Lệnh chờ gửi: loại, a, b, c (null khi chưa gửi lệnh nào). */
    private static int[] commands;
    private static int commandCount;

    private LocalInput() {
    }

    /** Gửi lệnh {@code type} (CoopCommands.*) với tham số a, b, c ở frame tới. */
    public static void command(int type, int a, int b, int c) {
        if (commands == null) {
            commands = new int[MAX_COMMANDS * 4];
        }

        if (commandCount < MAX_COMMANDS) {
            int i = commandCount++ * 4;
            commands[i] = type;
            commands[i + 1] = a;
            commands[i + 2] = b;
            commands[i + 3] = c;
        }
    }

    /** Bỏ lệnh chưa gửi (thôi chơi nhiều người). */
    public static void clear() {
        commands = null;
        commandCount = 0;
    }

    /** Tin của frame này; phím "vừa nhấn" và lệnh đã lấy thì được xóa. */
    public static byte[] message() {
        int held = CoopFeed.keyBits(Input.deviceHeld);
        int pressed = CoopFeed.keyBits(Input.devicePressed);
        for (int i = 0; i < Input.KEY_COUNT; ++i) {
            Input.devicePressed[i] = false;
        }

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        try {
            writeMessage(out, held, pressed, commands, commandCount);
            out.close();
        } catch (IOException ignored) {
            // Ghi vào bộ nhớ, không lỗi.
        }

        commandCount = 0;
        return bytes.toByteArray();
    }

    /** Thân tin: phím đang giữ, phím vừa nhấn (bit theo chỉ số phím), số lệnh, rồi từng lệnh. */
    static void writeMessage(DataOutputStream out, int held, int pressed, int[] cmds, int cmdCount) throws IOException {
        out.writeShort(held);
        out.writeShort(pressed);
        out.writeByte(cmdCount);
        for (int i = 0; i < cmdCount * 4; i += 4) {
            out.writeByte(cmds[i]);
            out.writeInt(cmds[i + 1]);
            out.writeInt(cmds[i + 2]);
            out.writeInt(cmds[i + 3]);
        }
    }
}
