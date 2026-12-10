package core.coop;

/**
 * Thông số thời gian của phiên chơi nhiều người, tính theo frame (25 frame / giây). Server gửi các
 * giá trị trong server.properties qua {@link CoopFeed} (sự kiện {@link CoopFeed#EVENT_CONFIG}); trước
 * đó là giá trị mặc định đặt khi {@link Coop#start}. Đều là 0 khi chơi đơn.
 */
public final class CoopConfig {
    /** Số frame một giây. */
    public static final int TICKS_PER_SECOND = 25;

    /** timer_revive: thời gian chờ hồi sinh (mặc định 15 giây). */
    public static final int REVIVE = 0;
    /** timer_vote: thời gian bỏ phiếu (mặc định 15 giây). */
    public static final int VOTE = 1;
    /** timer_dialogue: thời gian chờ mỗi câu thoại của cutscene (mặc định 5 giây). */
    public static final int DIALOGUE = 2;

    public static final int DEFAULT_REVIVE_SECONDS = 15;
    public static final int DEFAULT_VOTE_SECONDS = 15;
    public static final int DEFAULT_DIALOGUE_SECONDS = 5;

    public static int reviveTicks;
    public static int voteTicks;
    public static int dialogueTicks;

    private CoopConfig() {
    }

    /** Giá trị mặc định (bắt đầu chơi nhiều người). */
    static void reset() {
        reviveTicks = DEFAULT_REVIVE_SECONDS * TICKS_PER_SECOND;
        voteTicks = DEFAULT_VOTE_SECONDS * TICKS_PER_SECOND;
        dialogueTicks = DEFAULT_DIALOGUE_SECONDS * TICKS_PER_SECOND;
    }

    /** Về 0 (thôi chơi nhiều người). */
    static void clear() {
        reviveTicks = 0;
        voteTicks = 0;
        dialogueTicks = 0;
    }

    /** Đặt thông số {@code key} (REVIVE / VOTE / DIALOGUE) là {@code seconds} giây; giá trị không hợp lệ thì bỏ. */
    static void set(int key, int seconds) {
        if (seconds <= 0 || seconds > 3600) {
            return;
        }

        int ticks = seconds * TICKS_PER_SECOND;
        if (key == REVIVE) {
            reviveTicks = ticks;
        } else if (key == VOTE) {
            voteTicks = ticks;
        } else if (key == DIALOGUE) {
            dialogueTicks = ticks;
        }
    }

    /** Trạng thái mô phỏng trong snapshot ({@link Snapshot}): cùng một danh sách để ghi và đọc. */
    public static void snapshot(Snapshot s) {
        reviveTicks = s.i(reviveTicks);
        voteTicks = s.i(voteTicks);
        dialogueTicks = s.i(dialogueTicks);
    }
}
