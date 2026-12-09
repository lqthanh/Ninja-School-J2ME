package core.coop;

import core.player.PlayerController;
import core.player.PlayerInput;

/**
 * Chế độ nhiều người chơi (co-op). Khi {@link #active} là false (chơi đơn), game chạy đúng code gốc:
 * code gốc chỉ gọi vào đây sau khi kiểm tra {@code if (Coop.active)}.
 *
 * Mỗi nhân vật có trạng thái riêng trong {@link PlayerSlots}; mỗi frame, phần xử lý nhân vật của code
 * gốc được chạy lần lượt cho từng nhân vật. Nhân vật của máy này ({@link #LOCAL}) luôn được xử lý sau
 * cùng, nên camera, nhãn phím mềm và các phần chỉ dành cho một nhân vật vẫn theo nhân vật này.
 */
public final class Coop {
    /** Slot của nhân vật do máy này điều khiển. */
    public static final int LOCAL = 0;

    /** Đang chơi nhiều người. */
    public static boolean active;

    private Coop() {
    }

    /** Bắt đầu chơi {@code playerCount} người; mọi nhân vật bắt đầu là bản sao của nhân vật hiện tại. */
    public static void start(int playerCount) {
        PlayerSlots.create(playerCount);
        active = true;
    }

    /** Quay về chơi đơn, giữ nhân vật {@link #LOCAL}. */
    public static void stop() {
        PlayerSlots.clear();
        active = false;
    }

    /** Thay {@link PlayerInput#update()}: xử lý phím của từng nhân vật. */
    public static void updateInput() {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot != LOCAL) {
                PlayerSlots.select(slot);
                PlayerInput.update();
            }
        }

        PlayerSlots.select(LOCAL);
        PlayerInput.update();
    }

    /** Thay {@link PlayerController#update()}: cập nhật từng nhân vật. */
    public static void updatePlayers() {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot != LOCAL) {
                PlayerSlots.select(slot);
                PlayerController.update();
            }
        }

        PlayerSlots.select(LOCAL);
        PlayerController.update();
        PlayerSlots.storeCurrent();
    }
}
