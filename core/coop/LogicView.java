package core.coop;

import core.map.GameMap;
import core.render.Camera;
import core.render.Viewport;

/**
 * Khung nhìn logic khi chơi nhiều người: mỗi nhân vật có một camera kích thước cố định
 * ({@link #WIDTH} x {@link #HEIGHT}), cùng một camera cutscene dùng chung khi camera không đi theo
 * nhân vật ({@link Camera#followsPlayer} là false).
 *
 * <p>Code gốc dùng camera và cỡ màn hình của máy trong cả phần logic (đạn ra khỏi màn hình thì biến
 * mất, nhân vật rơi khỏi đáy màn hình thì chết, cô gái đuổi theo khi ra khỏi màn hình, lệnh camera
 * của cutscene...). Khi chơi nhiều người, mỗi máy có cỡ màn hình và nhân vật riêng, nên phần logic
 * dùng các camera ở đây (giống nhau trên mọi máy); {@link Camera} chỉ còn là camera vẽ của máy này.
 */
public final class LogicView {
    /** Cỡ khung nhìn logic: màn hình 240 x 320 trừ HUD 50. */
    public static final int WIDTH = 240;
    public static final int HEIGHT = 270;
    private static final int CENTER_X = WIDTH >> 1;
    private static final int CENTER_Y = HEIGHT >> 1;
    /** Như {@link Camera#offsetY} và {@link Camera#leadX} với cỡ khung nhìn logic. */
    private static final int OFFSET_Y = 3 * HEIGHT / 4;
    private static final int LEAD_X = WIDTH / 6;

    /** Camera của từng nhân vật (góc trên trái, đích, phần lẻ 1/16 pixel). */
    private static int[] x;
    private static int[] y;
    private static int[] subX;
    private static int[] subY;
    /** Camera cutscene. */
    private static int cutX;
    private static int cutY;
    private static int cutTargetX;
    private static int cutTargetY;
    private static int cutSubX;
    private static int cutSubY;
    /** Giới hạn góc trên trái để khung nhìn không ra ngoài map. */
    private static int maxX;
    private static int maxY;

    /** Giá trị của camera vẽ trong lúc {@link #enter(int)}. */
    private static int savedCameraX;
    private static int savedCameraY;
    private static int savedViewWidth;
    private static int savedViewHeight;

    private LogicView() {
    }

    /** Tạo camera cho {@code n} nhân vật, đặt theo vị trí hiện tại ({@link #reset()}). */
    static void create(int n) {
        x = new int[n];
        y = new int[n];
        subX = new int[n];
        subY = new int[n];
        reset();
    }

    static void clear() {
        x = null;
        y = null;
        subX = null;
        subY = null;
    }

    /**
     * Đặt camera của mỗi nhân vật ngay tại vị trí nhân vật (như {@link Viewport#setup()}), camera
     * cutscene trùng camera nhân vật neo. Gọi khi bắt đầu chơi nhiều người và khi nạp map xong.
     */
    static void reset() {
        PlayerSlots.storeCurrent();
        maxX = (GameMap.width - 1) * GameMap.TILE_SIZE - WIDTH;
        maxY = (GameMap.height - 1) * GameMap.TILE_SIZE - HEIGHT;
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            x[slot] = clampX(targetX(slot));
            y[slot] = clampY(targetY(slot));
            subX[slot] = 0;
            subY[slot] = 0;
        }

        copyAnchorToCut();
    }

    /**
     * Thay {@link Camera#update()} trong phần logic: camera đi theo nhân vật thì trượt về phía nhân
     * vật (như camera gốc, không rung); không thì camera cutscene trượt về đích của nó và mọi camera
     * nhân vật trùng camera cutscene.
     */
    static void update() {
        PlayerSlots.storeCurrent();
        if (Camera.followsPlayer) {
            for (int slot = 0; slot < PlayerSlots.count; ++slot) {
                int tx = targetX(slot);
                int ty = targetY(slot);
                if (x[slot] != tx || y[slot] != ty) {
                    subX[slot] += tx - x[slot] << 2;
                    x[slot] = clampX(x[slot] + (subX[slot] >> 4));
                    subX[slot] &= 15;
                    subY[slot] += ty - y[slot] << 2;
                    y[slot] = clampY(y[slot] + (subY[slot] >> 4));
                    subY[slot] &= 15;
                }
            }

            copyAnchorToCut();
            return;
        }

        if (cutX != cutTargetX || cutY != cutTargetY) {
            cutSubX += cutTargetX - cutX << 2;
            cutX = clampX(cutX + (cutSubX >> 4));
            cutSubX &= 15;
            cutSubY += cutTargetY - cutY << 2;
            cutY = clampY(cutY + (cutSubY >> 4));
            cutSubY &= 15;
        }

        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            x[slot] = cutX;
            y[slot] = cutY;
            subX[slot] = cutSubX;
            subY[slot] = cutSubY;
        }
    }

    // =====================================================================================
    // Đọc khung nhìn (thay camera của máy trong phần logic)

    /** Điểm (px, py) nằm trong khung nhìn của ít nhất một nhân vật. */
    public static boolean inAny(int px, int py) {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (PlayerSlots.present[slot] && px >= x[slot] && px <= x[slot] + WIDTH && py >= y[slot] && py <= y[slot] + HEIGHT) {
                return true;
            }
        }

        return false;
    }

    /** {@code py} thấp hơn đáy khung nhìn của mọi nhân vật quá {@code margin} pixel. */
    public static boolean belowAll(int py, int margin) {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (PlayerSlots.present[slot] && py <= y[slot] + HEIGHT + margin) {
                return false;
            }
        }

        return true;
    }

    /** Đáy khung nhìn của nhân vật {@code slot}. */
    public static int bottom(int slot) {
        return y[slot] + HEIGHT;
    }

    /** Cạnh phải khung nhìn của nhân vật {@code slot}. */
    public static int right(int slot) {
        return x[slot] + WIDTH;
    }

    /**
     * Cho code gốc đọc {@link Camera#x} / {@link Camera#y} / {@link Viewport#viewWidth} /
     * {@link Viewport#viewHeight} là khung nhìn logic của nhân vật {@code slot}, tới {@link #exit()}.
     */
    static void enter(int slot) {
        savedCameraX = Camera.x;
        savedCameraY = Camera.y;
        savedViewWidth = Viewport.viewWidth;
        savedViewHeight = Viewport.viewHeight;
        Camera.x = x[slot];
        Camera.y = y[slot];
        Viewport.viewWidth = WIDTH;
        Viewport.viewHeight = HEIGHT;
    }

    /** Trả lại camera vẽ sau {@link #enter(int)}. */
    static void exit() {
        Camera.x = savedCameraX;
        Camera.y = savedCameraY;
        Viewport.viewWidth = savedViewWidth;
        Viewport.viewHeight = savedViewHeight;
    }

    // =====================================================================================
    // Lệnh camera của cutscene (thay phần dùng Camera / Viewport của code gốc)

    /** Lệnh "nhảy camera": tâm khung nhìn tới (px, py) ngay. */
    public static void cutJump(int px, int py) {
        cutX = cutTargetX = clampX(px - CENTER_X);
        cutY = cutTargetY = clampY(py - CENTER_Y);
    }

    /** Lệnh "lia camera": tâm khung nhìn trượt dần tới (px, py). */
    public static void cutPan(int px, int py) {
        cutTargetX = clampX(px - CENTER_X);
        cutTargetY = clampY(py - CENTER_Y);
    }

    /** Lệnh "cuộn xuống" 2 pixel; trả về true khi tâm khung nhìn đã xuống quá {@code py}. */
    public static boolean cutScrollDown(int py) {
        cutTargetY = cutY += 2;
        return cutY > py - CENTER_Y;
    }

    /** Lệnh "cuộn sang trái" 2 pixel; trả về true khi tâm khung nhìn đã sang quá {@code px}. */
    public static boolean cutScrollLeft(int px) {
        cutTargetX = cutX -= 2;
        return cutX < px - CENTER_X;
    }

    // =====================================================================================
    // Camera vẽ của máy

    /**
     * Camera vẽ khi camera không đi theo nhân vật: cùng tâm với camera cutscene (cỡ màn hình máy khác
     * cỡ khung nhìn logic).
     */
    static void placeCameraOnCut() {
        Camera.x = cutX + CENTER_X - Viewport.viewCenterX;
        Camera.y = cutY + CENTER_Y - Viewport.viewCenterY;
        Camera.clampPosition();
        Camera.targetX = Camera.x;
        Camera.targetY = Camera.y;
    }

    private static int targetX(int slot) {
        return PlayerSlots.x[slot] - CENTER_X + LEAD_X * PlayerSlots.facing[slot];
    }

    private static int targetY(int slot) {
        return PlayerSlots.y[slot] - OFFSET_Y;
    }

    private static void copyAnchorToCut() {
        cutX = cutTargetX = x[Coop.anchor];
        cutY = cutTargetY = y[Coop.anchor];
        cutSubX = subX[Coop.anchor];
        cutSubY = subY[Coop.anchor];
    }

    private static int clampX(int value) {
        return value < 0 ? 0 : value > maxX ? maxX : value;
    }

    private static int clampY(int value) {
        return value < 0 ? 0 : value > maxY ? maxY : value;
    }

    /** Trạng thái mô phỏng trong snapshot ({@link Snapshot}): cùng một danh sách để ghi và đọc. */
    public static void snapshot(Snapshot s) {
        x = s.ints(x);
        y = s.ints(y);
        subX = s.ints(subX);
        subY = s.ints(subY);
        cutX = s.i(cutX);
        cutY = s.i(cutY);
        cutTargetX = s.i(cutTargetX);
        cutTargetY = s.i(cutTargetY);
        cutSubX = s.i(cutSubX);
        cutSubY = s.i(cutSubY);
        maxX = s.i(maxX);
        maxY = s.i(maxY);
    }
}
