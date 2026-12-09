package core.coop;

import assets.FontGraph;
import core.app.GameState;
import core.player.PlayerStats;
import core.render.Camera;
import core.render.HeroSprites;
import core.render.Viewport;
import javax.microedition.lcdui.Graphics;

/** Phần vẽ riêng của chế độ nhiều người: đồng đội trên map và thanh HP / MP của đồng đội. */
public final class CoopView {
    /** Tư thế ẩn thân (nhấp nháy), như nhân vật của máy này. */
    private static final int POSE_HIDDEN = 25;
    private static final int POSE_HIDDEN_BLINK = 26;

    /** Thanh HP / MP của đồng đội ở góc trên bên phải. */
    private static final int BAR_WIDTH = 30;
    private static final int BAR_TOP = 22;
    private static final int BAR_ROW_HEIGHT = 9;

    private CoopView() {
    }

    /** Vẽ các đồng đội (mọi slot trừ nhân vật của máy này) kèm số thứ tự trên đầu. Gọi khi đã dịch theo camera. */
    public static void drawTeammates(Graphics g) {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot == Coop.LOCAL) {
                continue;
            }

            int x = PlayerSlots.x[slot];
            int y = PlayerSlots.y[slot];
            int width = PlayerSlots.width[slot];
            int height = PlayerSlots.height[slot];
            if (x + width < Camera.x || x - width > Camera.x + Viewport.viewWidth || y < Camera.y || y - height > Camera.y + Viewport.viewHeight) {
                continue;
            }

            int pose = PlayerSlots.pose[slot];
            if (PlayerSlots.hidden[slot]) {
                pose = GameState.tick % 20 > 2 ? POSE_HIDDEN : POSE_HIDDEN_BLINK;
            }

            HeroSprites.drawHero(g, PlayerSlots.headImages(slot), x, y, pose, PlayerSlots.facing[slot], PlayerSlots.slashEffect[slot]);
            FontGraph.drawSmall(g, String.valueOf(slot + 1), FontGraph.SMALL_YELLOW, x, y - height - 18, FontGraph.ALIGN_CENTER);
        }
    }

    /** Vẽ thanh HP (đỏ) / MP (xanh) của từng đồng đội ở góc trên bên phải màn hình; giữ nguyên phép dịch của g. */
    public static void drawTeamBars(Graphics g) {
        int translateX = g.getTranslateX();
        int translateY = g.getTranslateY();
        g.translate(-translateX, -translateY);
        int left = Viewport.viewWidth - BAR_WIDTH - 4;
        int row = 0;
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot == Coop.LOCAL) {
                continue;
            }

            int top = BAR_TOP + row * BAR_ROW_HEIGHT;
            FontGraph.drawSmall(g, String.valueOf(slot + 1), FontGraph.SMALL_YELLOW, left - 2, top - 1, FontGraph.ALIGN_RIGHT);
            g.setColor(0);
            g.fillRect(left - 1, top - 1, BAR_WIDTH + 2, 7);
            g.setColor(16711680);
            g.fillRect(left, top, barWidth(PlayerSlots.hp[slot], PlayerStats.maxHp), 2);
            g.setColor(255);
            g.fillRect(left, top + 3, barWidth(PlayerSlots.mp[slot], PlayerStats.maxMp), 2);
            ++row;
        }

        g.translate(translateX, translateY);
    }

    private static int barWidth(int value, int max) {
        if (max <= 0 || value <= 0) {
            return 0;
        }

        return value >= max ? BAR_WIDTH : value * BAR_WIDTH / max;
    }
}
