package ajp201.de04.mang;

import ajp201.de04.luutru.LuuTruCsv;
import ajp201.de04.nghiepvu.BaoCao;
import ajp201.de04.nghiepvu.DichVuNen;
import ajp201.de04.nghiepvu.SoChiTieu;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Máy chủ TCP đa luồng: mỗi client nối vào được phục vụ trên một luồng riêng,
 * nhờ vậy một người ghi chậm không chặn người khác.
 * Phục vụ F11 (máy chủ TCP đa luồng).
 */
public class MayChuTcp {

    /** Dòng đánh dấu hết một phản hồi, để client biết đã đọc đủ (phản hồi có thể nhiều dòng). */
    public static final String KET_THUC_DONG = "\u0004";

    private final int cong;
    private final XuLyLenh xuLyLenh;
    private final ExecutorService beLuong;
    private volatile ServerSocket serverSocket;

    public MayChuTcp(int cong, XuLyLenh xuLyLenh) {
        this.cong = cong;
        this.xuLyLenh = xuLyLenh;
        this.beLuong = Executors.newCachedThreadPool();
    }

    /** Mở cổng và nhận client cho tới khi dung() được gọi. */
    public void khoiDong() throws IOException {
        ServerSocket moi = new ServerSocket(cong);
        this.serverSocket = moi;
        try {
            while (!moi.isClosed()) {
                Socket client = moi.accept();
                beLuong.submit(() -> phucVu(client));
            }
        } catch (IOException e) {
            // dung() đóng ServerSocket nên accept() ném lỗi: đó là cách dừng bình thường.
            if (!moi.isClosed()) {
                throw e;
            }
        }
    }

    /** Cổng thật máy chủ đang nghe; 0 nghĩa là chưa mở cổng nào. */
    public int congDangMo() {
        ServerSocket hienTai = serverSocket;
        return hienTai != null && !hienTai.isClosed() ? hienTai.getLocalPort() : 0;
    }

    /** Đóng ServerSocket và tắt các luồng phục vụ. */
    public void dung() throws IOException {
        ServerSocket hienTai = serverSocket;
        if (hienTai != null) {
            hienTai.close();
        }
        beLuong.shutdownNow();
    }

    /** Phục vụ một client: đọc từng dòng lệnh, trả lời, dừng khi client gõ lệnh thoát. */
    private void phucVu(Socket client) {
        try (Socket ketNoi = client;
             BufferedReader vao = new BufferedReader(
                     new InputStreamReader(ketNoi.getInputStream(), StandardCharsets.UTF_8));
             BufferedWriter ra = new BufferedWriter(
                     new OutputStreamWriter(ketNoi.getOutputStream(), StandardCharsets.UTF_8))) {
            String dong;
            while ((dong = vao.readLine()) != null) {
                ra.write(xuLyLenh.xuLyMotDong(dong));
                ra.write('\n');
                ra.write(KET_THUC_DONG);
                ra.write('\n');
                ra.flush();
                if (xuLyLenh.laThoat(dong)) {
                    break;
                }
            }
        } catch (IOException e) {
            // Client ngắt giữa chừng: bỏ qua, các client khác vẫn được phục vụ bình thường.
        }
    }

    /** Cách chạy: java -cp bin ajp201.de04.mang.MayChuTcp 9000 */
    public static void main(String[] args) throws IOException {
        int cong = 9000;
        if (args.length > 0) {
            try {
                cong = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Cổng không hợp lệ: " + args[0] + " — dùng cổng mặc định " + cong);
            }
        }

        SoChiTieu soChiTieu = new SoChiTieu(new LuuTruCsv(), "data/so.csv", "data/ngan-sach.csv");
        soChiTieu.nap();

        try (DichVuNen dichVuNen = new DichVuNen(new BaoCao(soChiTieu, new LuuTruCsv()), "data")) {
            dichVuNen.batDau();

            MayChuTcp mayChu = new MayChuTcp(cong, new XuLyLenh(soChiTieu, "data"));
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    mayChu.dung();
                } catch (IOException e) {
                    System.err.println("Không đóng được máy chủ: " + e.getMessage());
                }
            }));
            System.out.println("Máy chủ sổ chi tiêu đang chạy ở cổng " + cong);
            System.out.println("Gõ THOAT ở client để kết thúc một phiên; Ctrl+C để tắt máy chủ.");
            System.out.println("Luồng nền sẽ xuất báo cáo tháng vào data/ lúc 23:55 mỗi ngày.");
            mayChu.khoiDong();
        }
    }
}
