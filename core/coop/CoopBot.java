package core.coop;

import core.app.GameState;
import core.input.Input;
import core.monster.Monsters;
import core.monster.Ninjas;
import core.player.Player;
import core.player.PlayerAction;
import core.util.MathUtil;

/**
 * Bot đơn giản điều khiển đồng đội khi chưa có mạng (giai đoạn 1): có kẻ địch ở gần thì quay về phía
 * nó và chém, không thì đi theo nhân vật của máy này (nhảy khi nhân vật đó ở cao hơn). Bot chỉ ghi
 * phím vào mảng phím của nhân vật đang được nạp, rồi code gốc xử lý phím như với người thật.
 */
public final class CoopBot {
    /** Khoảng cách ngang để chém kẻ địch. */
    private static final int ATTACK_RANGE = 28;
    /** Khoảng cách tìm kẻ địch để đi tới. */
    private static final int SIGHT_RANGE = 90;
    /** Chênh lệch độ cao tối đa với kẻ địch. */
    private static final int SIGHT_HEIGHT = 30;
    /** Đi theo khi cách nhân vật của máy xa hơn. */
    private static final int FOLLOW_DISTANCE = 40;
    /** Nhảy khi nhân vật của máy cao hơn. */
    private static final int JUMP_HEIGHT = 30;
    /** Chém / nhảy mỗi chừng ấy frame. */
    private static final int ACTION_PERIOD = 8;

    private CoopBot() {
    }

    /** Đặt phím của nhân vật đang được nạp (slot {@code slot}) cho frame này. */
    static void think(int slot) {
        Input.clearHeld();
        if (Player.action == PlayerAction.DEAD) {
            return;
        }

        boolean acting = (GameState.tick + slot) % ACTION_PERIOD == 0;
        int enemyX = nearestEnemyX();
        if (enemyX != Integer.MIN_VALUE) {
            int dx = enemyX - Player.x;
            if (MathUtil.abs(dx) > ATTACK_RANGE) {
                Input.held[dx > 0 ? Input.KEY_RIGHT : Input.KEY_LEFT] = true;
            } else if (acting) {
                if ((dx > 0 ? 1 : -1) != Player.facing) {
                    Input.held[dx > 0 ? Input.KEY_RIGHT : Input.KEY_LEFT] = true;
                } else {
                    Input.pressed[Input.KEY_FIRE] = true;
                }
            }

            return;
        }

        if (!PlayerSlots.isAlive(Coop.LOCAL)) {
            return;
        }

        int dx = PlayerSlots.x[Coop.LOCAL] - Player.x;
        if (MathUtil.abs(dx) > FOLLOW_DISTANCE) {
            Input.held[dx > 0 ? Input.KEY_RIGHT : Input.KEY_LEFT] = true;
        }

        if (acting && PlayerSlots.y[Coop.LOCAL] < Player.y - JUMP_HEIGHT) {
            Input.held[Input.KEY_UP] = true;
        }
    }

    /** Tọa độ x của quái / ninja còn sống gần nhất trong tầm nhìn; Integer.MIN_VALUE nếu không có. */
    private static int nearestEnemyX() {
        int best = Integer.MIN_VALUE;
        int bestDistance = SIGHT_RANGE + 1;
        for (int i = 0; i < Monsters.count; ++i) {
            int state = Monsters.state[i];
            if ((state == Monsters.STATE_ACTIVE || state == Monsters.STATE_RESTING || state == Monsters.STATE_ATTACKING) && Monsters.hp[i] > 0) {
                int distance = MathUtil.abs(Monsters.x[i] - Player.x);
                if (distance < bestDistance && MathUtil.abs(Monsters.y[i] - Player.y) <= SIGHT_HEIGHT) {
                    best = Monsters.x[i];
                    bestDistance = distance;
                }
            }
        }

        for (int i = 0; i < Ninjas.count; ++i) {
            int state = Ninjas.state[i];
            if (state != Ninjas.STATE_KNOCKED_OUT && state != Ninjas.STATE_DEAD && Ninjas.hp[i] > 0) {
                int distance = MathUtil.abs(Ninjas.x[i] - Player.x);
                if (distance < bestDistance && MathUtil.abs(Ninjas.y[i] - Player.y) <= SIGHT_HEIGHT) {
                    best = Ninjas.x[i];
                    bestDistance = distance;
                }
            }
        }

        return best;
    }
}
