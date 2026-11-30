package ajp201.de04.nghiepvu;

import ajp201.de04.model.KetQua;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Luồng nền chạy cuối mỗi ngày: tự dựng báo cáo tháng và ghi ra tệp, không làm sập máy chủ.
 * Dùng ScheduledExecutorService (kỹ thuật bắt buộc của đề 04) và đóng được bằng try-with-resources.
 * Phục vụ F12.
 */
public class DichVuNen implements AutoCloseable {

    /** Giờ hẹn mỗi ngày: 23:55, trước khi sang ngày mới. */
    private static final LocalTime GIO_BAO_CAO = LocalTime.of(23, 55);

    private final ScheduledExecutorService boHen;
    private final BaoCao baoCao;
    private final String thuMucBaoCao;

    public DichVuNen(BaoCao baoCao, String thuMucBaoCao) {
        this.baoCao = baoCao;
        this.thuMucBaoCao = thuMucBaoCao;
        this.boHen = Executors.newSingleThreadScheduledExecutor();
    }

    /** Hẹn giờ chạy 23:55 mỗi ngày. */
    public void batDau() {
        boHen.scheduleAtFixedRate(this::chayAnToan,
                soGiayToiGioHen(), TimeUnit.DAYS.toSeconds(1), TimeUnit.SECONDS);
    }

    /** Chạy đúng một lần ngay bây giờ, dùng cho kiểm thử và cho lệnh chạy tay. */
    public void chayMotLan() {
        chayAnToan();
    }

    /**
     * Thân của một lượt chạy: dựng báo cáo tháng hiện tại và ghi vào thư mục báo cáo.
     * Mọi lỗi đều bị nuốt và báo ra stderr để luồng hẹn giờ không chết.
     */
    private void chayAnToan() {
        try {
            YearMonth thang = YearMonth.now();
            Path thuMuc = Path.of(thuMucBaoCao);
            Files.createDirectories(thuMuc);
            Path tep = thuMuc.resolve("bao-cao-" + thang + ".txt");
            KetQua<String> ketQua = baoCao.xuatRaTep(thang, tep.toString());
            if (ketQua instanceof KetQua.Loi<String> loi) {
                System.err.println("[DichVuNen] không xuất được báo cáo: " + loi.thongDiep());
            }
        } catch (Exception e) {
            System.err.println("[DichVuNen] lỗi khi chạy báo cáo cuối ngày: " + e.getMessage());
        }
    }

    /** Số giây còn lại tới 23:55 gần nhất (hôm nay hoặc ngày mai), luôn dương. */
    private static long soGiayToiGioHen() {
        LocalDateTime bayGio = LocalDateTime.now();
        LocalDateTime gioHen = bayGio.toLocalDate().atTime(GIO_BAO_CAO);
        if (!gioHen.isAfter(bayGio)) {
            gioHen = gioHen.plusDays(1);
        }
        return Math.max(1L, Duration.between(bayGio, gioHen).getSeconds());
    }

    /** Dừng bộ hẹn giờ khi máy chủ tắt. */
    @Override
    public void close() {
        boHen.shutdownNow();
    }
}
