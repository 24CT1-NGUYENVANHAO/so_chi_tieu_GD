package ajp201.de04.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test mẫu cho Bước 4: chứng minh JUnit chạy được và ba kiểu nền của mô hình đúng như thiết kế.
 * Phục vụ F01 (khoản chi), và quy ước kiểu kết quả dùng chung.
 */
class KhoanChiTest {

    @Test
    @DisplayName("KhoanChi giữ nguyên giá trị đã truyền vào")
    void khoanChiGiuNguyenGiaTri() {
        KhoanChi khoan = new KhoanChi(
                7, LoaiGiaoDich.CHI, DanhMuc.AN_UONG,
                120_000, LocalDate.of(2026, 11, 28), "Hào", "đi chợ");

        assertAll(
                () -> assertEquals(7, khoan.id()),
                () -> assertEquals(LoaiGiaoDich.CHI, khoan.loai()),
                () -> assertEquals(DanhMuc.AN_UONG, khoan.danhMuc()),
                () -> assertEquals(120_000, khoan.soTien()),
                () -> assertEquals(LocalDate.of(2026, 11, 28), khoan.ngay()),
                () -> assertEquals("Hào", khoan.nguoiGhi()),
                () -> assertEquals("đi chợ", khoan.ghiChu()));
    }

    @Test
    @DisplayName("Mỗi danh mục có nhãn tiếng Việt khác rỗng")
    void moiDanhMucCoNhan() {
        for (DanhMuc danhMuc : DanhMuc.values()) {
            assertTrue(danhMuc.nhan() != null && !danhMuc.nhan().isBlank(),
                    "danh mục thiếu nhãn: " + danhMuc);
        }
        assertEquals("Ăn uống", DanhMuc.AN_UONG.nhan());
    }

    @Test
    @DisplayName("KetQua phân nhánh được bằng switch và giữ đúng thông điệp")
    void ketQuaPhanNhanhDuoc() {
        KetQua<Integer> thanhCong = new KetQua.Ok<>(42);
        KetQua<Integer> thatBai = new KetQua.Loi<>("số tiền phải lớn hơn 0");

        String moTaThanhCong = switch (thanhCong) {
            case KetQua.Ok<Integer> ok -> "ok:" + ok.giaTri();
            case KetQua.Loi<Integer> loi -> "loi:" + loi.thongDiep();
        };
        String moTaThatBai = switch (thatBai) {
            case KetQua.Ok<Integer> ok -> "ok:" + ok.giaTri();
            case KetQua.Loi<Integer> loi -> "loi:" + loi.thongDiep();
        };

        assertAll(
                () -> assertEquals("ok:42", moTaThanhCong),
                () -> assertEquals("loi:số tiền phải lớn hơn 0", moTaThatBai),
                () -> assertInstanceOf(KetQua.Ok.class, thanhCong),
                () -> assertInstanceOf(KetQua.Loi.class, thatBai));
    }
}
