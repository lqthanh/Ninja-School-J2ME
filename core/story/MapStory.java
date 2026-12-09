package core.story;

import core.map.GameMap;
import core.map.MapId;
import core.monster.BoarBoss;
import core.npc.Classmates;
import core.npc.Girl;
import core.player.Player;
import core.player.PlayerAction;
import core.player.PlayerStats;
import core.quest.Quest;
import core.quest.QuestItem;
import core.quest.QuestState;
import core.quest.Skills;
import core.quest.Story;
import core.render.Camera;
import core.render.Viewport;
import core.ui.WorldMap;
import core.util.Facing;

/** Thiết lập theo cốt truyện khi nạp / vào map. */
public final class MapStory {
    private MapStory() {
    }

    /** Trước khi nạp map: đặt vị trí nhân vật, cô bé, bạn học... theo cốt truyện (vd. lễ ra trường ở map 94). */
    public static void apply(int map) {
        if (map == MapId.GRADUATION) {
            Classmates.stayPut = true;
            Player.x = 24;
            Player.y = 288;
            Girl.mapId = MapId.GRADUATION;
            Girl.x = 12;
            Girl.y = 288;
            Girl.facing = Facing.RIGHT;
            Girl.following = false;
            Player.facing = Facing.RIGHT;
        }

        if (map == MapId.HIROSAKI_SCHOOL && QuestState.current == Quest.FIND_HIDE_SCROLL && QuestState.itemFound) {
            Girl.mapId = -1;
            Girl.following = false;
        }

        if (map == MapId.HIROSAKI_SCHOOL && QuestState.current == Quest.RESCUE_SAKURA && Story.sakuraEscorting) {
            Story.gameCompleted = true;
            Girl.mapId = MapId.HIROSAKI_SCHOOL;
            Girl.following = true;
            Camera.followsPlayer = true;
            QuestState.current = Quest.NONE;
            Player.x = 984;
            Player.y = 408;
        } else {
            if (map == MapId.FINAL_BOSS && !Story.sakuraFound) {
                Girl.following = false;
                Girl.x = 599;
                Girl.y = 264;
                Girl.facing = Facing.LEFT;
                Girl.mapId = MapId.FINAL_BOSS;
            }

        }
    }

    /** Sau khi nạp map: đặt camera, vật phẩm nhiệm vụ và sự kiện map theo cốt truyện / nhiệm vụ đang làm. */
    public static void onEnter(int map) {
        MapEvent.active = false;
        Cutscene.playing = false;
        QuestItem.state = 0;
        if (map == MapId.TAIRA_VALLEY && QuestState.current == Quest.FIND_HIDE_SCROLL) {
            QuestItem.place(216, 432);
        }

        if (map == MapId.IZUKO_GRAVEYARD && QuestState.current == Quest.CROSS_RIVER) {
            QuestItem.place(72, 240);
        }

        int i;
        if (map == MapId.URA_BAMBOO_FOREST && Story.prologueActive) {
            Story.prologueNoRespawn = true;
            Skills.lightness = true;
            Skills.transform = true;
            Skills.runOnWater = true;
            PlayerStats.setMaxHpMp(1000, 2000);
            PlayerStats.attack = 25;
            Player.action = PlayerAction.FALL;
            BoarBoss.maxHp = 500;
            BoarBoss.hp = 500;
            MapEvent.start(0);
        } else if (map == MapId.PROLOGUE) {
            Story.prologueActive = true;
            Classmates.stayPut = true;
            Player.x = 108;
            Player.y = 312;
            Player.facing = Facing.LEFT;
            MapEvent.start(1);
        } else if (map == MapId.GRADUATION) {
            MapEvent.start(10);
        } else if (map == MapId.HIROSAKI_SCHOOL && Story.prologueActive) {
            Story.prologueNoRespawn = false;
            Skills.lightness = false;
            Skills.runOnWater = false;
            Skills.transform = false;
            Player.transformed = false;
            PlayerStats.resetForNewGame();
            BoarBoss.maxHp = 1000;
            BoarBoss.hp = 1000;
            Player.x = 864;
            Player.y = 336;

            for(i = 0; i < 19; ++i) {
                WorldMap.visited[i] = false;
            }

            WorldMap.visited[MapId.HIROSAKI_SCHOOL] = true;
            Player.facing = Facing.LEFT;
            Classmates.stayPut = false;
            Classmates.gathering = false;
            MapEvent.start(2);
            Story.prologueActive = false;
        } else if (map == MapId.SAKURA_FOREST && QuestState.current == Quest.ESCORT_AYUMI_SISTER && !Girl.following) {
            MapEvent.start(3);
        } else if (map == MapId.HIROSAKI_SCHOOL && QuestState.current == Quest.ESCORT_AYUMI_SISTER && Girl.following) {
            MapEvent.start(4);
        } else if (map == MapId.RIVER_MONSTER && !Story.riverMonsterDefeated) {
            MapEvent.start(5);
        } else if (map == MapId.TONIKU_ARENA && !Story.tonikuDefeated) {
            MapEvent.start(6);
        } else if (map == MapId.FINAL_BOSS && !Story.sakuraFound) {
            MapEvent.start(7);
        } else if (map == MapId.TUTORIAL) {
            MapEvent.start(8);
            Camera.y = Camera.targetY = 336 - Viewport.viewHeight;
            Camera.targetX = 24;
            Camera.x = 24;
        } else if (map == MapId.KOJIN_SHRINE && QuestState.current == Quest.GIRL_OUTING) {
            MapEvent.start(9);
        }

        if (map == MapId.RIVER_MONSTER && Story.riverMonsterDefeated) {
            for(i = 0; i <= 6; ++i) {
                GameMap.clearFlags(24, i);
            }
        }

        if (map == MapId.TONIKU_ARENA && Story.tonikuDefeated) {
            for(i = 0; i <= 11; ++i) {
                GameMap.clearFlags(24, i);
            }
        }

    }
}
