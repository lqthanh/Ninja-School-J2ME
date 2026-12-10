package core.coop;

/**
 * Bỏ phiếu chuyển map khi chơi nhiều người (ra lối ra của map, chuyển vùng trên bản đồ thế giới). Là
 * trạng thái mô phỏng: bắt đầu, phiếu và kết quả đều đi qua bundle nên giống nhau trên mọi máy.
 *
 * <ul>
 * <li>Mỗi lúc chỉ một cuộc bỏ phiếu; người mở được tính là "Có".</li>
 * <li>Thông qua khi số phiếu "Có" quá nửa số người đang có mặt (kể cả người đang chết).</li>
 * <li>Hết thời gian ({@link CoopConfig#voteTicks}) thì người chưa bỏ phiếu tính là "Không"; đủ "Không"
 * để không thể quá nửa thì kết thúc sớm.</li>
 * <li>Người mở rời phiên hoặc map đổi theo đường khác (cutscene...) thì hủy.</li>
 * </ul>
 * Không thông qua thì không ai được mở cuộc mới trong {@link #COOLDOWN} frame.
 */
public final class CoopVote {
    /** Loại cuộc bỏ phiếu: không có. */
    public static final int NONE = 0;
    /** Ra lối ra của map ({@link #target} là lối ra, MapExits.EXIT_*). */
    public static final int EXIT = 1;
    /** Chuyển vùng trên bản đồ thế giới ({@link #target} là vùng). */
    public static final int TRAVEL = 2;

    /** Kết quả của {@link #check()}. */
    public static final int PENDING = 0;
    public static final int PASSED = 1;
    public static final int FAILED = 2;
    public static final int CANCELLED = 3;

    /** Sau một cuộc không thông qua: chừng này frame (3 giây) không mở được cuộc mới. */
    public static final int COOLDOWN = 75;

    /** Cuộc đang diễn ra (NONE: không có). */
    public static int kind;
    /** Mã cuộc bỏ phiếu (tăng dần): phiếu gửi cho cuộc cũ bị bỏ. */
    public static int id;
    /** Người mở. */
    public static int initiator;
    /** Lối ra / vùng muốn tới. */
    public static int target;
    /** Số frame còn lại. */
    public static int timer;
    /** Bit theo slot: đã bỏ phiếu "Có" / "Không". */
    public static int yes;
    public static int no;
    /** Số frame còn lại không mở được cuộc mới. */
    public static int cooldown;
    /** Bit theo slot: người đang chờ ở lối ra dưới đáy map (đứng im tới khi có kết quả). */
    public static int parked;

    private CoopVote() {
    }

    /** Bắt đầu / thôi chơi nhiều người. */
    static void reset() {
        kind = NONE;
        id = 0;
        initiator = 0;
        target = 0;
        timer = 0;
        yes = 0;
        no = 0;
        cooldown = 0;
        parked = 0;
    }

    public static boolean active() {
        return kind != NONE;
    }

    /** Mở được cuộc mới: không có cuộc nào và hết thời gian chờ sau cuộc trước. */
    static boolean canStart() {
        return kind == NONE && cooldown == 0;
    }

    /** Người slot {@code slot} mở cuộc bỏ phiếu loại {@code type} tới {@code to}. */
    static void start(int type, int slot, int to) {
        kind = type;
        ++id;
        initiator = slot;
        target = to;
        timer = CoopConfig.voteTicks;
        yes = 1 << slot;
        no = 0;
    }

    /** Người slot {@code slot} đã bỏ phiếu cho cuộc đang diễn ra. */
    public static boolean voted(int slot) {
        return ((yes | no) >> slot & 1) != 0;
    }

    /** Phiếu của slot {@code slot} cho cuộc {@code voteId}; cuộc khác / đã bỏ phiếu thì bỏ. */
    static void cast(int slot, int voteId, boolean agree) {
        if (kind == NONE || voteId != id || voted(slot)) {
            return;
        }

        if (agree) {
            yes |= 1 << slot;
        } else {
            no |= 1 << slot;
        }
    }

    /** Kết quả hiện tại (không đổi gì); PENDING nếu chưa có kết quả hoặc không có cuộc nào. */
    static int check() {
        if (kind == NONE) {
            return PENDING;
        }

        if (!PlayerSlots.present[initiator]) {
            return CANCELLED;
        }

        int players = PlayerSlots.players;
        if (PlayerSlots.countPresent(yes) * 2 > players) {
            return PASSED;
        }

        if (timer <= 0 || (players - PlayerSlots.countPresent(no)) * 2 <= players) {
            return FAILED;
        }

        return PENDING;
    }

    /** Mỗi frame mô phỏng: đếm thời gian. */
    static void tick() {
        if (cooldown > 0) {
            --cooldown;
        }

        if (kind != NONE && timer > 0) {
            --timer;
        }
    }

    /** Kết thúc cuộc đang diễn ra; không thông qua thì bắt đầu thời gian chờ. */
    static void end(boolean passed) {
        kind = NONE;
        yes = 0;
        no = 0;
        timer = 0;
        cooldown = passed ? 0 : COOLDOWN;
    }

    /** Trạng thái mô phỏng trong snapshot ({@link Snapshot}): cùng một danh sách để ghi và đọc. */
    public static void snapshot(Snapshot s) {
        kind = s.i(kind);
        id = s.i(id);
        initiator = s.i(initiator);
        target = s.i(target);
        timer = s.i(timer);
        yes = s.i(yes);
        no = s.i(no);
        cooldown = s.i(cooldown);
        parked = s.i(parked);
    }
}
