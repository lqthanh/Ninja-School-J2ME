package core.ui;

import assets.FontGraph;
import assets.Sound;
import core.app.App;
import core.app.GameState;
import core.coop.Coop;
import core.coop.CoopCommands;
import core.coop.CoopConfig;
import core.coop.CoopVote;
import core.coop.PlayerSlots;
import core.input.Input;
import core.map.GameMap;
import core.map.MapExits;
import core.net.LocalInput;
import core.net.NetSession;
import core.player.PlayerAction;
import core.render.HeroSprites;
import core.render.Viewport;
import core.story.Cutscene;
import javax.microedition.lcdui.Graphics;

/**
 * Giao diện riêng của máy này khi chơi nhiều người: menu trong game, túi đồ, bản đồ thế giới, cửa
 * hàng và hộp thông báo. Khác chơi đơn, game không dừng khi mở giao diện: {@link GameState#current}
 * vẫn là PLAYING, giao diện được vẽ đè lên màn chơi, và trong lúc mở nhân vật của máy đứng yên (phím
 * của máy chỉ đi vào giao diện). Những gì đổi trạng thái chung (dùng bình thuốc, mua hàng, lưu,
 * chuyển vùng) được gửi thành lệnh ({@link CoopCommands}).
 *
 * <p>Thứ tự ưu tiên (lớp trên nhận phím trước và được vẽ sau cùng):
 * <ol>
 * <li>thông báo của game ({@link #notice}: lên cấp, trọng thương, kết quả lệnh...), hiện đè lên màn
 * hình đang mở, đóng thì quay lại màn hình đó; các thông báo đến sau xếp hàng chờ;</li>
 * <li>màn hình đang mở ({@link #screen}) cùng hộp thông báo của chính nó (xác nhận chuyển vùng...).</li>
 * </ol>
 * Trên cùng là thanh bỏ phiếu ({@link CoopVote}): khi máy chưa bỏ phiếu, phím mềm trái / phải là "Có" /
 * "Không" (trước mọi màn hình); các phím khác vẫn điều khiển nhân vật / màn hình như thường.
 *
 * <p>Các màn hình dùng lại code chơi đơn: trong lúc xử lý phím, {@link GameState#current} tạm được
 * gán bằng màn hình đang mở, và phím của nhân vật đang được nạp tạm là phím của máy.
 */
public final class CoopUi {
    /** Số thông báo chờ tối đa; thêm nữa thì bỏ. */
    private static final int MAX_NOTICES = 4;

    /** Màn hình đang mở (GameState.GAME_MENU, INVENTORY, WORLD_MAP, SHOP, MESSAGE); 0 nếu không mở gì. */
    public static int screen;
    /** Màn hình nằm dưới hộp thông báo khi {@link #screen} là MESSAGE (0: màn chơi). */
    private static int under;
    /** Hộp thông báo đang mở là thông báo của game (không phải hộp của màn hình bên dưới). */
    private static boolean noticeShown;
    /** Thông báo của game đang chờ: loại hộp (MessageType) và nội dung (null: nội dung mặc định). */
    private static int[] noticeTypes;
    private static String[] noticeTexts;
    private static int noticeCount;
    /** Mã cuộc bỏ phiếu máy này vừa gửi phiếu (phiếu chưa tới mô phỏng); 0: chưa gửi. */
    private static int sentVote;

    private CoopUi() {
    }

    /** Đang mở giao diện (nhân vật của máy đứng yên, phím của máy đi vào giao diện). */
    public static boolean isOpen() {
        return screen != 0;
    }

    /** Bắt đầu / thôi chơi nhiều người: đóng mọi thứ, bỏ thông báo đang chờ. */
    public static void reset() {
        close();
        screen = 0;
        under = 0;
        noticeShown = false;
        noticeTypes = null;
        noticeTexts = null;
        noticeCount = 0;
        sentVote = 0;
    }

    /** Thông báo của game với nội dung {@code text}, nút OK. */
    public static void notice(String text) {
        notice(MessageType.LEVEL_UP, text);
    }

    /** Thông báo của game loại {@code type} (MessageType), nội dung {@code text} (null: mặc định). */
    public static void notice(int type, String text) {
        if (noticeTypes == null) {
            noticeTypes = new int[MAX_NOTICES];
            noticeTexts = new String[MAX_NOTICES];
        }

        if (noticeCount < MAX_NOTICES) {
            noticeTypes[noticeCount] = type;
            noticeTexts[noticeCount] = text;
            ++noticeCount;
        }
    }

    /** Mở cửa hàng cho nhân vật của máy (vừa nói chuyện với người bán hàng). */
    public static void openShop(int mode) {
        if (screen == 0) {
            ShopScreen.openLocal(mode);
            screen = GameState.SHOP;
        }
    }

    /**
     * Đóng màn hình đang mở (đổi map: bản đồ, cửa hàng... không còn đúng nữa). Thông báo của game
     * đang hiện thì vẫn hiện, đóng nó thì quay về màn chơi.
     */
    public static void close() {
        int base = screen == GameState.MESSAGE ? under : screen;
        if (base == GameState.WORLD_MAP) {
            WorldMap.close();
        } else if (base == GameState.SHOP) {
            ShopScreen.release();
        }

        if (noticeShown) {
            under = 0;
        } else if (screen != 0) {
            screen = 0;
            under = 0;
            UiFrame.release();
            Hud.dirty = true;
        }
    }

    /**
     * Mỗi frame chơi, trước mô phỏng: hiện thông báo đang chờ, xử lý phím của máy cho giao diện đang
     * mở (phím mềm trái mở menu). Giao diện đang mở thì phím của máy bị xóa sau đó.
     */
    public static void update() {
        updateVote();
        showNextNotice();
        if (screen == 0) {
            if (Input.devicePressed[Input.KEY_SOFT_LEFT]) {
                Input.devicePressed[Input.KEY_SOFT_LEFT] = false;
                if (canOpenMenu()) {
                    GameMenu.open();
                    screen = GameState.GAME_MENU;
                    clearDeviceKeys();
                }
            }

            return;
        }

        boolean[] held = Input.held;
        boolean[] pressed = Input.pressed;
        Input.held = Input.deviceHeld;
        Input.pressed = Input.devicePressed;
        int before = screen;
        GameState.current = screen;
        updateScreen();
        screen = GameState.current == GameState.PLAYING ? 0 : GameState.current;
        GameState.current = GameState.PLAYING;
        Input.held = held;
        Input.pressed = pressed;
        if (screen == GameState.MESSAGE && before != GameState.MESSAGE) {
            under = before;
        }

        if (screen == 0) {
            Hud.dirty = true;
        }

        clearDeviceKeys();
    }

    /** Máy này cần bỏ phiếu: có cuộc bỏ phiếu, nhân vật của máy chưa bỏ phiếu và chưa gửi phiếu. */
    public static boolean voteNeeded() {
        return CoopVote.active() && PlayerSlots.present[Coop.me] && !CoopVote.voted(Coop.me) && sentVote != CoopVote.id;
    }

    /** Phím mềm trái / phải: gửi phiếu "Có" / "Không" (phím không đi tiếp vào game / màn hình). */
    private static void updateVote() {
        if (!voteNeeded()) {
            return;
        }

        boolean agree = Input.devicePressed[Input.KEY_SOFT_LEFT];
        if (agree || Input.devicePressed[Input.KEY_SOFT_RIGHT]) {
            LocalInput.command(CoopCommands.VOTE, CoopVote.id, agree ? 1 : 0, 0);
            sentVote = CoopVote.id;
        }

        Input.devicePressed[Input.KEY_SOFT_LEFT] = false;
        Input.devicePressed[Input.KEY_SOFT_RIGHT] = false;
        Input.deviceHeld[Input.KEY_SOFT_LEFT] = false;
        Input.deviceHeld[Input.KEY_SOFT_RIGHT] = false;
    }

    /** Menu mở được khi không có cutscene và nhân vật của máy không đang đọc lời thoại. */
    private static boolean canOpenMenu() {
        if (Cutscene.playing) {
            return false;
        }

        return !Dialogue.visible || Coop.npcTalk && Coop.talker != Coop.me;
    }

    private static void clearDeviceKeys() {
        for (int i = 0; i < Input.KEY_COUNT; ++i) {
            Input.deviceHeld[i] = false;
            Input.devicePressed[i] = false;
        }
    }

    private static void showNextNotice() {
        if (noticeShown || noticeCount == 0 || screen == GameState.MESSAGE) {
            return;
        }

        under = screen;
        noticeShown = true;
        MessageBox.show(noticeTypes[0]);
        if (noticeTexts[0] != null) {
            MessageBox.setText(noticeTexts[0]);
        }

        --noticeCount;
        for (int i = 0; i < noticeCount; ++i) {
            noticeTypes[i] = noticeTypes[i + 1];
            noticeTexts[i] = noticeTexts[i + 1];
        }

        noticeTexts[noticeCount] = null;
        screen = GameState.MESSAGE;
    }

    /** Một frame của màn hình đang mở; màn hình mới (hoặc PLAYING nếu đóng) ghi vào GameState.current. */
    private static void updateScreen() {
        switch (screen) {
            case GameState.GAME_MENU:
                updateMenu();
                break;
            case GameState.INVENTORY:
                InventoryScreen.update();
                break;
            case GameState.WORLD_MAP:
                if (WorldMap.update() == WorldMap.RESULT_CLOSE) {
                    GameState.current = GameState.PLAYING;
                }
                break;
            case GameState.SHOP:
                if (ShopScreen.update() == ShopScreen.RESULT_CLOSE) {
                    GameState.current = GameState.PLAYING;
                }
                break;
            case GameState.MESSAGE:
                updateMessage();
                break;
        }
    }

    private static void updateMenu() {
        switch (GameMenu.update()) {
            case GameMenu.RESULT_CLOSE:
                UiFrame.release();
                GameState.current = GameState.PLAYING;
                break;
            case GameMenu.ITEM_USE_ITEM:
                InventoryScreen.open();
                GameState.current = GameState.INVENTORY;
                break;
            case GameMenu.ITEM_WORLD_MAP:
                WorldMap.open(GameMap.id);
                GameState.current = GameState.WORLD_MAP;
                break;
            case GameMenu.ITEM_MUSIC:
                Sound.setEnabled(Sound.disabled, GameMap.id);
                break;
            case GameMenu.ITEM_SAVE:
                LocalInput.command(CoopCommands.SAVE, 0, 0, 0);
                UiFrame.release();
                GameState.current = GameState.PLAYING;
                break;
            case GameMenu.ITEM_EXIT:
                if (NetSession.online()) {
                    // Chơi mạng: rời phiên, về menu chính (ở vòng lặp game, sau giao diện).
                    NetSession.requestLeave();
                    UiFrame.release();
                    GameState.current = GameState.PLAYING;
                    break;
                }

                PlayerSlots.storeCurrent();
                if (PlayerSlots.action[Coop.me] != PlayerAction.STAND) {
                    MessageBox.show(MessageType.GAME_NOTICE);
                    MessageBox.setText("Bạn chỉ có thể thoát khi nhân vật đang đứng yên.");
                    GameState.current = GameState.MESSAGE;
                } else {
                    App.running = false;
                }
                break;
        }
    }

    private static void updateMessage() {
        int result = MessageBox.update();
        if (result == MessageBox.RESULT_NONE) {
            return;
        }

        if (noticeShown) {
            noticeShown = false;
            if (under == 0) {
                UiFrame.release();
                GameState.current = GameState.PLAYING;
            } else {
                GameState.current = under;
            }
        } else if (result == MessageBox.RESULT_LEFT) {
            if (MessageBox.type == MessageType.TRAVEL_CONFIRM) {
                // Đủ tiền hay không do lệnh quyết định; đổi map thì bản đồ được đóng.
                LocalInput.command(CoopCommands.TRAVEL, WorldMap.selected, 0, 0);
                GameState.current = GameState.WORLD_MAP;
            } else {
                MessageBox.onConfirmed();
            }
        } else if (MessageBox.type == MessageType.TRAVEL_CONFIRM) {
            GameState.current = GameState.WORLD_MAP;
        }
    }

    /** Vẽ giao diện đang mở đè lên màn chơi (nhân vật của máy đang được nạp). */
    public static void draw(Graphics g) {
        if (screen != 0) {
            drawScreen(g);
        }

        if (CoopVote.active()) {
            drawVote(g);
        }

        if (NetSession.reconnecting) {
            drawReconnect(g);
        }
    }

    /** Khung giữa màn hình khi mất kết nối, đang tự nối lại (game đứng). */
    private static void drawReconnect(Graphics g) {
        g.translate(-g.getTranslateX(), -g.getTranslateY());
        g.setClip(0, 0, Viewport.screenWidth, Viewport.screenHeight);
        int height = 37;
        int y = (Viewport.screenHeight - height) / 2;
        g.setColor(0);
        g.fillRect(0, y, Viewport.screenWidth, height);
        g.setColor(10275899);
        g.fillRect(0, y, Viewport.screenWidth, 1);
        g.fillRect(0, y + height - 1, Viewport.screenWidth, 1);
        FontGraph.drawBold(g, "Mất kết nối", Viewport.viewCenterX, y + 3, FontGraph.ALIGN_CENTER);
        FontGraph.drawBold(g, "Nối lại... " + NetSession.reconnectSeconds() + "s", Viewport.viewCenterX, y + 19, FontGraph.ALIGN_CENTER);
    }

    private static void drawScreen(Graphics g) {
        int base = screen == GameState.MESSAGE ? under : screen;
        g.translate(-g.getTranslateX(), -g.getTranslateY());
        g.setClip(0, 0, Viewport.screenWidth, Viewport.screenHeight);
        switch (base) {
            case GameState.GAME_MENU:
                GameMenu.draw(g, Hud.weaponIcons[0]);
                break;
            case GameState.WORLD_MAP:
                WorldMap.draw(g, HeroSprites.heads[0], Hud.weaponIcons[0]);
                break;
            case GameState.INVENTORY:
                InventoryScreen.drawWithHud(g);
                break;
            case GameState.SHOP:
                ShopScreen.drawWithHud(g);
                break;
        }

        if (screen == GameState.MESSAGE) {
            g.translate(-g.getTranslateX(), -g.getTranslateY());
            g.setClip(0, 0, Viewport.screenWidth, Viewport.screenHeight);
            MessageBox.draw(g);
        }
    }

    /** Thanh bỏ phiếu ở đầu màn hình (dưới dòng thông báo nếu có). */
    private static void drawVote(Graphics g) {
        g.translate(-g.getTranslateX(), -g.getTranslateY());
        g.setClip(0, 0, Viewport.screenWidth, Viewport.screenHeight);
        boolean needed = voteNeeded();
        int y = Notice.visible ? 21 : 0;
        int height = needed ? 53 : 37;
        g.setColor(0);
        g.fillRect(0, y, Viewport.screenWidth, height);
        g.setColor(10275899);
        g.fillRect(0, y + height - 1, Viewport.screenWidth, 1);
        int map = CoopVote.kind == CoopVote.TRAVEL ? CoopVote.target : MapExits.destination(CoopVote.target);
        String place = WorldMap.areaName(map);
        FontGraph.drawBold(g, playerName(CoopVote.initiator) + ": tới " + (place != null ? place : "map khác") + "?", Viewport.viewCenterX, y + 3,
                FontGraph.ALIGN_CENTER);
        FontGraph.drawBold(g, "Có " + PlayerSlots.countPresent(CoopVote.yes) + "  Không " + PlayerSlots.countPresent(CoopVote.no) + "  Còn "
                + (CoopVote.timer + CoopConfig.TICKS_PER_SECOND - 1) / CoopConfig.TICKS_PER_SECOND + "s", Viewport.viewCenterX, y + 19,
                FontGraph.ALIGN_CENTER);
        if (needed) {
            FontGraph.drawBold(g, "Trái: Có   Phải: Không", Viewport.viewCenterX, y + 35, FontGraph.ALIGN_CENTER);
        }
    }

    /** Tên người chơi slot {@code slot} (chơi mạng: tên đã nhập; không thì "P" và số thứ tự). */
    private static String playerName(int slot) {
        if (NetSession.online() && NetSession.names != null && slot < NetSession.names.length && NetSession.names[slot] != null) {
            return NetSession.names[slot];
        }

        return "P" + (slot + 1);
    }
}
