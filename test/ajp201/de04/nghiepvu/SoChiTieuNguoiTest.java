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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho F08 — tổng chi theo người ghi trong một tháng.
 */
class SoChiTieuNguoiTest {

    private static final YearMonth THANG = YearMonth.of(2026, 11);
    private static final double SAI_SO = 1e-6;

    @TempDir
    Path thuMuc;

    private SoChiTieu so;

    @BeforeEach
    void chuanBi() {
        so = new SoChiTieu(new LuuTruCsv(),
                thuMuc.resolve("so.csv").toString(),
                thuMuc.resolve("ngan-sach.csv").toString());
    }

    @Test
    @DisplayName("Sổ rỗng hoặc tháng không có khoản thì trả bản đồ rỗng")
    void thangRongTraBanDoRong() {
        assertAll(
                () -> assertTrue(so.tongTheoNguoi(THANG).isEmpty()),
                () -> assertTrue(so.tongTheoNguoi(null).isEmpty()),
                () -> assertTrue(so.tongTheoNguoi(YearMonth.of(2020, 1)).isEmpty()));
    }

    @Test
    @DisplayName("Cộng dồn theo từng người ghi")
    void congDonTheoNguoi() {
        ghi(LoaiGiaoDich.CHI, 30_000, "2026-11-02", "An");
        ghi(LoaiGiaoDich.CHI, 45_500.5, "2026-11-20", "An");
        ghi(LoaiGiaoDich.CHI, 20_000, "2026-11-21", "Bình");

        Map<String, Double> tong = so.tongTheoNguoi(THANG);

        assertAll(
                () -> assertEquals(2, tong.size()),
                () -> assertEquals(75_500.5, tong.get("An"), SAI_SO),
                () -> assertEquals(20_000.0, tong.get("Bình"), SAI_SO));
    }

    @Test
    @DisplayName("Tên có khoảng trắng thừa được chuẩn hoá về cùng một người")
    void tenCoKhoangTrangThuaDuocChuanHoa() {
        ghi(LoaiGiaoDich.CHI, 10_000, "2026-11-02", "An");
        ghi(LoaiGiaoDich.CHI, 5_000, "2026-11-03", "  An  ");

        Map<String, Double> tong = so.tongTheoNguoi(THANG);

        assertAll(
                () -> assertEquals(1, tong.size()),
                () -> assertEquals(15_000.0, tong.get("An"), SAI_SO));
    }

    @Test
    @DisplayName("Tên khác hoa/thường là hai người khác nhau")
    void phanBietHoaThuong() {
        ghi(LoaiGiaoDich.CHI, 10_000, "2026-11-02", "An");
        ghi(LoaiGiaoDich.CHI, 20_000, "2026-11-03", "an");

        Map<String, Double> tong = so.tongTheoNguoi(THANG);

        assertAll(
                () -> assertEquals(2, tong.size()),
                () -> assertEquals(10_000.0, tong.get("An"), SAI_SO),
                () -> assertEquals(20_000.0, tong.get("an"), SAI_SO));
    }

    @Test
    @DisplayName("Chỉ cộng khoản loại CHI")
    void chiCongLoaiChi() {
        ghi(LoaiGiaoDich.CHI, 10_000, "2026-11-02", "An");
        ghi(LoaiGiaoDich.THU, 900_000, "2026-11-03", "An");

        assertEquals(10_000.0, so.tongTheoNguoi(THANG).get("An"), SAI_SO);
    }

    @Test
    @DisplayName("Khoản của tháng khác không bị tính vào")
    void khoanThangKhacKhongTinh() {
        ghi(LoaiGiaoDich.CHI, 10_000, "2026-11-02", "An");
        ghi(LoaiGiaoDich.CHI, 20_000, "2026-10-31", "An");
        ghi(LoaiGiaoDich.CHI, 30_000, "2025-11-30", "An");

        assertEquals(10_000.0, so.tongTheoNguoi(THANG).get("An"), SAI_SO);
    }

    @Test
    @DisplayName("Bản đồ trả về là bản sao, sửa nó không đụng tới sổ")
    void ketQuaLaBanSao() {
        ghi(LoaiGiaoDich.CHI, 10_000, "2026-11-02", "An");

        Map<String, Double> tong = so.tongTheoNguoi(THANG);
        assertThrows(UnsupportedOperationException.class, () -> tong.put("Lạ", 1.0));
        assertEquals(10_000.0, so.tongTheoNguoi(THANG).get("An"), SAI_SO);
    }

    private void ghi(LoaiGiaoDich loai, double soTien, String ngay, String nguoiGhi) {
        so.ghi(loai, DanhMuc.AN_UONG, soTien, LocalDate.parse(ngay), nguoiGhi, null);
    }
}
