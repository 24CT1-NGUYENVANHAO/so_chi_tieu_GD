package ajp201.de04.mang;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Máy chủ TCP đa luồng: mỗi client nối vào được phục vụ trên một luồng riêng,
 * nhờ vậy một người ghi chậm không chặn người khác.
 * Phục vụ F11 (máy chủ TCP đa luồng).
 */
public class MayChuTcp {

    private final int cong;
    private final XuLyLenh xuLyLenh;
    private final ExecutorService beLuong;
    private ServerSocket serverSocket;

    public MayChuTcp(int cong, XuLyLenh xuLyLenh) {
        this.cong = cong;
        this.xuLyLenh = xuLyLenh;
        this.beLuong = Executors.newCachedThreadPool();
    }

    /** Mở cổng và nhận client cho tới khi dung() được gọi. */
    public void khoiDong() throws IOException {
        throw new UnsupportedOperationException("F11: chưa cài đặt");
    }

    /** Đóng ServerSocket và tắt các luồng phục vụ. */
    public void dung() throws IOException {
        throw new UnsupportedOperationException("F11: chưa cài đặt");
    }

    /** Cách chạy: java -cp bin ajp201.de04.mang.MayChuTcp 9000 */
    public static void main(String[] args) throws IOException {
        throw new UnsupportedOperationException("F11: chưa cài đặt");
    }
}
