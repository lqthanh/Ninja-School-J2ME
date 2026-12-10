package core.net;

/**
 * Đường truyền frame của phiên chơi nhiều người (lockstep): mỗi frame máy gửi tin của mình (phím, lệnh;
 * {@link LocalInput}) và nhận bundle của frame tiếp theo, giống hệt nhau trên mọi máy (định dạng: xem
 * {@link core.coop.CoopFeed}). Chưa có mạng thì dùng {@link Loopback}.
 */
public interface FeedLink {
    /** Gửi tin của máy này cho frame đang chờ. */
    void send(byte[] message);

    /** Bundle của frame tiếp theo, null nếu chưa có (mô phỏng chờ, game vẫn vẽ). */
    byte[] receive();

    /** Số bundle đã nhận nhưng chưa chạy (máy chạy chậm hơn server: chạy bù). */
    int backlog();
}
