package core.net;

import core.app.GameState;
import core.app.MapLoader;
import core.coop.Coop;
import core.coop.CoopFeed;
import core.coop.Snapshot;
import core.map.MapId;
import core.save.PlayTime;
import core.save.Save;
import core.ui.CoopUi;
import core.ui.MainMenu;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Phiên chơi mạng của máy này: kết nối tới server ({@link NetLink}), bắt tay, chờ ở sảnh, bắt đầu game
 * (game mới, hoặc từ snapshot server gửi: chơi tiếp save / vào giữa chừng), rồi trong lúc chơi: trả lời
 * server xin snapshot, gửi hash trạng thái, gửi save; mất kết nối / rời phiên thì về menu chính.
 *
 * <p>Mất kết nối lúc đang chơi: game đứng ở màn chơi, máy tự nối lại với mã nối lại (server giữ slot 60
 * giây) và chơi tiếp từ snapshot server gửi; không được thì báo lỗi. Mã nối lại được nhớ trong bản ghi
 * {@code netcode} (theo địa chỉ và tên), nên thoát ứng dụng rồi vào lại cũng lấy lại được slot.
 *
 * <p>Khi chơi mạng không ghi save chơi đơn của máy. Trạng thái mô phỏng lúc ở menu chính được chụp trước
 * khi vào game và khôi phục khi quay về, nên chơi đơn sau đó như vừa mở game.
 */
public final class NetSession {
    public static final int DEFAULT_PORT = 19999;
    /** Độ dài tên tối đa (server từ chối tên dài hơn). */
    public static final int MAX_NAME = 16;

    /** Không chơi mạng. */
    public static final int IDLE = 0;
    /** Đang kết nối / bắt tay. */
    public static final int CONNECTING = 1;
    /** Đã vào slot, chờ dữ liệu game (sảnh). */
    public static final int WAITING = 2;
    /** Đang chơi. */
    public static final int PLAYING = 3;
    /** Lỗi / mất kết nối: hiện thông báo, chờ người chơi về menu. */
    public static final int FAILED = 4;

    /** Gửi hash trạng thái mỗi chừng này frame (2 giây). */
    static final int HASH_INTERVAL = 50;
    /** Đang chơi mà không nhận được gì trong chừng này ms thì coi như mất kết nối. */
    static final long TIMEOUT_MS = 15000L;
    /** Nối lại: bỏ cuộc nếu chưa vào được slot sau chừng này ms từ lúc mất kết nối. */
    static final long RECONNECT_MS = 30000L;
    /** Nối lại: một lần thử chưa được server chào trong chừng này ms thì thử lại. */
    static final long ATTEMPT_MS = 10000L;
    /** Nối lại: chờ chừng này ms giữa hai lần thử. */
    static final long RETRY_MS = 2000L;
    /** Nối lại: đã vào slot mà chưa có dữ liệu game sau chừng này ms thì bỏ cuộc. */
    static final long WAIT_MS = 30000L;
    /** Bản ghi mã nối lại: UTF "máy:cổng", UTF tên, int mã. */
    private static final String CODE_RECORD = "netcode";

    public static int state;
    /** Dòng trạng thái / lỗi hiện trên màn hình chơi mạng. */
    public static String message;
    /** Slot của máy, số slot, mã nối lại (từ server). */
    public static int slot;
    public static int slots;
    public static int code;
    /** Người chơi theo slot (null: slot trống) và trạng thái (0 đang tải, 1 đang chơi, 2 mất kết nối). */
    public static String[] names;
    public static int[] playerStates;
    /** Đang tự nối lại sau khi mất kết nối lúc chơi (vẫn ở màn chơi, game đứng). */
    public static boolean reconnecting;

    /**
     * Khóa cho {@link #link} / {@link #attempt} (thread kết nối và vòng lặp game). Không dùng
     * {@code NetSession.class}: biên dịch cho CLDC 1.0 nó cần lớp NoClassDefFoundError, CLDC 1.0 không có.
     */
    private static final Object LOCK = new Object();
    /** Đường truyền đang dùng. */
    private static volatile NetLink link;
    /** Kết nối đang mở ở thread riêng: lần thử thứ mấy (bỏ kết quả của lần thử cũ đã hủy). */
    private static int attempt;
    /** Trạng thái lúc ở menu chính, khôi phục khi quay về. */
    private static byte[] menuState;
    /** Chụp và gửi save ở lúc giữa hai frame tới. */
    private static boolean saveRequested;
    /** Frame đã gửi hash gần nhất, và hash đó (test đọc để so giữa các máy). */
    private static int hashedFrame;
    private static int lastHash;
    /** Người chơi chọn rời phiên (xử lý ở vòng lặp game, ngoài giao diện). */
    private static boolean leaveRequested;
    /** Server và tên của lần kết nối. */
    private static String host;
    private static int port;
    private static String name;
    /** Lúc mất kết nối, lúc bắt đầu lần thử hiện tại, lúc thử lần tiếp theo (ms). */
    private static long lostAt;
    private static long attemptAt;
    private static long retryAt;

    private NetSession() {
    }

    /** Đang chơi mạng (đã vào game). */
    public static boolean online() {
        return state == PLAYING || reconnecting;
    }

    /**
     * Kết nối tới {@code address} ("máy:cổng" hoặc "máy", cổng mặc định {@link #DEFAULT_PORT}) với tên
     * {@code name}. Kết quả xem ở {@link #state} / {@link #message} (màn hình chơi mạng).
     */
    public static void connect(String address, String playerName) {
        address = address.trim();
        String name = playerName.trim();
        if (name.length() == 0) {
            name = "Ninja";
        } else if (name.length() > MAX_NAME) {
            name = name.substring(0, MAX_NAME);
        }

        int colon = address.lastIndexOf(':');
        String host = colon < 0 ? address : address.substring(0, colon);
        int port = DEFAULT_PORT;
        if (colon >= 0) {
            try {
                port = Integer.parseInt(address.substring(colon + 1).trim());
            } catch (NumberFormatException e) {
                port = -1;
            }
        }

        reset();
        if (host.length() == 0 || port < 1 || port > 65535) {
            fail("Địa chỉ server không hợp lệ: \"" + address + "\" (cần dạng IP:cổng).");
            return;
        }

        NetSession.host = host;
        NetSession.port = port;
        NetSession.name = name;
        message = "Đang kết nối tới " + host + ":" + port + "...";
        open(storedCode());
    }

    /** Bắt đầu một lần kết nối (thread riêng), chào server với mã nối lại {@code helloCode} (0: không có). */
    private static void open(int helloCode) {
        state = CONNECTING;
        attemptAt = System.currentTimeMillis();
        final int myAttempt = ++attempt;
        final String h = host;
        final int p = port;
        final String n = name;
        final int c = helloCode;
        new Thread(new Runnable() {
            public void run() {
                opened(myAttempt, h, p, n, c);
            }
        }).start();
    }

    /** Thread kết nối: mở socket, gửi lời chào. */
    private static void opened(int myAttempt, String host, int port, String name, int helloCode) {
        NetLink l;
        try {
            l = NetLink.open(host, port);
        } catch (Exception e) {
            synchronized (LOCK) {
                if (myAttempt == attempt && state == CONNECTING) {
                    fail("Không kết nối được tới server " + host + ":" + port + ".");
                }
            }

            return;
        }

        synchronized (LOCK) {
            if (myAttempt != attempt || state != CONNECTING) {
                l.close(NetLink.C_BYE);
                return;
            }

            link = l;
        }

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        try {
            out.writeInt(NetLink.VERSION);
            out.writeUTF(name);
            out.writeInt(helloCode);
            out.close();
        } catch (IOException ignored) {
            // Ghi vào bộ nhớ, không lỗi.
        }

        l.sendPacket(NetLink.C_HELLO, bytes.toByteArray());
    }

    /** Bỏ phiên trước (nếu còn). */
    private static void reset() {
        synchronized (LOCK) {
            ++attempt;
            if (link != null) {
                link.close(0);
                link = null;
            }
        }

        state = IDLE;
        message = null;
        slot = 0;
        slots = 0;
        code = 0;
        names = null;
        playerStates = null;
        saveRequested = false;
        leaveRequested = false;
        reconnecting = false;
        hashedFrame = -1;
    }

    private static void fail(String text) {
        synchronized (LOCK) {
            if (link != null) {
                link.close(0);
                link = null;
            }
        }

        state = FAILED;
        message = text;
    }

    /** Lỗi không thử lại được: thôi nối lại; đang ở màn chơi thì sang màn hình báo lỗi. */
    private static void giveUp(String text) {
        reconnecting = false;
        fail(text);
        if (Coop.active) {
            GameState.current = GameState.NET;
        }
    }

    // =====================================================================================
    // Mã nối lại

    /** Mã nối lại đã nhớ cho server và tên hiện tại (0: không có). */
    private static int storedCode() {
        byte[] saved = Save.loadRecord(CODE_RECORD);
        if (saved == null) {
            return 0;
        }

        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(saved));
            String server = in.readUTF();
            String savedName = in.readUTF();
            int savedCode = in.readInt();
            return server.equals(host + ":" + port) && savedName.equals(name) ? savedCode : 0;
        } catch (IOException e) {
            return 0;
        }
    }

    /** Nhớ mã nối lại {@code value} (0: quên) cho server và tên hiện tại. */
    private static void storeCode(int value) {
        if (host == null) {
            return;
        }

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        try {
            out.writeUTF(host + ":" + port);
            out.writeUTF(name);
            out.writeInt(value);
            out.close();
            Save.saveRecord(CODE_RECORD, bytes.toByteArray());
        } catch (IOException ignored) {
            // Không nhớ được: lần sau vào như người mới.
        }
    }

    // =====================================================================================
    // Sảnh (màn hình chơi mạng) và vòng lặp game

    /**
     * Mỗi frame ở màn hình chơi mạng (chưa vào game): xử lý gói của server tới khi game bắt đầu (bundle
     * để lại cho {@link CoopFeed}).
     */
    public static void updateLobby() {
        if (state != CONNECTING && state != WAITING) {
            return;
        }

        NetLink l = link;
        if (l != null) {
            pump(l);
        }
    }

    /** Xử lý gói của server tới khi game bắt đầu (bundle để lại cho {@link CoopFeed}). */
    private static void pump(NetLink l) {
        while (state == CONNECTING || state == WAITING) {
            if (l.bundleFirst()) {
                if (l.failed()) {
                    fail(state == CONNECTING ? "Server đóng kết nối." : "Mất kết nối tới server.");
                }

                return;
            }

            handle(l.poll());
        }
    }

    /**
     * Mỗi frame khi đang chơi, sau giao diện của máy: rời phiên nếu người chơi vừa chọn, mất kết nối
     * thì sang màn hình báo lỗi. Trả về true nếu đã rời màn chơi.
     */
    public static boolean updatePlaying() {
        if (!online()) {
            return false;
        }

        if (leaveRequested) {
            leave();
            return true;
        }

        if (reconnecting) {
            return updateReconnect();
        }

        NetLink l = link;
        if (l.failed() || l.backlog() == 0 && l.silentMs() > TIMEOUT_MS) {
            if (code == 0) {
                fail("Mất kết nối tới server.");
                GameState.current = GameState.NET;
                return true;
            }

            // Game đứng (không còn bundle) tới khi nối lại được; thử nối lại ngay.
            synchronized (LOCK) {
                l.close(0);
                link = null;
            }

            reconnecting = true;
            lostAt = System.currentTimeMillis();
            retryAt = lostAt;
            state = IDLE;
            message = "Mất kết nối tới server.";
        }

        return false;
    }

    /**
     * Mỗi frame khi đang nối lại: thử kết nối lại với mã nối lại, xử lý gói của server; vào lại game khi
     * có dữ liệu game. Trả về true nếu đã vào lại game hoặc bỏ cuộc.
     */
    private static boolean updateReconnect() {
        NetLink l = link;
        if (l != null && (state == CONNECTING || state == WAITING)) {
            pump(l);
            if (!reconnecting) {
                return true;
            }
        }

        long now = System.currentTimeMillis();
        if (state == CONNECTING && now - attemptAt > ATTEMPT_MS) {
            fail("Server không trả lời.");
        } else if (state == WAITING && now - attemptAt > WAIT_MS) {
            giveUp("Không nhận được dữ liệu game từ server.");
            return true;
        }

        if (state == FAILED) {
            // Lần thử hỏng: thử lại sau một lúc.
            state = IDLE;
            retryAt = now + RETRY_MS;
        }

        if (state == IDLE) {
            if (now - lostAt > RECONNECT_MS) {
                giveUp("Mất kết nối tới server, không nối lại được.");
                return true;
            }

            if (now >= retryAt) {
                open(code);
            }
        }

        return false;
    }

    /** Số giây đã thử nối lại (hiện trên màn chơi). */
    public static int reconnectSeconds() {
        return (int) ((System.currentTimeMillis() - lostAt) / 1000L);
    }

    /** Giữa hai frame mô phỏng: bundle tiếp theo; gói điều khiển trước nó được xử lý. */
    static byte[] nextBundle(NetLink l) {
        if (l != link || state != PLAYING) {
            return null;
        }

        betweenFrames();
        while (state == PLAYING) {
            NetLink.Packet p = l.poll();
            if (p == null) {
                return null;
            }

            if (p.type == NetLink.S_BUNDLE) {
                return p.data;
            }

            handle(p);
        }

        return null;
    }

    /** Lúc giữa hai frame (trạng thái mô phỏng giống mọi máy ở cùng frame): gửi save, hash. */
    private static void betweenFrames() {
        if (saveRequested) {
            saveRequested = false;
            link.sendPacket(NetLink.C_SAVE, Snapshot.capture());
        }

        int frame = CoopFeed.frame;
        if (frame > 0 && frame % HASH_INTERVAL == 0 && frame != hashedFrame) {
            hashedFrame = frame;
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            try {
                lastHash = hash(Snapshot.capture());
                out.writeInt(frame - 1);
                out.writeInt(lastHash);
                out.close();
            } catch (IOException ignored) {
                // Ghi vào bộ nhớ, không lỗi.
            }

            link.sendPacket(NetLink.C_HASH, bytes.toByteArray());
        }
    }

    /** Hash FNV-1a của {@code data}. */
    static int hash(byte[] data) {
        int h = 0x811C9DC5;
        for (int i = 0; i < data.length; ++i) {
            h = (h ^ (data[i] & 0xFF)) * 0x01000193;
        }

        return h;
    }

    /** Một gói điều khiển của server. */
    private static void handle(NetLink.Packet p) {
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(p.data));
            switch (p.type) {
                case NetLink.S_WELCOME:
                    if (state == CONNECTING) {
                        in.readInt();
                        slot = in.readUnsignedByte();
                        slots = in.readUnsignedByte();
                        code = in.readInt();
                        names = new String[slots];
                        playerStates = new int[slots];
                        state = WAITING;
                        message = "Đã vào phiên. Đang chờ dữ liệu game...";
                        storeCode(code);
                    }
                    break;
                case NetLink.S_REJECT:
                    in.readUnsignedByte();
                    giveUp(in.readUTF());
                    break;
                case NetLink.S_PLAYERS:
                    readPlayers(in);
                    break;
                case NetLink.S_NEW_GAME:
                    if (state == WAITING) {
                        startNewGame();
                    }
                    break;
                case NetLink.S_SNAPSHOT:
                    if (state == WAITING) {
                        startFromSnapshot(p.data);
                    }
                    break;
                case NetLink.S_SNAPSHOT_REQUEST:
                    if (state == PLAYING) {
                        link.sendPacket(NetLink.C_SNAPSHOT, Snapshot.capture());
                    }
                    break;
                default:
                    break;
            }
        } catch (IOException e) {
            giveUp("Dữ liệu từ server không hợp lệ.");
        }
    }

    private static void readPlayers(DataInputStream in) throws IOException {
        if (names == null) {
            return;
        }

        String[] newNames = new String[slots];
        int[] newStates = new int[slots];
        int n = in.readUnsignedByte();
        for (int i = 0; i < n; ++i) {
            int s = in.readUnsignedByte();
            String name = in.readUTF();
            int st = in.readUnsignedByte();
            if (s < slots) {
                newNames[s] = name;
                newStates[s] = st;
            }
        }

        names = newNames;
        playerStates = newStates;
    }

    // =====================================================================================
    // Vào / ra game

    /** Server: game mới. Như "Chơi mới" ở menu chính, với mọi slot (server cho người khác rời ngay). */
    private static void startNewGame() {
        enterGame();
        PlayTime.start();
        MapLoader.change(MapId.PROLOGUE);
    }

    /** Server: snapshot (chơi tiếp save của phiên, hoặc vào giữa chừng). */
    private static void startFromSnapshot(byte[] data) {
        if (Snapshot.slotsOf(data) != slots) {
            giveUp("Dữ liệu game từ server không hợp lệ.");
            return;
        }

        enterGame();
        PlayTime.start();
        if (!Snapshot.restore(data)) {
            exitGame();
            fail("Dữ liệu game từ server không hợp lệ.");
            GameState.current = GameState.NET;
        }
    }

    /**
     * Từ menu chính vào chơi nhiều người với slot của máy. Khi nối lại thì đang ở màn chơi: bắt đầu lại
     * chơi nhiều người với đường truyền mới (trạng thái lúc ở menu chính giữ nguyên).
     */
    private static void enterGame() {
        if (reconnecting && Coop.active) {
            CoopUi.reset();
            Coop.stop();
        } else {
            exitGame();
            menuState = Snapshot.capture();
            MainMenu.release();
        }

        reconnecting = false;
        Coop.me = slot;
        Coop.start(slots, link);
        state = PLAYING;
        message = null;
        hashedFrame = -1;
    }

    /** Thôi chơi nhiều người: về trạng thái lúc ở menu chính. */
    private static void exitGame() {
        if (Coop.active) {
            CoopUi.reset();
            Coop.stop();
        }

        if (menuState != null) {
            Snapshot.restoreLocal(menuState);
            menuState = null;
        }
    }

    /** Người chơi chọn rời phiên (từ menu trong game): rời ở frame tới. */
    public static void requestLeave() {
        leaveRequested = true;
    }

    /** Lệnh lưu của người chơi của máy: chụp và gửi save lên server ở lúc giữa hai frame tới. */
    public static void requestSave() {
        saveRequested = true;
    }

    /**
     * Save tự động khi vào map (như chơi đơn): máy của người khởi xướng lần đổi map gửi save lên server.
     * Gọi từ thread nạp map thay cho ghi save của máy.
     */
    public static void onAutoSave() {
        if (Coop.initiator == Coop.me) {
            saveRequested = true;
        }
    }

    /** Rời phiên (báo server; quên mã nối lại), về menu chính. */
    public static void leave() {
        storeCode(0);
        synchronized (LOCK) {
            if (link != null) {
                link.close(NetLink.C_BYE);
                link = null;
            }
        }

        backToMenu();
    }

    /** Về menu chính (từ màn hình chơi mạng hoặc khi rời phiên). */
    public static void backToMenu() {
        reset();
        exitGame();
        MainMenu.start();
    }

    /**
     * Thoát ứng dụng khi đang chơi mạng: đóng kết nối không báo rời phiên, server giữ slot chờ nối lại
     * (mở lại ứng dụng và kết nối tới cùng server với cùng tên trong lúc đó thì chơi tiếp slot cũ).
     */
    public static void onAppExit() {
        synchronized (LOCK) {
            ++attempt;
            if (link != null) {
                link.close(0);
                link = null;
            }
        }
    }
}
