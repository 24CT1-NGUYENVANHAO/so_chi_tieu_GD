package ajp201.de04.nghiepvu;

import ajp201.de04.model.DanhMuc;
import ajp201.de04.model.KetQua;
import ajp201.de04.model.KhoanChi;
import ajp201.de04.model.LoaiGiaoDich;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho F02 — sửa khoản theo id.
 * Khoản được tạo bằng F01 (đã xong), còn tầng lưu trữ dùng bản giả của F01.
 */
class SoChiTieuSuaTest {

    private static final LocalDate HOM_NAY = LocalDate.now();

    private LuuTruGia luuTru;
    private SoChiTieu so;

    @BeforeEach
    void taoSo() {
        luuTru = new LuuTruGia();
        so = new SoChiTieu(luuTru, "data/so.csv", "data/ngan-sach.csv");
    }

    @Test
    @DisplayName("Sửa hợp lệ: giữ id và loại giao dịch, đổi các trường còn lại, lưu ngay")
    void suaHopLeGiuIdVaLoai() {
        int id = ghiMotKhoan();

        KetQua<KhoanChi> ketQua = so.sua(
                id, DanhMuc.DI_LAI, 50_000, HOM_NAY.minusDays(1), "  An  ", null);

        KhoanChi sauKhiSua = giaTri(ketQua);
        assertAll(
                () -> assertEquals(id, sauKhiSua.id()),
                () -> assertEquals(LoaiGiaoDich.CHI, sauKhiSua.loai(), "sửa không được đổi loại"),
                () -> assertEquals(DanhMuc.DI_LAI, sauKhiSua.danhMuc()),
                () -> assertEquals(50_000, sauKhiSua.soTien()),
                () -> assertEquals(HOM_NAY.minusDays(1), sauKhiSua.ngay()),
                () -> assertEquals("An", sauKhiSua.nguoiGhi()),
                () -> assertEquals("", sauKhiSua.ghiChu()),
                () -> assertEquals(2, luuTru.soLanGhi, "sửa phải lưu tệp ngay"),
                () -> assertEquals(1, luuTru.lanGhiCuoi.size(), "sửa không được thêm khoản mới"));
        assertEquals(sauKhiSua, luuTru.lanGhiCuoi.get(0));
    }

    @Test
    @DisplayName("Sửa id không tồn tại (hoặc khoản đã bị xoá) bị từ chối, không ghi tệp")
    void suaIdKhongTonTaiBiTuChoi() {
        ghiMotKhoan();

        assertBiTuChoi(so.sua(99, DanhMuc.KHAC, 1_000, HOM_NAY, "An", null));

        assertEquals(1, luuTru.soLanGhi, "chỉ có lần ghi ban đầu");
    }

    @Test
    @DisplayName("Sửa thành số tiền không hợp lệ bị từ chối, khoản cũ giữ nguyên")
    void suaSoTienKhongHopLeBiTuChoi() {
        int id = ghiMotKhoan();

        assertBiTuChoi(so.sua(id, DanhMuc.KHAC, 0, HOM_NAY, "An", null));
        assertBiTuChoi(so.sua(id, DanhMuc.KHAC, -10, HOM_NAY, "An", null));
        assertBiTuChoi(so.sua(id, DanhMuc.KHAC, Double.NaN, HOM_NAY, "An", null));

        assertEquals(100_000, luuTru.lanGhiCuoi.get(0).soTien());
        assertEquals(1, luuTru.soLanGhi);
    }

    @Test
    @DisplayName("Sửa danh mục null bị từ chối")
    void suaDanhMucNullBiTuChoi() {
        int id = ghiMotKhoan();

        assertBiTuChoi(so.sua(id, null, 50_000, HOM_NAY, "An", null));

        assertEquals(1, luuTru.soLanGhi);
    }

    @Test
    @DisplayName("Sửa thành ngày tương lai bị từ chối")
    void suaNgayTuongLaiBiTuChoi() {
        int id = ghiMotKhoan();

        assertBiTuChoi(so.sua(id, DanhMuc.KHAC, 50_000, HOM_NAY.plusDays(1), "An", null));

        assertEquals(1, luuTru.soLanGhi);
    }

    @Test
    @DisplayName("Sửa thành người ghi rỗng hoặc chỉ khoảng trắng bị từ chối")
    void suaNguoiGhiRongBiTuChoi() {
        int id = ghiMotKhoan();

        assertBiTuChoi(so.sua(id, DanhMuc.KHAC, 50_000, HOM_NAY, null, null));
        assertBiTuChoi(so.sua(id, DanhMuc.KHAC, 50_000, HOM_NAY, "", null));
        assertBiTuChoi(so.sua(id, DanhMuc.KHAC, 50_000, HOM_NAY, "   ", null));

        assertEquals(1, luuTru.soLanGhi);
    }

    @Test
    @DisplayName("Sửa hai lần liên tiếp: lần sau thấy kết quả của lần trước")
    void suaHaiLanLienTiep() {
        int id = ghiMotKhoan();

        so.sua(id, DanhMuc.HOC_TAP, 200_000, HOM_NAY, "Bình", "sách");
        KhoanChi lanHai = giaTri(so.sua(id, DanhMuc.GIAI_TRI, 300_000, HOM_NAY, "Chi", "phim"));

        assertAll(
                () -> assertEquals(id, lanHai.id()),
                () -> assertEquals(DanhMuc.GIAI_TRI, lanHai.danhMuc()),
                () -> assertEquals(300_000, lanHai.soTien()),
                () -> assertEquals("phim", lanHai.ghiChu()),
                () -> assertEquals(3, luuTru.soLanGhi),
                () -> assertEquals(1, luuTru.lanGhiCuoi.size()));
    }

    @Test
    @DisplayName("Sửa không làm ảnh hưởng id cấp cho khoản mới")
    void suaKhongAnhHuongIdKeTiep() {
        int id = ghiMotKhoan();
        so.sua(id, DanhMuc.KHAC, 50_000, HOM_NAY, "An", null);

        assertEquals(2, idCua(so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, 1_000, HOM_NAY, "An", null)));
    }

    @Test
    @DisplayName("Lưu tệp lỗi khi sửa thì trả Loi và khoản giữ giá trị cũ")
    void suaLuuLoiThiHoanTac() {
        int id = ghiMotKhoan();
        luuTru.loiKhiGhi = true;

        assertBiTuChoi(so.sua(id, DanhMuc.GIAI_TRI, 999_000, HOM_NAY, "An", "đổi"));

        luuTru.loiKhiGhi = false;
        so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, 1_000, HOM_NAY, "An", null);

        KhoanChi khoanCu = luuTru.lanGhiCuoi.stream()
                .filter(k -> k.id() == id)
                .findFirst()
                .orElseThrow();
        assertAll(
                () -> assertEquals(100_000, khoanCu.soTien(), "giá trị cũ phải được giữ"),
                () -> assertEquals(DanhMuc.AN_UONG, khoanCu.danhMuc()));
    }

    // ---------- tiện ích ----------

    private int ghiMotKhoan() {
        return idCua(so.ghi(
                LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 100_000, HOM_NAY, "Hào", "đi chợ"));
    }

    private static int idCua(KetQua<Integer> ketQua) {
        assertInstanceOf(KetQua.Ok.class, ketQua, "mong đợi thành công nhưng nhận: " + ketQua);
        return ((KetQua.Ok<Integer>) ketQua).giaTri();
    }

    private static KhoanChi giaTri(KetQua<KhoanChi> ketQua) {
        assertInstanceOf(KetQua.Ok.class, ketQua, "mong đợi thành công nhưng nhận: " + ketQua);
        return ((KetQua.Ok<KhoanChi>) ketQua).giaTri();
    }

    private static void assertBiTuChoi(KetQua<KhoanChi> ketQua) {
        assertInstanceOf(KetQua.Loi.class, ketQua, "mong đợi bị từ chối nhưng nhận: " + ketQua);
        String thongDiep = ((KetQua.Loi<KhoanChi>) ketQua).thongDiep();
        assertTrue(thongDiep != null && !thongDiep.isBlank(), "thông điệp lỗi không được rỗng");
    }
}
