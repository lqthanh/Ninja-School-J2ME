package core.map;

/**
 * Mã các map.
 *
 * 0..18 là các vùng trên bản đồ thế giới (cùng thứ tự với tên vùng trong WorldMap),
 * 94..99 là các map đặc biệt, 101 là map hướng dẫn (dùng chung dữ liệu với map 99).
 */
public final class MapId {
    // =====================================================================================
    // #region Vùng trên bản đồ thế giới

    /** Trường Hirosaki. */
    public static final int HIROSAKI_SCHOOL = 0;
    /** Khu luyện tập. */
    public static final int TRAINING_GROUND = 1;
    /** Làng Kenshin. */
    public static final int KENSHIN_VILLAGE = 2;
    /** Rừng đào Sakura. */
    public static final int SAKURA_FOREST = 3;
    /** Rừng trúc Ura. */
    public static final int URA_BAMBOO_FOREST = 4;
    /** Thác Kitajima. */
    public static final int KITAJIMA_FALLS = 5;
    /** Cánh đồng Mishima. */
    public static final int MISHIMA_FIELD = 6;
    /** Sông Watamaro. */
    public static final int WATAMARO_RIVER = 7;
    /** Nghĩa địa Izuko. */
    public static final int IZUKO_GRAVEYARD = 8;
    /** Miếu Kojin. */
    public static final int KOJIN_SHRINE = 9;
    /** Miếu Kamo. */
    public static final int KAMO_SHRINE = 10;
    /** Miếu Yazaka. */
    public static final int YAZAKA_SHRINE = 11;
    /** Rừng gỗ Kouji. */
    public static final int KOUJI_FOREST = 12;
    /** Rừng chông Hakata. */
    public static final int HAKATA_SPIKE_FOREST = 13;
    /** Vách đá Ito. */
    public static final int ITO_CLIFF = 14;
    /** Thung lũng Taira. */
    public static final int TAIRA_VALLEY = 15;
    /** Thôn Sanzu. */
    public static final int SANZU_HAMLET = 16;
    /** Lối vào Orochi. */
    public static final int OROCHI_ENTRANCE = 17;
    /** Ngôi đền Orochi. */
    public static final int OROCHI_TEMPLE = 18;

    /** Số vùng trên bản đồ thế giới (mã 0..AREA_COUNT-1). */
    public static final int AREA_COUNT = 19;

    // #endregion
    // =====================================================================================
    // #region Map đặc biệt

    /** Mã map đặc biệt nhỏ nhất: mọi map có mã từ đây trở lên đều không nằm trên bản đồ thế giới. */
    public static final int FIRST_SPECIAL = 94;
    /** Lễ ra trường (cảnh kết). */
    public static final int GRADUATION = 94;
    /** Boss cuối, giải cứu Sakura (sau Ngôi đền Orochi). */
    public static final int FINAL_BOSS = 95;
    /** Đấu với Toniku (sau Miếu Yazaka). */
    public static final int TONIKU_ARENA = 96;
    /** Hạ nguồn sông, nơi có thủy quái (sau Sông Watamaro). */
    public static final int RIVER_MONSTER = 97;
    /**
     * Map mở đầu (hồi tưởng "6 tháng trước"), cũng là nền của menu chính; map hướng dẫn
     * dùng chung dữ liệu với map này.
     */
    public static final int PROLOGUE = 99;
    /** Map hướng dẫn ("Chỉ dẫn" ở màn hình chính). */
    public static final int TUTORIAL = 101;

    // #endregion

    private MapId() {
    }
}
