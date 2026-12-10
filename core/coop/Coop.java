package core.coop;

import core.combat.Combat;
import core.coop.Coop;
import core.input.Input;
import core.item.MoneyDrops;
import core.item.PotionDrops;
import core.map.MapExits;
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
import core.player.Motorbikes;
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
    /** Đồng đội do {@link CoopBot} điều khiển (giai đoạn 1, chưa có mạng); tắt thì chỉ có phím của test. */
    public static boolean bots;
    /** Đồng đội camera đang theo dõi khi nhân vật của máy chờ hồi sinh. */
    public static int spectated;
    /** Người khởi xướng lần đổi map gần nhất: save tự động khi vào map ghi nhân vật này. */
    public static int initiator;
    /**
     * Số xe của map (không kể xe thêm cho đồng đội); -1 khi map đang được nạp. Chỉ được gán khi bật
     * co-op (chơi đơn giữ giá trị mặc định).
     */
    private static int mapBikes;

    private Coop() {
    }

    /** Bắt đầu chơi {@code playerCount} người; mọi nhân vật bắt đầu là bản sao của nhân vật hiện tại. */
    public static void start(int playerCount) {
        PlayerSlots.create(playerCount);
        EnemyHp.rescale(1, playerCount);
        active = true;
        initiator = LOCAL;
        mapBikes = Motorbikes.count;
        giveOwnBikes(LOCAL);
    }

    /** Quay về chơi đơn, giữ nhân vật {@link #LOCAL}. */
    public static void stop() {
        EnemyHp.rescale(PlayerSlots.count, 1);
        PlayerSlots.clear();
        active = false;
        bots = false;
    }

    /** Thay {@link PlayerInput#update()}: xử lý phím của từng nhân vật. */
    public static void updateInput() {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot != LOCAL) {
                PlayerSlots.select(slot);
                if (bots) {
                    CoopBot.think(slot);
                }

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
    // Đổi map, lưu, nạp, xe máy

    /**
     * Thay {@link MapExits#leaveAtEdge()}: người còn sống nào ra tới lối ra cũng đưa cả đội sang map
     * khác (giai đoạn sau: cần bỏ phiếu).
     */
    public static boolean leaveAtEdge() {
        for (int slot = PlayerSlots.count - 1; slot >= 0; --slot) {
            if (PlayerSlots.isAlive(slot)) {
                PlayerSlots.select(slot);
                if (MapExits.leaveAtEdge()) {
                    PlayerSlots.select(LOCAL);
                    return true;
                }
            }
        }

        PlayerSlots.select(LOCAL);
        return false;
    }

    /**
     * Gọi từ {@link core.app.MapLoader#change} khi nhân vật đang được nạp (người khởi xướng) đã được đặt ở điểm
     * vào map mới: mọi người tới cùng chỗ, người đang chết hồi sinh với 1/3 HP / MP, người đang cưỡi
     * xe vẫn cưỡi (xe được mang theo).
     */
    public static void onMapChange() {
        initiator = PlayerSlots.current;
        mapBikes = -1;
        EnemyHp.rescale(PlayerSlots.count, 1);
        PlayerSlots.storeCurrent();
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot == initiator) {
                continue;
            }

            PlayerSlots.select(slot);
            Player.x = PlayerSlots.x[initiator];
            Player.y = PlayerSlots.y[initiator];
            Player.checkpointX = PlayerSlots.checkpointX[initiator];
            Player.checkpointY = PlayerSlots.checkpointY[initiator];
            Player.vx = 0;
            Player.vy = 0;
            Player.crate = -1;
            if (Player.action == PlayerAction.DEAD) {
                respawnLoaded(false);
            } else if (Player.motorbike == -1) {
                Player.action = PlayerAction.FALL;
            }
        }

        PlayerSlots.select(initiator);
    }

    /**
     * Trong lúc nạp map, trước khi đặt xe: nạp người khởi xướng, để xe đang cưỡi được mang theo và
     * save tự động ghi đúng nhân vật này (HP / MP, vị trí, đang cưỡi xe hay không).
     */
    public static void beforeMapSetup() {
        PlayerSlots.select(initiator);
    }

    /** Vừa nạp save vào người khởi xướng: mọi người nhận HP / MP, vị trí và trạng thái của người đó. */
    public static void onSaveLoaded() {
        PlayerSlots.copyCurrentToAll();
    }

    /** Nạp map xong (sau save / nạp save): quay về nhân vật của máy, mỗi người đang cưỡi có xe riêng. */
    public static void onMapLoaded() {
        PlayerSlots.select(LOCAL);
        mapBikes = Motorbikes.count;
        giveOwnBikes(initiator);
        EnemyHp.rescale(1, PlayerSlots.count);
    }

    /** Trước "Lưu và thoát": bỏ xe đã thêm cho đồng đội, để save có đúng các xe của map như chơi đơn. */
    public static void beforeSaveAndExit() {
        EnemyHp.rescale(PlayerSlots.count, 1);
        if (mapBikes >= 0) {
            Motorbikes.truncate(mapBikes);
        }
    }

    /** Sau {@link Motorbikes#update()} (chỉ đổi khung hình xe của máy): đổi khung hình xe đồng đội đang cưỡi. */
    public static void animateTeammateBikes() {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot != LOCAL) {
                PlayerSlots.select(slot);
                if (Player.motorbike != -1) {
                    Motorbikes.animateRidden(Player.motorbike);
                }
            }
        }

        PlayerSlots.select(LOCAL);
    }

    /** Mọi người đang cưỡi xe, trừ {@code owner} (đã có xe của map), được thêm một xe riêng. */
    private static void giveOwnBikes(int owner) {
        int me = PlayerSlots.current;
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot != owner) {
                PlayerSlots.select(slot);
                if (Player.motorbike != -1) {
                    Player.motorbike = Motorbikes.add(Player.x, Player.y, Player.facing);
                }
            }
        }

        PlayerSlots.select(me);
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
