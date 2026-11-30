package ajp201.de04.luutru;

import ajp201.de04.model.KhoanChi;
import ajp201.de04.model.DanhMuc;
import ajp201.de04.model.LoaiGiaoDich;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho F05 — lưu/đọc sổ chi tiêu và ngân sách bằng CSV.
 * Mọi tệp đều nằm trong thư mục tạm của JUnit nên không đụng dữ liệu thật.
 */
class LuuTruCsvTest {

    private static final LocalDate NGAY = LocalDate.of(2026, 11, 15);

    @TempDir
    Path thuMuc;

    private LuuTruCsv luuTru;
    private Path tepSo;

    @BeforeEach
    void chuanBi() {
        luuTru = new LuuTruCsv();
        tepSo = thuMuc.resolve("so.csv");
    }

    // ---------- đọc/ghi sổ ----------

    @Test
    @DisplayName("Tệp chưa tồn tại thì đọc ra sổ rỗng, không tạo tệp")
    void docTepChuaCoTraRong() throws Exception {
        List<KhoanChi> ketQua = luuTru.docSoChiTieu(tepSo.toString());

        assertAll(
                () -> assertTrue(ketQua.isEmpty()),
                () -> assertTrue(Files.notExists(tepSo), "đọc không được tạo tệp"));
    }

    @Test
    @DisplayName("Ghi rồi đọc lại đúng từng trường, kể cả tiếng Việt có dấu")
    void ghiRoiDocLaiDungTungTruong() throws Exception {
        KhoanChi anUong = new KhoanChi(
                1, LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 125_500.5, NGAY, "Nguyễn Văn Hào", "đi chợ sáng");
        KhoanChi luong = new KhoanChi(
                2, LoaiGiaoDich.THU, DanhMuc.KHAC, 9_000_000, NGAY.minusDays(3), "Mẹ", "");

        luuTru.ghiSoChiTieu(tepSo.toString(), List.of(anUong, luong));

        assertEquals(List.of(anUong, luong), luuTru.docSoChiTieu(tepSo.toString()));
    }

    @Test
    @DisplayName("Ghi chú có dấu phẩy, ngoặc kép và xuống dòng vẫn đọc lại nguyên vẹn")
    void ghiChuDacBietVanDocLaiNguyenVen() throws Exception {
        String ghiChu = "mua \"táo\", lê\nvà cam";
        KhoanChi khoan = new KhoanChi(
                7, LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 50_000, NGAY, "Bình", ghiChu);

        luuTru.ghiSoChiTieu(tepSo.toString(), List.of(khoan));

        assertEquals(ghiChu, luuTru.docSoChiTieu(tepSo.toString()).get(0).ghiChu());
    }

    @Test
    @DisplayName("Ghi lần hai ghi đè sạch, không sót khoản của lần trước")
    void ghiLanHaiGhiDeSach() throws Exception {
        luuTru.ghiSoChiTieu(tepSo.toString(), List.of(
                new KhoanChi(1, LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 10_000, NGAY, "An", ""),
                new KhoanChi(2, LoaiGiaoDich.CHI, DanhMuc.DI_LAI, 20_000, NGAY, "An", "")));

        KhoanChi moi = new KhoanChi(9, LoaiGiaoDich.THU, DanhMuc.KHAC, 30_000, NGAY, "Chi", "");
        luuTru.ghiSoChiTieu(tepSo.toString(), List.of(moi));

        assertEquals(List.of(moi), luuTru.docSoChiTieu(tepSo.toString()));
    }

    @Test
    @DisplayName("Ghi sổ rỗng thì đọc lại ra sổ rỗng")
    void ghiSoRong() throws Exception {
        luuTru.ghiSoChiTieu(tepSo.toString(), List.of());

        assertTrue(luuTru.docSoChiTieu(tepSo.toString()).isEmpty());
    }

    @Test
    @DisplayName("Tự tạo thư mục cha khi chưa có")
    void tuTaoThuMucCha() throws Exception {
        Path sau = thuMuc.resolve("du/lieu/sau/so.csv");

        luuTru.ghiSoChiTieu(sau.toString(), List.of(
                new KhoanChi(1, LoaiGiaoDich.CHI, DanhMuc.KHAC, 1_000, NGAY, "An", "")));

        assertTrue(Files.exists(sau));
    }

    @Test
    @DisplayName("Ghi xong không để lại tệp tạm trong thư mục")
    void khongConTepTam() throws Exception {
        luuTru.ghiSoChiTieu(tepSo.toString(), List.of(
                new KhoanChi(1, LoaiGiaoDich.CHI, DanhMuc.KHAC, 1_000, NGAY, "An", "")));

        try (Stream<Path> ds = Files.list(thuMuc)) {
            assertEquals(List.of(tepSo.getFileName()), ds.map(Path::getFileName).toList());
        }
    }

    @Test
    @DisplayName("Thư mục cha là một tệp thì ghi thất bại bằng LoiLuuTru")
    void thuMucChaLaTepThiNemLoi() throws Exception {
        Path tepChan = thuMuc.resolve("chan.txt");
        Files.writeString(tepChan, "x");

        assertThrows(LoiLuuTru.class, () -> luuTru.ghiSoChiTieu(
                tepChan.resolve("so.csv").toString(),
                List.of(new KhoanChi(1, LoaiGiaoDich.CHI, DanhMuc.KHAC, 1_000, NGAY, "An", ""))));
    }

    // ---------- tệp hỏng ----------

    @Test
    @DisplayName("Dòng thiếu cột bị từ chối kèm số dòng")
    void dongThieuCotBiTuChoi() throws Exception {
        ghiVanBanTho("id,loai,danhMuc,soTien,ngay,nguoiGhi,ghiChu\n1,CHI,AN_UONG,1000\n");

        LoiLuuTru loi = assertThrows(LoiLuuTru.class, () -> luuTru.docSoChiTieu(tepSo.toString()));
        assertTrue(loi.getMessage().contains("2"), "thông điệp phải nêu số dòng: " + loi.getMessage());
    }

    @Test
    @DisplayName("Số tiền không phải số bị từ chối")
    void soTienSaiBiTuChoi() throws Exception {
        ghiVanBanTho("id,loai,danhMuc,soTien,ngay,nguoiGhi,ghiChu\n1,CHI,AN_UONG,abc,2026-11-15,An,\n");

        assertThrows(LoiLuuTru.class, () -> luuTru.docSoChiTieu(tepSo.toString()));
    }

    @Test
    @DisplayName("Ngày sai định dạng bị từ chối")
    void ngaySaiBiTuChoi() throws Exception {
        ghiVanBanTho("id,loai,danhMuc,soTien,ngay,nguoiGhi,ghiChu\n1,CHI,AN_UONG,1000,15/11/2026,An,\n");

        assertThrows(LoiLuuTru.class, () -> luuTru.docSoChiTieu(tepSo.toString()));
    }

    @Test
    @DisplayName("Tên loại giao dịch không có trong enum bị từ chối")
    void loaiSaiBiTuChoi() throws Exception {
        ghiVanBanTho(taoDong("XYZ", "AN_UONG"));

        assertThrows(LoiLuuTru.class, () -> luuTru.docSoChiTieu(tepSo.toString()));
    }

    @Test
    @DisplayName("Tên danh mục không có trong enum bị từ chối")
    void danhMucSaiBiTuChoi() throws Exception {
        ghiVanBanTho(taoDong("CHI", "XYZ"));

        assertThrows(LoiLuuTru.class, () -> luuTru.docSoChiTieu(tepSo.toString()));
    }

    @Test
    @DisplayName("Id trùng bị từ chối thay vì âm thầm ghi đè")
    void idTrungBiTuChoi() throws Exception {
        ghiVanBanTho("id,loai,danhMuc,soTien,ngay,nguoiGhi,ghiChu\n"
                + "1,CHI,AN_UONG,1000,2026-11-15,An,\n"
                + "1,CHI,KHAC,2000,2026-11-15,Bình,\n");

        assertThrows(LoiLuuTru.class, () -> luuTru.docSoChiTieu(tepSo.toString()));
    }

    // ---------- định dạng tệp thực tế ----------

    @Test
    @DisplayName("Tệp có BOM UTF-8 vẫn đọc được")
    void tepCoBomVanDocDuoc() throws Exception {
        ghiVanBanTho("\uFEFFid,loai,danhMuc,soTien,ngay,nguoiGhi,ghiChu\n"
                + "1,CHI,AN_UONG,1000,2026-11-15,An,\n");

        List<KhoanChi> ketQua = luuTru.docSoChiTieu(tepSo.toString());

        assertEquals(1, ketQua.size());
        assertEquals(1, ketQua.get(0).id());
    }

    @Test
    @DisplayName("Tệp dùng CRLF vẫn đọc được")
    void tepCrlfVanDocDuoc() throws Exception {
        ghiVanBanTho("id,loai,danhMuc,soTien,ngay,nguoiGhi,ghiChu\r\n"
                + "1,CHI,AN_UONG,1000,2026-11-15,An,\r\n");

        assertEquals(1, luuTru.docSoChiTieu(tepSo.toString()).size());
    }

    @Test
    @DisplayName("Dòng trống ở cuối tệp được bỏ qua")
    void dongTrongCuoiTepDuocBoQua() throws Exception {
        ghiVanBanTho("id,loai,danhMuc,soTien,ngay,nguoiGhi,ghiChu\n"
                + "1,CHI,AN_UONG,1000,2026-11-15,An,\n\n\n");

        assertEquals(1, luuTru.docSoChiTieu(tepSo.toString()).size());
    }

    // ---------- ngân sách ----------

    @Test
    @DisplayName("Tệp ngân sách chưa có thì đọc ra bảng rỗng")
    void docNganSachTepChuaCoTraRong() throws Exception {
        Path tep = thuMuc.resolve("ngan-sach.csv");

        assertTrue(luuTru.docNganSach(tep.toString()).isEmpty());
        assertTrue(Files.notExists(tep));
    }

    @Test
    @DisplayName("Ghi rồi đọc lại ngân sách đúng từng tháng")
    void ghiRoiDocNganSach() throws Exception {
        Path tep = thuMuc.resolve("ngan-sach.csv");
        Map<YearMonth, Double> bang = Map.of(
                YearMonth.of(2026, 11), 5_000_000.0,
                YearMonth.of(2026, 12), 6_500_000.0);

        luuTru.ghiNganSach(tep.toString(), bang);

        assertEquals(bang, luuTru.docNganSach(tep.toString()));
    }

    @Test
    @DisplayName("Ngân sách có tháng sai, tháng trùng hoặc hạn mức âm bị từ chối")
    void nganSachHongBiTuChoi() throws Exception {
        Path tep = thuMuc.resolve("ngan-sach.csv");

        ghiVanBanTho(tep, "thang,hanMuc\n2026-13,1000\n");
        assertThrows(LoiLuuTru.class, () -> luuTru.docNganSach(tep.toString()));

        ghiVanBanTho(tep, "thang,hanMuc\n2026-11,1000\n2026-11,2000\n");
        assertThrows(LoiLuuTru.class, () -> luuTru.docNganSach(tep.toString()));

        ghiVanBanTho(tep, "thang,hanMuc\n2026-11,-500\n");
        assertThrows(LoiLuuTru.class, () -> luuTru.docNganSach(tep.toString()));
    }

    // ---------- tiện ích ----------

    private void ghiVanBanTho(String noiDung) throws IOException {
        ghiVanBanTho(tepSo, noiDung);
    }

    private static String taoDong(String loai, String danhMuc) {
        return "id,loai,danhMuc,soTien,ngay,nguoiGhi,ghiChu\n"
                + "1," + loai + "," + danhMuc + ",1000,2026-11-15,An,\n";
    }

    private static void ghiVanBanTho(Path tep, String noiDung) throws IOException {
        Files.writeString(tep, noiDung, StandardCharsets.UTF_8);
    }
}
