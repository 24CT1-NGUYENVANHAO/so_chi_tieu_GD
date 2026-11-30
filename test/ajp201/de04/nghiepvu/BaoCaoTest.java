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
 * Test cho lớp vỏ BaoCao: dựng nội dung báo cáo tháng và ghi ra tệp.
 */
class BaoCaoTest {

    private static final YearMonth THANG = YearMonth.of(2026, 11);

    @TempDir
    Path thuMuc;

    private SoChiTieu so;
    private BaoCao baoCao;

    @BeforeEach
    void chuanBi() {
        so = new SoChiTieu(new LuuTruCsv(), thuMuc.resolve("so.csv").toString(),
                thuMuc.resolve("ngan-sach.csv").toString());
        baoCao = new BaoCao(so, new LuuTruCsv());
        so.ghi(LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 1_000_000, LocalDate.parse("2026-11-02"), "An", null);
        so.ghi(LoaiGiaoDich.CHI, DanhMuc.DI_LAI, 2_250_000, LocalDate.parse("2026-11-03"), "Bình", null);
    }

    @Test
    @DisplayName("dungBaoCaoThang trả đúng nội dung mà SoChiTieu dựng ra")
    void dungBaoCaoKhopSoChiTieu() {
        String mongDoi = ((KetQua.Ok<String>) so.taoBaoCao(THANG)).giaTri();

        assertEquals(mongDoi, baoCao.dungBaoCaoThang(THANG));
    }

    @Test
    @DisplayName("dungBaoCaoThang có đủ tổng chi và nhãn tiếng Việt")
    void dungBaoCaoCoNoiDung() {
        String noiDung = baoCao.dungBaoCaoThang(THANG);

        assertAll(
                () -> assertTrue(noiDung.contains("BÁO CÁO CHI TIÊU THÁNG 11/2026"), noiDung),
                () -> assertTrue(noiDung.contains("Tổng chi: 3.250.000 đồng"), noiDung),
                () -> assertTrue(noiDung.contains("Ăn uống"), noiDung),
                () -> assertTrue(noiDung.contains("Bình"), noiDung));
    }

    @Test
    @DisplayName("Tháng null trả chuỗi thông báo lỗi thay vì ném ngoại lệ")
    void thangNullKhongNem() {
        String noiDung = baoCao.dungBaoCaoThang(null);

        assertAll(
                () -> assertFalse(noiDung.isBlank()),
                () -> assertTrue(noiDung.toLowerCase().contains("tháng"), noiDung));
    }

    @Test
    @DisplayName("xuatRaTep ghi đúng nội dung báo cáo và trả về chính nội dung đó")
    void xuatRaTepGhiTep() throws IOException {
        Path tep = thuMuc.resolve("bao-cao.txt");

        KetQua<String> ketQua = baoCao.xuatRaTep(THANG, tep.toString());

        assertInstanceOf(KetQua.Ok.class, ketQua);
        KetQua.Ok<String> ok = (KetQua.Ok<String>) ketQua;
        assertAll(
                () -> assertEquals(baoCao.dungBaoCaoThang(THANG), ok.giaTri()),
                () -> assertEquals(ok.giaTri(), Files.readString(tep, StandardCharsets.UTF_8)));
    }

    @Test
    @DisplayName("xuatRaTep tự tạo thư mục cha còn thiếu")
    void xuatRaTepTaoThuMucCha() {
        Path tep = thuMuc.resolve("bao-cao/2026/11.txt");

        assertInstanceOf(KetQua.Ok.class, baoCao.xuatRaTep(THANG, tep.toString()));
        assertTrue(Files.exists(tep));
    }

    @Test
    @DisplayName("xuatRaTep từ chối đường dẫn trống và tháng null")
    void xuatRaTepTuChoiThamSoXau() {
        assertAll(
                () -> assertInstanceOf(KetQua.Loi.class, baoCao.xuatRaTep(THANG, "  ")),
                () -> assertInstanceOf(KetQua.Loi.class, baoCao.xuatRaTep(THANG, null)),
                () -> assertInstanceOf(KetQua.Loi.class, baoCao.xuatRaTep(null, "bao-cao.txt")));
    }

    @Test
    @DisplayName("Ghi tệp lỗi trả Loi kèm thông điệp, không ném ngoại lệ")
    void ghiTepLoiTraLoi() throws IOException {
        Path laThuMuc = Files.createDirectories(thuMuc.resolve("la-thu-muc"));

        KetQua<String> ketQua = baoCao.xuatRaTep(THANG, laThuMuc.toString());

        assertInstanceOf(KetQua.Loi.class, ketQua);
        KetQua.Loi<String> loi = (KetQua.Loi<String>) ketQua;
        assertTrue(loi.thongDiep().contains("không ghi được"), loi.thongDiep());
    }
}
