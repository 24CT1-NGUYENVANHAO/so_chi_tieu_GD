package ajp201.de04.nghiepvu;

import ajp201.de04.luutru.LuuTruCsv;
import ajp201.de04.model.DanhMuc;
import ajp201.de04.model.KetQua;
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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho F10 — báo cáo tháng dạng văn bản và ghi ra tệp.
 */
class SoChiTieuBaoCaoTest {

    private static final YearMonth THANG = YearMonth.of(2026, 11);

    @TempDir
    Path thuMuc;

    private SoChiTieu so;

    @BeforeEach
    void chuanBi() {
        so = taoSo();
    }

    // ---------- taoBaoCao ----------

    @Test
    @DisplayName("Tháng rỗng vẫn có báo cáo: tổng 0, chưa đặt ngân sách, ghi rõ chưa có khoản")
    void baoCaoThangRong() {
        String baoCao = chuoi(so.taoBaoCao(YearMonth.of(2026, 12)));

        assertAll(
                () -> assertTrue(baoCao.contains("BÁO CÁO CHI TIÊU THÁNG 12/2026"), baoCao),
                () -> assertTrue(baoCao.contains("Tổng chi: 0 đồng"), baoCao),
                () -> assertTrue(baoCao.contains("Ngân sách: chưa đặt"), baoCao),
                () -> assertTrue(baoCao.contains("Trạng thái: chưa đặt ngân sách"), baoCao),
                () -> assertTrue(baoCao.contains("Chưa có khoản chi nào"), baoCao),
                () -> assertFalse(baoCao.contains("null"), baoCao));
    }

    @Test
    @DisplayName("Báo cáo có đủ tổng chi, nhãn danh mục tiếng Việt và tên người ghi")
    void baoCaoDuNoiDung() {
        ghiChi(DanhMuc.AN_UONG, 1_000_000, "2026-11-02", "An");
        ghiChi(DanhMuc.DI_LAI, 2_250_000, "2026-11-03", "Bình");

        String baoCao = chuoi(so.taoBaoCao(THANG));

        assertAll(
                () -> assertTrue(baoCao.contains("BÁO CÁO CHI TIÊU THÁNG 11/2026"), baoCao),
                () -> assertTrue(baoCao.contains("Tổng chi: 3.250.000 đồng"), baoCao),
                () -> assertTrue(baoCao.contains("- Ăn uống: 1.000.000 đồng"), baoCao),
                () -> assertTrue(baoCao.contains("- Đi lại: 2.250.000 đồng"), baoCao),
                () -> assertTrue(baoCao.contains("- An: 1.000.000 đồng"), baoCao),
                () -> assertTrue(baoCao.contains("- Bình: 2.250.000 đồng"), baoCao));
    }

    @Test
    @DisplayName("Danh mục và người ghi được xếp theo số tiền giảm dần")
    void sapXepTheoSoTienGiamDan() {
        ghiChi(DanhMuc.AN_UONG, 100_000, "2026-11-02", "An");
        ghiChi(DanhMuc.HOC_TAP, 900_000, "2026-11-03", "Bình");
        ghiChi(DanhMuc.Y_TE, 500_000, "2026-11-04", "Chi");

        String baoCao = chuoi(so.taoBaoCao(THANG));

        assertAll(
                () -> assertTrue(baoCao.indexOf("- Học tập") < baoCao.indexOf("- Y tế"), baoCao),
                () -> assertTrue(baoCao.indexOf("- Y tế") < baoCao.indexOf("- Ăn uống"), baoCao),
                () -> assertTrue(baoCao.indexOf("- Bình") < baoCao.indexOf("- Chi"), baoCao),
                () -> assertTrue(baoCao.indexOf("- Chi") < baoCao.indexOf("- An"), baoCao));
    }

    @Test
    @DisplayName("Ngân sách còn dư thì báo số còn lại")
    void baoCaoNganSachConDu() {
        so.datNganSach(THANG, 5_000_000);
        ghiChi(DanhMuc.AN_UONG, 3_250_000, "2026-11-02", "An");

        String baoCao = chuoi(so.taoBaoCao(THANG));

        assertAll(
                () -> assertTrue(baoCao.contains("Ngân sách: 5.000.000 đồng"), baoCao),
                () -> assertTrue(baoCao.contains("Trạng thái: còn 1.750.000 đồng"), baoCao));
    }

    @Test
    @DisplayName("Chi vượt ngân sách thì báo số vượt")
    void baoCaoVuotNganSach() {
        so.datNganSach(THANG, 5_000_000);
        ghiChi(DanhMuc.AN_UONG, 5_500_000, "2026-11-02", "An");

        String baoCao = chuoi(so.taoBaoCao(THANG));

        assertTrue(baoCao.contains("Trạng thái: vượt 500.000 đồng"), baoCao);
    }

    @Test
    @DisplayName("Chi đúng bằng ngân sách thì báo vừa đủ")
    void baoCaoChiDungBangNganSach() {
        so.datNganSach(THANG, 2_000_000);
        ghiChi(DanhMuc.AN_UONG, 2_000_000, "2026-11-02", "An");

        assertTrue(chuoi(so.taoBaoCao(THANG)).contains("Trạng thái: vừa đủ ngân sách"));
    }

    @Test
    @DisplayName("Khoản THU không được tính vào tổng chi lẫn bảng theo người")
    void chiTinhKhoanChi() {
        ghiChi(DanhMuc.AN_UONG, 200_000, "2026-11-02", "An");
        so.ghi(LoaiGiaoDich.THU, DanhMuc.KHAC, 9_000_000, LocalDate.parse("2026-11-03"), "An", null);

        String baoCao = chuoi(so.taoBaoCao(THANG));

        assertAll(
                () -> assertTrue(baoCao.contains("Tổng chi: 200.000 đồng"), baoCao),
                () -> assertTrue(baoCao.contains("- An: 200.000 đồng"), baoCao),
                () -> assertFalse(baoCao.contains("9.200.000"), baoCao));
    }

    @Test
    @DisplayName("Khoản của tháng khác không lọt vào báo cáo")
    void khongLanThangKhac() {
        ghiChi(DanhMuc.AN_UONG, 200_000, "2026-11-02", "An");
        ghiChi(DanhMuc.AN_UONG, 700_000, "2026-12-02", "An");

        assertTrue(chuoi(so.taoBaoCao(THANG)).contains("Tổng chi: 200.000 đồng"));
    }

    @Test
    @DisplayName("Tháng null trả Loi thay vì ném ngoại lệ")
    void thangNullTraLoi() {
        assertInstanceOf(KetQua.Loi.class, so.taoBaoCao(null));
    }

    // ---------- xuatBaoCao ----------

    @Test
    @DisplayName("Xuất báo cáo ghi đúng nội dung ra tệp và trả về chính nội dung đó")
    void xuatBaoCaoGhiTep() throws IOException {
        ghiChi(DanhMuc.AN_UONG, 1_000_000, "2026-11-02", "An");
        Path tep = thuMuc.resolve("bao-cao.txt");

        KetQua<String> ketQua = so.xuatBaoCao(THANG, tep.toString());

        assertInstanceOf(KetQua.Ok.class, ketQua);
        assertEquals(chuoi(so.taoBaoCao(THANG)), Files.readString(tep, StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Xuất báo cáo tự tạo thư mục cha còn thiếu")
    void xuatBaoCaoTaoThuMucCha() {
        ghiChi(DanhMuc.AN_UONG, 1_000_000, "2026-11-02", "An");
        Path tep = thuMuc.resolve("bao-cao/2026/11.txt");

        assertInstanceOf(KetQua.Ok.class, so.xuatBaoCao(THANG, tep.toString()));
        assertTrue(Files.exists(tep));
    }

    @Test
    @DisplayName("Đường dẫn trống hoặc tháng null bị từ chối")
    void duongDanTrongBiTuChoi() {
        assertAll(
                () -> assertInstanceOf(KetQua.Loi.class, so.xuatBaoCao(THANG, "   ")),
                () -> assertInstanceOf(KetQua.Loi.class, so.xuatBaoCao(THANG, null)),
                () -> assertInstanceOf(KetQua.Loi.class, so.xuatBaoCao(null, "bao-cao.txt")));
    }

    @Test
    @DisplayName("Ghi tệp lỗi thì trả Loi kèm thông điệp, không ném ngoại lệ")
    void ghiTepLoiTraLoi() throws IOException {
        Path laThuMuc = Files.createDirectories(thuMuc.resolve("la-thu-muc"));

        KetQua<String> ketQua = so.xuatBaoCao(THANG, laThuMuc.toString());

        assertInstanceOf(KetQua.Loi.class, ketQua);
        assertTrue(((KetQua.Loi<String>) ketQua).thongDiep().contains("không ghi được"));
    }

    // ---------- tiện ích ----------

    private SoChiTieu taoSo() {
        return new SoChiTieu(new LuuTruCsv(), thuMuc.resolve("so.csv").toString(),
                thuMuc.resolve("ngan-sach.csv").toString());
    }

    private void ghiChi(DanhMuc danhMuc, double soTien, String ngay, String nguoiGhi) {
        so.ghi(LoaiGiaoDich.CHI, danhMuc, soTien, LocalDate.parse(ngay), nguoiGhi, null);
    }

    private static String chuoi(KetQua<String> ketQua) {
        return ((KetQua.Ok<String>) ketQua).giaTri();
    }
}
