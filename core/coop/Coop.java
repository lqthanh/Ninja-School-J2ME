package core.coop;

import core.combat.Combat;
import core.item.MoneyDrops;
import core.item.PotionDrops;
import core.monster.ArcProjectiles;
import core.monster.BoarBoss;
import core.monster.BossAI;
import core.monster.FinalBoss;
import core.monster.Projectiles;
import core.monster.RiverMonster;
import core.npc.ClassmateAI;
import core.npc.Classmates;
import core.npc.Girl;
import core.npc.GirlAI;
import core.npc.Toniku;
import core.player.Player;
import core.player.PlayerAction;
import core.player.PlayerController;
import core.player.PlayerInput;
import core.quest.QuestItem;
import core.ui.Hud;

/**
 * Chế độ nhiều người chơi (co-op). Khi {@link #active} là false (chơi đơn), game chạy đúng code gốc:
 * code gốc chỉ gọi vào đây sau khi kiểm tra {@code if (Coop.active)}.
 *
 * Mỗi nhân vật có trạng thái riêng trong {@link PlayerSlots}; mỗi frame, phần xử lý nhân vật của code
 * gốc được chạy lần lượt cho từng nhân vật. Nhân vật của máy này ({@link #LOCAL}) luôn được xử lý sau
 * cùng, nên camera, nhãn phím mềm và các phần chỉ dành cho một nhân vật vẫn theo nhân vật này.
 */
public final class Coop {
    /** Slot của nhân vật do máy này điều khiển. */
    public static final int LOCAL = 0;

    /** Đang chơi nhiều người. */
    public static boolean active;

    private Coop() {
    }

    /** Bắt đầu chơi {@code playerCount} người; mọi nhân vật bắt đầu là bản sao của nhân vật hiện tại. */
    public static void start(int playerCount) {
        PlayerSlots.create(playerCount);
        active = true;
    }

    /** Quay về chơi đơn, giữ nhân vật {@link #LOCAL}. */
    public static void stop() {
        PlayerSlots.clear();
        active = false;
    }

    /** Thay {@link PlayerInput#update()}: xử lý phím của từng nhân vật. */
    public static void updateInput() {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot != LOCAL) {
                PlayerSlots.select(slot);
                PlayerInput.update();
            }
        }

        PlayerSlots.select(LOCAL);
        PlayerInput.update();
    }

    /** Thay {@link PlayerController#update()}: cập nhật từng nhân vật. */
    public static void updatePlayers() {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot != LOCAL) {
                PlayerSlots.select(slot);
                PlayerController.update();
            }
        }

        PlayerSlots.select(LOCAL);
        PlayerController.update();
        PlayerSlots.storeCurrent();
    }

    /** Thay {@link GirlAI#update()}: cô gái đi theo người còn sống gần nhất. */
    public static void updateGirl() {
        PlayerSlots.selectTarget(Girl.x, Girl.y);
        GirlAI.update();
        PlayerSlots.select(LOCAL);
    }

    /** Thay phần cập nhật boss và Toniku: mỗi boss nhắm người gần nhất. */
    public static void updateBosses() {
        PlayerSlots.selectTarget(BoarBoss.x, BoarBoss.y);
        BossAI.updateBoarBoss();
        PlayerSlots.selectTarget(RiverMonster.x, RiverMonster.y);
        BossAI.updateRiverMonster();
        PlayerSlots.selectTarget(FinalBoss.x, FinalBoss.y);
        BossAI.updateFinalBoss();
        if (Toniku.active) {
            PlayerSlots.selectTarget(Classmates.x[0], Classmates.y[0]);
            ClassmateAI.updateTonikuFight();
        }

        PlayerSlots.select(LOCAL);
    }

    /**
     * Gọi sau khi đạn đã được cập nhật và va chạm với {@link #LOCAL}: đạn trúng (hoặc bị chém bật
     * bởi) đồng đội còn sống.
     */
    public static void hitTeammates() {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot != LOCAL && PlayerSlots.isAlive(slot)) {
                PlayerSlots.select(slot);
                if (Projectiles.hitTest(Player.x, Player.y, Player.halfWidth, Player.halfHeight, Player.action == PlayerAction.ATTACK && Player.weapon == 0)) {
                    Combat.damagePlayer(Projectiles.hitDamage, Projectiles.hitDirection);
                }

                if (Player.action != PlayerAction.DEAD && ArcProjectiles.hitTest(Player.x, Player.y, Player.halfWidth, Player.halfHeight)) {
                    Combat.damagePlayer(ArcProjectiles.hitDamage, ArcProjectiles.hitDirection);
                }
            }
        }

        PlayerSlots.select(LOCAL);
    }

    /** Gọi sau phần nhặt đồ của {@link #LOCAL}: đồng đội còn sống nhặt tiền, bình và bí kíp. */
    public static void pickUpItems() {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot != LOCAL && PlayerSlots.isAlive(slot)) {
                PlayerSlots.select(slot);
                if (MoneyDrops.pickUp(Player.x, Player.y, Player.height) | PotionDrops.pickUp(Player.x, Player.y, Player.height)) {
                    Hud.dirty = true;
                }

                QuestItem.pickUp();
            }
        }

        PlayerSlots.select(LOCAL);
    }
}
