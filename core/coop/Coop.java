package core.coop;

import core.combat.Combat;
import core.input.Input;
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
import core.player.PlayerStats;
import core.quest.QuestItem;
import core.render.Camera;
import core.render.Viewport;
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

    /** Thời gian chờ hồi sinh: 15 giây (25 frame / giây, frame 40 ms). */
    public static final int RESPAWN_TICKS = 375;

    /** Đang chơi nhiều người. */
    public static boolean active;
    /** Đồng đội camera đang theo dõi khi nhân vật của máy chờ hồi sinh. */
    public static int spectated;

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
        if (PlayerSlots.waiting[LOCAL]) {
            updateSpectateInput();
        } else {
            PlayerInput.update();
        }
    }

    /** Thay {@link PlayerController#update()}: cập nhật từng nhân vật và bộ đếm hồi sinh. */
    public static void updatePlayers() {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot != LOCAL) {
                updatePlayer(slot);
            }
        }

        updatePlayer(LOCAL);
        PlayerSlots.storeCurrent();
        if (PlayerSlots.waiting[LOCAL]) {
            followSpectated();
        }
    }

    private static void updatePlayer(int slot) {
        PlayerSlots.select(slot);
        if (!PlayerSlots.waiting[slot]) {
            PlayerController.update();
        }

        if (Player.action != PlayerAction.DEAD) {
            PlayerSlots.respawnTimer[slot] = 0;
            return;
        }

        // Đếm từ frame đầu tiên thấy nhân vật đã chết (HP về 0).
        if (PlayerSlots.respawnTimer[slot] == 0) {
            PlayerSlots.respawnTimer[slot] = RESPAWN_TICKS;
        }

        if (--PlayerSlots.respawnTimer[slot] == 0) {
            respawnLoaded(false);
        }
    }

    // =====================================================================================
    // Chết riêng, hồi sinh, cả đội cùng chết

    /**
     * Gọi từ {@code PlayerController.updateDead} khi xác nhân vật đang được nạp rơi khỏi màn hình.
     * Còn người chưa chết: nhân vật này chờ hồi sinh, trả về true (bỏ qua phần trọng thương của bản
     * gốc). Cả đội đã chết: trả về false để chạy phần trọng thương của bản gốc, rồi gọi {@link #onWipe()}.
     */
    public static boolean onCorpseGone() {
        PlayerSlots.storeCurrent();
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (PlayerSlots.isAlive(slot)) {
                int me = PlayerSlots.current;
                PlayerSlots.waiting[me] = true;
                if (me == LOCAL) {
                    spectated = nextAlive(LOCAL, 1);
                }

                return true;
            }
        }

        return false;
    }

    /**
     * Sau phần trọng thương của bản gốc (nhân vật đang được nạp đã về điểm đầu map với 1/3 HP / MP,
     * EXP bị trừ một lần): đưa mọi người còn lại về điểm đầu map với 1/3 HP / MP.
     */
    public static void onWipe() {
        int me = PlayerSlots.current;
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            PlayerSlots.select(slot);
            if (slot == me) {
                PlayerSlots.waiting[slot] = false;
                PlayerSlots.respawnTimer[slot] = 0;
            } else {
                respawnLoaded(false);
            }
        }

        PlayerSlots.select(me);
    }

    /** Gọi khi lên cấp: người còn sống hồi đầy HP / MP, người đang chết hồi sinh với đầy HP / MP. */
    public static void onLevelUp() {
        int me = PlayerSlots.current;
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            PlayerSlots.select(slot);
            if (Player.action == PlayerAction.DEAD) {
                respawnLoaded(true);
            } else {
                PlayerStats.hp = PlayerStats.maxHp;
                PlayerStats.mp = PlayerStats.maxMp;
            }
        }

        PlayerSlots.select(me);
    }

    /** Bắt đầu cutscene: người đang chết hồi sinh ngay ở điểm đầu map với 1/3 HP / MP. */
    public static void reviveDead() {
        int me = PlayerSlots.current;
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            PlayerSlots.select(slot);
            if (Player.action == PlayerAction.DEAD) {
                respawnLoaded(false);
            }
        }

        PlayerSlots.select(me);
    }

    /** Hồi sinh nhân vật đang được nạp ở điểm đầu map, với đầy HP / MP hoặc 1/3 như bản gốc. */
    private static void respawnLoaded(boolean full) {
        Player.x = Player.checkpointX;
        Player.y = Player.checkpointY;
        Player.action = PlayerAction.FALL;
        Player.vx = 0;
        Player.vy = 0;
        Player.actionTimer = 0;
        Player.actionTimer2 = 0;
        if (full) {
            PlayerStats.hp = PlayerStats.maxHp;
            PlayerStats.mp = PlayerStats.maxMp;
        } else {
            PlayerStats.revive();
        }

        PlayerSlots.waiting[PlayerSlots.current] = false;
        PlayerSlots.respawnTimer[PlayerSlots.current] = 0;
        Hud.dirty = true;
    }

    // =====================================================================================
    // Camera khi nhân vật của máy đang chờ hồi sinh

    /** Phím trái / phải đổi đồng đội đang được camera theo dõi. */
    private static void updateSpectateInput() {
        if (Input.pressed[Input.KEY_LEFT]) {
            spectated = nextAlive(spectated, -1);
        } else if (Input.pressed[Input.KEY_RIGHT]) {
            spectated = nextAlive(spectated, 1);
        }

        Input.clearPressed();
    }

    private static void followSpectated() {
        if (!PlayerSlots.isAlive(spectated)) {
            spectated = nextAlive(spectated, 1);
        }

        if (Camera.followsPlayer && PlayerSlots.isAlive(spectated)) {
            Camera.targetX = PlayerSlots.x[spectated] - Viewport.viewCenterX + Camera.leadX * PlayerSlots.facing[spectated];
            Camera.targetY = PlayerSlots.y[spectated] - Camera.offsetY;
        }
    }

    /** Đồng đội còn sống kế tiếp sau {@code from} theo chiều {@code step} (±1); không có thì trả về {@code from}. */
    private static int nextAlive(int from, int step) {
        int n = PlayerSlots.count;
        for (int i = 1; i < n; ++i) {
            int slot = ((from + step * i) % n + n) % n;
            if (slot != LOCAL && PlayerSlots.isAlive(slot)) {
                return slot;
            }
        }

        return from;
    }

    /**
     * Sát thương thực lên kẻ địch: chia cho số người chơi (kể cả người đang chờ hồi sinh), làm tròn
     * lên, nên kẻ địch cần số đòn gấp số người chơi, như có HP nhân với số người chơi. HP lưu trong
     * save vẫn là HP gốc; số người thay đổi thì tỉ lệ HP còn lại giữ nguyên.
     */
    public static int scaleEnemyDamage(int amount) {
        int players = PlayerSlots.count;
        return amount <= 0 ? amount : (amount + players - 1) / players;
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
