package core.coop;

import core.app.MapLoader;
import core.combat.Combat;
import core.input.Input;
import core.item.Inventory;
import core.item.MoneyDrops;
import core.item.PotionDrops;
import core.map.GameMap;
import core.map.MapExits;
import core.monster.ArcProjectiles;
import core.monster.BoarBoss;
import core.monster.BossAI;
import core.monster.FinalBoss;
import core.monster.Projectiles;
import core.monster.RiverMonster;
import core.net.FeedLink;
import core.net.NetSession;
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
import core.quest.QuestAction;
import core.quest.QuestItem;
import core.render.Camera;
import core.render.Viewport;
import core.save.Save;
import core.save.SaveGame;
import core.story.Cutscene;
import core.story.MapEvent;
import core.ui.CoopUi;
import core.ui.Dialogue;
import core.ui.Hud;
import core.ui.MessageType;
import core.ui.Notice;
import core.ui.WorldMap;

/**
 * Chế độ nhiều người chơi (co-op). Khi {@link #active} là false (chơi đơn), game chạy đúng code gốc:
 * code gốc chỉ gọi vào đây sau khi kiểm tra {@code if (Coop.active)}.
 *
 * Mỗi nhân vật có trạng thái riêng trong {@link PlayerSlots}; mỗi frame, phần xử lý nhân vật của code
 * gốc được chạy lần lượt cho từng nhân vật. Nhân vật neo ({@link #anchor}) luôn được xử lý sau cùng và
 * là nhân vật được nạp trong phần còn lại của frame (giống nhau trên mọi máy, để mọi máy chạy ra cùng
 * một trạng thái). Nhân vật của máy này ({@link #me}) chỉ quyết định phím của bàn phím máy, camera vẽ,
 * HUD và phần vẽ (lúc vẽ, nhân vật được nạp là {@link #me}).
 */
public final class Coop {
    /**
     * Slot nhân vật neo: người đang có mặt có slot nhỏ nhất. Là nhân vật được nạp ngoài các hàm của Coop
     * khi đang mô phỏng; như nhau trên mọi máy (chỉ đổi khi có người vào / rời, qua {@link CoopFeed}).
     */
    public static int anchor;

    /** Giá trị đầu của {@link GameState#tick} khi nạp map (bản gốc lấy theo đồng hồ của máy). */
    public static int mapSeed;
    /** Đang chơi nhiều người. */
    public static boolean active;
    /** Đồng đội do {@link CoopBot} điều khiển (giai đoạn 1, chưa có mạng); tắt thì chỉ có phím của test. */
    public static boolean bots;
    /** Slot của nhân vật do máy này điều khiển (bàn phím của máy, camera vẽ, HUD). */
    public static int me;
    /** Đồng đội camera đang theo dõi khi nhân vật của máy chờ hồi sinh. */
    public static int spectated;
    /** Người khởi xướng lần đổi map gần nhất: save tự động khi vào map ghi nhân vật này. */
    public static int initiator;
    /**
     * Lời thoại đang mở là của một người nói chuyện với NPC / bạn học / cô bé ({@link #talker}): chỉ
     * người đó đọc tiếp (phím bắn), người khác vẫn chơi và thấy bong bóng, nhưng không nói chuyện
     * được với ai cho tới khi xong. Lời thoại khác (cutscene, sự kiện) vẫn dừng phím của mọi người.
     */
    public static boolean npcTalk;
    /** Người đang nói chuyện khi {@link #npcTalk}. */
    public static int talker;
    /**
     * Số xe của map (không kể xe thêm cho đồng đội); -1 khi map đang được nạp. Chỉ được gán khi bật
     * co-op (chơi đơn giữ giá trị mặc định).
     */
    private static int mapBikes;

    private Coop() {
    }

    /** Bắt đầu chơi {@code playerCount} người; mọi nhân vật bắt đầu là bản sao của nhân vật hiện tại. */
    public static void start(int playerCount) {
        start(playerCount, null);
    }

    /**
     * Bắt đầu chơi {@code playerCount} người với đường truyền frame {@code link} (null: không có mạng,
     * {@link core.net.Loopback}).
     */
    public static void start(int playerCount, FeedLink link) {
        anchor = 0;
        PlayerSlots.create(playerCount);
        LogicView.create(playerCount);
        CoopConfig.reset();
        CoopVote.reset();
        CoopDialogue.reset();
        CoopFeed.start(link, playerCount);
        EnemyHp.rescale(1, playerCount);
        active = true;
        initiator = anchor;
        npcTalk = false;
        talker = 0;
        CoopUi.reset();
        mapBikes = Motorbikes.count;
        giveOwnBikes(anchor);
        snapCamera();
    }

    /** Quay về chơi đơn, giữ nhân vật {@link #anchor}. */
    public static void stop() {
        CoopUi.reset();
        CoopFeed.stop();
        CoopConfig.clear();
        CoopVote.reset();
        CoopDialogue.reset();
        npcTalk = false;
        talker = 0;
        EnemyHp.rescale(PlayerSlots.players, 1);
        PlayerSlots.clear();
        LogicView.clear();
        anchor = 0;
        me = 0;
        active = false;
        bots = false;
    }

    /**
     * Thay {@link PlayerInput#update()}: xử lý phím của từng nhân vật (người đang chờ hồi sinh thì
     * không; người đang nói chuyện thì chỉ đọc lời thoại); nhân vật của máy đang chờ hồi sinh thì phím
     * trái / phải đổi người được theo dõi.
     */
    public static void updateInput() {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot != anchor && PlayerSlots.present[slot]) {
                updateInput(slot);
            }
        }

        updateInput(anchor);
        if (PlayerSlots.present[me] && PlayerSlots.waiting[me]) {
            updateSpectateInput(PlayerSlots.pressed[me]);
        }

        // Phím của người đang chờ hồi sinh bị bỏ, ở mọi máy như nhau (không dồn lại tới lúc hồi sinh).
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (PlayerSlots.present[slot] && PlayerSlots.waiting[slot]) {
                boolean[] pressed = PlayerSlots.pressed[slot];
                for (int k = 0; k < pressed.length; ++k) {
                    pressed[k] = false;
                }
            }
        }
    }

    private static void updateInput(int slot) {
        PlayerSlots.select(slot);
        if (bots && slot != me) {
            CoopBot.think(slot);
        }

        if (npcTalk && slot == talker) {
            updateTalk();
            return;
        }

        if (Dialogue.visible) {
            // Đang có lời thoại: không ai khác nói chuyện được.
            Input.pressed[Input.KEY_SOFT_RIGHT] = false;
        }

        if (!PlayerSlots.waiting[slot]) {
            boolean talking = Dialogue.visible;
            PlayerInput.update();
            if (!talking && Dialogue.visible) {
                npcTalk = true;
                talker = slot;
            }
        }
    }

    /**
     * Nhân vật đang được nạp đang nói chuyện: phím bắn đọc tiếp (như chơi đơn), các phím khác bị bỏ,
     * đọc hết thì chạy hành động của lời thoại với nhân vật này.
     */
    private static void updateTalk() {
        if (Input.pressed[Input.KEY_FIRE]) {
            Dialogue.advance();
            if (Dialogue.isFinished()) {
                Dialogue.visible = false;
                npcTalk = false;
                QuestAction.onDialogueFinished();
                if (Dialogue.visible && !Cutscene.playing) {
                    // Hành động mở tiếp lời thoại (vd. giao nhiệm vụ): vẫn là của người này.
                    npcTalk = true;
                    talker = PlayerSlots.current;
                }
            }
        }

        Input.clearPressed();
        Hud.dirty = true;
    }

    /** Thay {@link PlayerController#update()}: cập nhật từng nhân vật và bộ đếm hồi sinh. */
    public static void updatePlayers() {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot != anchor && PlayerSlots.present[slot]) {
                updatePlayer(slot);
            }
        }

        updatePlayer(anchor);
        PlayerSlots.storeCurrent();
    }

    /**
     * Thay {@link Camera#update()}: camera logic của mọi người ({@link LogicView}), rồi camera vẽ
     * của máy theo nhân vật của máy (đang chờ hồi sinh thì theo người được theo dõi), hoặc cùng tâm
     * với camera cutscene; rung màn hình chỉ ở camera vẽ.
     */
    public static void updateCameras() {
        LogicView.update();
        if (Camera.followsPlayer) {
            int slot = me;
            if (PlayerSlots.waiting[me]) {
                if (!PlayerSlots.isAlive(spectated)) {
                    spectated = nextAlive(spectated, 1);
                }

                slot = spectated;
            }

            Camera.targetX = PlayerSlots.x[slot] - Viewport.viewCenterX + Camera.leadX * PlayerSlots.facing[slot];
            Camera.targetY = PlayerSlots.y[slot] - Camera.offsetY;
        } else {
            LogicView.placeCameraOnCut();
        }

        Camera.update();
    }

    /** Camera vẽ tới ngay chỗ nhân vật của máy này (bắt đầu chơi, nạp map xong). */
    private static void snapCamera() {
        if (Camera.followsPlayer) {
            PlayerSlots.storeCurrent();
            Camera.x = Camera.targetX = PlayerSlots.x[me] - Viewport.viewCenterX + Camera.leadX * PlayerSlots.facing[me];
            Camera.y = Camera.targetY = PlayerSlots.y[me] - Camera.offsetY;
            Camera.clampPosition();
        }
    }

    private static void updatePlayer(int slot) {
        PlayerSlots.select(slot);
        if (!PlayerSlots.waiting[slot] && (CoopVote.parked >> slot & 1) == 0) {
            PlayerController.update();
        }

        if (Player.action != PlayerAction.DEAD) {
            PlayerSlots.respawnTimer[slot] = 0;
            return;
        }

        // Đếm từ frame đầu tiên thấy nhân vật đã chết (HP về 0).
        if (PlayerSlots.respawnTimer[slot] == 0) {
            PlayerSlots.respawnTimer[slot] = CoopConfig.reviveTicks;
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
                int cur = PlayerSlots.current;
                PlayerSlots.waiting[cur] = true;
                if (cur == me) {
                    spectated = nextAlive(me, 1);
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
        int cur = PlayerSlots.current;
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            PlayerSlots.select(slot);
            if (slot == cur) {
                PlayerSlots.waiting[slot] = false;
                PlayerSlots.respawnTimer[slot] = 0;
            } else {
                respawnLoaded(false);
            }
        }

        PlayerSlots.select(cur);
    }

    /**
     * Điều kiện vị trí của sự kiện map ({@code condition}: MapEvent.WAIT_PLAYER_*, tham số px, py) với
     * mọi người còn sống, nhân vật neo xét trước. Người khác thỏa điều kiện thì nhân vật neo (nhân vật
     * cutscene điều khiển) tới chỗ người đó. Trả về true nếu có người thỏa.
     */
    public static boolean eventReached(int condition, int px, int py) {
        PlayerSlots.storeCurrent();
        for (int i = 0; i < PlayerSlots.count; ++i) {
            int slot = i == 0 ? anchor : i == anchor ? 0 : i;
            if (!PlayerSlots.isAlive(slot)) {
                continue;
            }

            int x = PlayerSlots.x[slot];
            boolean reached;
            if (condition == MapEvent.WAIT_PLAYER_PAST_X) {
                reached = x > px;
            } else if (condition == MapEvent.WAIT_PLAYER_OFFSCREEN_RIGHT) {
                reached = x > LogicView.right(slot);
            } else {
                reached = x < px && x > px - 96 && PlayerSlots.y[slot] == py;
            }

            if (reached) {
                if (slot != anchor) {
                    bringAnchorTo(slot);
                }

                return true;
            }
        }

        return false;
    }

    /** Nhân vật neo (đang chết thì hồi sinh trước) tới chỗ người slot {@code slot}. */
    private static void bringAnchorTo(int slot) {
        int cur = PlayerSlots.current;
        PlayerSlots.select(anchor);
        if (Player.action == PlayerAction.DEAD) {
            respawnLoaded(false);
        }

        Player.x = PlayerSlots.x[slot];
        Player.y = PlayerSlots.y[slot];
        Player.vx = 0;
        Player.vy = 0;
        Player.crate = -1;
        Player.action = Player.motorbike == -1 ? PlayerAction.FALL : PlayerAction.MOTORBIKE_FALL;
        Player.actionTimer = 0;
        Player.actionTimer2 = 0;
        PlayerSlots.storeCurrent();
        PlayerSlots.select(cur);
    }

    /** Bạn học {@code i} bắt đầu đi chỗ khác: ai đang đứng cạnh để nói chuyện với bạn học này thì thôi. */
    public static void onClassmateLeaves(int i) {
        int cur = PlayerSlots.current;
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            PlayerSlots.select(slot);
            if (Player.nearClassmate == i) {
                Player.nearClassmate = -1;
                Hud.rightSoftKeyLabel = " ";
                Hud.dirty = true;
            }
        }

        PlayerSlots.select(cur);
    }

    // =====================================================================================
    // Người chơi vào / rời (sự kiện của CoopFeed)

    /**
     * Người chơi vào slot {@code slot} đang trống: nhân vật xuất hiện ở chỗ nhân vật neo (bản sao, không
     * cưỡi xe), đầy HP / MP; HP kẻ địch theo số người mới.
     */
    static void join(int slot) {
        if (slot < 0 || slot >= PlayerSlots.count || PlayerSlots.present[slot]) {
            return;
        }

        int before = PlayerSlots.players;
        PlayerSlots.select(anchor);
        PlayerSlots.copyCurrentTo(slot);
        PlayerSlots.present[slot] = true;
        ++PlayerSlots.players;
        EnemyHp.rescale(before, PlayerSlots.players);
        PlayerSlots.select(slot);
        Player.vx = 0;
        Player.vy = 0;
        Player.action = PlayerAction.FALL;
        Player.actionTimer = 0;
        Player.actionTimer2 = 0;
        Player.motorbike = -1;
        Player.crate = -1;
        Player.nearNpc = -1;
        Player.nearClassmate = -1;
        Player.nearGirl = false;
        Hud.rightSoftKeyLabel = " ";
        PlayerStats.hp = PlayerStats.maxHp;
        PlayerStats.mp = PlayerStats.maxMp;
        PlayerSlots.waiting[slot] = false;
        PlayerSlots.respawnTimer[slot] = 0;
        clearKeys(slot);
        clearSlotBits(slot);
        anchor = PlayerSlots.lowestPresent();
        PlayerSlots.select(anchor);
        Hud.dirty = true;
    }

    /** Slot {@code slot} có người mới / vừa trống: chưa bỏ phiếu, chưa nhấn đọc tiếp, không chờ ở lối ra. */
    private static void clearSlotBits(int slot) {
        int mask = ~(1 << slot);
        CoopVote.yes &= mask;
        CoopVote.no &= mask;
        CoopVote.parked &= mask;
        CoopDialogue.ready &= mask;
    }

    /**
     * Người chơi slot {@code slot} rời đi: nhân vật thôi cưỡi xe (xe ở lại chỗ đó), người chết được hồi
     * sinh trước (nhân vật của slot trống luôn còn sống), đang nói chuyện thì lời thoại đóng; HP kẻ địch
     * theo số người mới; người neo rời thì người có mặt có slot nhỏ nhất làm neo. Người cuối cùng không
     * rời được (giữ phiên).
     */
    static void leave(int slot) {
        if (slot < 0 || slot >= PlayerSlots.count || !PlayerSlots.present[slot] || PlayerSlots.players == 1) {
            return;
        }

        PlayerSlots.select(slot);
        if (Player.action == PlayerAction.DEAD) {
            respawnLoaded(false);
        }

        if (Player.motorbike != -1) {
            Motorbikes.falling[Player.motorbike] = 1;
            Player.motorbike = -1;
            Player.action = PlayerAction.FALL;
        }

        Player.crate = -1;
        PlayerSlots.waiting[slot] = false;
        PlayerSlots.respawnTimer[slot] = 0;
        clearKeys(slot);
        clearSlotBits(slot);
        if (npcTalk && talker == slot) {
            endNpcTalk();
        }

        int before = PlayerSlots.players;
        PlayerSlots.present[slot] = false;
        --PlayerSlots.players;
        EnemyHp.rescale(before, PlayerSlots.players);
        anchor = PlayerSlots.lowestPresent();
        PlayerSlots.select(anchor);
        if (spectated == slot) {
            spectated = nextAlive(spectated, 1);
        }

        Hud.dirty = true;
    }

    private static void clearKeys(int slot) {
        for (int k = 0; k < Input.KEY_COUNT; ++k) {
            PlayerSlots.held[slot][k] = false;
            PlayerSlots.pressed[slot][k] = false;
        }
    }

    /** Gọi khi lên cấp: người còn sống hồi đầy HP / MP, người đang chết hồi sinh với đầy HP / MP. */
    public static void onLevelUp() {
        int cur = PlayerSlots.current;
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            PlayerSlots.select(slot);
            if (Player.action == PlayerAction.DEAD) {
                respawnLoaded(true);
            } else {
                PlayerStats.hp = PlayerStats.maxHp;
                PlayerStats.mp = PlayerStats.maxMp;
            }
        }

        PlayerSlots.select(cur);
    }

    /**
     * Bắt đầu cutscene: dừng lời thoại NPC đang mở (cutscene dùng lời thoại riêng), người đang chết
     * hồi sinh ngay ở điểm đầu map với 1/3 HP / MP.
     */
    public static void onCutsceneStart() {
        endNpcTalk();
        reviveDead();
        // Cutscene.start chỉ xóa phím của nhân vật đang được nạp: xóa phím của mọi người.
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            clearKeys(slot);
        }
    }

    /** Bỏ lời thoại NPC đang mở (không chạy hành động của lời thoại). */
    private static void endNpcTalk() {
        if (npcTalk) {
            npcTalk = false;
            Dialogue.visible = false;
        }
    }

    private static void reviveDead() {
        int cur = PlayerSlots.current;
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            PlayerSlots.select(slot);
            if (Player.action == PlayerAction.DEAD) {
                respawnLoaded(false);
            }
        }

        PlayerSlots.select(cur);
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
     * Thay {@link MapExits#leaveAtEdge()}, mỗi frame: đếm giờ / kết quả cuộc bỏ phiếu đang diễn ra; người
     * còn sống tới lối ra thì mở cuộc bỏ phiếu ra lối ra đó (đang có cuộc ra cùng lối ra thì tính là
     * "Có"), rồi đứng lại ở mép map (lối ra dưới đáy: đứng im) chờ kết quả. Thông qua thì người mở đưa cả
     * đội sang map khác. Trả về true nếu đã bắt đầu chuyển map.
     */
    public static boolean leaveAtEdge() {
        CoopVote.tick();
        if (bots && CoopVote.active()) {
            // Đồng đội do bot điều khiển luôn đồng ý.
            for (int slot = 0; slot < PlayerSlots.count; ++slot) {
                if (slot != me) {
                    CoopVote.cast(slot, CoopVote.id, true);
                }
            }
        }

        if (resolveVote()) {
            return true;
        }

        for (int slot = PlayerSlots.count - 1; slot >= 0; --slot) {
            if (!PlayerSlots.isAlive(slot)) {
                continue;
            }

            PlayerSlots.select(slot);
            int exit = MapExits.exitAt();
            if (exit == MapExits.EXIT_NONE) {
                continue;
            }

            if (exit == MapExits.EXIT_BLOCKED) {
                MapExits.take(exit);
                PlayerSlots.select(anchor);
                return true;
            }

            if (CoopVote.canStart()) {
                CoopVote.start(CoopVote.EXIT, slot, exit);
                if (resolveVote()) {
                    return true;
                }
            } else if (CoopVote.kind == CoopVote.EXIT && CoopVote.target == exit) {
                CoopVote.cast(slot, CoopVote.id, true);
                if (resolveVote()) {
                    return true;
                }
            }

            PlayerSlots.select(slot);
            if (exit == MapExits.EXIT_BOTTOM) {
                // Đứng im ngay trên đáy map (không rơi tiếp, không chết) tới khi có kết quả.
                Player.y = GameMap.pixelHeight - 5;
                Player.vx = 0;
                Player.vy = 0;
                CoopVote.parked |= 1 << slot;
            } else {
                MapExits.holdAtEdge(exit);
            }
        }

        PlayerSlots.select(anchor);
        return false;
    }

    /**
     * Cuộc bỏ phiếu đang diễn ra có kết quả thì kết thúc: thông qua thì người mở ra lối ra / chuyển vùng
     * (trả về true nếu đã bắt đầu chuyển map), không thì báo cho mọi người. Không còn cuộc nào thì người
     * đang chờ ở lối ra dưới đáy map về điểm đầu map.
     */
    private static boolean resolveVote() {
        int result = CoopVote.check();
        if (result != CoopVote.PENDING) {
            int kind = CoopVote.kind;
            int slot = CoopVote.initiator;
            int target = CoopVote.target;
            CoopVote.end(result == CoopVote.PASSED);
            if (result == CoopVote.PASSED) {
                if (kind == CoopVote.EXIT ? takeExit(slot, target) : travelNow(slot, target)) {
                    PlayerSlots.select(anchor);
                    return true;
                }
            } else if (result == CoopVote.FAILED) {
                Notice.show("Không đủ người đồng ý chuyển map.");
            } else {
                Notice.show("Cuộc bỏ phiếu đã bị hủy.");
            }
        }

        if (!CoopVote.active() && CoopVote.parked != 0) {
            unpark();
        }

        return false;
    }

    /** Người chờ ở lối ra dưới đáy map về điểm đầu map (như rơi xuống, nhưng không mất HP). */
    private static void unpark() {
        int cur = PlayerSlots.current;
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if ((CoopVote.parked >> slot & 1) != 0 && PlayerSlots.present[slot]) {
                PlayerSlots.select(slot);
                Player.x = Player.checkpointX;
                Player.y = Player.checkpointY;
                Player.vx = 0;
                Player.vy = 0;
                Player.action = Player.motorbike == -1 ? PlayerAction.FALL : PlayerAction.MOTORBIKE_FALL;
                Player.actionTimer = 0;
                Player.actionTimer2 = 0;
            }
        }

        CoopVote.parked = 0;
        PlayerSlots.select(cur);
    }

    /** Người slot {@code slot} (đang chết thì hồi sinh trước) đi qua lối ra {@code exit}, cả đội theo. */
    private static boolean takeExit(int slot, int exit) {
        PlayerSlots.select(slot);
        if (Player.action == PlayerAction.DEAD) {
            respawnLoaded(false);
        }

        MapExits.take(exit);
        return true;
    }

    /**
     * Gọi từ {@link core.app.MapLoader#change} khi nhân vật đang được nạp (người khởi xướng) đã được đặt ở điểm
     * vào map mới: mọi người tới cùng chỗ, người đang chết hồi sinh với 1/3 HP / MP, người đang cưỡi
     * xe vẫn cưỡi (xe được mang theo).
     */
    public static void onMapChange() {
        endNpcTalk();
        // Map đổi (kể cả theo đường khác: cutscene, nạp save...): cuộc bỏ phiếu không còn đúng nữa.
        CoopVote.end(true);
        CoopVote.parked = 0;
        CoopUi.close();
        initiator = PlayerSlots.current;
        mapBikes = -1;
        EnemyHp.rescale(PlayerSlots.players, 1);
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
            } else {
                // Rơi xuống chỗ mới (đang cưỡi thì rơi cùng xe). Giữ "xe bay lên" với vy = 0 thì không
                // bao giờ hết bay (chỉ hết khi vy tăng tới 0): rơi mãi khỏi map.
                Player.action = Player.motorbike == -1 ? PlayerAction.FALL : PlayerAction.MOTORBIKE_FALL;
                Player.actionTimer = 0;
                Player.actionTimer2 = 0;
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

    /**
     * Nạp map xong (sau save / nạp save): quay về nhân vật neo, đặt lại camera logic và camera vẽ, mỗi
     * người đang cưỡi có xe riêng.
     */
    public static void onMapLoaded() {
        PlayerSlots.select(anchor);
        LogicView.reset();
        snapCamera();
        mapBikes = Motorbikes.count;
        giveOwnBikes(initiator);
        EnemyHp.rescale(1, PlayerSlots.players);
    }

    /**
     * Vừa khôi phục snapshot (nạp map xong, trạng thái mô phỏng đã là của lúc chụp): giao diện của máy
     * đóng, camera vẽ tới ngay nhân vật của máy (đang chờ hồi sinh thì theo một đồng đội còn sống).
     */
    static void onSnapshotRestored() {
        CoopUi.reset();
        if (PlayerSlots.waiting[me]) {
            spectated = nextAlive(me, 1);
        }

        snapCamera();
        Hud.dirty = true;
    }

    /** Trước "Lưu và thoát": bỏ xe đã thêm cho đồng đội, để save có đúng các xe của map như chơi đơn. */
    public static void beforeSaveAndExit() {
        EnemyHp.rescale(PlayerSlots.players, 1);
        if (mapBikes >= 0) {
            Motorbikes.truncate(mapBikes);
        }
    }

    /**
     * Lệnh "Lưu" của nhân vật đang được nạp: ghi save như chơi đơn với nhân vật này (chỉ khi đứng
     * yên, như "Lưu và thoát"). Save có HP gốc của boss và chỉ các xe của map; game chạy tiếp như cũ.
     */
    static void save() {
        boolean mine = PlayerSlots.current == me;
        if (Player.action != PlayerAction.STAND) {
            if (mine) {
                CoopUi.notice(MessageType.GAME_NOTICE, "Bạn chỉ có thể lưu khi nhân vật đang đứng yên.");
            }

            return;
        }

        if (NetSession.online()) {
            // Chơi mạng: save nằm trên server (snapshot do máy của người ra lệnh gửi lên), không ghi
            // save chơi đơn của máy.
            if (mine) {
                NetSession.requestSave();
                CoopUi.notice("Đã lưu!");
            }

            return;
        }

        int boarHp = BoarBoss.hp;
        int tonikuHp = Toniku.hp;
        int finalBossHp = FinalBoss.hp;
        int riverHp = RiverMonster.hp;
        BoarBoss.hp = EnemyHp.base(boarHp);
        Toniku.hp = EnemyHp.base(tonikuHp);
        FinalBoss.hp = EnemyHp.base(finalBossHp);
        RiverMonster.hp = EnemyHp.base(riverHp);
        int bikes = Motorbikes.count;
        int[] bikeX = Motorbikes.x;
        int[] bikeY = Motorbikes.y;
        int[] bikeFacing = Motorbikes.facing;
        int[] bikeFrame = Motorbikes.frame;
        int[] bikeFalling = Motorbikes.falling;
        int[] bikeVy = Motorbikes.vy;
        if (mapBikes >= 0) {
            Motorbikes.truncate(mapBikes);
        }

        SaveGame.save();
        Motorbikes.count = bikes;
        Motorbikes.x = bikeX;
        Motorbikes.y = bikeY;
        Motorbikes.facing = bikeFacing;
        Motorbikes.frame = bikeFrame;
        Motorbikes.falling = bikeFalling;
        Motorbikes.vy = bikeVy;
        BoarBoss.hp = boarHp;
        Toniku.hp = tonikuHp;
        FinalBoss.hp = finalBossHp;
        RiverMonster.hp = riverHp;
        if (mine) {
            CoopUi.notice("Đã lưu!");
        }
    }

    /**
     * Lệnh chuyển đến vùng {@code area} (bản đồ thế giới) của nhân vật đang được nạp: mở cuộc bỏ phiếu
     * (tiền chỉ bị trừ khi thông qua). Trả về true nếu đã bắt đầu chuyển map (chỉ có một người).
     */
    static boolean travel(int area) {
        int slot = PlayerSlots.current;
        int from = WorldMap.areaOfMap(GameMap.id);
        if (!PlayerSlots.isAlive(slot) || PlayerSlots.waiting[slot] || area < 0 || area >= WorldMap.AREA_COUNT || !WorldMap.visited[area] || area == from) {
            return false;
        }

        if (WorldMap.travelCost(from, area) > Inventory.money) {
            if (slot == me) {
                CoopUi.notice(MessageType.NOT_ENOUGH_MONEY, null);
            }

            return false;
        }

        if (!CoopVote.canStart()) {
            if (slot == me) {
                CoopUi.notice(CoopVote.active() ? "Đang có một cuộc bỏ phiếu khác." : "Vừa bỏ phiếu xong, hãy thử lại sau ít giây.");
            }

            return false;
        }

        CoopVote.start(CoopVote.TRAVEL, slot, area);
        return resolveVote();
    }

    /**
     * Cuộc bỏ phiếu chuyển vùng thông qua: người slot {@code slot} trả tiền và chuyển đến vùng
     * {@code area}, cả đội theo. Không còn đủ tiền thì không đi (báo cho mọi người).
     */
    private static boolean travelNow(int slot, int area) {
        PlayerSlots.select(slot);
        int cost = WorldMap.travelCost(WorldMap.areaOfMap(GameMap.id), area);
        if (cost > Inventory.money) {
            Notice.show("Không đủ tiền để chuyển vùng.");
            return false;
        }

        if (Player.action == PlayerAction.DEAD) {
            respawnLoaded(false);
        }

        Inventory.money -= cost;
        MapLoader.releaseSprites();
        Player.checkpointX = Player.x = WorldMap.spawnTileX[area] * GameMap.TILE_SIZE;
        Player.checkpointY = Player.y = WorldMap.spawnTileY[area] * GameMap.TILE_SIZE;
        Save.pendingSave = true;
        MapLoader.change(area);
        return true;
    }

    /** Sau {@link Motorbikes#update()} (chỉ đổi khung hình xe của máy): đổi khung hình xe đồng đội đang cưỡi. */
    public static void animateTeammateBikes() {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot != anchor) {
                PlayerSlots.select(slot);
                if (Player.motorbike != -1) {
                    Motorbikes.animateRidden(Player.motorbike);
                }
            }
        }

        PlayerSlots.select(anchor);
    }

    /** Mọi người đang cưỡi xe, trừ {@code owner} (đã có xe của map), được thêm một xe riêng. */
    private static void giveOwnBikes(int owner) {
        int cur = PlayerSlots.current;
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot != owner) {
                PlayerSlots.select(slot);
                if (Player.motorbike != -1) {
                    Player.motorbike = Motorbikes.add(Player.x, Player.y, Player.facing);
                }
            }
        }

        PlayerSlots.select(cur);
    }

    // =====================================================================================
    // Camera khi nhân vật của máy đang chờ hồi sinh

    /**
     * Phím trái / phải ({@code pressed}: phím của máy) đổi đồng đội đang được camera theo dõi. Chỉ đổi
     * trạng thái riêng của máy (chỉ máy này chạy).
     */
    private static void updateSpectateInput(boolean[] pressed) {
        if (pressed[Input.KEY_LEFT]) {
            spectated = nextAlive(spectated, -1);
        } else if (pressed[Input.KEY_RIGHT]) {
            spectated = nextAlive(spectated, 1);
        }
    }

    /** Đồng đội còn sống kế tiếp sau {@code from} theo chiều {@code step} (±1); không có thì trả về {@code from}. */
    private static int nextAlive(int from, int step) {
        int n = PlayerSlots.count;
        for (int i = 1; i < n; ++i) {
            int slot = ((from + step * i) % n + n) % n;
            if (slot != me && PlayerSlots.isAlive(slot)) {
                return slot;
            }
        }

        return from;
    }

    /** Thay {@link GirlAI#update()}: cô gái đi theo người còn sống gần nhất. */
    public static void updateGirl() {
        PlayerSlots.selectTarget(Girl.x, Girl.y);
        LogicView.enter(PlayerSlots.current);
        GirlAI.update();
        LogicView.exit();
        PlayerSlots.select(anchor);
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

        PlayerSlots.select(anchor);
    }

    /**
     * Gọi sau khi đạn đã được cập nhật và va chạm với {@link #anchor}: đạn trúng (hoặc bị chém bật
     * bởi) đồng đội còn sống.
     */
    public static void hitTeammates() {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot != anchor && PlayerSlots.isAlive(slot)) {
                PlayerSlots.select(slot);
                if (Projectiles.hitTest(Player.x, Player.y, Player.halfWidth, Player.halfHeight, Player.action == PlayerAction.ATTACK && Player.weapon == 0)) {
                    Combat.damagePlayer(Projectiles.hitDamage, Projectiles.hitDirection);
                }

                if (Player.action != PlayerAction.DEAD && ArcProjectiles.hitTest(Player.x, Player.y, Player.halfWidth, Player.halfHeight)) {
                    Combat.damagePlayer(ArcProjectiles.hitDamage, ArcProjectiles.hitDirection);
                }
            }
        }

        PlayerSlots.select(anchor);
    }

    /** Gọi sau phần nhặt đồ của {@link #anchor}: đồng đội còn sống nhặt tiền, bình và bí kíp. */
    public static void pickUpItems() {
        for (int slot = 0; slot < PlayerSlots.count; ++slot) {
            if (slot != anchor && PlayerSlots.isAlive(slot)) {
                PlayerSlots.select(slot);
                if (MoneyDrops.pickUp(Player.x, Player.y, Player.height) | PotionDrops.pickUp(Player.x, Player.y, Player.height)) {
                    Hud.dirty = true;
                }

                QuestItem.pickUp();
            }
        }

        PlayerSlots.select(anchor);
    }

    /** Trạng thái mô phỏng trong snapshot ({@link Snapshot}): cùng một danh sách để ghi và đọc. */
    public static void snapshot(Snapshot s) {
        anchor = s.i(anchor);
        mapSeed = s.i(mapSeed);
        bots = s.b(bots);
        initiator = s.i(initiator);
        npcTalk = s.b(npcTalk);
        talker = s.i(talker);
        mapBikes = s.i(mapBikes);
    }
}
