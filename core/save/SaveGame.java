package core.save;

import assets.Character;
import core.app.GameState;
import core.item.Inventory;
import core.map.Crates;
import core.map.GameMap;
import core.monster.BoarBoss;
import core.monster.FinalBoss;
import core.monster.RiverMonster;
import core.npc.Classmates;
import core.npc.Girl;
import core.npc.Toniku;
import core.player.Motorbikes;
import core.player.Player;
import core.player.PlayerStats;
import core.quest.QuestItem;
import core.quest.QuestState;
import core.quest.Skills;
import core.quest.Story;
import core.render.Camera;
import core.render.HeroSprites;
import core.story.MapEvent;
import core.ui.GuideMarker;
import core.ui.WorldMap;
import javax.microedition.lcdui.Image;

/**
 * Ghi / đọc toàn bộ trạng thái game vào bản ghi "ninjasave": mảng 500 số int (mỗi số 4 byte,
 * byte cao trước), các trường lần lượt theo thứ tự trong {@link #save()}; {@link #load()} đọc
 * lại đúng thứ tự đó.
 */
public final class SaveGame {
    private SaveGame() {
    }

    /** Ghi toàn bộ trạng thái game vào bản ghi "ninjasave". */
    public static void save() {
        int[] data = new int[500];
        int index = 0;
        PlayTime.checkpoint();
        data[index++] = PlayTime.savedSeconds;
        data[index++] = GameMap.id;
        data[index++] = GameState.tick;
        data[index++] = Story.prologueActive ? 1 : 0;
        data[index++] = Inventory.money;
        data[index++] = Classmates.stayPut ? 1 : 0;
        data[index++] = Story.riverMonsterDefeated ? 1 : 0;
        data[index++] = Story.tonikuDefeated ? 1 : 0;
        data[index++] = Story.sakuraFound ? 1 : 0;
        data[index++] = Girl.following ? 1 : 0;
        data[index++] = Girl.unusedSaveSlot;
        data[index++] = Girl.mapId;
        data[index++] = Player.motorbike;
        data[index++] = Inventory.swordLevel;
        data[index++] = Skills.dartsLevel2 ? 1 : 0;

        for (int i = 0; i < WorldMap.visited.length; ++i) {
            data[index++] = WorldMap.visited[i] ? 1 : 0;
        }

        index = putInts(data, index, Inventory.potionCounts);

        data[index++] = Skills.lightness ? 1 : 0;
        data[index++] = Skills.doubleJump ? 1 : 0;
        data[index++] = Skills.darts ? 1 : 0;
        data[index++] = Skills.burrow ? 1 : 0;
        data[index++] = Skills.motorbikeLicense ? 1 : 0;
        data[index++] = Skills.doubleStrength ? 1 : 0;
        data[index++] = Skills.dive ? 1 : 0;
        data[index++] = Skills.runOnWater ? 1 : 0;
        data[index++] = Skills.transform ? 1 : 0;
        data[index++] = Story.goldenBatQuestDone ? 1 : 0;
        data[index++] = Story.tonikuQuestDone ? 1 : 0;
        data[index++] = Story.girlWaiting ? 1 : 0;
        data[index++] = Story.girlOutingDone ? 1 : 0;
        data[index++] = Skills.tripleJump ? 1 : 0;
        data[index++] = Skills.sprint ? 1 : 0;
        data[index++] = Skills.standOnWater ? 1 : 0;
        data[index++] = Skills.hide ? 1 : 0;
        data[index++] = Story.gameCompleted ? 1 : 0;
        data[index++] = Story.sakuraEscorting ? 1 : 0;
        data[index++] = Player.slashEffect;
        data[index++] = Player.weapon;
        data[index++] = Player.x;
        data[index++] = Player.y;
        data[index++] = Player.vx;
        data[index++] = Player.vy;
        data[index++] = Player.action;
        data[index++] = Player.pose;
        data[index++] = Player.width;
        data[index++] = Player.height;
        data[index++] = Player.halfWidth;
        data[index++] = Player.halfHeight;
        data[index++] = Player.quarterWidth;
        data[index++] = Player.quarterHeight;
        data[index++] = Player.facing;
        data[index++] = Player.actionTimer;
        data[index++] = Player.actionTimer2;
        data[index++] = Player.hurtRecovery;
        data[index++] = PlayerStats.attack;
        data[index++] = PlayerStats.dartDamage;
        data[index++] = PlayerStats.hp;
        data[index++] = PlayerStats.maxHp;
        data[index++] = PlayerStats.mp;
        data[index++] = PlayerStats.maxMp;
        data[index++] = Player.runOnWaterSpeed;
        data[index++] = Player.underwaterSpeed;
        data[index++] = Player.sprintBonus;
        data[index++] = Player.checkpointX;
        data[index++] = Player.checkpointY;
        data[index++] = Player.comboCount;
        data[index++] = Player.comboStep;
        data[index++] = PlayerStats.level;
        data[index++] = PlayerStats.exp;
        data[index++] = Camera.followsPlayer ? 1 : 0;
        data[index++] = Player.comboQueued ? 1 : 0;
        data[index++] = Player.hidden ? 1 : 0;
        data[index++] = Player.transformed ? 1 : 0;
        data[index++] = QuestState.current;
        data[index++] = QuestState.dropMonster;
        data[index++] = QuestState.dropChance;
        data[index++] = QuestState.itemFound ? 1 : 0;
        data[index++] = QuestState.progress;
        data[index++] = Player.nearNpc;
        data[index++] = Player.nearClassmate;
        data[index++] = Girl.slashEffect;
        data[index++] = Girl.weapon;
        data[index++] = QuestItem.x;
        data[index++] = QuestItem.y;
        data[index++] = QuestItem.state;
        data[index++] = Camera.targetX;
        data[index++] = Camera.targetY;
        data[index++] = Camera.vx;
        data[index++] = Camera.vy;
        data[index++] = Camera.subpixelX;
        data[index++] = Camera.subpixelY;
        data[index++] = Camera.x;
        data[index++] = Camera.y;
        data[index++] = Camera.maxX;
        data[index++] = Camera.maxY;
        data[index++] = MapEvent.active ? 1 : 0;
        data[index++] = MapEvent.current;
        data[index++] = MapEvent.step;
        data[index++] = GuideMarker.map;
        data[index++] = GuideMarker.x;
        data[index++] = GuideMarker.y;
        data[index++] = GuideMarker.arrowFrame;
        data[index++] = GuideMarker.arrowX;
        data[index++] = GuideMarker.arrowY;
        data[index++] = GuideMarker.bobDirection;
        data[index++] = GuideMarker.bob;
        data[index++] = GuideMarker.npc;
        data[index++] = Girl.x;
        data[index++] = Girl.y;
        data[index++] = Girl.vx;
        data[index++] = Girl.vy;
        data[index++] = Girl.action;
        data[index++] = Girl.pose;
        data[index++] = Girl.width;
        data[index++] = Girl.height;
        data[index++] = Girl.halfWidth;
        data[index++] = Girl.halfHeight;
        data[index++] = Girl.quarterWidth;
        data[index++] = Girl.quarterHeight;
        data[index++] = Girl.facing;
        data[index++] = Girl.actionTimer;
        data[index++] = Girl.actionTimer2;
        data[index++] = Girl.airTimer;
        data[index++] = Girl.unused1;
        data[index++] = Girl.unused2;
        data[index++] = Girl.unused3;
        data[index++] = Girl.unused4;
        data[index++] = Girl.unused5;
        data[index++] = Girl.unused6;
        data[index++] = Girl.unused7;
        data[index++] = BoarBoss.hp;
        data[index++] = Toniku.hp;
        data[index++] = FinalBoss.hp;
        data[index++] = RiverMonster.hp;
        data[index++] = FinalBoss.state;
        data[index++] = Motorbikes.count;
        if (Motorbikes.count > 0) {
            index = putInts(data, index, Motorbikes.falling);
            index = putInts(data, index, Motorbikes.facing);
            index = putInts(data, index, Motorbikes.frame);
            index = putInts(data, index, Motorbikes.vy);
            index = putInts(data, index, Motorbikes.x);
            index = putInts(data, index, Motorbikes.y);
        }

        data[index++] = Crates.count;
        if (Crates.count > 0) {
            data[index++] = Player.crate;
            if (Crates.state != null) {
                index = putInts(data, index, Crates.state);
            }

            if (Crates.driftVx != null) {
                index = putInts(data, index, Crates.driftVx);
            }

            if (Crates.bobDirection != null) {
                index = putInts(data, index, Crates.bobDirection);
            }

            if (Crates.vx != null) {
                index = putInts(data, index, Crates.vx);
            }

            if (Crates.vy != null) {
                index = putInts(data, index, Crates.vy);
            }

            if (Crates.x != null) {
                index = putInts(data, index, Crates.x);
            }

            if (Crates.y != null) {
                index = putInts(data, index, Crates.y);
            }
        }

        Save.saveRecord("ninjasave", intsToBytes(data));
        Save.markSaved();
    }

    /** Đọc lại trạng thái game từ bản ghi "ninjasave". */
    public static void load() {
        int[] data = bytesToInts(Save.loadRecord("ninjasave"));
        int index = 0;
        PlayTime.savedSeconds = data[index++];
        GameMap.id = data[index++];
        GameState.tick = data[index++];
        Story.prologueActive = data[index++] == 1;
        Inventory.money = data[index++];
        Classmates.stayPut = data[index++] == 1;
        Story.riverMonsterDefeated = data[index++] == 1;
        Story.tonikuDefeated = data[index++] == 1;
        Story.sakuraFound = data[index++] == 1;
        Girl.following = data[index++] == 1;
        Girl.unusedSaveSlot = data[index++];
        Girl.mapId = data[index++];
        Player.motorbike = data[index++];
        Inventory.swordLevel = data[index++];
        Skills.dartsLevel2 = data[index++] == 1;

        for (int i = 0; i < WorldMap.visited.length; ++i) {
            WorldMap.visited[i] = data[index++] == 1;
        }

        index = getInts(data, index, Inventory.potionCounts);

        Skills.lightness = data[index++] == 1;
        Skills.doubleJump = data[index++] == 1;
        Skills.darts = data[index++] == 1;
        Skills.burrow = data[index++] == 1;
        Skills.motorbikeLicense = data[index++] == 1;
        Skills.doubleStrength = data[index++] == 1;
        Skills.dive = data[index++] == 1;
        Skills.runOnWater = data[index++] == 1;
        Skills.transform = data[index++] == 1;
        Story.goldenBatQuestDone = data[index++] == 1;
        Story.tonikuQuestDone = data[index++] == 1;
        Story.girlWaiting = data[index++] == 1;
        Story.girlOutingDone = data[index++] == 1;
        Skills.tripleJump = data[index++] == 1;
        Skills.sprint = data[index++] == 1;
        Skills.standOnWater = data[index++] == 1;
        Skills.hide = data[index++] == 1;
        Story.gameCompleted = data[index++] == 1;
        Story.sakuraEscorting = data[index++] == 1;
        Player.slashEffect = data[index++];
        Player.weapon = data[index++];
        Player.x = data[index++];
        Player.y = data[index++];
        Player.vx = data[index++];
        Player.vy = data[index++];
        Player.action = data[index++];
        Player.pose = data[index++];
        Player.width = data[index++];
        Player.height = data[index++];
        Player.halfWidth = data[index++];
        Player.halfHeight = data[index++];
        Player.quarterWidth = data[index++];
        Player.quarterHeight = data[index++];
        Player.facing = data[index++];
        Player.actionTimer = data[index++];
        Player.actionTimer2 = data[index++];
        Player.hurtRecovery = data[index++];
        PlayerStats.attack = data[index++];
        PlayerStats.dartDamage = data[index++];
        PlayerStats.hp = data[index++];
        PlayerStats.maxHp = data[index++];
        PlayerStats.mp = data[index++];
        PlayerStats.maxMp = data[index++];
        Player.runOnWaterSpeed = data[index++];
        Player.underwaterSpeed = data[index++];
        Player.sprintBonus = data[index++];
        Player.checkpointX = data[index++];
        Player.checkpointY = data[index++];
        Player.comboCount = data[index++];
        Player.comboStep = data[index++];
        PlayerStats.level = data[index++];
        PlayerStats.exp = data[index++];
        Camera.followsPlayer = data[index++] == 1;
        Player.comboQueued = data[index++] == 1;
        Player.hidden = data[index++] == 1;
        Player.transformed = data[index++] == 1;
        QuestState.current = data[index++];
        QuestState.dropMonster = data[index++];
        QuestState.dropChance = data[index++];
        QuestState.itemFound = data[index++] == 1;
        QuestState.progress = data[index++];
        Player.nearNpc = data[index++];
        Player.nearClassmate = data[index++];
        Girl.slashEffect = data[index++];
        Girl.weapon = data[index++];
        QuestItem.x = data[index++];
        QuestItem.y = data[index++];
        QuestItem.state = data[index++];
        Camera.targetX = data[index++];
        Camera.targetY = data[index++];
        Camera.vx = data[index++];
        Camera.vy = data[index++];
        Camera.subpixelX = data[index++];
        Camera.subpixelY = data[index++];
        Camera.x = data[index++];
        Camera.y = data[index++];
        Camera.maxX = data[index++];
        Camera.maxY = data[index++];
        MapEvent.active = data[index++] == 1;
        MapEvent.current = data[index++];
        MapEvent.step = data[index++];
        GuideMarker.map = data[index++];
        GuideMarker.x = data[index++];
        GuideMarker.y = data[index++];
        GuideMarker.arrowFrame = data[index++];
        GuideMarker.arrowX = data[index++];
        GuideMarker.arrowY = data[index++];
        GuideMarker.bobDirection = data[index++];
        GuideMarker.bob = data[index++];
        GuideMarker.npc = data[index++];
        Girl.x = data[index++];
        Girl.y = data[index++];
        Girl.vx = data[index++];
        Girl.vy = data[index++];
        Girl.action = data[index++];
        Girl.pose = data[index++];
        Girl.width = data[index++];
        Girl.height = data[index++];
        Girl.halfWidth = data[index++];
        Girl.halfHeight = data[index++];
        Girl.quarterWidth = data[index++];
        Girl.quarterHeight = data[index++];
        Girl.facing = data[index++];
        Girl.actionTimer = data[index++];
        Girl.actionTimer2 = data[index++];
        Girl.airTimer = data[index++];
        Girl.unused1 = data[index++];
        Girl.unused2 = data[index++];
        Girl.unused3 = data[index++];
        Girl.unused4 = data[index++];
        Girl.unused5 = data[index++];
        Girl.unused6 = data[index++];
        Girl.unused7 = data[index++];
        BoarBoss.hp = data[index++];
        if (BoarBoss.hp <= 0) {
            BoarBoss.hp = BoarBoss.maxHp;
        }

        Toniku.hp = data[index++];
        FinalBoss.hp = data[index++];
        RiverMonster.hp = data[index++];
        FinalBoss.state = data[index++];
        // Xe máy được ghi nhưng không đọc lại (giữ như bản gốc): chỉ bỏ qua phần dữ liệu này.
        int savedMotorbikeCount = data[index++];
        if (savedMotorbikeCount > 0) {
            try {
                index += Motorbikes.falling.length;
                index += Motorbikes.facing.length;
                index += Motorbikes.frame.length;
                index += Motorbikes.vy.length;
                index += Motorbikes.x.length;
                index += Motorbikes.y.length;
            } catch (Exception e) {
            }
        }

        Crates.count = data[index++];
        if (Crates.count > 0) {
            Player.crate = data[index++];

            try {
                index = getInts(data, index, Crates.state);
                index = getInts(data, index, Crates.driftVx);
                index = getInts(data, index, Crates.bobDirection);
                index = getInts(data, index, Crates.vx);
                index = getInts(data, index, Crates.vy);
                index = getInts(data, index, Crates.x);
                index = getInts(data, index, Crates.y);
            } catch (Exception e) {
            }
        }

        if (Player.transformed) {
            if (HeroSprites.transformHeads == null) {
                HeroSprites.transformHeads = new Image[4];

                try {
                    HeroSprites.transformHeads[0] = Character.loadHeroTransformHead(0);
                    HeroSprites.transformHeads[1] = Character.loadHeroTransformHead(1);
                } catch (Exception e) {
                }

                HeroSprites.transformHeads[2] = HeroSprites.transformHeads[1];
                HeroSprites.transformHeads[3] = HeroSprites.transformHeads[0];
            }

            for (int i = 0; i < 4; ++i) {
                Image swap = HeroSprites.heads[i];
                HeroSprites.heads[i] = HeroSprites.transformHeads[i];
                HeroSprites.transformHeads[i] = swap;
            }
        }
    }

    /** Ghi các phần tử của {@code values} vào {@code data} từ vị trí {@code index}; trả về vị trí kế tiếp. */
    private static int putInts(int[] data, int index, int[] values) {
        for (int i = 0; i < values.length; ++i) {
            data[index++] = values[i];
        }
        return index;
    }

    /** Đọc {@code values.length} số từ {@code data} từ vị trí {@code index}; trả về vị trí kế tiếp. */
    private static int getInts(int[] data, int index, int[] values) {
        for (int i = 0; i < values.length; ++i) {
            values[i] = data[index++];
        }
        return index;
    }

    /** Tách mảng int thành mảng byte (mỗi số 4 byte, byte cao trước). */
    public static byte[] intsToBytes(int[] ints) {
        byte[] bytes = new byte[ints.length << 2];

        for (int i = 0; i < ints.length; ++i) {
            bytes[i << 2] = (byte) (ints[i] >> 24);
            bytes[(i << 2) + 1] = (byte) (ints[i] >>> 16);
            bytes[(i << 2) + 2] = (byte) (ints[i] >>> 8);
            bytes[(i << 2) + 3] = (byte) ints[i];
        }

        return bytes;
    }

    /** Ghép mảng byte (mỗi số 4 byte, byte cao trước) thành mảng int. */
    public static int[] bytesToInts(byte[] bytes) {
        int[] ints = new int[bytes.length >> 2];

        for (int i = 0; i < ints.length; ++i) {
            ints[i] = (bytes[i << 2] << 24) + ((bytes[(i << 2) + 1] & 255) << 16) + ((bytes[(i << 2) + 2] & 255) << 8) + (bytes[(i << 2) + 3] & 255);
        }

        return ints;
    }
}
