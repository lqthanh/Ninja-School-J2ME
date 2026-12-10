package core.monster;

import assets.Effect;
import core.coop.Coop;
import core.coop.LogicView;
import core.coop.Snapshot;
import core.map.MapId;
import core.render.Viewport;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Đạn bay thẳng của quái, ninja địch và boss (tối đa 10). Nhân vật chém trúng đạn loại
 * dưới {@link #DEFLECTABLE_TYPES} thì đạn bị bật ngược lại. Map 0 (trường) không có đạn.
 */
public final class Projectiles {
    public static final int CAPACITY = 10;
    public static final int FREE = -1;
    public static final int ACTIVE = 1;
    /** Loại đạn 0..2 chém bật lại được. */
    public static final int DEFLECTABLE_TYPES = 3;

    /** Kết quả va chạm của một viên đạn với nhân vật. */
    private static final int MISS = 0;
    private static final int HIT = 1;
    private static final int DEFLECTED = 2;

    /** Loại đạn ({@link #type}), cũng là chỉ số ảnh trong Effect: mũi tên. */
    public static final int TYPE_ARROW = 0;
    /** Kunai. */
    public static final int TYPE_KUNAI = 1;
    /** Cầu năng lượng tím (quỷ hoa, thủy quái). */
    public static final int TYPE_ENERGY_BALL = 2;
    /** Cầu lửa (boss cuối), không chém bật lại được. */
    public static final int TYPE_FIREBALL = 3;

    /** Ảnh theo loại và hướng (Effect.PROJECTILE_DIR_*). */
    public static Image[][] sprites;
    private static int count;
    private static int[] x;
    private static int[] y;
    private static int[] state;
    private static int[] vx;
    private static int[] damage;
    private static int[] type;

    /** Kết quả lần va chạm gần nhất của {@link #update}. */
    public static int hitDamage;
    public static int hitDirection;

    private Projectiles() {
    }

    public static void init(int mapId) {
        count = 0;
        if (mapId == MapId.HIROSAKI_SCHOOL) {
            count = 0;
        } else {
            sprites = Effect.ensureProjectiles(sprites);
            count = CAPACITY;
            x = new int[CAPACITY];
            y = new int[count];
            state = new int[count];
            vx = new int[count];
            damage = new int[count];
            type = new int[count];

            for (int i = 0; i < count; ++i) {
                state[i] = FREE;
            }
        }
    }

    public static void spawn(int px, int py, int speedX, int shotDamage, int shotType) {
        int slot = FREE;

        for (int i = 0; i < count; ++i) {
            if (state[i] == FREE) {
                slot = i;
                break;
            }
        }

        if (slot != FREE) {
            state[slot] = ACTIVE;
            x[slot] = px;
            y[slot] = py;
            vx[slot] = speedX;
            damage[slot] = shotDamage;
            type[slot] = shotType;
        }
    }

    /**
     * Cập nhật một frame. Xử lý tối đa một va chạm với nhân vật (hộp va chạm rộng
     * 2*halfWidth, cao 2*halfHeight, đáy tại playerY) mỗi frame.
     *
     * @param slashing nhân vật đang chém bằng kiếm (chém bật được đạn)
     * @return true nếu đạn trúng nhân vật; sát thương và hướng ở {@link #hitDamage},
     *         {@link #hitDirection}
     */
    public static boolean update(int playerX, int playerY, int halfWidth, int halfHeight, int cameraX, int cameraY, boolean slashing) {
        for (int i = 0; i < count; ++i) {
            if (state[i] == ACTIVE) {
                x[i] += vx[i];
                if (Coop.active ? LogicView.inAny(x[i], y[i]) : x[i] >= cameraX && x[i] <= cameraX + Viewport.viewWidth && y[i] >= cameraY && y[i] <= cameraY + Viewport.viewHeight) {
                    int result = collide(i, playerX, playerY, halfWidth, halfHeight, slashing);
                    if (result != MISS) {
                        return result == HIT;
                    }
                } else {
                    // Ra khỏi màn hình thì biến mất.
                    state[i] = FREE;
                }
            }
        }

        return false;
    }

    /**
     * Như phần va chạm của {@link #update} nhưng không di chuyển đạn: dùng cho đồng đội (co-op)
     * sau khi đạn đã được cập nhật trong frame.
     */
    public static boolean hitTest(int playerX, int playerY, int halfWidth, int halfHeight, boolean slashing) {
        for (int i = 0; i < count; ++i) {
            if (state[i] == ACTIVE) {
                int result = collide(i, playerX, playerY, halfWidth, halfHeight, slashing);
                if (result != MISS) {
                    return result == HIT;
                }
            }
        }

        return false;
    }

    /** Va chạm của đạn i với nhân vật: trượt, trúng (đạn biến mất) hoặc bị chém bật lại. */
    private static int collide(int i, int playerX, int playerY, int halfWidth, int halfHeight, boolean slashing) {
        if (abs(playerX - x[i]) >= halfWidth || abs(playerY - halfHeight - y[i]) >= halfHeight) {
            return MISS;
        }

        if (slashing && type[i] < DEFLECTABLE_TYPES) {
            vx[i] = -vx[i];
            x[i] += vx[i];
            return DEFLECTED;
        }

        hitDamage = damage[i];
        hitDirection = x[i] < playerX ? 1 : -1;
        state[i] = FREE;
        return HIT;
    }

    public static void draw(Graphics g) {
        for (int i = 0; i < count; ++i) {
            if (state[i] != FREE) {
                g.drawImage(sprites[type[i]][vx[i] > 0 ? Effect.PROJECTILE_DIR_RIGHT : Effect.PROJECTILE_DIR_LEFT], x[i], y[i], Graphics.VCENTER | Graphics.HCENTER);
            }
        }
    }

    private static int abs(int v) {
        return v > 0 ? v : -v;
    }

    /** Trạng thái mô phỏng trong snapshot ({@link Snapshot}): cùng một danh sách để ghi và đọc. */
    public static void snapshot(Snapshot s) {
        count = s.i(count);
        x = s.ints(x);
        y = s.ints(y);
        state = s.ints(state);
        vx = s.ints(vx);
        damage = s.ints(damage);
        type = s.ints(type);
        hitDamage = s.i(hitDamage);
        hitDirection = s.i(hitDirection);
    }
}
