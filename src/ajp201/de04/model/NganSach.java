package ajp201.de04.model;

import java.time.YearMonth;

/**
 * Hạn mức chi tiêu đặt cho một tháng.
 * Phục vụ F09 (đặt ngân sách tháng và cảnh báo khi chi vượt).
 */
public record NganSach(YearMonth thang, double hanMuc) {
}
