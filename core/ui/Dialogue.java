package core.ui;

import assets.FontGraph;
import core.app.GameState;
import core.app.Settings;
import core.coop.Coop;
import core.coop.CoopDialogue;
import core.coop.PlayerSlots;
import core.coop.LogicView;
import core.coop.Snapshot;
import core.render.Camera;
import core.render.Viewport;
import javax.microedition.lcdui.Graphics;

/**
 * Bong bóng lời thoại của nhân vật/NPC.
 *
 * Lời thoại gồm nhiều trang ({@link #pages}), mỗi trang là các dòng đã ngắt theo độ rộng
 * bong bóng. Chữ hiện dần từng ký tự ({@link #typeTick()}); bấm phím bắn thì hiện hết
 * trang hoặc sang trang sau ({@link #advance()}). Hết trang cuối thì game ẩn bong bóng
 * và chạy hành động {@link #finishAction}.
 *
 * <p>Chơi nhiều người: số trang / dòng là trạng thái mô phỏng (quyết định lúc nào chạy hành động), nên
 * được ngắt theo độ rộng cố định ({@link LogicView#WIDTH}) chứ không theo màn hình của máy; vị trí
 * bong bóng tính lúc vẽ theo camera của máy. Khi một người nói chuyện với NPC ({@link Coop#npcTalk}),
 * người khác cũng thấy đúng bong bóng đó nhưng không có thanh "Tiếp tục".
 */
public final class Dialogue {
    /** Không có hành động khi đóng lời thoại. */
    public static final int NO_ACTION = -1;
    public static boolean visible;
    private static String[][] pages;
    private static int pageCount;
    private static int page;
    /** Số dòng đã hiện đủ của trang hiện tại. */
    private static int shownLines;
    /** Số ký tự đã hiện của dòng đang gõ. */
    private static int shownChars;
    /** Hành động chạy khi đọc hết lời thoại ({@link core.quest.QuestAction#onDialogueFinished}). */
    public static int finishAction;
    /** Vị trí người nói (pixel trên map), mũi tên của bong bóng chỉ vào đây. */
    private static int speakerX;
    private static int speakerY;
    private static int boxX;
    private static int boxWidth;
    private static int boxLines;

    private Dialogue() {
    }

    /** Đã đọc hết mọi trang. */
    public static boolean isFinished() {
        return page == pageCount;
    }

    /** Trang hiện tại còn đang hiện dần (chưa hiện hết). */
    public static boolean typing() {
        return shownLines < pages[page].length;
    }

    /** Bấm phím: đang gõ thì hiện hết trang, đã hiện hết thì sang trang sau. */
    public static void advance() {
        if (shownLines < pages[page].length) {
            shownLines = pages[page].length;
            shownChars = 0;
        } else {
            ++page;
            shownLines = 0;
            shownChars = 0;
        }
    }

    /** Mỗi frame hiện thêm một ký tự của dòng đang gõ. */
    public static void typeTick() {
        if (visible && shownLines < pages[page].length && ++shownChars >= pages[page][shownLines].length()) {
            shownChars = 0;
            ++shownLines;
        }
    }

    public static void draw(Graphics g) {
        g.translate(-g.getTranslateX(), -g.getTranslateY());
        g.setClip(-1, -1, Viewport.screenWidth + 2, Viewport.screenHeight + 2);
        int boxX = Coop.active ? placeBox() : Dialogue.boxX;
        boolean reader = !Coop.active || !Coop.npcTalk || Coop.talker == Coop.me;
        boxLines = pages[page].length;
        int boxY = Dialogue.speakerY - Camera.y - (boxLines << 4);
        boolean boxBelowSpeaker = true;
        if (boxY < 10) {
            boxBelowSpeaker = false;
            boxY = 10;
        }

        g.setColor(16777215);
        if (Settings.lowGraphics) {
            g.fillRect(boxX, boxY - 5, boxWidth, (boxLines << 4) + 7);
        } else {
            g.fillRoundRect(boxX, boxY - 5, boxWidth, (boxLines << 4) + 7, 10, 10);
        }

        g.setColor(17408);
        if (Settings.lowGraphics) {
            g.drawRect(boxX - 1, boxY - 5, boxWidth + 1, (boxLines << 4) + 7);
        } else {
            g.drawRoundRect(boxX - 1, boxY - 5, boxWidth + 1, (boxLines << 4) + 7, 10, 10);
        }

        for (int line = 0; line < shownLines; ++line) {
            FontGraph.drawRegular(g, pages[page][line], boxX + (boxWidth >> 1), boxY + (line << 4));
        }

        if (shownLines < pages[page].length) {
            FontGraph.drawRegular(g, pages[page][shownLines].substring(0, shownChars), boxX + (boxWidth >> 1), boxY + (shownLines << 4));
        }

        if (!reader) {
            // Người khác đang nói chuyện với NPC: chỉ thấy bong bóng, giữ thanh trạng thái của mình.
            return;
        }

        g.setColor(0);
        g.fillRect(0, Hud.y + 33, Hud.width, 15);
        if (boxBelowSpeaker && Dialogue.speakerX > Camera.x + 10 && Dialogue.speakerX < Camera.x + Viewport.viewWidth - 10) {
            g.drawImage(Hud.markerIcon, Dialogue.speakerX - Camera.x, Dialogue.speakerY - Camera.y + 2, Graphics.TOP | Graphics.HCENTER);
        }

        if (Coop.active && !Coop.npcTalk && !typing()) {
            // Lời thoại chung: sang trang khi mọi người đã nhấn, hoặc hết giờ.
            boolean waiting = (CoopDialogue.ready >> Coop.me & 1) != 0;
            String text = (waiting ? "Chờ (" : "Tiếp tục (") + PlayerSlots.countPresent(CoopDialogue.ready) + " trong " + PlayerSlots.players
                    + ") " + CoopDialogue.secondsLeft() + "s";
            if (waiting || GameState.tick % 10 < 8) {
                FontGraph.drawBold(g, text, Viewport.viewCenterX, Viewport.screenHeight - 13, FontGraph.ALIGN_CENTER);
            }
        } else if (GameState.tick % 10 < 8) {
            FontGraph.drawBold(g, "Tiếp tục", Viewport.viewCenterX, Viewport.screenHeight - 13, FontGraph.ALIGN_CENTER);
        }
    }

    /** Chơi nhiều người: vị trí x của bong bóng theo camera của máy (như lúc mở khi chơi đơn). */
    private static int placeBox() {
        int x = Dialogue.speakerX - (boxWidth >> 1) - Camera.x;
        if (x < 2) {
            x = 2;
        }

        if (x + boxWidth > Viewport.viewWidth - 2) {
            x = Viewport.viewWidth - 2 - boxWidth;
        }

        return x;
    }

    public static void open(String[] lines, int finishAction, int speakerX, int speakerY) {
        Dialogue.finishAction = finishAction;
        Dialogue.speakerX = speakerX;
        Dialogue.speakerY = speakerY;
        pageCount = lines.length;
        page = 0;
        pages = new String[pageCount][];
        if (Coop.active) {
            // Lời thoại mới (của cutscene, sự kiện...) thay lời thoại NPC đang mở; người mở lời thoại
            // NPC được Coop đánh dấu lại sau khi gọi hàm này.
            Coop.npcTalk = false;
            CoopDialogue.reset();
            boxWidth = LogicView.WIDTH >> 1;
            for (int i = 0; i < pageCount; ++i) {
                pages[i] = FontGraph.wrapRegularText(lines[i], boxWidth - 20);
            }

            visible = true;
            shownChars = 0;
            shownLines = 0;
            return;
        }

        boxWidth = Viewport.viewWidth >> 1;
        if (boxWidth < 120) {
            boxWidth = 120;
        }

        for (int i = 0; i < pageCount; ++i) {
            pages[i] = FontGraph.wrapRegularText(lines[i], boxWidth - 20);
        }

        boxX = Dialogue.speakerX - (boxWidth >> 1) - Camera.x;
        if (boxX < 2) {
            boxX = 2;
        }

        if (boxX + boxWidth > Viewport.viewWidth - 2) {
            boxX = Viewport.viewWidth - 2 - boxWidth;
        }

        visible = true;
        shownChars = 0;
        shownLines = 0;
    }

    /** Trạng thái mô phỏng trong snapshot ({@link Snapshot}): cùng một danh sách để ghi và đọc. */
    public static void snapshot(Snapshot s) {
        visible = s.b(visible);
        pages = s.strs2(pages);
        pageCount = s.i(pageCount);
        page = s.i(page);
        shownLines = s.i(shownLines);
        shownChars = s.i(shownChars);
        finishAction = s.i(finishAction);
        speakerX = s.i(speakerX);
        speakerY = s.i(speakerY);
        boxWidth = s.i(boxWidth);
        boxLines = s.i(boxLines);
    }
}
