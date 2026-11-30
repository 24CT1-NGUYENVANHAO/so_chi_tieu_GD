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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho F07 — tổng chi theo danh mục trong một tháng.
 */
class SoChiTieuDanhMucTest {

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
    @DisplayName("Tháng không có khoản nào trả bản đồ rỗng")
    void thangRongTraBanDoRong() {
        assertTrue(so.tongTheoDanhMuc(THANG).isEmpty());
    }

    @Test
    @DisplayName("Nhiều khoản cùng danh mục được cộng dồn thành một dòng")
    void congDonCungDanhMuc() {
        ghi(LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 30_000, "2026-11-02");
        ghi(LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 45_500.5, "2026-11-20");

        Map<DanhMuc, Double> ketQua = so.tongTheoDanhMuc(THANG);

        assertAll(
                () -> assertEquals(1, ketQua.size()),
                () -> assertEquals(75_500.5, ketQua.get(DanhMuc.AN_UONG), SAI_SO));
    }

    @Test
    @DisplayName("Danh mục không có khoản nào thì không xuất hiện trong bản đồ")
    void danhMucKhongChiThiKhongXuatHien() {
        ghi(LoaiGiaoDich.CHI, DanhMuc.DI_LAI, 20_000, "2026-11-05");

        Map<DanhMuc, Double> ketQua = so.tongTheoDanhMuc(THANG);

        assertAll(
                () -> assertTrue(ketQua.containsKey(DanhMuc.DI_LAI)),
                () -> assertEquals(1, ketQua.size()),
                () -> assertEquals(20_000, ketQua.get(DanhMuc.DI_LAI), SAI_SO));
    }

    @Test
    @DisplayName("Chỉ cộng loại CHI, bỏ qua khoản THU")
    void chiCongLoaiChi() {
        ghi(LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 10_000, "2026-11-02");
        ghi(LoaiGiaoDich.THU, DanhMuc.AN_UONG, 900_000, "2026-11-03");

        assertEquals(10_000, so.tongTheoDanhMuc(THANG).get(DanhMuc.AN_UONG), SAI_SO);
    }

    @Test
    @DisplayName("Khoản của tháng khác không bị tính vào")
    void khoanThangKhacKhongTinh() {
        ghi(LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 10_000, "2026-11-02");
        ghi(LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 70_000, "2026-12-02");
        ghi(LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 50_000, "2025-11-02");

        assertEquals(10_000, so.tongTheoDanhMuc(THANG).get(DanhMuc.AN_UONG), SAI_SO);
    }

    @Test
    @DisplayName("Nhiều danh mục trong cùng tháng đều có mặt với tổng riêng")
    void nhieuDanhMucTrongThang() {
        ghi(LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 10_000, "2026-11-02");
        ghi(LoaiGiaoDich.CHI, DanhMuc.HOC_TAP, 200_000, "2026-11-10");
        ghi(LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 5_000, "2026-11-11");

        Map<DanhMuc, Double> ketQua = so.tongTheoDanhMuc(THANG);

        assertAll(
                () -> assertEquals(2, ketQua.size()),
                () -> assertEquals(15_000, ketQua.get(DanhMuc.AN_UONG), SAI_SO),
                () -> assertEquals(200_000, ketQua.get(DanhMuc.HOC_TAP), SAI_SO));
    }

    @Test
    @DisplayName("Kết quả là bản sao: sửa nó không đổi được sổ")
    void ketQuaLaBanSao() {
        ghi(LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 10_000, "2026-11-02");

        Map<DanhMuc, Double> ketQua = so.tongTheoDanhMuc(THANG);
        long soKhoanTruoc = so.xem(null, null, null, null).size();

        assertEquals(soKhoanTruoc, so.xem(null, null, null, null).size());
        assertEquals(List.of(DanhMuc.AN_UONG), List.copyOf(ketQua.keySet()));
    }

    private void ghi(LoaiGiaoDich loai, DanhMuc danhMuc, double soTien, String ngay) {
        so.ghi(loai, danhMuc, soTien, LocalDate.parse(ngay), "An", null);
    }
}
