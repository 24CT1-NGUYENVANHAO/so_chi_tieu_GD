package ajp201.de04.nghiepvu;

import ajp201.de04.luutru.LuuTruCsv;
import ajp201.de04.model.DanhMuc;
import ajp201.de04.model.KetQua;
import ajp201.de04.model.LoaiGiaoDich;
import ajp201.de04.model.NganSach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho F09 — đặt ngân sách tháng và cảnh báo khi chi vượt.
 */
class SoChiTieuNganSachTest {

    private static final YearMonth THANG = YearMonth.of(2026, 11);
    private static final double SAI_SO = 1e-6;

    @TempDir
    Path thuMuc;

    private SoChiTieu so;

    @BeforeEach
    void chuanBi() {
        so = taoSo(new LuuTruCsv());
    }

    @Test
    @DisplayName("Tháng chưa đặt ngân sách thì nganSachCua trả rỗng và không báo vượt")
    void chuaDatNganSach() {
        assertAll(
                () -> assertTrue(so.nganSachCua(THANG).isEmpty()),
                () -> assertFalse(so.vuotNganSach(THANG)));
    }

    @Test
    @DisplayName("Đặt ngân sách rồi đọc lại đúng tháng và hạn mức")
    void datRoiDocLai() {
        KetQua<NganSach> ketQua = so.datNganSach(THANG, 5_000_000);

        assertInstanceOf(KetQua.Ok.class, ketQua);
        NganSach nganSach = so.nganSachCua(THANG).orElseThrow();
        assertAll(
                () -> assertEquals(THANG, nganSach.thang()),
                () -> assertEquals(5_000_000, nganSach.hanMuc(), SAI_SO),
                () -> assertTrue(so.nganSachCua(THANG.plusMonths(1)).isEmpty()));
    }

    @Test
    @DisplayName("Ngân sách đã đặt được lưu ngay và nạp lại được ở đối tượng mới")
    void luuNgayVaNapLaiDuoc() {
        so.datNganSach(THANG, 4_200_000);

        SoChiTieu docLai = taoSo(new LuuTruCsv());
        docLai.nap();

        assertEquals(4_200_000, docLai.nganSachCua(THANG).orElseThrow().hanMuc(), SAI_SO);
    }

    @Test
    @DisplayName("Hạn mức 0, âm, NaN hoặc vô cực bị từ chối và không ghi đè ngân sách cũ")
    void hanMucKhongHopLe() {
        so.datNganSach(THANG, 3_000_000);

        for (double sai : new double[] {0, -1, -0.5, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertAll("hạn mức " + sai,
                    () -> assertInstanceOf(KetQua.Loi.class, so.datNganSach(THANG, sai)),
                    () -> assertEquals(3_000_000, so.nganSachCua(THANG).orElseThrow().hanMuc(), SAI_SO));
        }
    }

    @Test
    @DisplayName("Tháng null bị từ chối")
    void thangNullBiTuChoi() {
        assertInstanceOf(KetQua.Loi.class, so.datNganSach(null, 1_000_000));
        assertTrue(so.nganSachCua(null).isEmpty());
    }

    @Test
    @DisplayName("Đổi ngân sách giữa tháng thì lấy giá trị mới nhất, tệp chỉ còn một dòng")
    void doiNganSachGiuaThang() {
        so.datNganSach(THANG, 5_000_000);
        so.datNganSach(THANG, 6_500_000);

        assertEquals(6_500_000, so.nganSachCua(THANG).orElseThrow().hanMuc(), SAI_SO);

        SoChiTieu docLai = taoSo(new LuuTruCsv());
        docLai.nap();
        assertEquals(6_500_000, docLai.nganSachCua(THANG).orElseThrow().hanMuc(), SAI_SO);
    }

    @Test
    @DisplayName("Chi đúng bằng ngân sách thì chưa bị coi là vượt")
    void chiDungBangNganSachChuaVuot() {
        so.datNganSach(THANG, 2_000_000);
        ghiChi(2_000_000, THANG.atDay(10));

        assertEquals(2_000_000, so.tongThang(THANG), SAI_SO);
        assertFalse(so.vuotNganSach(THANG));
    }

    @Test
    @DisplayName("Chi vượt một đồng là báo vượt")
    void vuotMotDong() {
        so.datNganSach(THANG, 2_000_000);
        ghiChi(2_000_001, THANG.atDay(10));

        assertTrue(so.vuotNganSach(THANG));
    }

    @Test
    @DisplayName("Khoản thu không làm giảm mức chi đã vượt")
    void khoanThuKhongCuuDuocNganSach() {
        so.datNganSach(THANG, 2_000_000);
        ghiChi(2_500_000, THANG.atDay(10));
        so.ghi(LoaiGiaoDich.THU, DanhMuc.KHAC, 5_000_000, THANG.atDay(11), "An", null);

        assertTrue(so.vuotNganSach(THANG));
    }

    @Test
    @DisplayName("Chi ở tháng khác không làm vượt ngân sách tháng này")
    void chiThangKhacKhongTinh() {
        so.datNganSach(THANG, 1_000_000);
        ghiChi(9_000_000, THANG.minusMonths(1).atDay(15));

        assertFalse(so.vuotNganSach(THANG));
    }

    @Test
    @DisplayName("Ghi tệp ngân sách lỗi thì trả Loi và giữ nguyên ngân sách cũ trong bộ nhớ")
    void ghiLoiThiGiuNguyenNganSachCu() {
        LuuTruGia gia = new LuuTruGia();
        SoChiTieu soGia = taoSo(gia);
        soGia.datNganSach(THANG, 1_000_000);

        gia.loiKhiGhiNganSach = true;
        KetQua<NganSach> ketQua = soGia.datNganSach(THANG, 9_000_000);

        assertAll(
                () -> assertInstanceOf(KetQua.Loi.class, ketQua),
                () -> assertEquals(1_000_000, soGia.nganSachCua(THANG).orElseThrow().hanMuc(), SAI_SO),
                () -> assertEquals(1_000_000, gia.lanGhiNganSachCuoi.get(THANG), SAI_SO));
    }

    @Test
    @DisplayName("Ghi lỗi khi đặt tháng mới thì tháng đó không xuất hiện trong bộ nhớ")
    void ghiLoiKhongDeLaiThangMoi() {
        LuuTruGia gia = new LuuTruGia();
        SoChiTieu soGia = taoSo(gia);
        gia.loiKhiGhiNganSach = true;

        assertInstanceOf(KetQua.Loi.class, soGia.datNganSach(THANG, 1_000_000));
        assertTrue(soGia.nganSachCua(THANG).isEmpty());
    }

    // ---------- tiện ích ----------

    private SoChiTieu taoSo(LuuTruCsv luuTru) {
        return new SoChiTieu(luuTru, thuMuc.resolve("so.csv").toString(),
                thuMuc.resolve("ngan-sach.csv").toString());
    }

    private void ghiChi(double soTien, LocalDate ngay) {
        so.ghi(LoaiGiaoDich.CHI, DanhMuc.AN_UONG, soTien, ngay, "An", null);
    }
}
