package core.coop;

import assets.Ui;
import core.item.Inventory;
import core.item.ShopCatalog;
import core.ui.Hud;
import core.ui.InventoryScreen;
import core.ui.ShopScreen;

/**
 * Lệnh của người chơi đi qua mô phỏng (dùng bình thuốc trong túi đồ, mua hàng, lưu, chuyển vùng trên
 * bản đồ): giao diện của máy chỉ gửi lệnh, lệnh được chạy ở đầu frame mô phỏng với nhân vật của người
 * gửi được nạp, nên mọi máy đổi tiền / đồ dùng chung giống nhau và cùng lúc.
 *
 * <p>Giai đoạn này chưa có mạng: lệnh của máy được chạy ngay trong frame gửi. Kết quả chỉ người gửi
 * cần biết (không đủ tiền, đã lưu...) được báo bằng {@link core.ui.CoopUi#notice} khi người gửi là
 * {@link Coop#me}.
 */
public final class CoopCommands {
    /** Uống bình thuốc loại {@code a} (Inventory.POTION_*). */
    public static final int USE_POTION = 1;
    /** Mua món {@code b} ở hàng {@code a} của cửa hàng loại {@code c} (ShopScreen.MODE_*). */
    public static final int BUY = 2;
    /** Lưu game. */
    public static final int SAVE = 3;
    /** Chuyển đến vùng {@code a} trên bản đồ thế giới. */
    public static final int TRAVEL = 4;

    /** Số lệnh tối đa trong một frame. */
    private static final int CAPACITY = 16;
    /** Số int của một lệnh: slot, loại, a, b, c. */
    private static final int SIZE = 5;

    /** Lệnh chờ chạy (null khi chưa chơi nhiều người). */
    private static int[] queue;
    private static int count;

    private CoopCommands() {
    }

    /** Gửi lệnh của nhân vật {@code slot}; hàng đợi đầy thì bỏ lệnh. */
    public static void push(int slot, int type, int a, int b, int c) {
        if (queue == null) {
            queue = new int[CAPACITY * SIZE];
        }

        if (count == CAPACITY) {
            return;
        }

        int i = count++ * SIZE;
        queue[i] = slot;
        queue[i + 1] = type;
        queue[i + 2] = a;
        queue[i + 3] = b;
        queue[i + 4] = c;
    }

    /** Bỏ mọi lệnh chưa chạy (thoát chơi nhiều người). */
    static void clear() {
        queue = null;
        count = 0;
    }

    /**
     * Chạy các lệnh đang chờ, theo thứ tự gửi. Trả về true nếu một lệnh vừa bắt đầu chuyển map (các
     * lệnh sau nó bị bỏ); khi đó frame mô phỏng dừng ở đây.
     */
    public static boolean apply() {
        boolean mapChanged = false;
        for (int i = 0; i < count * SIZE && !mapChanged; i += SIZE) {
            int slot = queue[i];
            PlayerSlots.select(slot);
            switch (queue[i + 1]) {
                case USE_POTION:
                    if (validPotion(queue[i + 2]) && PlayerSlots.isAlive(slot) && !PlayerSlots.waiting[slot]) {
                        InventoryScreen.drink(queue[i + 2]);
                        Hud.dirty = true;
                    }
                    break;
                case BUY:
                    if (validItem(queue[i + 2], queue[i + 3], queue[i + 4]) && ShopScreen.purchase(queue[i + 2], queue[i + 3], queue[i + 4]) == ShopScreen.RESULT_SWORD_PURCHASED) {
                        ShopScreen.onSwordPurchased(queue[i + 3]);
                    }
                    break;
                case SAVE:
                    Coop.save();
                    break;
                case TRAVEL:
                    mapChanged = Coop.travel(queue[i + 2]);
                    break;
            }
        }

        for (int i = 0; i < count * SIZE; ++i) {
            queue[i] = 0;
        }

        count = 0;
        PlayerSlots.select(Coop.ANCHOR);

        return mapChanged;
    }

    private static boolean validPotion(int potion) {
        return potion >= 0 && potion < Inventory.POTION_COUNT;
    }

    /** Món có trong cửa hàng (hàng bình thuốc: 6 món, hàng kiếm: 4 món) và loại cửa hàng hợp lệ. */
    private static boolean validItem(int row, int item, int mode) {
        if (mode != ShopScreen.MODE_MONEY && mode != ShopScreen.MODE_SMS) {
            return false;
        }

        if (row == ShopCatalog.ROW_POTIONS) {
            return validPotion(item);
        }

        return row == ShopCatalog.ROW_SWORDS && item >= 0 && item < Ui.SWORD_LEVEL_COUNT;
    }
}
