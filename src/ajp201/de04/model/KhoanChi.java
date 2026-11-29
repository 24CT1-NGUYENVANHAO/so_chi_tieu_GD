package ajp201.de04.model;

import java.time.LocalDate;

/**
 * Một khoản thu/chi trong sổ dùng chung của gia đình (kỹ thuật record bắt buộc của đề 04).
 * Bất biến: sửa khoản là tạo bản ghi mới với cùng id, không sửa tại chỗ.
 * Phục vụ F01 (ghi), F02 (sửa), F04 (xem).
 */
public record KhoanChi(
        int id,
        LoaiGiaoDich loai,
        DanhMuc danhMuc,
        double soTien,
        LocalDate ngay,
        String nguoiGhi,
        String ghiChu) {
}
