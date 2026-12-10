package core.render;

import assets.Character;
import assets.Effect;
import core.app.GameState;
import core.coop.Coop;
import core.coop.PlayerSlots;
import core.item.Inventory;
import core.npc.Classmates;
import core.player.Player;
import core.player.Poses;
import core.util.Facing;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.Sprite;

/** Ảnh nhân vật chính (đầu, thân, chân, hiệu ứng chém) và cách vẽ nhân vật / bạn học. */
public final class HeroSprites {
    /** Số ảnh đầu được thay khi biến hình (ảnh 0..3 của {@link #heads}). */
    public static final int TRANSFORM_HEAD_SLOTS = 4;

    /** Ảnh thân, đầu (thường / biến hình) và chân của nhân vật; bạn học dùng chung ảnh thân và chân. */
    public static Image[] bodies;
    public static Image[] heads;
    public static Image[] transformHeads;
    public static Image[] legs;
    /** Ảnh trong {@link #heads} đang là ảnh đầu biến hình (đã đổi chỗ một số lẻ lần). */
    public static boolean transformHeadShown;

    /** Ảnh vệt chém theo cấp kiếm. */
    public static Image[] slashEffects;

    private HeroSprites() {
    }

    /** Nạp ảnh đầu biến hình (một lần): 2 ảnh, đặt vào 4 ô theo thứ tự 0, 1, 1, 0. */
    public static void loadTransformHeads() {
        if (transformHeads != null) {
            return;
        }

        transformHeads = new Image[TRANSFORM_HEAD_SLOTS];

        try {
            transformHeads[0] = Character.loadHeroTransformHead(0);
            transformHeads[1] = Character.loadHeroTransformHead(1);
        } catch (Exception ignored) {
            // Lỗi nạp thì ảnh này và các ảnh sau không được nạp (giữ như bản gốc).
        }

        transformHeads[2] = transformHeads[1];
        transformHeads[3] = transformHeads[0];
    }

    /** Đổi chỗ ảnh đầu thường và ảnh đầu biến hình (nhấp nháy khi biến hình, hoặc hết biến hình). */
    public static void swapTransformHeads() {
        swapHeadImages();
        if (Coop.active) {
            PlayerSlots.onTransformHeadsSwapped();
        }
    }

    /** Đổi chỗ 2 bộ ảnh đầu (thường / biến hình). */
    public static void swapHeadImages() {
        if (heads == null || transformHeads == null) {
            // Chưa nạp ảnh (máy vừa vào phiên chơi, chưa nạp map): ảnh được khớp lại sau khi nạp.
            return;
        }

        transformHeadShown = !transformHeadShown;
        for (int i = 0; i < TRANSFORM_HEAD_SLOTS; ++i) {
            Image swap = heads[i];
            heads[i] = transformHeads[i];
            transformHeads[i] = swap;
        }
    }

    /** Nạp ảnh nhân vật (một lần) và ảnh vệt chém. */
    public static void load() {
        Player.slashEffect = -1;
        if (bodies == null) {
            try {
                bodies = new Image[Character.HERO_BODY_COUNT];

                for (int i = 0; i < Character.HERO_BODY_COUNT; ++i) {
                    bodies[i] = Character.loadHeroBody(i);
                }

                heads = new Image[Character.HERO_HEAD_COUNT];

                for (int i = 0; i < Character.HERO_HEAD_COUNT; ++i) {
                    heads[i] = Character.loadHeroHead(i);
                }

                legs = new Image[Character.HERO_LEGS_COUNT];

                for (int i = 0; i < Character.HERO_LEGS_COUNT; ++i) {
                    legs[i] = Character.loadHeroLegs(i);
                }
            } catch (Exception ignored) {
                // Lỗi nạp thì ảnh này và các ảnh sau không được nạp (giữ như bản gốc).
            }
        }

        reloadSlashEffects();
        Player.width = 22;
        Player.height = 32;
        Player.halfWidth = Player.width >> 1;
        Player.halfHeight = Player.height >> 1;
        Player.quarterWidth = Player.width >> 2;
        Player.quarterHeight = Player.height >> 2;
        Player.nearNpc = -1;
    }

    /** Nạp lại ảnh vệt chém theo cấp kiếm hiện tại. */
    public static void reloadSlashEffects() {
        slashEffects = null;
        System.gc();
        slashEffects = Effect.loadSlashes(Inventory.swordLevel);
    }

    /**
     * Vẽ nhân vật (đầu, chân, thân) theo tư thế hiện tại và vệt chém; đang ẩn thân thì dùng tư thế ẩn.
     * Không ghi vào {@link Player#pose} (trạng thái mô phỏng: chơi nhiều người thì mỗi máy chỉ vẽ nhân
     * vật của mình, ghi vào đó làm trạng thái các máy lệch nhau).
     */
    public static void drawPlayer(Graphics g) {
        int pose = Player.pose;
        if (Player.hidden) {
            if (GameState.tick % 20 > 2) {
                pose = 25;
            } else {
                pose = 26;
            }
        }

        drawHero(g, heads, Player.x, Player.y, pose, Player.facing, Player.slashEffect);
    }

    /** Vẽ một nhân vật chính (đầu {@code headImages}, thân, chân) ở tư thế {@code pose} và vệt chém {@code slash} (-1 nếu không có). */
    public static void drawHero(Graphics g, Image[] headImages, int x, int y, int pose, int facing, int slash) {
        if (facing == Facing.RIGHT) {
            g.drawImage(headImages[Poses.heroPoses[pose][0][0]], x + Poses.heroPoses[pose][0][1], y - Poses.heroPoses[pose][0][2], 0);
            g.drawImage(legs[Poses.heroPoses[pose][1][0]], x + Poses.heroPoses[pose][1][1], y - Poses.heroPoses[pose][1][2], 0);
            g.drawImage(bodies[Poses.heroPoses[pose][2][0]], x + Poses.heroPoses[pose][2][1], y - Poses.heroPoses[pose][2][2], 0);
            if (slash != -1) {
                g.drawImage(slashEffects[slash], x - Poses.slashOffsetX[slash], y - Poses.slashOffsetY[slash], 0);
            }
        } else {
            g.drawRegion(headImages[Poses.heroPoses[pose][0][0]], 0, 0, headImages[Poses.heroPoses[pose][0][0]].getWidth(), headImages[Poses.heroPoses[pose][0][0]].getHeight(), Sprite.TRANS_MIRROR, x - Poses.heroPoses[pose][0][1], y - Poses.heroPoses[pose][0][2], Graphics.TOP | Graphics.RIGHT);
            g.drawRegion(legs[Poses.heroPoses[pose][1][0]], 0, 0, legs[Poses.heroPoses[pose][1][0]].getWidth(), legs[Poses.heroPoses[pose][1][0]].getHeight(), Sprite.TRANS_MIRROR, x - Poses.heroPoses[pose][1][1], y - Poses.heroPoses[pose][1][2], Graphics.TOP | Graphics.RIGHT);
            g.drawRegion(bodies[Poses.heroPoses[pose][2][0]], 0, 0, bodies[Poses.heroPoses[pose][2][0]].getWidth(), bodies[Poses.heroPoses[pose][2][0]].getHeight(), Sprite.TRANS_MIRROR, x - Poses.heroPoses[pose][2][1], y - Poses.heroPoses[pose][2][2], Graphics.TOP | Graphics.RIGHT);
            if (slash != -1) {
                g.drawRegion(slashEffects[slash], 0, 0, slashEffects[slash].getWidth(), slashEffects[slash].getHeight(), Sprite.TRANS_MIRROR, x + Poses.slashOffsetX[slash], y - Poses.slashOffsetY[slash], Graphics.TOP | Graphics.RIGHT);
            }
        }
    }

    /** Vẽ các bạn học (thân, chân, đầu riêng) và vệt chém của họ. */
    public static void drawClassmates(Graphics g) {
        for (int i = 0; i < Classmates.count; ++i) {
            if (Classmates.x[i] + Player.halfWidth >= Camera.x && Classmates.x[i] - Player.halfWidth <= Camera.x + Viewport.viewWidth && Classmates.y[i] >= Camera.y && Classmates.y[i] - Player.height <= Camera.y + Viewport.viewHeight) {
                if (Classmates.facing[i] == Facing.RIGHT) {
                    g.drawImage(Classmates.heads[Classmates.skin[i]][Poses.classmatePoses[Classmates.pose[i]][0][0]], Classmates.x[i] + Poses.classmatePoses[Classmates.pose[i]][0][1], Classmates.y[i] - Poses.classmatePoses[Classmates.pose[i]][0][2], 0);
                    g.drawImage(legs[Poses.classmatePoses[Classmates.pose[i]][1][0]], Classmates.x[i] + Poses.classmatePoses[Classmates.pose[i]][1][1], Classmates.y[i] - Poses.classmatePoses[Classmates.pose[i]][1][2], 0);
                    g.drawImage(bodies[Poses.classmatePoses[Classmates.pose[i]][2][0]], Classmates.x[i] + Poses.classmatePoses[Classmates.pose[i]][2][1], Classmates.y[i] - Poses.classmatePoses[Classmates.pose[i]][2][2], 0);
                    if (Classmates.slashEffect[i] != -1) {
                        g.drawImage(slashEffects[Classmates.slashEffect[i]], Classmates.x[i] - Poses.slashOffsetX[Classmates.slashEffect[i]], Classmates.y[i] - Poses.slashOffsetY[Classmates.slashEffect[i]], 0);
                    }
                } else {
                    g.drawRegion(Classmates.heads[Classmates.skin[i]][Poses.classmatePoses[Classmates.pose[i]][0][0]], 0, 0, Classmates.heads[Classmates.skin[i]][Poses.classmatePoses[Classmates.pose[i]][0][0]].getWidth(), Classmates.heads[Classmates.skin[i]][Poses.classmatePoses[Classmates.pose[i]][0][0]].getHeight(), Sprite.TRANS_MIRROR, Classmates.x[i] - Poses.classmatePoses[Classmates.pose[i]][0][1], Classmates.y[i] - Poses.classmatePoses[Classmates.pose[i]][0][2], Graphics.TOP | Graphics.RIGHT);
                    g.drawRegion(legs[Poses.classmatePoses[Classmates.pose[i]][1][0]], 0, 0, legs[Poses.classmatePoses[Classmates.pose[i]][1][0]].getWidth(), legs[Poses.classmatePoses[Classmates.pose[i]][1][0]].getHeight(), Sprite.TRANS_MIRROR, Classmates.x[i] - Poses.classmatePoses[Classmates.pose[i]][1][1], Classmates.y[i] - Poses.classmatePoses[Classmates.pose[i]][1][2], Graphics.TOP | Graphics.RIGHT);
                    g.drawRegion(bodies[Poses.classmatePoses[Classmates.pose[i]][2][0]], 0, 0, bodies[Poses.classmatePoses[Classmates.pose[i]][2][0]].getWidth(), bodies[Poses.classmatePoses[Classmates.pose[i]][2][0]].getHeight(), Sprite.TRANS_MIRROR, Classmates.x[i] - Poses.classmatePoses[Classmates.pose[i]][2][1], Classmates.y[i] - Poses.classmatePoses[Classmates.pose[i]][2][2], Graphics.TOP | Graphics.RIGHT);
                    if (Classmates.slashEffect[i] != -1) {
                        g.drawRegion(slashEffects[Classmates.slashEffect[i]], 0, 0, slashEffects[Classmates.slashEffect[i]].getWidth(), slashEffects[Classmates.slashEffect[i]].getHeight(), Sprite.TRANS_MIRROR, Classmates.x[i] + Poses.slashOffsetX[Classmates.slashEffect[i]], Classmates.y[i] - Poses.slashOffsetY[Classmates.slashEffect[i]], Graphics.TOP | Graphics.RIGHT);
                    }
                }
            }
        }
    }
}
