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
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho F03 — xoá khoản theo id.
 * "Tổng tháng phải giảm đúng" sẽ được kiểm ở test F06, vì tổng tháng chưa cài xong.
 */
class SoChiTieuXoaTest {

    private static final LocalDate HOM_NAY = LocalDate.now();

    private LuuTruGia luuTru;
    private SoChiTieu so;

    @BeforeEach
    void taoSo() {
        luuTru = new LuuTruGia();
        so = new SoChiTieu(luuTru, "data/so.csv", "data/ngan-sach.csv");
    }

    @Test
    @DisplayName("Xoá hợp lệ: trả về khoản đã xoá, bỏ khỏi sổ và lưu ngay")
    void xoaHopLe() {
        int id = ghi("Hào", 100_000);

        KetQua<KhoanChi> ketQua = so.xoa(id);

        KhoanChi daXoa = giaTri(ketQua);
        assertAll(
                () -> assertEquals(id, daXoa.id()),
                () -> assertEquals(100_000, daXoa.soTien()),
                () -> assertEquals(2, luuTru.soLanGhi, "xoá phải lưu tệp ngay"),
                () -> assertTrue(luuTru.lanGhiCuoi.isEmpty(), "sổ đã lưu phải rỗng"));
    }

    @Test
    @DisplayName("Xoá id không tồn tại bị từ chối, không ghi tệp")
    void xoaIdKhongTonTai() {
        ghi("Hào", 100_000);

        assertBiTuChoi(so.xoa(99));

        assertEquals(1, luuTru.soLanGhi);
        assertEquals(1, luuTru.lanGhiCuoi.size());
    }

    @Test
    @DisplayName("Xoá hai lần: lần thứ hai bị từ chối")
    void xoaHaiLan() {
        int id = ghi("Hào", 100_000);

        assertInstanceOf(KetQua.Ok.class, so.xoa(id));
        assertBiTuChoi(so.xoa(id));

        assertEquals(2, luuTru.soLanGhi, "lần xoá thất bại không được ghi tệp");
    }

    @Test
    @DisplayName("Xoá một khoản giữa ba khoản: chỉ khoản đó mất, thứ tự còn lại giữ nguyên")
    void xoaGiuaBaKhoan() {
        int id1 = ghi("An", 10_000);
        int id2 = ghi("Bình", 20_000);
        int id3 = ghi("Chi", 30_000);

        so.xoa(id2);

        assertEquals(List.of(id1, id3), luuTru.lanGhiCuoi.stream().map(KhoanChi::id).toList());
    }

    @Test
    @DisplayName("Id đã xoá không được cấp lại cho khoản mới")
    void idDaXoaKhongCapLai() {
        int id1 = ghi("An", 10_000);
        so.xoa(id1);

        int id2 = ghi("Bình", 20_000);

        assertAll(
                () -> assertEquals(2, id2),
                () -> assertEquals(List.of(id2), luuTru.lanGhiCuoi.stream().map(KhoanChi::id).toList()));
    }

    @Test
    @DisplayName("Lưu tệp lỗi khi xoá thì trả Loi và khoản vẫn còn trong sổ")
    void xoaLuuLoiThiGiuNguyen() {
        int id = ghi("Hào", 100_000);
        luuTru.loiKhiGhi = true;

        assertBiTuChoi(so.xoa(id));

        luuTru.loiKhiGhi = false;
        ghi("An", 5_000);

        assertAll(
                () -> assertEquals(2, luuTru.lanGhiCuoi.size(), "khoản xoá lỗi phải còn trong sổ"),
                () -> assertEquals(List.of(id, 2), luuTru.lanGhiCuoi.stream().map(KhoanChi::id).toList()));
    }

    @Test
    @DisplayName("Hai luồng cùng xoá một khoản: đúng một luồng thành công")
    void haiLuongCungXoaMotKhoan() throws Exception {
        int id = ghi("Hào", 100_000);

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Callable<KetQua<KhoanChi>> xoaCung = () -> so.xoa(id);
            List<Future<KetQua<KhoanChi>>> ketQua = pool.invokeAll(List.of(xoaCung, xoaCung));

            long soThanhCong = 0;
            for (Future<KetQua<KhoanChi>> f : ketQua) {
                if (f.get() instanceof KetQua.Ok<KhoanChi>) {
                    soThanhCong++;
                }
            }
            assertEquals(1, soThanhCong);
        }
    }

    // ---------- tiện ích ----------

    private int ghi(String nguoi, double soTien) {
        KetQua<Integer> ketQua = so.ghi(
                LoaiGiaoDich.CHI, DanhMuc.AN_UONG, soTien, HOM_NAY, nguoi, null);
        assertInstanceOf(KetQua.Ok.class, ketQua, "ghi mồi thất bại: " + ketQua);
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
