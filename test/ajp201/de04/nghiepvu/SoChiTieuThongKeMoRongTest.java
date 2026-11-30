package ajp201.de04.nghiepvu;

import ajp201.de04.luutru.LuuTruCsv;
import ajp201.de04.model.DanhMuc;
import ajp201.de04.model.LoaiGiaoDich;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho F13 — thống kê mở rộng: ba tháng chi nhiều nhất và danh mục tăng nhanh nhất.
 */
class SoChiTieuThongKeMoRongTest {

    @TempDir
    Path thuMuc;

    private SoChiTieu so;

    @BeforeEach
    void chuanBi() {
        so = new SoChiTieu(new LuuTruCsv(), thuMuc.resolve("so.csv").toString(),
                thuMuc.resolve("ngan-sach.csv").toString());
    }

    // ---------- baThangChiNhieuNhat ----------

    @Test
    @DisplayName("Sổ rỗng trả danh sách rỗng")
    void baThangKhiSoRong() {
        assertTrue(so.baThangChiNhieuNhat().isEmpty());
    }

    @Test
    @DisplayName("Chỉ có một tháng chi thì trả đúng tháng đó")
    void baThangChiMotThang() {
        ghiChi(DanhMuc.AN_UONG, 100_000, "2026-11-05", "An");

        assertEquals(List.of(YearMonth.of(2026, 11)), so.baThangChiNhieuNhat());
    }

    @Test
    @DisplayName("Có hai tháng thì trả hai tháng, tháng chi nhiều hơn đứng trước")
    void baThangHaiThang() {
        ghiChi(DanhMuc.AN_UONG, 300_000, "2026-10-05", "An");
        ghiChi(DanhMuc.AN_UONG, 100_000, "2026-11-05", "An");

        assertEquals(List.of(YearMonth.of(2026, 10), YearMonth.of(2026, 11)), so.baThangChiNhieuNhat());
    }

    @Test
    @DisplayName("Có bốn tháng thì chỉ lấy ba tháng chi nhiều nhất, đúng thứ tự")
    void baThangChiLayBaThang() {
        ghiChi(DanhMuc.AN_UONG, 400_000, "2026-08-05", "An");
        ghiChi(DanhMuc.AN_UONG, 100_000, "2026-09-05", "An");
        ghiChi(DanhMuc.AN_UONG, 300_000, "2026-10-05", "An");
        ghiChi(DanhMuc.AN_UONG, 200_000, "2026-11-05", "An");

        assertEquals(List.of(YearMonth.of(2026, 8), YearMonth.of(2026, 10), YearMonth.of(2026, 11)),
                so.baThangChiNhieuNhat());
    }

    @Test
    @DisplayName("Tháng chỉ có khoản THU không được tính là tháng chi")
    void baThangBoQuaThangChiCoThu() {
        ghiChi(DanhMuc.AN_UONG, 500_000, "2026-10-05", "An");
        so.ghi(LoaiGiaoDich.THU, DanhMuc.KHAC, 9_000_000, LocalDate.parse("2026-11-05"), "An", null);

        assertEquals(List.of(YearMonth.of(2026, 10)), so.baThangChiNhieuNhat());
    }

    @Test
    @DisplayName("Hai tháng chi bằng nhau thì tháng mới hơn đứng trước")
    void baThangHoaThiMoiHonTruoc() {
        ghiChi(DanhMuc.AN_UONG, 250_000, "2026-10-05", "An");
        ghiChi(DanhMuc.AN_UONG, 250_000, "2026-11-05", "An");

        assertEquals(List.of(YearMonth.of(2026, 11), YearMonth.of(2026, 10)), so.baThangChiNhieuNhat());
    }

    // ---------- danhMucTangNhanhNhat ----------

    @Test
    @DisplayName("Sổ rỗng trả Optional rỗng")
    void tangNhanhKhiSoRong() {
        assertEquals(Optional.empty(), so.danhMucTangNhanhNhat());
    }

    @Test
    @DisplayName("Chỉ có khoản THU thì không có danh mục chi nào để so")
    void tangNhanhKhiChiCoThu() {
        so.ghi(LoaiGiaoDich.THU, DanhMuc.KHAC, 1_000_000, LocalDate.parse("2026-11-05"), "An", null);

        assertEquals(Optional.empty(), so.danhMucTangNhanhNhat());
    }

    @Test
    @DisplayName("Danh mục tăng nhiều tiền nhất so với tháng liền trước được chọn")
    void tangNhanhChonMucTangNhieuNhat() {
        ghiChi(DanhMuc.AN_UONG, 100_000, "2026-10-05", "An");
        ghiChi(DanhMuc.DI_LAI, 100_000, "2026-10-06", "An");
        ghiChi(DanhMuc.AN_UONG, 300_000, "2026-11-05", "An");
        ghiChi(DanhMuc.DI_LAI, 150_000, "2026-11-06", "An");

        assertEquals(Optional.of(DanhMuc.AN_UONG), so.danhMucTangNhanhNhat());
    }

    @Test
    @DisplayName("Tháng trước không có dữ liệu được coi là 0 nên danh mục lớn nhất tháng này thắng")
    void tangNhanhThangTruocKhongCoDuLieu() {
        ghiChi(DanhMuc.Y_TE, 900_000, "2026-11-05", "An");
        ghiChi(DanhMuc.AN_UONG, 200_000, "2026-11-06", "An");

        assertEquals(Optional.of(DanhMuc.Y_TE), so.danhMucTangNhanhNhat());
    }

    @Test
    @DisplayName("Tất cả danh mục đều giảm thì trả Optional rỗng")
    void tangNhanhKhiTatCaDeuGiam() {
        ghiChi(DanhMuc.AN_UONG, 500_000, "2026-10-05", "An");
        ghiChi(DanhMuc.AN_UONG, 100_000, "2026-11-05", "An");

        assertEquals(Optional.empty(), so.danhMucTangNhanhNhat());
    }

    @Test
    @DisplayName("Hai danh mục tăng bằng nhau thì lấy danh mục đứng trước trong enum")
    void tangNhanhHoaLayThuTuEnum() {
        ghiChi(DanhMuc.AN_UONG, 100_000, "2026-10-05", "An");
        ghiChi(DanhMuc.HOC_TAP, 100_000, "2026-10-06", "An");
        ghiChi(DanhMuc.AN_UONG, 200_000, "2026-11-05", "An");
        ghiChi(DanhMuc.HOC_TAP, 200_000, "2026-11-06", "An");

        assertEquals(Optional.of(DanhMuc.AN_UONG), so.danhMucTangNhanhNhat());
    }

    @Test
    @DisplayName("Danh mục chỉ có ở tháng trước, tháng này bằng 0, không được chọn")
    void tangNhanhBoQuaMucChiConOCu() {
        ghiChi(DanhMuc.GIAI_TRI, 800_000, "2026-10-05", "An");
        ghiChi(DanhMuc.AN_UONG, 200_000, "2026-11-05", "An");

        assertEquals(Optional.of(DanhMuc.AN_UONG), so.danhMucTangNhanhNhat());
    }

    // ---------- tiện ích ----------

    private void ghiChi(DanhMuc danhMuc, double soTien, String ngay, String nguoiGhi) {
        so.ghi(LoaiGiaoDich.CHI, danhMuc, soTien, LocalDate.parse(ngay), nguoiGhi, null);
    }
}
