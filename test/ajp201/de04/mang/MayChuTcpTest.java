package ajp201.de04.mang;

import ajp201.de04.luutru.LuuTruCsv;
import ajp201.de04.model.KhoanChi;
import ajp201.de04.nghiepvu.SoChiTieu;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho F11 — máy chủ TCP đa luồng thật sự: mở cổng, nhận nhiều client cùng lúc.
 * Cổng 0 để hệ điều hành tự chọn, tránh đụng cổng đang dùng trên máy chạy test.
 */
class MayChuTcpTest {

    @TempDir
    Path thuMuc;

    private SoChiTieu so;
    private MayChuTcp mayChu;

    @BeforeEach
    void chuanBi() {
        so = new SoChiTieu(
                new LuuTruCsv(),
                thuMuc.resolve("so.csv").toString(),
                thuMuc.resolve("ngan-sach.csv").toString());
    }

    @AfterEach
    void donDep() throws IOException {
        if (mayChu != null) {
            mayChu.dung();
        }
    }

    @Test
    @DisplayName("Client gửi GHI rồi TONG qua TCP và nhận đúng phản hồi")
    void guiVaNhanPhanHoi() throws IOException {
        int cong = moMayChu();

        String phanHoi = goi(cong,
                "NGANSACH 2026-11 5000000",
                "GHI CHI AN_UONG 1000000 2026-11-02 Me",
                "TONG 2026-11");

        assertTrue(phanHoi.contains("Đã ghi khoản #1"), phanHoi);
        assertTrue(phanHoi.contains("Tổng chi tháng 11/2026: 1.000.000 đồng"), phanHoi);
    }

    @Test
    @DisplayName("Hai client ghi đồng thời đều thành công, không mất khoản nào")
    void haiClientGhiDongThoi() throws Exception {
        int cong = moMayChu();
        goi(cong, "NGANSACH 2026-11 5000000");
        CountDownLatch sanSang = new CountDownLatch(2);
        CountDownLatch xong = new CountDownLatch(2);
        Thread mot = new Thread(() -> ghiSongSong(cong, "GHI CHI AN_UONG 100000 2026-11-02 An", sanSang, xong));
        Thread hai = new Thread(() -> ghiSongSong(cong, "GHI CHI DI_LAI 200000 2026-11-03 Bình", sanSang, xong));
        mot.start();
        hai.start();
        sanSang.await(5, TimeUnit.SECONDS);
        xong.await(5, TimeUnit.SECONDS);

        List<KhoanChi> cacKhoan = so.xem(null, null, null, null);
        assertEquals(2, cacKhoan.size());
        assertEquals(2, cacKhoan.stream().map(KhoanChi::id).distinct().count());
    }

    @Test
    @DisplayName("Client ngắt giữa chừng không làm sập máy chủ")
    void clientNgatGiuaChung() throws Exception {
        int cong = moMayChu();

        try (Socket nuaChung = new Socket("localhost", cong)) {
            nuaChung.getOutputStream().write("GHI CHI AN_UONG 500".getBytes(StandardCharsets.UTF_8));
            nuaChung.getOutputStream().flush();
        }
        Thread.sleep(150);

        String phanHoi = goi(cong, "XEM");
        assertTrue(phanHoi.startsWith("Không có khoản nào"), phanHoi);
    }

    @Test
    @DisplayName("Client chậm (nối mà không gửi gì) không chặn client khác")
    void clientChamKhongChanClientKhac() throws Exception {
        int cong = moMayChu();

        try (Socket cham = new Socket("localhost", cong)) {
            cham.setSoTimeout(5000);
            String phanHoi = goi(cong, "TONG 2026-11");
            assertTrue(phanHoi.startsWith("Tổng chi tháng 11/2026: 0 đồng"), phanHoi);
        }
    }

    @Test
    @DisplayName("Cổng đang bận thì khoiDong ném IOException thay vì treo")
    void congBanNemLoi() throws IOException {
        try (ServerSocket chiem = new ServerSocket(0)) {
            MayChuTcp trungCong = new MayChuTcp(chiem.getLocalPort(), new XuLyLenh(so));
            assertThrows(IOException.class, trungCong::khoiDong);
        }
    }

    @Test
    @DisplayName("dung() đóng cổng, kết nối mới bị từ chối")
    void dungDongCong() throws Exception {
        int cong = moMayChu();
        mayChu.dung();
        Thread.sleep(150);

        assertThrows(IOException.class, () -> new Socket("localhost", cong));
    }

    // ---------- tiện ích ----------

    private int moMayChu() {
        mayChu = new MayChuTcp(0, new XuLyLenh(so));
        Thread luongChay = new Thread(() -> {
            try {
                mayChu.khoiDong();
            } catch (IOException e) {
                // Máy chủ dừng khi dung() đóng ServerSocket; lỗi ở đây không ảnh hưởng test.
            }
        });
        luongChay.setDaemon(true);
        luongChay.start();

        for (int i = 0; i < 200 && mayChu.congDangMo() <= 0; i++) {
            try {
                Thread.sleep(25);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        int cong = mayChu.congDangMo();
        assertTrue(cong > 0, "máy chủ chưa mở được cổng");
        return cong;
    }

    /** Gửi lần lượt các dòng, luôn kết thúc bằng THOAT để đọc tới cuối. */
    private String goi(int cong, String... cacDong) throws IOException {
        try (Socket socket = new Socket("localhost", cong);
             BufferedReader vao = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             BufferedWriter ra = new BufferedWriter(
                     new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))) {
            socket.setSoTimeout(5000);
            for (String dong : cacDong) {
                ra.write(dong);
                ra.write('\n');
            }
            ra.write("THOAT\n");
            ra.flush();

            StringBuilder ketQua = new StringBuilder();
            String dong;
            while ((dong = vao.readLine()) != null) {
                ketQua.append(dong).append('\n');
                if (dong.equals("Tạm biệt")) {
                    break;
                }
            }
            return ketQua.toString();
        }
    }

    private void ghiSongSong(int cong, String lenh, CountDownLatch sanSang, CountDownLatch xong) {
        sanSang.countDown();
        try {
            String phanHoi = goi(cong, lenh);
            assertTrue(phanHoi.contains("Đã ghi khoản #"), phanHoi);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } finally {
            xong.countDown();
        }
    }
}
