package core.npc;

import assets.Npc;
import core.app.GameState;
import core.coop.Snapshot;
import core.map.MapId;
import javax.microedition.lcdui.Image;

/** Con chó chạy qua lại ở map 0 (trường). */
public final class Dog {
    public static boolean visible;
    public static int x;
    public static int y;
    /** Vận tốc ngang (1 hoặc -1), đổi chiều khi chạm {@link #minX}/{@link #maxX}. */
    public static int vx;
    private static int minX;
    private static int maxX;
    public static Image[] sprites;

    private Dog() {
    }

    public static void setup(int mapId) {
        visible = false;
        if (mapId == MapId.HIROSAKI_SCHOOL) {
            sprites = Npc.ensureDog(sprites);

            visible = true;
            x = 348;
            y = 408;
            vx = 1;
            minX = 252;
            maxX = 708;
        }
    }

    /** Con chó đi qua lại. */
    public static void update() {
        if (GameState.tick % 2 == 0 && ((x += vx) > maxX || x < minX)) {
            vx = -vx;
            x += vx;
        }
    }

    /** Trạng thái mô phỏng trong snapshot ({@link Snapshot}): cùng một danh sách để ghi và đọc. */
    public static void snapshot(Snapshot s) {
        visible = s.b(visible);
        x = s.i(x);
        y = s.i(y);
        vx = s.i(vx);
        minX = s.i(minX);
        maxX = s.i(maxX);
    }
}
