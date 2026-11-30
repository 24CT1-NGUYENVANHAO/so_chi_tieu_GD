package ajp201.de04.nghiepvu;

import ajp201.de04.luutru.LuuTruCsv;
import ajp201.de04.model.DanhMuc;
import ajp201.de04.model.KetQua;
import ajp201.de04.model.KhoanChi;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho F05 ở tầng nghiệp vụ — nạp lại sổ từ tệp CSV thật.
 */
class SoChiTieuNapTest {

    private static final LocalDate HOM_NAY = LocalDate.now();

    @TempDir
    Path thuMuc;

    private Path tepSo;
    private Path tepNganSach;

    @BeforeEach
    void chuanBi() {
        tepSo = thuMuc.resolve("so.csv");
        tepNganSach = thuMuc.resolve("ngan-sach.csv");
    }

    @Test
    @DisplayName("Nạp khi tệp chưa có: sổ rỗng và id kế tiếp vẫn là 1")
    void napKhiTepChuaCo() {
        SoChiTieu so = taoSo();

        KetQua<Integer> ketQua = so.nap();

        assertEquals(0, soNguyen(ketQua));
        assertEquals(1, idCua(so.ghi(LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 10_000, HOM_NAY, "An", null)));
    }

    @Test
    @DisplayName("Ghi 3 khoản rồi nạp ở đối tượng mới: thấy đủ 3, đúng thứ tự, id kế tiếp = 4")
    void napLaiDuBaKhoan() throws Exception {
        SoChiTieu banDau = taoSo();
        banDau.ghi(LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 10_000, HOM_NAY, "An", "một");
        banDau.ghi(LoaiGiaoDich.THU, DanhMuc.KHAC, 20_000, HOM_NAY, "Bình", "hai");
        banDau.ghi(LoaiGiaoDich.CHI, DanhMuc.DI_LAI, 30_000, HOM_NAY, "Chi", "ba");

        SoChiTieu moi = taoSo();
        assertEquals(3, soNguyen(moi.nap()));

        List<KhoanChi> tatCa = moi.xem(null, null, null, null);
        assertAll(
                () -> assertEquals(List.of(3, 2, 1), tatCa.stream().map(KhoanChi::id).toList()),
                () -> assertEquals("ba", tatCa.get(0).ghiChu()),
                () -> assertEquals(LoaiGiaoDich.THU, tatCa.get(1).loai()),
                () -> assertEquals(10_000, tatCa.get(2).soTien()),
                () -> assertEquals(4, idCua(moi.ghi(
                        LoaiGiaoDich.CHI, DanhMuc.KHAC, 1_000, HOM_NAY, "Dũng", null))));
    }

    @Test
    @DisplayName("Nạp lần hai thay hẳn sổ cũ, không cộng dồn")
    void napLanHaiThayHanSoCu() throws Exception {
        SoChiTieu so = taoSo();
        so.ghi(LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 10_000, HOM_NAY, "An", null);
        so.nap();

        so.ghi(LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 20_000, HOM_NAY, "Bình", null);

        SoChiTieu docLai = taoSo();
        docLai.nap();
        assertEquals(2, docLai.xem(null, null, null, null).size());
    }

    @Test
    @DisplayName("Tệp sổ hỏng: trả Loi và sổ đang có trong bộ nhớ giữ nguyên")
    void napTepHongThiGiuNguyenSoCu() throws IOException {
        SoChiTieu so = taoSo();
        int id = idCua(so.ghi(LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 10_000, HOM_NAY, "An", null));

        Files.writeString(tepSo, "id,loai,danhMuc,soTien,ngay,nguoiGhi,ghiChu\n1,CHI\n",
                StandardCharsets.UTF_8);

        assertInstanceOf(KetQua.Loi.class, so.nap());
        assertAll(
                () -> assertTrue(so.timTheoId(id).isPresent(), "khoản cũ phải còn"),
                () -> assertEquals(10_000, so.timTheoId(id).orElseThrow().soTien()));
    }

    @Test
    @DisplayName("Tệp ngân sách hỏng cũng làm nạp thất bại")
    void napNganSachHongThiThatBai() throws IOException {
        SoChiTieu so = taoSo();
        Files.writeString(tepNganSach, "thang,hanMuc\n2026-11,abc\n", StandardCharsets.UTF_8);

        assertInstanceOf(KetQua.Loi.class, so.nap());
    }

    // ---------- tiện ích ----------

    private SoChiTieu taoSo() {
        return new SoChiTieu(new LuuTruCsv(), tepSo.toString(), tepNganSach.toString());
    }

    private static int soNguyen(KetQua<Integer> ketQua) {
        assertInstanceOf(KetQua.Ok.class, ketQua, "mong đợi thành công nhưng nhận: " + ketQua);
        return ((KetQua.Ok<Integer>) ketQua).giaTri();
    }

    private static int idCua(KetQua<Integer> ketQua) {
        return soNguyen(ketQua);
    }
}
