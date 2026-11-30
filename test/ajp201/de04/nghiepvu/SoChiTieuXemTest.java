package ajp201.de04.nghiepvu;

import ajp201.de04.model.DanhMuc;
import ajp201.de04.model.KetQua;
import ajp201.de04.model.KhoanChi;
import ajp201.de04.model.LoaiGiaoDich;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho F04 — tra cứu khoản.
 * Quy ước được kiểm ở đây: khoảng ngày tính cả hai đầu; tham số null hoặc người ghi rỗng
 * nghĩa là "tất cả"; kết quả sắp mới nhất trước, cùng ngày thì khoản ghi sau đứng trước.
 */
class SoChiTieuXemTest {

    private static final LocalDate HOM_NAY = LocalDate.now();
    private static final LocalDate HOM_QUA = HOM_NAY.minusDays(1);
    private static final LocalDate TUAN_TRUOC = HOM_NAY.minusDays(7);

    private LuuTruGia luuTru;
    private SoChiTieu so;

    @BeforeEach
    void taoSo() {
        luuTru = new LuuTruGia();
        so = new SoChiTieu(luuTru, "data/so.csv", "data/ngan-sach.csv");
    }

    @Test
    @DisplayName("Tìm theo id: trả đúng khoản đã ghi")
    void timTheoIdThayKhoan() {
        int id = ghi(DanhMuc.AN_UONG, 100_000, HOM_NAY, "Hào", "đi chợ");

        Optional<KhoanChi> ketQua = so.timTheoId(id);

        assertTrue(ketQua.isPresent(), "phải tìm thấy khoản vừa ghi");
        assertAll(
                () -> assertEquals(id, ketQua.get().id()),
                () -> assertEquals(100_000, ketQua.get().soTien()),
                () -> assertEquals("đi chợ", ketQua.get().ghiChu()));
    }

    @Test
    @DisplayName("Tìm theo id không tồn tại hoặc đã bị xoá: rỗng, không ném lỗi")
    void timTheoIdKhongThayTraRong() {
        int id = ghi(DanhMuc.AN_UONG, 100_000, HOM_NAY, "Hào", null);

        assertTrue(so.timTheoId(99).isEmpty(), "id chưa từng tồn tại phải rỗng");

        assertInstanceOf(KetQua.Ok.class, so.xoa(id));
        assertTrue(so.timTheoId(id).isEmpty(), "id đã xoá phải rỗng");
    }

    @Test
    @DisplayName("Xem tất cả: mọi khoản, mới nhất trước")
    void xemTatCaMoiNhatTruoc() {
        ghi(DanhMuc.AN_UONG, 10_000, TUAN_TRUOC, "Hào", "cũ");
        ghi(DanhMuc.DI_LAI, 20_000, HOM_NAY, "Bình", "mới");
        ghi(DanhMuc.KHAC, 30_000, HOM_QUA, "Chi", "giữa");

        List<KhoanChi> ketQua = so.xem(null, null, null, null);

        assertEquals(
                List.of(HOM_NAY, HOM_QUA, TUAN_TRUOC),
                ketQua.stream().map(KhoanChi::ngay).toList(),
                "phải sắp ngày giảm dần");
    }

    @Test
    @DisplayName("Lọc theo khoảng ngày: tính cả hai đầu")
    void locTheoKhoangNgayTinhCaHaiDau() {
        ghi(DanhMuc.AN_UONG, 10_000, TUAN_TRUOC, "Hào", null);
        ghi(DanhMuc.DI_LAI, 20_000, HOM_QUA, "Hào", null);
        ghi(DanhMuc.KHAC, 30_000, HOM_NAY, "Hào", null);

        List<KhoanChi> ketQua = so.xem(HOM_QUA, HOM_NAY, null, null);

        assertEquals(List.of(HOM_NAY, HOM_QUA), ketQua.stream().map(KhoanChi::ngay).toList());
    }

    @Test
    @DisplayName("Khoảng ngày đảo (từ > đến) trả danh sách rỗng, không ném lỗi")
    void khoangNgayDaoTraRong() {
        ghi(DanhMuc.AN_UONG, 10_000, HOM_NAY, "Hào", null);

        assertTrue(so.xem(HOM_NAY, HOM_QUA, null, null).isEmpty());
    }

    @Test
    @DisplayName("Chỉ truyền một đầu khoảng ngày vẫn lọc đúng")
    void chiMotDauKhoangNgay() {
        ghi(DanhMuc.AN_UONG, 10_000, TUAN_TRUOC, "Hào", null);
        ghi(DanhMuc.DI_LAI, 20_000, HOM_NAY, "Hào", null);

        assertAll(
                () -> assertEquals(1, so.xem(HOM_QUA, null, null, null).size(), "từ ngày HOM_QUA"),
                () -> assertEquals(2, so.xem(null, HOM_NAY, null, null).size(), "đến ngày HOM_NAY"),
                () -> assertEquals(1, so.xem(null, TUAN_TRUOC, null, null).size(), "đến ngày TUAN_TRUOC"));
    }

    @Test
    @DisplayName("Lọc theo danh mục: chỉ trả khoản đúng danh mục")
    void locTheoDanhMuc() {
        ghi(DanhMuc.AN_UONG, 10_000, HOM_NAY, "Hào", null);
        ghi(DanhMuc.AN_UONG, 20_000, HOM_QUA, "Bình", null);
        ghi(DanhMuc.DI_LAI, 30_000, HOM_NAY, "Chi", null);

        List<KhoanChi> ketQua = so.xem(null, null, DanhMuc.AN_UONG, null);

        assertEquals(2, ketQua.size());
        assertTrue(ketQua.stream().allMatch(k -> k.danhMuc() == DanhMuc.AN_UONG));
    }

    @Test
    @DisplayName("Lọc theo người ghi: bỏ khoảng trắng thừa, phân biệt hoa/thường")
    void locTheoNguoiGhi() {
        ghi(DanhMuc.AN_UONG, 10_000, HOM_NAY, "Hào", null);
        ghi(DanhMuc.AN_UONG, 20_000, HOM_NAY, "Bình", null);

        assertAll(
                () -> assertEquals(1, so.xem(null, null, null, "  Hào  ").size(), "bỏ khoảng trắng thừa"),
                () -> assertTrue(so.xem(null, null, null, "hào").isEmpty(), "phân biệt hoa/thường"),
                () -> assertEquals(2, so.xem(null, null, null, "").size(), "chuỗi rỗng là tất cả"),
                () -> assertEquals(2, so.xem(null, null, null, "   ").size(), "toàn khoảng trắng là tất cả"));
    }

    @Test
    @DisplayName("Kết hợp khoảng ngày, danh mục và người ghi")
    void ketHopNhieuDieuKien() {
        ghi(DanhMuc.AN_UONG, 10_000, HOM_NAY, "Hào", null);
        ghi(DanhMuc.AN_UONG, 20_000, TUAN_TRUOC, "Hào", null);
        ghi(DanhMuc.DI_LAI, 30_000, HOM_NAY, "Hào", null);
        ghi(DanhMuc.AN_UONG, 40_000, HOM_NAY, "Bình", null);

        List<KhoanChi> ketQua = so.xem(HOM_QUA, HOM_NAY, DanhMuc.AN_UONG, "Hào");

        assertEquals(1, ketQua.size());
        assertEquals(10_000, ketQua.get(0).soTien());
    }

    @Test
    @DisplayName("Không khớp điều kiện nào: trả danh sách rỗng chứ không null")
    void khongKhopTraDanhSachRong() {
        ghi(DanhMuc.AN_UONG, 10_000, HOM_NAY, "Hào", null);

        List<KhoanChi> ketQua = so.xem(null, null, DanhMuc.Y_TE, null);

        assertTrue(ketQua != null, "không được trả null");
        assertTrue(ketQua.isEmpty());
    }

    @Test
    @DisplayName("Hai khoản cùng ngày: khoản ghi sau đứng trước")
    void haiKhoanCungNgayThiKhoanGhiSauDungTruoc() {
        int id1 = ghi(DanhMuc.AN_UONG, 10_000, HOM_NAY, "Hào", "trước");
        int id2 = ghi(DanhMuc.DI_LAI, 20_000, HOM_NAY, "Bình", "sau");

        assertEquals(List.of(id2, id1), so.xem(null, null, null, null).stream().map(KhoanChi::id).toList());
    }

    @Test
    @DisplayName("Danh sách trả ra là bản sao, sửa nó không đụng tới sổ")
    void ketQuaLaBanSao() {
        ghi(DanhMuc.AN_UONG, 10_000, HOM_NAY, "Hào", null);

        List<KhoanChi> ketQua = so.xem(null, null, null, null);

        assertThrows(UnsupportedOperationException.class, () -> ketQua.add(null));
        assertEquals(1, so.xem(null, null, null, null).size(), "sổ không được đổi");
    }

    @Test
    @DisplayName("Xem không ghi tệp")
    void xemKhongGhiTep() {
        ghi(DanhMuc.AN_UONG, 10_000, HOM_NAY, "Hào", null);

        so.xem(HOM_QUA, HOM_NAY, DanhMuc.AN_UONG, "Hào");
        so.timTheoId(1);

        assertEquals(1, luuTru.soLanGhi, "chỉ có lần ghi ban đầu");
    }

    // ---------- tiện ích ----------

    private int ghi(DanhMuc danhMuc, double soTien, LocalDate ngay, String nguoi, String ghiChu) {
        KetQua<Integer> ketQua = so.ghi(LoaiGiaoDich.CHI, danhMuc, soTien, ngay, nguoi, ghiChu);
        assertInstanceOf(KetQua.Ok.class, ketQua, "ghi mồi thất bại: " + ketQua);
        return ((KetQua.Ok<Integer>) ketQua).giaTri();
    }
}
