package core.coop;

import core.input.Input;
import core.player.Player;
import core.player.PlayerAction;
import core.player.PlayerStats;
import core.render.HeroSprites;
import core.ui.Hud;
import core.util.MathUtil;
import javax.microedition.lcdui.Image;

/**
 * Trạng thái riêng của từng nhân vật khi chơi nhiều người.
 *
 * Code gốc của nhân vật chỉ biết một nhân vật duy nhất ({@link Player}, HP / MP trong
 * {@link PlayerStats}, phím trong {@link Input}). Khi chơi nhiều người, các field đó luôn chứa
 * nhân vật {@link #current}; trạng thái của mọi nhân vật nằm trong các mảng cùng tên bên dưới
 * (chỉ số = slot). {@link #select(int)} ghi nhân vật hiện tại vào mảng rồi nạp nhân vật khác ra.
 *
 * Ngoài các hàm của {@link Coop}, nhân vật được nạp luôn là {@link Coop#anchor} (như nhau trên mọi
 * máy), trừ lúc vẽ: khi đó là {@link Coop#me} (nhân vật của máy này), nên phần vẽ và HUD vẫn đọc
 * {@link Player} như cũ.
 * Mảng của slot đang được nạp có thể cũ hơn {@link Player}; {@link #storeCurrent()} đồng bộ lại.
 *
 * Chỉ số dùng chung (HP / MP tối đa, cấp, EXP, tiền, kỹ năng...) không nằm ở đây.
 */
public final class PlayerSlots {
    /** Số slot (max_player của server); 0 khi chơi đơn. Slot có thể trống ({@link #present}). */
    public static int count;
    /** Số người chơi đang có mặt. */
    public static int players;
    /**
     * Slot có người chơi. Slot trống không được cập nhật, không được vẽ, không bị nhắm tới và không
     * nhận phím; nhân vật của nó vẫn được giữ (đổi map vẫn được đưa theo) cho tới khi có người vào lại.
     */
    public static boolean[] present;
    /** Slot đang được nạp vào {@link Player}. */
    public static int current;

    public static int[] x;
    public static int[] y;
    public static int[] vx;
    public static int[] vy;
    public static int[] facing;
    public static int[] action;
    public static int[] pose;
    public static int[] actionTimer;
    public static int[] actionTimer2;
    public static int[] weapon;
    public static int[] slashEffect;
    public static int[] comboStep;
    public static int[] comboCount;
    public static int[] width;
    public static int[] height;
    public static int[] halfWidth;
    public static int[] halfHeight;
    public static int[] quarterWidth;
    public static int[] quarterHeight;
    public static int[] checkpointX;
    public static int[] checkpointY;
    public static int[] sprintBonus;
    public static int[] moveSpeed;
    public static int[] runOnWaterSpeed;
    public static int[] underwaterSpeed;
    public static int[] motorbikeSpeed;
    public static int[] hurtRecovery;
    public static int[] nearNpc;
    public static int[] nearClassmate;
    public static int[] motorbike;
    public static int[] crate;
    public static boolean[] comboQueued;
    public static boolean[] launchHit;
    public static boolean[] hidden;
    public static boolean[] transformed;
    public static boolean[] nearGirl;
    /**
     * Nhãn phím mềm phải ({@link Hud#rightSoftKeyLabel}): cho biết nhân vật đang đứng cạnh ai để nói
     * chuyện, nên là trạng thái riêng của từng nhân vật.
     */
    public static String[] talkLabel;
    /** HP / MP hiện tại (HP / MP tối đa dùng chung, ở {@link PlayerStats}). */
    public static int[] hp;
    public static int[] mp;

    /**
     * Ảnh đầu của nhân vật đang là ảnh biến hình (biến hình, hoặc đang nhấp nháy). Ảnh đầu của
     * HeroSprites luôn theo nhân vật đang được nạp; đổi nhân vật thì đổi lại ảnh cho khớp.
     */
    public static boolean[] transformHead;

    /**
     * Số frame còn lại tới lúc hồi sinh, đếm từ lúc HP về 0 ({@link CoopConfig#reviveTicks}); 0 nếu còn
     * sống. Không đổi chỗ khi nạp nhân vật.
     */
    public static int[] respawnTimer;
    /** Xác đã rơi khỏi màn hình: đang chờ hồi sinh, không cập nhật và không vẽ. */
    public static boolean[] waiting;

    /** Phím của từng nhân vật, từ bundle của từng frame ({@link CoopFeed}), kể cả nhân vật của máy. */
    public static boolean[][] held;
    public static boolean[][] pressed;

    private PlayerSlots() {
    }

    /** Tạo {@code n} nhân vật (đều có mặt), tất cả là bản sao của nhân vật hiện tại; nhân vật được nạp là slot 0. */
    static void create(int n) {
        count = n;
        players = n;
        current = 0;
        present = new boolean[n];
        x = new int[n];
        y = new int[n];
        vx = new int[n];
        vy = new int[n];
        facing = new int[n];
        action = new int[n];
        pose = new int[n];
        actionTimer = new int[n];
        actionTimer2 = new int[n];
        weapon = new int[n];
        slashEffect = new int[n];
        comboStep = new int[n];
        comboCount = new int[n];
        width = new int[n];
        height = new int[n];
        halfWidth = new int[n];
        halfHeight = new int[n];
        quarterWidth = new int[n];
        quarterHeight = new int[n];
        checkpointX = new int[n];
        checkpointY = new int[n];
        sprintBonus = new int[n];
        moveSpeed = new int[n];
        runOnWaterSpeed = new int[n];
        underwaterSpeed = new int[n];
        motorbikeSpeed = new int[n];
        hurtRecovery = new int[n];
        nearNpc = new int[n];
        nearClassmate = new int[n];
        motorbike = new int[n];
        crate = new int[n];
        comboQueued = new boolean[n];
        launchHit = new boolean[n];
        hidden = new boolean[n];
        transformed = new boolean[n];
        nearGirl = new boolean[n];
        talkLabel = new String[n];
        hp = new int[n];
        mp = new int[n];
        transformHead = new boolean[n];
        respawnTimer = new int[n];
        waiting = new boolean[n];
        held = new boolean[n][];
        pressed = new boolean[n][];
        for (int slot = 0; slot < n; ++slot) {
            present[slot] = true;
            transformHead[slot] = HeroSprites.transformHeadShown;
            held[slot] = new boolean[Input.KEY_COUNT];
            pressed[slot] = new boolean[Input.KEY_COUNT];
            store(slot);
        }
    }

    /** Bỏ mọi nhân vật trừ slot 0, quay về chơi đơn. */
    static void clear() {
        select(Coop.anchor);
        count = 0;
        players = 0;
        present = null;
        transformHead = null;
        respawnTimer = null;
        waiting = null;
        held = null;
        pressed = null;
        Input.held = Input.deviceHeld;
        Input.pressed = Input.devicePressed;
    }

    /** Nạp nhân vật {@code slot} vào {@link Player} / {@link PlayerStats} / {@link Input}. */
    public static void select(int slot) {
        if (slot == current) {
            return;
        }

        store(current);
        load(slot);
        if (transformHead[slot] != HeroSprites.transformHeadShown) {
            HeroSprites.swapHeadImages();
        }

        current = slot;
    }

    /**
     * Nạp nhân vật mà kẻ địch / cô gái ở (x, y) nhắm tới: người gần nhất trong số người quái nhìn
     * thấy được (còn sống, không ẩn thân, không độn thổ); không có ai như vậy thì người còn sống gần
     * nhất; không còn ai sống thì giữ nhân vật đang nạp.
     */
    public static void selectTarget(int x, int y) {
        storeCurrent();
        int best = -1;
        int bestDistance = 0;
        boolean bestVisible = false;
        for (int slot = 0; slot < count; ++slot) {
            if (!isAlive(slot)) {
                continue;
            }

            boolean visible = !hidden[slot] && action[slot] != PlayerAction.BURROWED;
            int distance = MathUtil.abs(PlayerSlots.x[slot] - x) + MathUtil.abs(PlayerSlots.y[slot] - y);
            if (best == -1 || (visible && !bestVisible) || (visible == bestVisible && distance < bestDistance)) {
                best = slot;
                bestDistance = distance;
                bestVisible = visible;
            }
        }

        if (best != -1) {
            select(best);
        }
    }

    /** Chép nhân vật đang được nạp sang mọi slot (sau khi nạp save): ai cũng như người khởi xướng. */
    static void copyCurrentToAll() {
        for (int slot = 0; slot < count; ++slot) {
            store(slot);
            transformHead[slot] = transformHead[current];
            waiting[slot] = false;
            respawnTimer[slot] = 0;
        }
    }

    /** Xe {@code bike} đang được một nhân vật khác nhân vật đang nạp cưỡi. */
    public static boolean bikeTakenByOther(int bike) {
        for (int slot = 0; slot < count; ++slot) {
            if (slot != current && motorbike[slot] == bike) {
                return true;
            }
        }

        return false;
    }

    /** Nhân vật {@code slot} có mặt và còn sống (theo mảng; gọi {@link #storeCurrent()} trước nếu cần). */
    public static boolean isAlive(int slot) {
        return present[slot] && action[slot] != PlayerAction.DEAD;
    }

    /** Số người đang có mặt trong các slot có bit trong {@code bits}. */
    public static int countPresent(int bits) {
        int n = 0;
        for (int slot = 0; slot < count; ++slot) {
            if (present[slot] && (bits >> slot & 1) != 0) {
                ++n;
            }
        }

        return n;
    }

    /** Slot có mặt nhỏ nhất (nhân vật neo); -1 nếu không còn ai. */
    static int lowestPresent() {
        for (int slot = 0; slot < count; ++slot) {
            if (present[slot]) {
                return slot;
            }
        }

        return -1;
    }

    /** Chép nhân vật đang được nạp sang slot {@code slot} (vị trí, chỉ số, ảnh đầu...). */
    static void copyCurrentTo(int slot) {
        store(slot);
        transformHead[slot] = transformHead[current];
    }

    /**
     * Vừa đọc snapshot: phím của {@link Input} và nhãn phím mềm phải là của nhân vật đang được nạp,
     * ảnh đầu của HeroSprites khớp nhân vật đang được nạp (ảnh biến hình được nạp nếu có người cần).
     */
    static void onRestored() {
        Input.held = held[current];
        Input.pressed = pressed[current];
        Hud.rightSoftKeyLabel = talkLabel[current];
        for (int slot = 0; slot < count; ++slot) {
            if (transformHead[slot] && HeroSprites.heads != null) {
                HeroSprites.loadTransformHeads();
            }
        }

        if (transformHead[current] != HeroSprites.transformHeadShown) {
            HeroSprites.swapHeadImages();
        }
    }

    /** Nhân vật đang được nạp vừa đổi ảnh đầu (biến hình / hết biến hình / nhấp nháy). */
    public static void onTransformHeadsSwapped() {
        transformHead[current] = !transformHead[current];
    }

    /** Bộ ảnh đầu dùng để vẽ nhân vật {@code slot} trong khi nhân vật khác đang được nạp. */
    public static Image[] headImages(int slot) {
        if (transformHead[slot] == HeroSprites.transformHeadShown || HeroSprites.transformHeads == null) {
            return HeroSprites.heads;
        }

        return HeroSprites.transformHeads;
    }

    /** Ghi nhân vật đang được nạp vào mảng của nó (để đọc được trạng thái mới nhất của mọi slot). */
    public static void storeCurrent() {
        store(current);
    }

    private static void load(int slot) {
        Player.x = x[slot];
        Player.y = y[slot];
        Player.vx = vx[slot];
        Player.vy = vy[slot];
        Player.facing = facing[slot];
        Player.action = action[slot];
        Player.pose = pose[slot];
        Player.actionTimer = actionTimer[slot];
        Player.actionTimer2 = actionTimer2[slot];
        Player.weapon = weapon[slot];
        Player.slashEffect = slashEffect[slot];
        Player.comboStep = comboStep[slot];
        Player.comboCount = comboCount[slot];
        Player.width = width[slot];
        Player.height = height[slot];
        Player.halfWidth = halfWidth[slot];
        Player.halfHeight = halfHeight[slot];
        Player.quarterWidth = quarterWidth[slot];
        Player.quarterHeight = quarterHeight[slot];
        Player.checkpointX = checkpointX[slot];
        Player.checkpointY = checkpointY[slot];
        Player.sprintBonus = sprintBonus[slot];
        Player.moveSpeed = moveSpeed[slot];
        Player.runOnWaterSpeed = runOnWaterSpeed[slot];
        Player.underwaterSpeed = underwaterSpeed[slot];
        Player.motorbikeSpeed = motorbikeSpeed[slot];
        Player.hurtRecovery = hurtRecovery[slot];
        Player.nearNpc = nearNpc[slot];
        Player.nearClassmate = nearClassmate[slot];
        Player.motorbike = motorbike[slot];
        Player.crate = crate[slot];
        Player.comboQueued = comboQueued[slot];
        Player.launchHit = launchHit[slot];
        Player.hidden = hidden[slot];
        Player.transformed = transformed[slot];
        Player.nearGirl = nearGirl[slot];
        Hud.rightSoftKeyLabel = talkLabel[slot];
        PlayerStats.hp = hp[slot];
        PlayerStats.mp = mp[slot];
        Input.held = held[slot];
        Input.pressed = pressed[slot];
    }

    private static void store(int slot) {
        x[slot] = Player.x;
        y[slot] = Player.y;
        vx[slot] = Player.vx;
        vy[slot] = Player.vy;
        facing[slot] = Player.facing;
        action[slot] = Player.action;
        pose[slot] = Player.pose;
        actionTimer[slot] = Player.actionTimer;
        actionTimer2[slot] = Player.actionTimer2;
        weapon[slot] = Player.weapon;
        slashEffect[slot] = Player.slashEffect;
        comboStep[slot] = Player.comboStep;
        comboCount[slot] = Player.comboCount;
        width[slot] = Player.width;
        height[slot] = Player.height;
        halfWidth[slot] = Player.halfWidth;
        halfHeight[slot] = Player.halfHeight;
        quarterWidth[slot] = Player.quarterWidth;
        quarterHeight[slot] = Player.quarterHeight;
        checkpointX[slot] = Player.checkpointX;
        checkpointY[slot] = Player.checkpointY;
        sprintBonus[slot] = Player.sprintBonus;
        moveSpeed[slot] = Player.moveSpeed;
        runOnWaterSpeed[slot] = Player.runOnWaterSpeed;
        underwaterSpeed[slot] = Player.underwaterSpeed;
        motorbikeSpeed[slot] = Player.motorbikeSpeed;
        hurtRecovery[slot] = Player.hurtRecovery;
        nearNpc[slot] = Player.nearNpc;
        nearClassmate[slot] = Player.nearClassmate;
        motorbike[slot] = Player.motorbike;
        crate[slot] = Player.crate;
        comboQueued[slot] = Player.comboQueued;
        launchHit[slot] = Player.launchHit;
        hidden[slot] = Player.hidden;
        transformed[slot] = Player.transformed;
        nearGirl[slot] = Player.nearGirl;
        talkLabel[slot] = Hud.rightSoftKeyLabel;
        hp[slot] = PlayerStats.hp;
        mp[slot] = PlayerStats.mp;
    }

    /** Trạng thái mô phỏng trong snapshot ({@link Snapshot}): cùng một danh sách để ghi và đọc. */
    public static void snapshot(Snapshot s) {
        players = s.i(players);
        present = s.bools(present);
        current = s.i(current);
        x = s.ints(x);
        y = s.ints(y);
        vx = s.ints(vx);
        vy = s.ints(vy);
        facing = s.ints(facing);
        action = s.ints(action);
        pose = s.ints(pose);
        actionTimer = s.ints(actionTimer);
        actionTimer2 = s.ints(actionTimer2);
        weapon = s.ints(weapon);
        slashEffect = s.ints(slashEffect);
        comboStep = s.ints(comboStep);
        comboCount = s.ints(comboCount);
        width = s.ints(width);
        height = s.ints(height);
        halfWidth = s.ints(halfWidth);
        halfHeight = s.ints(halfHeight);
        quarterWidth = s.ints(quarterWidth);
        quarterHeight = s.ints(quarterHeight);
        checkpointX = s.ints(checkpointX);
        checkpointY = s.ints(checkpointY);
        sprintBonus = s.ints(sprintBonus);
        moveSpeed = s.ints(moveSpeed);
        runOnWaterSpeed = s.ints(runOnWaterSpeed);
        underwaterSpeed = s.ints(underwaterSpeed);
        motorbikeSpeed = s.ints(motorbikeSpeed);
        hurtRecovery = s.ints(hurtRecovery);
        nearNpc = s.ints(nearNpc);
        nearClassmate = s.ints(nearClassmate);
        motorbike = s.ints(motorbike);
        crate = s.ints(crate);
        comboQueued = s.bools(comboQueued);
        launchHit = s.bools(launchHit);
        hidden = s.bools(hidden);
        transformed = s.bools(transformed);
        nearGirl = s.bools(nearGirl);
        talkLabel = s.strs(talkLabel);
        hp = s.ints(hp);
        mp = s.ints(mp);
        respawnTimer = s.ints(respawnTimer);
        waiting = s.bools(waiting);
        held = s.bools2(held);
        pressed = s.bools2(pressed);
        transformHead = s.bools(transformHead);
    }
}
