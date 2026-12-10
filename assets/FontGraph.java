package assets;

import java.util.Vector;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.Sprite;

/** Font bitmap: chữ nhỏ (số, 3 màu), chữ thường và chữ đậm. */
public final class FontGraph {
    /** Canh lề cho drawBold / drawSmall: {@code x} là mép trái, mép phải hay điểm giữa dòng chữ. */
    public static final int ALIGN_LEFT = 0;
    public static final int ALIGN_RIGHT = 1;
    public static final int ALIGN_CENTER = 2;

    /** Màu chữ nhỏ (ảnh font/fs{n}). */
    public static final int SMALL_RED = 0;
    public static final int SMALL_YELLOW = 1;
    public static final int SMALL_GREEN = 2;
    public static final int SMALL_COLOR_COUNT = 3;

    private static final String SMALL_CHARS = "0123456789+-%$:abcdefghijklmnopqrstuvwxyz";
    private static final int[] SMALL_WIDTHS = new int[]{5, 3, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 7, 5, 3, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 7, 6, 5, 5, 5, 5, 5, 5, 5, 5, 7, 5, 5, 5};
    private static final int SMALL_HEIGHT = 8;

    private static final String REGULAR_CHARS = " 0123456789.,:!?()-'/ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyzáàảãạăắằẳẵặâấầẩẫậéèẻẽẹêếềểễệíìỉĩịóòỏõọôốồổỗộơớờởỡợúùủũụưứừửữựýỳỷỹỵđĐ";
    private static final int[] REGULAR_WIDTHS = new int[]{2, 6, 3, 5, 6, 6, 6, 5, 6, 6, 6, 3, 3, 3, 2, 6, 4, 4, 5, 3, 6, 8, 8, 8, 8, 8, 8, 8, 8, 3, 8, 8, 8, 10, 8, 8, 8, 8, 8, 7, 8, 8, 8, 10, 8, 8, 8, 6, 6, 6, 6, 6, 5, 6, 6, 3, 5, 6, 3, 8, 6, 6, 6, 6, 6, 6, 5, 6, 6, 8, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 3, 3, 3, 3, 3, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6};
    private static final int REGULAR_HEIGHT = 12;

    private static final String BOLD_CHARS = " 0123456789.,:!?()+-*/#$%abcdefghijklmnopqrstuvwxyzáàảãạăắằẳẵặâấầẩẫậéèẻẽẹêếềểễệíìỉĩịóòỏõọôốồổỗộơớờởỡợúùủũụưứừửữựýỳỷỹỵđABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int[] BOLD_WIDTHS = new int[]{3, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 4, 3, 3, 3, 6, 7, 7, 8, 5, 11, 11, 7, 6, 10, 6, 7, 5, 7, 6, 5, 7, 7, 3, 3, 6, 3, 9, 7, 7, 7, 7, 4, 5, 4, 8, 6, 9, 7, 6, 5, 6, 6, 6, 6, 6, 7, 7, 7, 7, 7, 7, 7, 8, 7, 8, 7, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 4, 3, 3, 3, 3, 7, 7, 7, 7, 7, 7, 7, 7, 8, 7, 7, 7, 8, 7, 8, 8, 8, 7, 7, 8, 7, 6, 7, 8, 8, 8, 8, 8, 6, 6, 6, 6, 6, 7, 8, 7, 7, 8, 6, 6, 8, 8, 3, 6, 7, 6, 11, 9, 8, 7, 8, 7, 5, 6, 8, 7, 11, 7, 7, 7, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 6, 6, 6, 6, 6, 6, 7, 6, 6, 6, 6, 5, 5, 5, 6, 5, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 10, 10, 10, 10, 10, 10, 8, 8, 8, 8, 8, 9, 9, 9, 9, 9, 9, 7, 7, 7, 7, 7, 9};
    private static final int BOLD_HEIGHT = 13;

    private static Image[] smallFonts;
    private static Image regularFont;
    private static Image boldFont;

    private FontGraph() {
    }

    /**
     * Nạp ảnh font. Gọi từ constructor của Midlet (không gọi trong khối static): một số
     * emulator chưa cho đọc tài nguyên trong jar khi lớp MIDlet còn đang khởi tạo.
     */
    public static void init() {
        if (boldFont != null) {
            return;
        }

        try {
            smallFonts = new Image[SMALL_COLOR_COUNT];
            for (int i = 0; i < SMALL_COLOR_COUNT; i++) {
                smallFonts[i] = Image.createImage(Enum.PATH_FONT + "fs" + i + Enum.EXTENSION_PNG);
            }
        } catch (Exception ignored) {
            // Lỗi nạp thì màu này và các màu sau để null (giữ như bản gốc).
        }

        try {
            regularFont = Image.createImage(Enum.PATH_FONT + "fr" + Enum.EXTENSION_PNG);
        } catch (Exception ignored) {
            // Không nạp được thì giữ ảnh cũ (giữ như bản gốc).
        }

        try {
            boldFont = Image.createImage(Enum.PATH_FONT + "fb" + Enum.EXTENSION_PNG);
        } catch (Exception ignored) {
            // Không nạp được thì giữ ảnh cũ (giữ như bản gốc).
        }
    }

    public static void drawBold(Graphics g, String text, int x, int y, int align) {
        int drawX;
        if (align == ALIGN_LEFT) {
            drawX = x;
        } else if (align == ALIGN_RIGHT) {
            drawX = x - getBoldWidth(text);
        } else {
            drawX = x - (getBoldWidth(text) >> 1);
        }

        int length = text.length();
        for (int i = 0; i < length; i++) {
            int index = BOLD_CHARS.indexOf(text.charAt(i));
            if (index == -1) {
                index = 0;
            }

            g.drawRegion(boldFont, 0, index * BOLD_HEIGHT + 1, BOLD_WIDTHS[index], BOLD_HEIGHT - 1, Sprite.TRANS_NONE, drawX, y, Graphics.TOP | Graphics.LEFT);
            drawX += BOLD_WIDTHS[index];
        }
    }

    /** Vẽ chữ thường, luôn canh giữa tại {@code x}. */
    public static void drawRegular(Graphics g, String text, int x, int y) {
        int drawX = x - (getRegularWidth(text) >> 1);

        int length = text.length();
        for (int i = 0; i < length; i++) {
            int index = REGULAR_CHARS.indexOf(text.charAt(i));
            if (index == -1) {
                index = 0;
            }

            g.drawRegion(regularFont, 0, index * REGULAR_HEIGHT + 1, REGULAR_WIDTHS[index], REGULAR_HEIGHT - 1, Sprite.TRANS_NONE, drawX, y, Graphics.TOP | Graphics.LEFT);
            drawX += REGULAR_WIDTHS[index];
        }
    }

    public static void drawSmall(Graphics g, String text, int color, int x, int y, int align) {
        int drawX;
        if (align == ALIGN_LEFT) {
            drawX = x;
        } else if (align == ALIGN_RIGHT) {
            drawX = x - getSmallWidth(text);
        } else {
            drawX = x - (getSmallWidth(text) >> 1);
        }

        int length = text.length();
        for (int i = 0; i < length; i++) {
            int index = SMALL_CHARS.indexOf(text.charAt(i));
            if (index == -1) {
                index = 0;
            }

            g.drawRegion(smallFonts[color], 0, index * SMALL_HEIGHT, SMALL_WIDTHS[index], SMALL_HEIGHT, Sprite.TRANS_NONE, drawX, y, Graphics.TOP | Graphics.LEFT);
            drawX += SMALL_WIDTHS[index] - 1;
        }
    }

    public static String[] wrapBoldText(String text, int maxWidth) {
        Vector lines = new Vector();
        int length = text.length();
        if (length <= 1) {
            return new String[]{text};
        }

        String currentLine = "";
        int lineStart = 0;
        int cursor = 0;

        while (true) {
            while (getBoldWidth(currentLine) < maxWidth) {
                currentLine += text.charAt(cursor);
                ++cursor;
                if (text.charAt(cursor) == '\n') {
                    break;
                }

                if (cursor >= length - 1) {
                    cursor = length - 1;
                    break;
                }
            }

            if (cursor != length - 1 && text.charAt(cursor + 1) != ' ') {
                int wordEnd = cursor;
                while (text.charAt(cursor + 1) != '\n' && (text.charAt(cursor + 1) != ' ' || text.charAt(cursor) == ' ') && cursor != lineStart) {
                    --cursor;
                }

                if (cursor == lineStart) {
                    cursor = wordEnd;
                }
            }

            lines.addElement(text.substring(lineStart, cursor + 1));
            if (cursor == length - 1) {
                break;
            }

            lineStart = cursor + 1;
            while (lineStart != length - 1 && text.charAt(lineStart) == ' ') {
                ++lineStart;
            }

            if (lineStart == length - 1) {
                break;
            }

            cursor = lineStart;
            currentLine = "";
        }

        String[] result = new String[lines.size()];

        for (int i = 0; i < lines.size(); ++i) {
            result[i] = (String) lines.elementAt(i);
        }

        return result;
    }

    public static String[] wrapRegularText(String text, int maxWidth) {
        Vector lines = new Vector();
        int length = text.length();
        String currentLine = "";
        int lineStart = 0;
        int cursor = 0;

        while (true) {
            while (getRegularWidth(currentLine) < maxWidth) {
                currentLine += text.charAt(cursor);
                ++cursor;
                if (cursor == length - 1) {
                    break;
                }
            }

            if (cursor != length - 1 && text.charAt(cursor + 1) != ' ') {
                int wordEnd = cursor;
                while ((text.charAt(cursor + 1) != ' ' || text.charAt(cursor) == ' ') && cursor != lineStart) {
                    --cursor;
                }

                if (cursor == lineStart) {
                    cursor = wordEnd;
                }
            }

            lines.addElement(text.substring(lineStart, cursor + 1));
            if (cursor == length - 1) {
                break;
            }

            lineStart = cursor + 1;
            while (lineStart != length - 1 && text.charAt(lineStart) == ' ') {
                ++lineStart;
            }

            if (lineStart == length - 1) {
                break;
            }

            cursor = lineStart;
            currentLine = "";
        }

        String[] result = new String[lines.size()];

        for (int i = 0; i < lines.size(); ++i) {
            result[i] = (String) lines.elementAt(i);
        }

        return result;
    }

    public static int getBoldWidth(String text) {
        int width = 0;
        for (int i = 0; i < text.length(); i++) {
            int index = BOLD_CHARS.indexOf(text.charAt(i));
            if (index == -1) {
                index = 0;
            }

            width += BOLD_WIDTHS[index];
        }

        return width;
    }

    public static int getRegularWidth(String text) {
        int width = 0;
        for (int i = 0; i < text.length(); i++) {
            int index = REGULAR_CHARS.indexOf(text.charAt(i));
            if (index == -1) {
                index = 0;
            }

            width += REGULAR_WIDTHS[index];
        }

        return width;
    }

    public static int getSmallWidth(String text) {
        int width = 0;
        for (int i = 0; i < text.length(); i++) {
            int index = SMALL_CHARS.indexOf(text.charAt(i));
            if (index == -1) {
                index = 0;
            }

            width += SMALL_WIDTHS[index] + 1;
        }

        return width;
    }
}
