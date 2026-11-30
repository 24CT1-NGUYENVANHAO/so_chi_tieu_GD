package ajp201.de04.nghiepvu;

import ajp201.de04.luutru.LuuTruCsv;
import ajp201.de04.model.DanhMuc;
import ajp201.de04.model.KhoanChi;
import ajp201.de04.model.LoaiGiaoDich;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho F06 — gom khoản theo tháng và tổng chi một tháng.
 */
class SoChiTieuThangTest {

    @TempDir
    Path thuMuc;

    private SoChiTieu so;

    @BeforeEach
    void chuanBi() {
        so = new SoChiTieu(new LuuTruCsv(),
                thuMuc.resolve("so.csv").toString(),
                thuMuc.resolve("ngan-sach.csv").toString());
    }

    private void ghi(LoaiGiaoDich loai, double soTien, String ngay) {
        LocalDate luc = LocalDate.parse(ngay);
        so.ghi(loai, DanhMuc.AN_UONG, soTien, luc, "An", null);
    }

    // ---------- theoThang ----------

    @Test
    @DisplayName("Sổ rỗng thì bản đồ tháng rỗng")
    void soRongTraBanDoRong() {
        assertTrue(so.theoThang().isEmpty());
    }

    @Test
    @DisplayName("Gom đúng theo tháng, khoá tăng dần qua nhiều năm")
    void gomTheoThangVaSapXep() {
        ghi(LoaiGiaoDich.CHI, 10_000, "2026-11-15");
        ghi(LoaiGiaoDich.CHI, 20_000, "2025-12-31");
        ghi(LoaiGiaoDich.THU, 30_000, "2026-11-01");
        ghi(LoaiGiaoDich.CHI, 40_000, "2026-01-02");

        TreeMap<YearMonth, List<KhoanChi>> banDo = so.theoThang();

        assertAll(
                () -> assertEquals(
                        List.of(YearMonth.of(2025, 12), YearMonth.of(2026, 1), YearMonth.of(2026, 11)),
                        List.copyOf(banDo.keySet())),
                () -> assertEquals(List.of(10_000.0, 30_000.0),
                        banDo.get(YearMonth.of(2026, 11)).stream().map(KhoanChi::soTien).toList()),
                () -> assertEquals(1, banDo.get(YearMonth.of(2025, 12)).size()));
    }

    @Test
    @DisplayName("Tháng chỉ có ngân sách, không có khoản, vẫn có mặt với danh sách rỗng")
    void thangChiCoNganSachVanXuatHien() throws Exception {
        Path tepNganSach = thuMuc.resolve("ngan-sach.csv");
        Files.writeString(tepNganSach, "thang,hanMuc\n2026-12,1000000\n", StandardCharsets.UTF_8);
        so.nap();

        TreeMap<YearMonth, List<KhoanChi>> banDo = so.theoThang();

        assertAll(
                () -> assertEquals(List.of(YearMonth.of(2026, 12)), List.copyOf(banDo.keySet())),
                () -> assertTrue(banDo.get(YearMonth.of(2026, 12)).isEmpty()));
    }

    @Test
    @DisplayName("Bản đồ trả về là bản sao, sửa nó không đụng tới sổ")
    void banDoTraVeLaBanSao() {
        ghi(LoaiGiaoDich.CHI, 10_000, "2026-11-15");

        TreeMap<YearMonth, List<KhoanChi>> banDo = so.theoThang();
        banDo.clear();

        assertEquals(1, so.theoThang().size());
        assertThrows(UnsupportedOperationException.class,
                () -> so.theoThang().get(YearMonth.of(2026, 11)).add(null));
    }

    // ---------- tongThang ----------

    @Test
    @DisplayName("Chỉ cộng loại CHI, bỏ qua khoản THU")
    void chiCongLoaiChi() {
        ghi(LoaiGiaoDich.CHI, 10_000, "2026-11-15");
        ghi(LoaiGiaoDich.CHI, 25_500.5, "2026-11-20");
        ghi(LoaiGiaoDich.THU, 9_000_000, "2026-11-01");
        ghi(LoaiGiaoDich.CHI, 7_000, "2026-10-31");

        assertEquals(35_500.5, so.tongThang(YearMonth.of(2026, 11)), 0.000_001);
    }

    @Test
    @DisplayName("Tháng không có khoản thì tổng bằng 0, không phải lỗi")
    void thangKhongCoKhoanTongBangKhong() {
        ghi(LoaiGiaoDich.CHI, 10_000, "2026-11-15");

        assertEquals(0.0, so.tongThang(YearMonth.of(2026, 12)));
        assertEquals(0.0, so.tongThang(null));
    }
}
