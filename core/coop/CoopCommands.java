package core.coop;

import assets.Ui;
import core.item.Inventory;
import core.item.ShopCatalog;
import core.ui.Hud;
import core.ui.InventoryScreen;
import core.ui.ShopScreen;

/**
 * Lệnh của người chơi đi qua mô phỏng (dùng bình thuốc trong túi đồ, mua hàng, lưu, chuyển vùng trên
 * bản đồ, bỏ phiếu): giao diện của máy gửi lệnh ({@link core.net.LocalInput#command}), lệnh tới mọi máy trong
 * bundle của frame ({@link CoopFeed}) và được chạy ở đầu frame mô phỏng với nhân vật của người gửi
 * được nạp, nên mọi máy đổi tiền / đồ dùng chung giống nhau và cùng lúc.
 *
 * <p>Kết quả chỉ người gửi cần biết (không đủ tiền, đã lưu...) được báo bằng
 * {@link core.ui.CoopUi#notice} khi người gửi là {@link Coop#me}.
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
    /** Bỏ phiếu cho cuộc bỏ phiếu mã {@code a} ({@link CoopVote#id}): {@code b} = 1 "Có", 0 "Không". */
    public static final int VOTE = 5;

    private CoopCommands() {
    }

    /**
     * Chạy lệnh {@code type} của người chơi slot {@code slot} (đang có mặt). Trả về true nếu lệnh vừa
     * bắt đầu chuyển map. Lệnh hoặc tham số không hợp lệ thì bỏ.
     */
    static boolean run(int slot, int type, int a, int b, int c) {
        PlayerSlots.select(slot);
        switch (type) {
            case USE_POTION:
                if (validPotion(a) && PlayerSlots.isAlive(slot) && !PlayerSlots.waiting[slot]) {
                    InventoryScreen.drink(a);
                    Hud.dirty = true;
                }
                break;
            case BUY:
                if (validItem(a, b, c) && ShopScreen.purchase(a, b, c) == ShopScreen.RESULT_SWORD_PURCHASED) {
                    ShopScreen.onSwordPurchased(b);
                }
                break;
            case SAVE:
                Coop.save();
                break;
            case TRAVEL:
                return Coop.travel(a);
            case VOTE:
                CoopVote.cast(slot, a, b != 0);
                break;
        }

        return false;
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
