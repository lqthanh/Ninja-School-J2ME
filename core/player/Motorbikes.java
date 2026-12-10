package core.player;

import assets.Effect;
import core.app.GameState;
import core.coop.Snapshot;
import core.map.GameMap;
import core.map.MapId;
import core.map.TileFlags;
import core.util.Facing;
import javax.microedition.lcdui.Image;

/**
 * Xe mô tô trên map hiện tại. Mỗi map có tối đa một xe đỗ; nếu nhân vật đang cưỡi xe
 * ({@link Player#motorbike} khác -1) thì xe đó được mang sang map mới. Khi đang cưỡi,
 * vị trí xe bám theo nhân vật; khi xuống xe giữa không trung, xe rơi ({@link #falling}).
 */
public final class Motorbikes {
    public static int count;
    public static int[] x;
    public static int[] y;
    /** Hướng xe: 1 phải, -1 trái. */
    public static int[] facing;
    /** Khung hình (0..2). */
    public static int[] frame;
    /** 1 nếu xe đang rơi. */
    public static int[] falling;
    public static int[] vy;
    public static Image[] sprites;

    private Motorbikes() {
    }

    /** Đặt xe cho map. */
    public static void setup(int mapId) {
        count = 0;
        int riding = Player.motorbike == -1 ? 0 : 1;
        if ((mapId == MapId.HIROSAKI_SCHOOL || mapId == MapId.TRAINING_GROUND || mapId == MapId.WATAMARO_RIVER || mapId == MapId.KITAJIMA_FALLS || mapId == MapId.OROCHI_TEMPLE || mapId >= MapId.FIRST_SPECIAL) && riding == 1) {
            count = 1;
            alloc();
            place(0, Player.x, Player.y);
            Player.motorbike = 0;
            facing[Player.motorbike] = Player.facing;
        }

        if (mapId == MapId.KENSHIN_VILLAGE) {
            setupWithRidden(riding, 18, 12);
        }

        if (mapId == MapId.SAKURA_FOREST) {
            setupWithRidden(riding, 2, 9);
        }

        if (mapId == MapId.URA_BAMBOO_FOREST) {
            setupWithRidden(riding, 3, 6);
        }

        if (mapId == MapId.MISHIMA_FIELD) {
            setupWithRidden(riding, 12, 9);
        }

        if (mapId == MapId.IZUKO_GRAVEYARD) {
            setupWithRidden(riding, 3, 12);
        }

        if (mapId == MapId.KOJIN_SHRINE) {
            setupWithRidden(riding, 2, 11);
        }

        if (mapId == MapId.KAMO_SHRINE) {
            setupWithRidden(riding, 3, 12);
        }

        if (mapId == MapId.YAZAKA_SHRINE) {
            setupWithRidden(riding, 5, 6);
        }

        if (mapId == MapId.KOUJI_FOREST) {
            setupWithRidden(riding, 4, 8);
        }

        if (mapId == MapId.HAKATA_SPIKE_FOREST) {
            setupWithRidden(riding, 16, 11);
        }

        if (mapId == MapId.ITO_CLIFF) {
            setupWithRidden(riding, 18, 7);
        }

        if (mapId == MapId.TAIRA_VALLEY) {
            setupWithRidden(riding, 1, 11);
        }

        if (mapId == MapId.SANZU_HAMLET) {
            setupWithRidden(riding, 7, 11);
        }

        if (mapId == MapId.OROCHI_ENTRANCE) {
            setupWithRidden(riding, 14, 12);
        }
    }

    /** Đặt một xe đỗ ở ô (tileX, tileY); nếu đang cưỡi xe thì thêm xe đang cưỡi làm xe thứ 2. */
    private static void setupWithRidden(int riding, int tileX, int tileY) {
        count = riding + 1;
        alloc();
        place(0, tileX, tileY);
        if (riding == 1) {
            place(1, Player.x, Player.y);
            Player.motorbike = 1;
            facing[Player.motorbike] = Player.facing;
        }
    }

    private static void alloc() {
        try {
            sprites = Effect.ensureMotorbike(sprites);
        } catch (Exception ignored) {
            // Không nạp được thì giữ ảnh cũ (giữ như bản gốc).
        }

        x = new int[count];
        y = new int[count];
        facing = new int[count];
        frame = new int[count];
        falling = new int[count];
        vy = new int[count];
    }

    /**
     * Đặt xe i ở ô (tileX, tileY). Khi mang xe đang cưỡi sang map mới, hàm được gọi với tọa độ
     * pixel của nhân vật (lỗi gốc, vô hại vì vị trí xe bám theo nhân vật mỗi frame).
     */
    private static void place(int i, int tileX, int tileY) {
        x[i] = tileX * GameMap.TILE_SIZE + 12;
        y[i] = tileY * GameMap.TILE_SIZE;
        frame[i] = 0;
        facing[i] = Facing.RIGHT;
    }

    /** Co-op: thêm một xe riêng cho đồng đội đang cưỡi, ở (px, py) hướng {@code bikeFacing}; trả về chỉ số xe. */
    public static int add(int px, int py, int bikeFacing) {
        try {
            sprites = Effect.ensureMotorbike(sprites);
        } catch (Exception ignored) {
            // Không nạp được thì giữ ảnh cũ (như alloc).
        }

        int i = count;
        resize(count + 1);
        x[i] = px;
        y[i] = py;
        facing[i] = bikeFacing;
        return i;
    }

    /** Co-op: bỏ các xe từ chỉ số {@code n} trở đi (các xe đã thêm bằng {@link #add}). */
    public static void truncate(int n) {
        if (n < count) {
            resize(n);
        }
    }

    private static void resize(int n) {
        x = copyOf(x, n);
        y = copyOf(y, n);
        facing = copyOf(facing, n);
        frame = copyOf(frame, n);
        falling = copyOf(falling, n);
        vy = copyOf(vy, n);
        count = n;
    }

    /** {@code n} phần tử đầu của mảng xe; phần thêm mới là 0. Chỉ chép trong {@link #count} xe hiện có. */
    private static int[] copyOf(int[] a, int n) {
        int[] b = new int[n];
        if (a != null) {
            System.arraycopy(a, 0, b, 0, Math.min(Math.min(n, count), a.length));
        }

        return b;
    }

    /** Xe máy: khung hình của xe đang chở nhân vật, xe đang rơi thì rơi tới khi chạm đất. */
    public static void update() {
        for (int i = 0; i < count; ++i) {
            if (i == Player.motorbike) {
                animateRidden(i);
            }

            if (falling[i] == 1) {
                y[i] += vy[i];
                if (vy[i] < 20) {
                    vy[i]++;
                }

                if (y[i] >= GameMap.pixelHeight || GameMap.hasFlag(x[i], y[i], TileFlags.SOLID)) {
                    vy[i] = 0;
                    falling[i] = 0;
                    y[i] = GameMap.alignToTileY(y[i]);
                }
            }
        }
    }

    /** Khung hình của xe {@code i} đang chở nhân vật đang được nạp. */
    public static void animateRidden(int i) {
        if (Player.actionTimer > 1) {
            frame[i] = 2;
        } else if (GameState.tick % 8 > 3) {
            frame[i] = 1;
        } else {
            frame[i] = 0;
        }
    }

    /** Trạng thái mô phỏng trong snapshot ({@link Snapshot}): cùng một danh sách để ghi và đọc. */
    public static void snapshot(Snapshot s) {
        count = s.i(count);
        x = s.ints(x);
        y = s.ints(y);
        facing = s.ints(facing);
        frame = s.ints(frame);
        falling = s.ints(falling);
        vy = s.ints(vy);
    }
}
