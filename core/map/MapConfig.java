package core.map;

/**
 * Cấu hình từng map: kích thước (ô tile) và cửa ra ({@link MapExits}).
 *
 * Mã map: xem {@link MapId}.
 */
public final class MapConfig {
    private MapConfig() {
    }

    /** Gán kích thước, cửa ra của map {@code mapId} rồi nạp tile và cờ tile. */
    public static void load(int mapId) throws Exception {
        GameMap.resetUsedTiles();
        if (mapId == MapId.TUTORIAL) {
            mapId = MapId.PROLOGUE;
        }

        if (mapId == MapId.HIROSAKI_SCHOOL) {
            GameMap.width = 80;
            GameMap.height = 19;
            MapExits.leftMap = MapId.TRAINING_GROUND;
            MapExits.leftSpawnX = 59 * GameMap.TILE_SIZE;
            MapExits.leftSpawnY = 9 * GameMap.TILE_SIZE;
            MapExits.rightMap = MapId.KENSHIN_VILLAGE;
            MapExits.rightSpawnX = 3;
            MapExits.rightSpawnY = 12 * GameMap.TILE_SIZE;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.TRAINING_GROUND) {
            GameMap.width = 60;
            GameMap.height = 14;
            MapExits.leftMap = MapId.KITAJIMA_FALLS;
            MapExits.leftSpawnX = 19 * GameMap.TILE_SIZE;
            MapExits.leftSpawnY = 5 * GameMap.TILE_SIZE;
            MapExits.rightMap = MapId.HIROSAKI_SCHOOL;
            MapExits.rightSpawnX = 3;
            MapExits.rightSpawnY = 16 * GameMap.TILE_SIZE;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.KENSHIN_VILLAGE) {
            GameMap.width = 60;
            GameMap.height = 16;
            MapExits.leftMap = MapId.HIROSAKI_SCHOOL;
            MapExits.leftSpawnX = 79 * GameMap.TILE_SIZE;
            MapExits.leftSpawnY = 15 * GameMap.TILE_SIZE;
            MapExits.rightMap = MapId.SAKURA_FOREST;
            MapExits.rightSpawnX = 3;
            MapExits.rightSpawnY = 9 * GameMap.TILE_SIZE;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.SAKURA_FOREST) {
            GameMap.width = 120;
            GameMap.height = 12;
            MapExits.leftMap = MapId.KENSHIN_VILLAGE;
            MapExits.leftSpawnX = 59 * GameMap.TILE_SIZE;
            MapExits.leftSpawnY = 11 * GameMap.TILE_SIZE;
            MapExits.rightMap = MapId.URA_BAMBOO_FOREST;
            MapExits.rightSpawnX = 3;
            MapExits.rightSpawnY = 144;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.URA_BAMBOO_FOREST) {
            GameMap.width = 80;
            GameMap.height = 15;
            MapExits.leftMap = MapId.SAKURA_FOREST;
            MapExits.leftSpawnX = 119 * GameMap.TILE_SIZE;
            MapExits.leftSpawnY = 9 * GameMap.TILE_SIZE;
            MapExits.rightMap = MapExits.NONE;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapId.MISHIMA_FIELD;
            MapExits.bottomSpawnX = 26 * GameMap.TILE_SIZE;
            MapExits.bottomSpawnY = 10;
        } else if (mapId == MapId.KITAJIMA_FALLS) {
            GameMap.width = 20;
            GameMap.height = 80;
            MapExits.leftMap = MapExits.NONE;
            MapExits.rightMap = MapId.TRAINING_GROUND;
            MapExits.rightSpawnX = 3;
            MapExits.rightSpawnY = 9 * GameMap.TILE_SIZE;
            MapExits.rightLowerMinY = 40 * GameMap.TILE_SIZE;
            MapExits.rightLowerMap = MapId.MISHIMA_FIELD;
            MapExits.rightLowerSpawnX = 3;
            MapExits.rightLowerSpawnY = 5 * GameMap.TILE_SIZE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.MISHIMA_FIELD) {
            GameMap.width = 250;
            GameMap.height = 12;
            MapExits.leftMap = MapId.KITAJIMA_FALLS;
            MapExits.leftSpawnX = 19 * GameMap.TILE_SIZE;
            MapExits.leftSpawnY = 78 * GameMap.TILE_SIZE;
            MapExits.rightMap = MapId.WATAMARO_RIVER;
            MapExits.rightSpawnX = 1 * GameMap.TILE_SIZE;
            MapExits.rightSpawnY = 7 * GameMap.TILE_SIZE;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.WATAMARO_RIVER) {
            GameMap.width = 80;
            GameMap.height = 14;
            MapExits.leftMap = MapId.MISHIMA_FIELD;
            MapExits.leftSpawnX = 249 * GameMap.TILE_SIZE;
            MapExits.leftSpawnY = 10 * GameMap.TILE_SIZE;
            MapExits.rightMap = MapId.RIVER_MONSTER;
            MapExits.rightSpawnX = 1 * GameMap.TILE_SIZE;
            MapExits.rightSpawnY = 3 * GameMap.TILE_SIZE;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.RIVER_MONSTER) {
            GameMap.width = 25;
            GameMap.height = 13;
            MapExits.leftMap = MapId.WATAMARO_RIVER;
            MapExits.leftSpawnX = 79 * GameMap.TILE_SIZE;
            MapExits.leftSpawnY = 11 * GameMap.TILE_SIZE;
            MapExits.rightMap = MapId.IZUKO_GRAVEYARD;
            MapExits.rightSpawnX = 1 * GameMap.TILE_SIZE;
            MapExits.rightSpawnY = 12 * GameMap.TILE_SIZE;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.IZUKO_GRAVEYARD) {
            GameMap.width = 80;
            GameMap.height = 14;
            MapExits.leftMap = MapId.RIVER_MONSTER;
            MapExits.leftSpawnX = 23 * GameMap.TILE_SIZE;
            MapExits.leftSpawnY = 7 * GameMap.TILE_SIZE;
            MapExits.rightMap = MapId.KOJIN_SHRINE;
            MapExits.rightSpawnX = 1 * GameMap.TILE_SIZE;
            MapExits.rightSpawnY = 11 * GameMap.TILE_SIZE;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.KOJIN_SHRINE) {
            GameMap.width = 80;
            GameMap.height = 14;
            MapExits.leftMap = MapId.IZUKO_GRAVEYARD;
            MapExits.leftSpawnX = 79 * GameMap.TILE_SIZE;
            MapExits.leftSpawnY = 9 * GameMap.TILE_SIZE;
            MapExits.rightMap = MapExits.NONE;
            MapExits.rightSpawnX = 1 * GameMap.TILE_SIZE;
            MapExits.rightSpawnY = 11 * GameMap.TILE_SIZE;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapId.KAMO_SHRINE;
            MapExits.bottomSpawnX = 2 * GameMap.TILE_SIZE;
            MapExits.bottomSpawnY = 0 * GameMap.TILE_SIZE;
        } else if (mapId == MapId.KAMO_SHRINE) {
            GameMap.width = 40;
            GameMap.height = 40;
            MapExits.leftMap = MapExits.NONE;
            MapExits.rightMap = MapId.YAZAKA_SHRINE;
            MapExits.rightSpawnX = 24;
            MapExits.rightSpawnY = 264;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.YAZAKA_SHRINE) {
            GameMap.width = 90;
            GameMap.height = 14;
            MapExits.leftMap = MapId.KAMO_SHRINE;
            MapExits.leftSpawnX = 936;
            MapExits.leftSpawnY = 720;
            MapExits.rightMap = MapId.TONIKU_ARENA;
            MapExits.rightSpawnX = 24;
            MapExits.rightSpawnY = 192;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.TONIKU_ARENA) {
            GameMap.width = 25;
            GameMap.height = 14;
            MapExits.leftMap = MapId.YAZAKA_SHRINE;
            MapExits.leftSpawnX = 2112;
            MapExits.leftSpawnY = 288;
            MapExits.rightMap = MapId.KOUJI_FOREST;
            MapExits.rightSpawnX = 24;
            MapExits.rightSpawnY = 192;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.KOUJI_FOREST) {
            GameMap.width = 40;
            GameMap.height = 25;
            MapExits.leftMap = MapId.TONIKU_ARENA;
            MapExits.leftSpawnX = 552;
            MapExits.leftSpawnY = 264;
            MapExits.rightMap = MapId.HAKATA_SPIKE_FOREST;
            MapExits.rightSpawnX = 24;
            MapExits.rightSpawnY = 216;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.HAKATA_SPIKE_FOREST) {
            GameMap.width = 80;
            GameMap.height = 14;
            MapExits.leftMap = MapId.KOUJI_FOREST;
            MapExits.leftSpawnX = 936;
            MapExits.leftSpawnY = 456;
            MapExits.rightMap = MapId.ITO_CLIFF;
            MapExits.rightSpawnX = 24;
            MapExits.rightSpawnY = 168;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.ITO_CLIFF) {
            GameMap.width = 60;
            GameMap.height = 16;
            MapExits.leftMap = MapId.HAKATA_SPIKE_FOREST;
            MapExits.leftSpawnX = 1896;
            MapExits.leftSpawnY = 264;
            MapExits.rightMap = MapId.TAIRA_VALLEY;
            MapExits.rightSpawnX = 24;
            MapExits.rightSpawnY = 120;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.TAIRA_VALLEY) {
            GameMap.width = 40;
            GameMap.height = 30;
            MapExits.leftMap = MapId.ITO_CLIFF;
            MapExits.leftSpawnX = 1416;
            MapExits.leftSpawnY = 144;
            MapExits.rightMap = MapId.SANZU_HAMLET;
            MapExits.rightSpawnX = 24;
            MapExits.rightSpawnY = 264;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.SANZU_HAMLET) {
            GameMap.width = 70;
            GameMap.height = 15;
            MapExits.leftMap = MapId.TAIRA_VALLEY;
            MapExits.leftSpawnX = 936;
            MapExits.leftSpawnY = 168;
            MapExits.rightMap = MapId.OROCHI_ENTRANCE;
            MapExits.rightSpawnX = 24;
            MapExits.rightSpawnY = 432;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.OROCHI_ENTRANCE) {
            GameMap.width = 50;
            GameMap.height = 20;
            MapExits.leftMap = MapId.SANZU_HAMLET;
            MapExits.leftSpawnX = 1656;
            MapExits.leftSpawnY = 144;
            MapExits.rightMap = MapId.OROCHI_TEMPLE;
            MapExits.rightSpawnX = 24;
            MapExits.rightSpawnY = 288;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.OROCHI_TEMPLE) {
            GameMap.width = 70;
            GameMap.height = 15;
            MapExits.leftMap = MapId.OROCHI_ENTRANCE;
            MapExits.leftSpawnX = 1176;
            MapExits.leftSpawnY = 384;
            MapExits.rightMap = MapId.FINAL_BOSS;
            MapExits.rightSpawnX = 24;
            MapExits.rightSpawnY = 192;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.FINAL_BOSS) {
            GameMap.width = 25;
            GameMap.height = 14;
            MapExits.leftMap = MapId.OROCHI_TEMPLE;
            MapExits.leftSpawnX = 1632;
            MapExits.leftSpawnY = 312;
            MapExits.rightMap = MapExits.NONE;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.GRADUATION) {
            GameMap.width = 24;
            GameMap.height = 14;
            MapExits.leftMap = MapExits.NONE;
            MapExits.rightMap = MapExits.NONE;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        } else if (mapId == MapId.PROLOGUE) {
            GameMap.width = 70;
            GameMap.height = 15;
            MapExits.leftMap = MapExits.NONE;
            MapExits.rightMap = MapId.URA_BAMBOO_FOREST;
            MapExits.rightSpawnX = 2 * GameMap.TILE_SIZE;
            MapExits.rightSpawnY = 5 * GameMap.TILE_SIZE;
            MapExits.rightLowerMap = MapExits.NONE;
            MapExits.bottomMap = MapExits.NONE;
        }

        GameMap.pixelWidth = GameMap.width * GameMap.TILE_SIZE;
        GameMap.pixelHeight = GameMap.height * GameMap.TILE_SIZE;

        GameMap.loadTiles(mapId);
    }
}
