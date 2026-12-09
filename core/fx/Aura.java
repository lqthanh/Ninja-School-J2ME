package core.fx;

import assets.Effect;
import java.io.IOException;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/** Hào quang nhấp nháy (khi biến hình, khi vật phẩm nhiệm vụ xuất hiện). Chỉ một cái. */
public final class Aura {
    public static final int DURATION = 30;

    public static Image[] sprites;
    private static int x;
    private static int y;
    /** Đếm frame từ 1, 0 = không hiển thị. */
    private static int timer;

    private Aura() {
    }

    public static void init() {
        if (sprites == null) {
            sprites = new Image[Effect.AURA_FRAME_COUNT];

            for (int i = 0; i < Effect.AURA_FRAME_COUNT; ++i) {
                try {
                    sprites[i] = Effect.loadAura(i);
                } catch (IOException ignored) {
                    // Không nạp được ảnh thì để null (giữ như bản gốc).
                }
            }
        }
    }

    public static void show(int px, int py) {
        timer = 1;
        x = px;
        y = py;
    }

    public static void update() {
        if (timer > 0 && ++timer > DURATION) {
            timer = 0;
        }
    }

    /** Nhấp nháy: 2 khung hình rồi 1 frame ẩn. */
    public static void draw(Graphics g) {
        int frame = timer % 3;
        if (timer != 0 && frame < 2) {
            g.drawImage(sprites[frame], x, y, Graphics.TOP | Graphics.HCENTER);
        }
    }
}
