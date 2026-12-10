package core.ui;

import assets.FontGraph;
import core.input.Input;
import core.net.NetSession;
import core.render.Viewport;
import javax.microedition.lcdui.Graphics;

/**
 * Màn hình chơi mạng (GameState.NET): đang kết nối, sảnh chờ dữ liệu game (danh sách người chơi), báo
 * lỗi / mất kết nối. Phím mềm trái: hủy / về menu chính.
 */
public final class NetScreen {
    private static final String[] STATE_LABELS = {"đang vào", "đang chơi", "mất kết nối"};

    private NetScreen() {
    }

    /**
     * Một frame: xử lý gói của server (sảnh), phím mềm trái về menu chính. Đọc thẳng bàn phím của máy
     * (mất kết nối giữa game thì phím của nhân vật đang được nạp không phải bàn phím).
     */
    public static void update() {
        NetSession.updateLobby();
        if (Input.devicePressed[Input.KEY_SOFT_LEFT]) {
            for (int i = 0; i < Input.KEY_COUNT; ++i) {
                Input.devicePressed[i] = false;
                Input.deviceHeld[i] = false;
            }

            NetSession.backToMenu();
        }
    }

    public static void draw(Graphics g) {
        int w = Viewport.screenWidth;
        int h = Viewport.screenHeight;
        g.translate(-g.getTranslateX(), -g.getTranslateY());
        g.setClip(0, 0, w, h);
        g.setColor(0);
        g.fillRect(0, 0, w, h);
        g.setColor(10275899);
        g.fillRect(0, 22, w, 1);
        FontGraph.drawBold(g, "Chơi mạng", w >> 1, 5, FontGraph.ALIGN_CENTER);
        int y = 30;
        if (NetSession.message != null) {
            String[] lines = FontGraph.wrapRegularText(NetSession.message, w - 16);
            for (int i = 0; i < lines.length; ++i) {
                FontGraph.drawRegular(g, lines[i], 8, y);
                y += 14;
            }

            y += 6;
        }

        String[] names = NetSession.names;
        int[] states = NetSession.playerStates;
        if (names != null && NetSession.state == NetSession.WAITING) {
            FontGraph.drawBold(g, "Người chơi:", 8, y, FontGraph.ALIGN_LEFT);
            y += 16;
            for (int s = 0; s < names.length && y < h - 30; ++s) {
                if (names[s] != null) {
                    int st = states[s] >= 0 && states[s] < STATE_LABELS.length ? states[s] : 0;
                    String line = (s + 1) + ". " + names[s] + " (" + STATE_LABELS[st] + ")" + (s == NetSession.slot ? " *" : "");
                    FontGraph.drawRegular(g, line, 8, y);
                    y += 14;
                }
            }
        }

        FontGraph.drawBold(g, NetSession.state == NetSession.FAILED ? "Về menu" : "Hủy", 4, h - 18, FontGraph.ALIGN_LEFT);
    }
}
