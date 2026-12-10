package core.ui;

import assets.FontGraph;
import assets.Ui;
import core.app.GameState;
import core.coop.Coop;
import core.coop.CoopCommands;
import core.coop.PlayerSlots;
import core.input.Input;
import core.item.Inventory;
import core.item.PotionDrops;
import core.item.ShopCatalog;
import core.net.LocalInput;
import core.player.PlayerStats;
import core.render.HeroSprites;
import core.render.TileRenderer;
import core.render.Viewport;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Cửa hàng (trạng thái GameState.SHOP). Hàng trên là 6 bình thuốc, hàng dưới là 4 cấp
 * kiếm (xem {@link ShopCatalog}).
 */
public final class ShopScreen {
    /** Cửa hàng mua bằng tiền trong game. */
    public static final int MODE_MONEY = 0;
    /** Cửa hàng tiền thật (SMS), giờ chỉ báo mua thất bại. */
    public static final int MODE_SMS = 1;

    /** Tổng số bình HP (hoặc MP) tối đa có thể mua thêm khi đang có không quá số này. */
    public static final int MAX_POTIONS_PER_KIND = 99;

    /** Kết quả của {@link #update()}. */
    public static final int RESULT_NONE = 0;
    public static final int RESULT_CLOSE = 1;
    /** Vừa mua kiếm mới ({@link Inventory#swordLevel} đã đổi); b cần nạp lại ảnh vũ khí. */
    public static final int RESULT_SWORD_PURCHASED = 2;

    private static int[] blinkColors = new int[]{12281360, 13859359, 15439166, 16693877, 16765346, 16777215, 16765346, 16693877, 15439166, 13859359, 12281360};

    private static int mode;
    private static int x;
    private static int y;
    private static int row;
    private static int cursor;
    private static int blink;
    private static Image[] swordIcons;

    private ShopScreen() {
    }

    private static void open(int shopMode) {
        y = Viewport.viewCenterY - 40;
        x = Viewport.viewCenterX - 50;
        swordIcons = new Image[Ui.SWORD_LEVEL_COUNT];

        try {
            for (int i = 0; i < Ui.SWORD_LEVEL_COUNT; ++i) {
                swordIcons[i] = Ui.loadSwordIcon(i);
            }
        } catch (Exception ignored) {
            // Lỗi nạp thì cấp kiếm này và các cấp sau để null (giữ như bản gốc).
        }

        UiFrame.loadCorners();
        System.gc();
        mode = shopMode;
    }

    /**
     * Mở hộp thông báo của cửa hàng; đóng hộp sẽ quay lại cửa hàng. Chơi nhiều người: thông báo
     * kết quả lệnh mua, chỉ người mua (nhân vật đang được nạp) thấy.
     */
    private static void showNotice(String text) {
        if (Coop.active) {
            if (PlayerSlots.current == Coop.me) {
                CoopUi.notice(MessageType.SHOP_NOTICE, text);
            }

            return;
        }

        MessageBox.show(MessageType.SHOP_NOTICE);
        MessageBox.setText(text);
        MessageBox.y = y;
        GameState.current = GameState.MESSAGE;
    }

    private static void showPurchaseFailed() {
        showNotice("Không thể mua. Xin hãy thử lại sau.");
    }

    public static int update() {
        if (blink > 0) {
            --blink;
        }

        if (Input.pressed[Input.KEY_FIRE] || Input.pressed[Input.KEY_SOFT_LEFT]) {
            Input.clearPressed();
            // Sau khi mua (hoặc không mua được) thì bỏ qua phần di chuyển con trỏ của frame này.
            return buy();
        }

        if (Input.pressed[Input.KEY_SOFT_RIGHT]) {
            UiFrame.release();
            release();
            Input.clearPressed();
            Input.clearHeld();
            return RESULT_CLOSE;
        }

        if (Input.pressed[Input.KEY_UP]) {
            Input.clearPressed();
            if (row == ShopCatalog.ROW_SWORDS) {
                row = ShopCatalog.ROW_POTIONS;
                ++cursor;
            }
        }

        if (Input.pressed[Input.KEY_DOWN]) {
            Input.clearPressed();
            if (row == ShopCatalog.ROW_POTIONS) {
                row = ShopCatalog.ROW_SWORDS;
                if (--cursor < 0) {
                    cursor = 0;
                }

                if (cursor > 3) {
                    cursor = 3;
                }
            }
        }

        if (Input.pressed[Input.KEY_LEFT]) {
            Input.clearPressed();
            if (--cursor < 0) {
                if (row == ShopCatalog.ROW_POTIONS) {
                    cursor = 5;
                } else {
                    cursor = 3;
                }
            }
        }

        if (Input.pressed[Input.KEY_RIGHT]) {
            Input.clearPressed();
            ++cursor;
            if (row == ShopCatalog.ROW_POTIONS && cursor == 6) {
                cursor = 0;
            }

            if (row == ShopCatalog.ROW_SWORDS && cursor == 4) {
                cursor = 0;
            }
        }

        return RESULT_NONE;
    }

    /** Giải phóng ảnh của cửa hàng. */
    public static void release() {
        swordIcons = null;
        System.gc();
    }

    private static int buy() {
        if (Coop.active) {
            // Tiền và đồ dùng chung: lệnh mua được chạy trong mô phỏng (CoopCommands).
            LocalInput.command(CoopCommands.BUY, row, cursor, mode);
            return RESULT_NONE;
        }

        return purchase(row, cursor, mode);
    }

    /**
     * Mua món {@code item} ở hàng {@code itemRow} của cửa hàng loại {@code shopMode}, cho nhân vật
     * đang được nạp. Trả về {@link #RESULT_SWORD_PURCHASED} nếu vừa mua kiếm.
     */
    public static int purchase(int itemRow, int item, int shopMode) {
        int price = ShopCatalog.prices[itemRow][item];
        if (itemRow == ShopCatalog.ROW_POTIONS) {
            if (shopMode != MODE_MONEY) {
                showPurchaseFailed();
                return RESULT_NONE;
            }

            int[] counts = Inventory.potionCounts;
            if (item <= Inventory.POTION_HP_LARGE) {
                if (counts[0] + counts[1] + counts[2] > MAX_POTIONS_PER_KIND) {
                    return RESULT_NONE;
                }
            } else if (counts[3] + counts[4] + counts[5] > MAX_POTIONS_PER_KIND) {
                return RESULT_NONE;
            }

            if (Inventory.money >= price) {
                ++counts[item];
                Inventory.money -= price;
            } else if (Coop.active) {
                // Người khác vừa tiêu tiền chung: báo cho người mua biết vì sao không mua được.
                showNotice("Không có đủ tiền: " + price + "$. Bạn chỉ có: " + Inventory.money + "$.");
            }

            return RESULT_NONE;
        }

        if (Inventory.swordLevel >= item) {
            showNotice("Không cần thiết phải mua vũ khí này vì vũ khí đang sử dụng mạnh hơn!");
            return RESULT_NONE;
        }

        if (PlayerStats.level < ShopCatalog.swordLevelRequirements[item]) {
            showNotice("Bạn phải đạt cấp độ " + ShopCatalog.swordLevelRequirements[item] + " mới có thể mua vũ khí này!");
            return RESULT_NONE;
        }

        if (shopMode != MODE_MONEY) {
            showPurchaseFailed();
            return RESULT_NONE;
        }

        if (Inventory.money < price) {
            showNotice("Không có đủ tiền: " + price + "$. Bạn chỉ có: " + Inventory.money + "$. Hãy đi tìm thêm.");
            return RESULT_NONE;
        }

        Inventory.money -= price;
        Inventory.swordLevel = item;
        return RESULT_SWORD_PURCHASED;
    }

    /** Vẽ hộp cửa hàng (HUD phía sau do b vẽ trước). */
    private static void draw(Graphics g, Image[] potionImages) {
        g.setClip(0, 0, Viewport.screenWidth, Viewport.screenHeight);
        UiFrame.drawPanel(g, y, "Mua", "Quay lại");
        if (mode == MODE_MONEY) {
            FontGraph.drawBold(g, "Tiền: " + Inventory.money + "$", Viewport.viewCenterX, y - 8, FontGraph.ALIGN_CENTER);
        } else {
            FontGraph.drawBold(g, ShopCatalog.itemNames[row][cursor], Viewport.viewCenterX, y - 8, FontGraph.ALIGN_CENTER);
        }

        InventoryScreen.drawPotionSlots(g, potionImages, x, y);

        for (int i = 0; i < Ui.SWORD_LEVEL_COUNT; ++i) {
            g.setColor(0);
            g.fillRect(x + 10 + i * 20, y + 32, 19, 20);
            g.setColor(4856064);
            g.drawRect(x + 10 + i * 20, y + 32, 18, 20);
            g.drawImage(swordIcons[i], x + 20 + i * 20, y + 42, Graphics.VCENTER | Graphics.HCENTER);
        }

        g.setColor(blinkColors[blink]);
        if (row == ShopCatalog.ROW_POTIONS) {
            g.drawRect(x - 10 + cursor * 20, y + 10, 19, 20);
        } else {
            g.drawRect(x + 10 + cursor * 20, y + 32, 19, 20);
        }

        if (mode == MODE_MONEY) {
            FontGraph.drawBold(g, ShopCatalog.itemNames[row][cursor] + "-" + ShopCatalog.prices[row][cursor] + "$", Viewport.viewCenterX, y + 58, FontGraph.ALIGN_CENTER);
        } else {
            FontGraph.drawBold(g, ShopCatalog.smsPrices[row][cursor], Viewport.viewCenterX, y + 58, FontGraph.ALIGN_CENTER);
        }

        UiFrame.drawCorners(g, y);
    }

    /**
     * Nói chuyện với người bán hàng: mở cửa hàng. Chơi nhiều người: chỉ máy của người nói chuyện
     * (nhân vật đang được nạp) mở cửa hàng, game vẫn chạy ({@link CoopUi}).
     */
    public static void enter(int mode) {
        if (Coop.active) {
            if (PlayerSlots.current == Coop.me) {
                CoopUi.openShop(mode);
            }

            return;
        }

        TileRenderer.tilesetImage = null;
        open(mode);
        GameState.current = GameState.SHOP;
    }

    /** Chơi nhiều người: mở cửa hàng mà không bỏ ảnh map (màn chơi vẫn được vẽ phía sau). */
    static void openLocal(int mode) {
        open(mode);
    }

    public static void drawWithHud(Graphics g) {
        g.translate(-g.getTranslateX(), -g.getTranslateY());
        Hud.drawPanel(g);
        Hud.drawOverlay(g);
        draw(g, PotionDrops.sprites);
    }

    /** Vừa mua kiếm cấp {@code level}: nạp lại ảnh vũ khí, báo cho người mua. */
    public static void onSwordPurchased(int level) {
        HeroSprites.reloadSlashEffects();
        Hud.loadIcons();
        showNotice("Xin chúc mừng. Bạn đã có vũ khí mới: " + ShopCatalog.itemNames[ShopCatalog.ROW_SWORDS][level] + "!");
    }
}
