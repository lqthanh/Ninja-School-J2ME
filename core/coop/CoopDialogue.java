package core.coop;

import core.input.Input;
import core.ui.Dialogue;

/**
 * Lời thoại chung khi chơi nhiều người (cutscene, sự kiện; không phải lời thoại một người nói chuyện
 * với NPC): ai nhấn phím bắn lúc trang đang hiện dần thì trang hiện hết; trang đã hiện hết thì sang
 * trang sau khi mọi người có mặt đã nhấn phím bắn, hoặc hết {@link CoopConfig#dialogueTicks}.
 */
public final class CoopDialogue {
    /** Bit theo slot: đã nhấn phím bắn ở trang đang hiện (sẵn sàng sang trang). */
    public static int ready;
    /** Số frame trang hiện tại đã hiện hết. */
    public static int timer;

    private CoopDialogue() {
    }

    /** Trang mới (mở lời thoại, sang trang, bắt đầu / thôi chơi nhiều người). */
    public static void reset() {
        ready = 0;
        timer = 0;
    }

    /**
     * Mỗi frame có lời thoại chung, thay cho "phím bắn vừa nhấn" của chơi đơn: trả về true nếu lời thoại
     * cần {@link Dialogue#advance()} (hiện hết trang, hoặc sang trang).
     */
    public static boolean step() {
        boolean typing = Dialogue.typing();
        boolean reveal = false;
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (!PlayerSlots.present[slot]) {
                continue;
            }

            boolean[] pressed = PlayerSlots.pressed[slot];
            if (pressed[Input.KEY_FIRE]) {
                pressed[Input.KEY_FIRE] = false;
                if (typing) {
                    reveal = true;
                } else {
                    ready |= 1 << slot;
                }
            } else if (Coop.bots && slot != Coop.me && !typing) {
                ready |= 1 << slot;
            }
        }

        if (typing) {
            return reveal;
        }

        ++timer;
        if (PlayerSlots.countPresent(ready) == PlayerSlots.players || timer >= CoopConfig.dialogueTicks) {
            reset();
            return true;
        }

        return false;
    }

    /** Số giây còn lại của trang đang hiện (làm tròn lên). */
    public static int secondsLeft() {
        int left = CoopConfig.dialogueTicks - timer;
        return left <= 0 ? 0 : (left + CoopConfig.TICKS_PER_SECOND - 1) / CoopConfig.TICKS_PER_SECOND;
    }

    /** Trạng thái mô phỏng trong snapshot ({@link Snapshot}): cùng một danh sách để ghi và đọc. */
    public static void snapshot(Snapshot s) {
        ready = s.i(ready);
        timer = s.i(timer);
    }
}
