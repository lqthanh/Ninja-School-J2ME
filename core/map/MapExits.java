package core.map;

import core.app.GameState;
import core.app.MapLoader;
import core.coop.Coop;
import core.coop.PlayerSlots;
import core.coop.Snapshot;
import core.player.Player;
import core.player.PlayerAction;
import core.quest.Skills;
import core.save.Save;
import core.ui.CoopUi;
import core.ui.MessageBox;
import core.ui.MessageType;

/**
 * Cửa ra của map hiện tại: đi ra mép map thì chuyển sang map khác.
 * Mỗi cửa gồm map đích (-1 = không có cửa) và vị trí xuất hiện (pixel) ở map đích.
 * Giá trị được gán bởi {@link MapConfig#load(int)}; field nào map không gán thì giữ giá trị cũ.
 */
public final class MapExits {
    /** Không có cửa ra ở hướng này. */
    public static final int NONE = -1;

    /** Đi ra mép trái. */
    public static int leftMap;
    public static int leftSpawnX;
    public static int leftSpawnY;

    /** Đi ra mép phải. */
    public static int rightMap;
    public static int rightSpawnX;
    public static int rightSpawnY;

    /** Đi ra mép phải khi đang ở thấp hơn {@link #rightLowerMinY} (thay cho cửa phải). */
    public static int rightLowerMap;
    public static int rightLowerSpawnX;
    public static int rightLowerSpawnY;
    public static int rightLowerMinY;

    /** Rơi xuống mép dưới. */
    public static int bottomMap;
    public static int bottomSpawnX;
    public static int bottomSpawnY;

    private MapExits() {
    }

    /** Lối ra (kết quả của {@link #exitAt()}): không ở lối ra nào. */
    public static final int EXIT_NONE = 0;
    public static final int EXIT_LEFT = 1;
    public static final int EXIT_RIGHT = 2;
    /** Mép phải, phía dưới ({@link #rightLowerMap}). */
    public static final int EXIT_RIGHT_LOWER = 3;
    public static final int EXIT_BOTTOM = 4;
    /** Mép phải dẫn tới map boss cuối khi chưa có kỹ năng ẩn thân: bị chặn. */
    public static final int EXIT_BLOCKED = 5;

    /** Nhân vật ra khỏi mép map có lối ra: giải phóng ảnh và chuyển map. Trả về true nếu đã chuyển. */
    public static boolean leaveAtEdge() {
        int exit = exitAt();
        if (exit == EXIT_NONE) {
            return false;
        }

        take(exit);
        return true;
    }

    /** Lối ra nhân vật đang được nạp vừa tới (EXIT_*), không đổi gì. */
    public static int exitAt() {
        if (Player.x < 0) {
            return leftMap != NONE ? EXIT_LEFT : EXIT_NONE;
        } else if (Player.x >= GameMap.pixelWidth - 24) {
            if (rightMap == NONE) {
                return EXIT_NONE;
            }

            if (!Skills.hide && rightMap == MapId.FINAL_BOSS) {
                return EXIT_BLOCKED;
            }

            return rightLowerMap != NONE && Player.y > rightLowerMinY ? EXIT_RIGHT_LOWER : EXIT_RIGHT;
        } else if (Player.y + Player.vy >= GameMap.pixelHeight && Player.action != PlayerAction.DEAD && bottomMap != NONE) {
            return EXIT_BOTTOM;
        }

        return EXIT_NONE;
    }

    /** Map đích của lối ra {@code exit}; -1 nếu không có. */
    public static int destination(int exit) {
        switch (exit) {
            case EXIT_LEFT:
                return leftMap;
            case EXIT_RIGHT:
                return rightMap;
            case EXIT_RIGHT_LOWER:
                return rightLowerMap;
            case EXIT_BOTTOM:
                return bottomMap;
            default:
                return NONE;
        }
    }

    /** Nhân vật đang được nạp đi qua lối ra {@code exit} (bị chặn thì bị đẩy lại, có thông báo). */
    public static void take(int exit) {
        switch (exit) {
            case EXIT_LEFT:
                MapLoader.releaseSprites();
                Player.checkpointX = Player.x = leftSpawnX - 1;
                Player.checkpointY = Player.y = leftSpawnY;
                Save.pendingSave = true;
                MapLoader.change(leftMap);
                break;
            case EXIT_BLOCKED:
                String text = "Khu vực phía trước rất nguy hiểm! Chỉ những người có thể ẩn thân có thể vào!";
                Player.x = GameMap.pixelWidth - 60;
                Player.action = PlayerAction.FALL;
                if (Coop.active) {
                    // Chỉ người vừa tới lối ra thấy thông báo; game không dừng.
                    if (PlayerSlots.current == Coop.me) {
                        CoopUi.notice(text);
                    }
                } else {
                    MessageBox.show(MessageType.LEVEL_UP);
                    MessageBox.setText(text);
                    GameState.current = GameState.MESSAGE;
                }
                break;
            case EXIT_RIGHT_LOWER:
                MapLoader.releaseSprites();
                Player.checkpointX = Player.x = rightLowerSpawnX;
                Player.checkpointY = Player.y = rightLowerSpawnY;
                Save.pendingSave = true;
                MapLoader.change(rightLowerMap);
                break;
            case EXIT_RIGHT:
                MapLoader.releaseSprites();
                Player.checkpointX = Player.x = rightSpawnX;
                Player.checkpointY = Player.y = rightSpawnY;
                Save.pendingSave = true;
                MapLoader.change(rightMap);
                break;
            case EXIT_BOTTOM:
                MapLoader.releaseSprites();
                Player.checkpointX = Player.x = bottomSpawnX;
                Player.checkpointY = Player.y = bottomSpawnY;
                Save.pendingSave = true;
                MapLoader.change(bottomMap);
                Player.action = PlayerAction.FALL;
                break;
        }
    }

    /**
     * Chơi nhiều người, đang bỏ phiếu: nhân vật đang được nạp tới lối ra {@code exit} (trái / phải)
     * đứng lại ở mép map.
     */
    public static void holdAtEdge(int exit) {
        if (exit == EXIT_LEFT) {
            Player.x = 0;
        } else {
            Player.x = GameMap.pixelWidth - 25;
        }

        Player.vx = 0;
    }

    /** Trạng thái mô phỏng trong snapshot ({@link Snapshot}): cùng một danh sách để ghi và đọc. */
    public static void snapshot(Snapshot s) {
        leftMap = s.i(leftMap);
        leftSpawnX = s.i(leftSpawnX);
        leftSpawnY = s.i(leftSpawnY);
        rightMap = s.i(rightMap);
        rightSpawnX = s.i(rightSpawnX);
        rightSpawnY = s.i(rightSpawnY);
        rightLowerMap = s.i(rightLowerMap);
        rightLowerSpawnX = s.i(rightLowerSpawnX);
        rightLowerSpawnY = s.i(rightLowerSpawnY);
        rightLowerMinY = s.i(rightLowerMinY);
        bottomMap = s.i(bottomMap);
        bottomSpawnX = s.i(bottomSpawnX);
        bottomSpawnY = s.i(bottomSpawnY);
    }
}
