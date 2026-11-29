package ajp201.de04.nghiepvu;

import java.time.YearMonth;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

/**
 * Luồng nền chạy cuối mỗi ngày: tự dựng báo cáo tháng và ghi ra tệp, không làm sập máy chủ.
 * Dùng ScheduledExecutorService (kỹ thuật bắt buộc của đề 04) và đóng được bằng try-with-resources.
 * Phục vụ F12.
 */
public class DichVuNen implements AutoCloseable {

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
        throw new UnsupportedOperationException("F12: chưa cài đặt");
    }

    /** Chạy đúng một lần ngay bây giờ, dùng cho kiểm thử và cho lệnh chạy tay. */
    public void chayMotLan() {
        throw new UnsupportedOperationException("F12: chưa cài đặt");
    }

    /** Dừng bộ hẹn giờ khi máy chủ tắt. */
    @Override
    public void close() {
        throw new UnsupportedOperationException("F12: chưa cài đặt");
    }
}
