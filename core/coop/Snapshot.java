package core.coop;

import core.app.GameState;
import core.app.MapLoader;
import core.item.Inventory;
import core.item.MoneyDrops;
import core.item.PotionDrops;
import core.map.Crates;
import core.map.GameMap;
import core.map.Houses;
import core.map.MapExits;
import core.map.Signs;
import core.monster.ArcProjectiles;
import core.monster.BoarBoss;
import core.monster.FinalBoss;
import core.monster.Monsters;
import core.monster.Ninjas;
import core.monster.Projectiles;
import core.monster.RiverMonster;
import core.npc.Classmates;
import core.npc.Dog;
import core.npc.Girl;
import core.npc.Npcs;
import core.npc.Toniku;
import core.player.Darts;
import core.player.Motorbikes;
import core.player.Player;
import core.player.PlayerStats;
import core.quest.QuestItem;
import core.quest.QuestState;
import core.quest.Skills;
import core.quest.Story;
import core.render.Camera;
import core.save.Save;
import core.story.Cutscene;
import core.story.MapEvent;
import core.ui.Dialogue;
import core.ui.GuideMarker;
import core.ui.WorldMap;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Snapshot của phiên chơi nhiều người: toàn bộ trạng thái mô phỏng giữa hai frame (sau frame
 * {@link CoopFeed#frame} - 1), để máy vào giữa chừng / nối lại chạy tiếp từ đó với các bundle từ frame
 * {@link CoopFeed#frame} trở đi và ra cùng trạng thái với mọi máy.
 *
 * <p>Mỗi lớp có trạng thái mô phỏng liệt kê trạng thái đó trong hàm {@code snapshot(Snapshot)}: cùng
 * một danh sách dùng để ghi ({@code x = s.i(x)} ghi x, trả về x) và để đọc ({@code s.i(x)} trả về giá
 * trị đã ghi), nên thứ tự luôn khớp. Thêm trường trạng thái mới thì thêm vào hàm đó. Ảnh, bảng dữ liệu
 * cố định và trạng thái riêng của máy (giao diện, camera vẽ, hiệu ứng) không nằm trong snapshot.
 *
 * <p>Khôi phục hai pha: áp snapshot (để phần dựng map, vốn phụ thuộc cốt truyện / nhiệm vụ / kỹ năng,
 * chạy như ở máy gốc), nạp map của snapshot, rồi áp lại snapshot sau khi nạp map xong (ghi đè kết quả
 * dựng map bằng trạng thái lúc chụp).
 *
 * <pre>
 * int VERSION, int frame, int map, int slots, int mapWidth, int mapHeight, rồi thân (theo thứ tự {@link #all()})
 * mảng: int độ dài (-1 = null), rồi phần tử; mảng int nén theo đoạn lặp (short số lần, int giá trị)
 * </pre>
 */
public final class Snapshot {
    /** Phiên bản định dạng; khác thì không khôi phục. */
    private static final int VERSION = 2;
    /** Số int trong phần đầu. */
    private static final int HEADER_INTS = 6;
    /** Độ dài tối đa của một đoạn lặp trong mảng int. */
    private static final int MAX_RUN = 0xFFFF;

    /** Snapshot chờ áp lại khi nạp map xong (pha 2); null nếu không có. */
    private static byte[] pending;

    private final DataOutputStream out;
    private final DataInputStream in;
    /** Đọc lỗi (dữ liệu hỏng, thiếu): các lần đọc sau trả về nguyên giá trị đang có. */
    private boolean failed;

    private Snapshot(DataOutputStream out, DataInputStream in) {
        this.out = out;
        this.in = in;
    }

    // =====================================================================================
    // Chụp / khôi phục

    /**
     * Chụp trạng thái hiện tại (gọi giữa hai frame mô phỏng, khi đang chơi nhiều người; hoặc khi chơi
     * đơn, để {@link #restoreLocal} sau này).
     */
    public static byte[] capture() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        Snapshot s = new Snapshot(new DataOutputStream(bytes), null);
        if (Coop.active) {
            PlayerSlots.storeCurrent();
        }

        s.i(VERSION);
        s.i(CoopFeed.frame);
        s.i(GameMap.id);
        s.i(PlayerSlots.count);
        s.i(GameMap.width);
        s.i(GameMap.height);
        s.all();
        try {
            s.out.close();
        } catch (IOException ignored) {
            // Ghi vào bộ nhớ, không lỗi.
        }

        return bytes.toByteArray();
    }

    /** Frame mô phỏng tiếp theo của snapshot (bundle đầu tiên cần chạy sau khi khôi phục). */
    public static int frameOf(byte[] data) {
        return header(data, 1);
    }

    /** Map của snapshot. */
    public static int mapOf(byte[] data) {
        return header(data, 2);
    }

    /** Số slot của snapshot. */
    public static int slotsOf(byte[] data) {
        return header(data, 3);
    }

    /**
     * Khôi phục snapshot (pha 1, rồi nạp map của snapshot; pha 2 chạy khi nạp map xong). Cần đang chơi
     * nhiều người với cùng số slot. Trả về false nếu snapshot không dùng được (trạng thái không đổi).
     */
    public static boolean restore(byte[] data) {
        if (!Coop.active || data == null || header(data, 0) != VERSION || slotsOf(data) != PlayerSlots.count) {
            return false;
        }

        if (!apply(data)) {
            return false;
        }

        pending = data;
        Save.pendingLoad = false;
        Save.pendingSave = false;
        MapLoader.change(mapOf(data));
        return true;
    }

    /**
     * Gọi khi nạp map xong (thread nạp map): áp lại snapshot đang chờ (pha 2). Trả về false nếu không
     * có snapshot chờ.
     */
    public static boolean applyPending() {
        byte[] data = pending;
        if (data == null) {
            return false;
        }

        pending = null;
        if (header(data, 4) != GameMap.width || header(data, 5) != GameMap.height) {
            // Map nạp ra khác map lúc chụp: không thể xảy ra với cùng bản game.
            return false;
        }

        apply(data);
        Coop.onSnapshotRestored();
        return true;
    }

    /**
     * Khi không chơi nhiều người: đặt lại trạng thái mô phỏng về snapshot {@code data} chụp lúc không
     * chơi nhiều người (vd. ở menu chính, trước khi vào chơi mạng), không nạp map.
     */
    public static boolean restoreLocal(byte[] data) {
        if (Coop.active || data == null || header(data, 0) != VERSION || slotsOf(data) != 0) {
            return false;
        }

        return apply(data);
    }

    private static boolean apply(byte[] data) {
        Snapshot s = new Snapshot(null, new DataInputStream(new ByteArrayInputStream(data)));
        for (int k = 0; k < HEADER_INTS; ++k) {
            s.i(0);
        }

        s.all();
        if (Coop.active) {
            PlayerSlots.onRestored();
        }

        return !s.failed;
    }

    private static int header(byte[] data, int index) {
        if (data == null || data.length < HEADER_INTS * 4) {
            return -1;
        }

        int p = index * 4;
        return (data[p] & 0xFF) << 24 | (data[p + 1] & 0xFF) << 16 | (data[p + 2] & 0xFF) << 8 | data[p + 3] & 0xFF;
    }

    /** Thân snapshot: trạng thái của từng lớp, theo thứ tự cố định. */
    private void all() {
        GameState.snapshot(this);
        Coop.snapshot(this);
        CoopConfig.snapshot(this);
        CoopVote.snapshot(this);
        CoopDialogue.snapshot(this);
        CoopFeed.snapshot(this);
        PlayerSlots.snapshot(this);
        LogicView.snapshot(this);
        Player.snapshot(this);
        PlayerStats.snapshot(this);
        Skills.snapshot(this);
        Story.snapshot(this);
        QuestState.snapshot(this);
        QuestItem.snapshot(this);
        Inventory.snapshot(this);
        Save.snapshot(this);
        GameMap.snapshot(this);
        MapExits.snapshot(this);
        Houses.snapshot(this);
        Signs.snapshot(this);
        Crates.snapshot(this);
        MoneyDrops.snapshot(this);
        PotionDrops.snapshot(this);
        Monsters.snapshot(this);
        Ninjas.snapshot(this);
        Projectiles.snapshot(this);
        ArcProjectiles.snapshot(this);
        BoarBoss.snapshot(this);
        RiverMonster.snapshot(this);
        FinalBoss.snapshot(this);
        Toniku.snapshot(this);
        Npcs.snapshot(this);
        Classmates.snapshot(this);
        Girl.snapshot(this);
        Dog.snapshot(this);
        Darts.snapshot(this);
        Motorbikes.snapshot(this);
        Cutscene.snapshot(this);
        MapEvent.snapshot(this);
        Dialogue.snapshot(this);
        // Trạng thái do mô phỏng ghi nhưng nằm ở lớp giao diện / vẽ.
        Camera.followsPlayer = b(Camera.followsPlayer);
        WorldMap.visited = bools(WorldMap.visited);
        GuideMarker.map = i(GuideMarker.map);
        GuideMarker.x = i(GuideMarker.x);
        GuideMarker.y = i(GuideMarker.y);
        GuideMarker.npc = i(GuideMarker.npc);
        GuideMarker.pendingMap = i(GuideMarker.pendingMap);
        GuideMarker.pendingX = i(GuideMarker.pendingX);
        GuideMarker.pendingY = i(GuideMarker.pendingY);
        GuideMarker.pendingNpc = i(GuideMarker.pendingNpc);
    }

    // =====================================================================================
    // Ghi / đọc từng giá trị: ghi thì ghi giá trị và trả về chính nó, đọc thì trả về giá trị đã ghi

    public int i(int value) {
        try {
            if (out != null) {
                out.writeInt(value);
                return value;
            }

            if (!failed) {
                return in.readInt();
            }
        } catch (IOException e) {
            failed = true;
        }

        return value;
    }

    public boolean b(boolean value) {
        try {
            if (out != null) {
                out.writeBoolean(value);
                return value;
            }

            if (!failed) {
                return in.readBoolean();
            }
        } catch (IOException e) {
            failed = true;
        }

        return value;
    }

    public String str(String value) {
        try {
            if (out != null) {
                out.writeBoolean(value != null);
                if (value != null) {
                    out.writeUTF(value);
                }

                return value;
            }

            if (!failed) {
                return in.readBoolean() ? in.readUTF() : null;
            }
        } catch (IOException e) {
            failed = true;
        }

        return value;
    }

    /** Mảng int (nén theo đoạn lặp); khi đọc, mảng cũ cùng độ dài được dùng lại. */
    public int[] ints(int[] values) {
        int n = length(values);
        if (n < 0) {
            return failed ? values : null;
        }

        int[] result = values;
        if (out == null && (result == null || result.length != n)) {
            result = new int[n];
        }

        try {
            if (out != null) {
                for (int k = 0; k < n; ) {
                    int run = 1;
                    while (k + run < n && run < MAX_RUN && values[k + run] == values[k]) {
                        ++run;
                    }

                    out.writeShort(run);
                    out.writeInt(values[k]);
                    k += run;
                }
            } else {
                for (int k = 0; k < n && !failed; ) {
                    int run = in.readUnsignedShort();
                    int value = in.readInt();
                    if (run == 0 || k + run > n) {
                        failed = true;
                        break;
                    }

                    for (int end = k + run; k < end; ++k) {
                        result[k] = value;
                    }
                }
            }
        } catch (IOException e) {
            failed = true;
        }

        return result;
    }

    /** Mảng boolean; khi đọc, mảng cũ cùng độ dài được dùng lại. */
    public boolean[] bools(boolean[] values) {
        int n = length(values);
        if (n < 0) {
            return failed ? values : null;
        }

        boolean[] result = values;
        if (out == null && (result == null || result.length != n)) {
            result = new boolean[n];
        }

        for (int k = 0; k < n; ++k) {
            result[k] = b(out != null ? values[k] : result[k]);
        }

        return result;
    }

    public String[] strs(String[] values) {
        int n = length(values);
        if (n < 0) {
            return failed ? values : null;
        }

        String[] result = out != null ? values : new String[n];
        for (int k = 0; k < n; ++k) {
            result[k] = str(out != null ? values[k] : null);
        }

        return result;
    }

    public int[][] ints2(int[][] values) {
        int n = length(values);
        if (n < 0) {
            return failed ? values : null;
        }

        int[][] result = values;
        if (out == null && (result == null || result.length != n)) {
            result = new int[n][];
        }

        for (int k = 0; k < n; ++k) {
            result[k] = ints(result[k]);
        }

        return result;
    }

    public boolean[][] bools2(boolean[][] values) {
        int n = length(values);
        if (n < 0) {
            return failed ? values : null;
        }

        boolean[][] result = values;
        if (out == null && (result == null || result.length != n)) {
            result = new boolean[n][];
        }

        for (int k = 0; k < n; ++k) {
            result[k] = bools(result[k]);
        }

        return result;
    }

    public String[][] strs2(String[][] values) {
        int n = length(values);
        if (n < 0) {
            return failed ? values : null;
        }

        String[][] result = out != null ? values : new String[n][];
        for (int k = 0; k < n; ++k) {
            result[k] = strs(out != null ? values[k] : null);
        }

        return result;
    }

    /** Ghi / đọc độ dài của mảng {@code array} (-1 nếu null). */
    private int length(Object array) {
        int n = -1;
        if (out != null && array != null) {
            if (array instanceof int[]) {
                n = ((int[]) array).length;
            } else if (array instanceof boolean[]) {
                n = ((boolean[]) array).length;
            } else {
                n = ((Object[]) array).length;
            }
        }

        n = i(n);
        if (n < -1 || n > 1 << 20) {
            failed = true;
            return -1;
        }

        return failed ? -1 : n;
    }
}
