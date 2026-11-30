package ajp201.de04.nghiepvu;

import ajp201.de04.luutru.LoiLuuTru;
import ajp201.de04.luutru.LuuTruCsv;
import ajp201.de04.model.DanhMuc;
import ajp201.de04.model.KetQua;
import ajp201.de04.model.KhoanChi;
import ajp201.de04.model.LoaiGiaoDich;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho F01 — ghi một khoản thu/chi.
 * Dùng bản giả của LuuTruCsv để kiểm tra "lưu ngay" mà chưa cần F05 cài xong.
 */
class SoChiTieuTest {

    private static final String DUONG_DAN_SO = "data/so.csv";
    private static final String DUONG_DAN_NGAN_SACH = "data/ngan-sach.csv";
    private static final LocalDate HOM_NAY = LocalDate.now();

    private LuuTruGia luuTru;
    private SoChiTieu so;

    @BeforeEach
    void taoSo() {
        luuTru = new LuuTruGia();
        so = new SoChiTieu(luuTru, DUONG_DAN_SO, DUONG_DAN_NGAN_SACH);
    }

    // ---------- đường đi đúng ----------

    @Test
    @DisplayName("Ghi khoản hợp lệ: trả id 1, thêm vào sổ và lưu ngay ra tệp")
    void ghiHopLeTraIdVaLuuNgay() {
        KetQua<Integer> ketQua = so.ghi(
                LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 120_000,
                HOM_NAY, "Hào", "đi chợ");

        assertAll(
                () -> assertInstanceOf(KetQua.Ok.class, ketQua),
                () -> assertEquals(1, ((KetQua.Ok<Integer>) ketQua).giaTri()),
                () -> assertEquals(1, luuTru.soLanGhi, "phải ghi tệp ngay sau khi thêm"),
                () -> assertEquals(DUONG_DAN_SO, luuTru.duongDanGhiCuoi),
                () -> assertEquals(1, luuTru.lanGhiCuoi.size()));
        KhoanChi daLuu = luuTru.lanGhiCuoi.get(0);
        assertAll(
                () -> assertEquals(1, daLuu.id()),
                () -> assertEquals(LoaiGiaoDich.CHI, daLuu.loai()),
                () -> assertEquals(DanhMuc.AN_UONG, daLuu.danhMuc()),
                () -> assertEquals(120_000, daLuu.soTien()),
                () -> assertEquals(HOM_NAY, daLuu.ngay()),
                () -> assertEquals("Hào", daLuu.nguoiGhi()),
                () -> assertEquals("đi chợ", daLuu.ghiChu()));
    }

    @Test
    @DisplayName("Id tự tăng dần, không nhảy cóc")
    void idTuTangDan() {
        assertEquals(1, idCua(so.ghi(LoaiGiaoDich.CHI, DanhMuc.DI_LAI, 5_000, HOM_NAY, "An", null)));
        assertEquals(2, idCua(so.ghi(LoaiGiaoDich.THU, DanhMuc.KHAC, 9_000, HOM_NAY, "Bình", null)));
        assertEquals(3, idCua(so.ghi(LoaiGiaoDich.CHI, DanhMuc.Y_TE, 7_000, HOM_NAY, "Chi", null)));
        assertEquals(3, luuTru.lanGhiCuoi.size());
    }

    @Test
    @DisplayName("Ghi chú null được lưu thành chuỗi rỗng, không phải null")
    void ghiChuNullThanhRong() {
        so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, 1_000, HOM_NAY, "An", null);

        assertEquals("", luuTru.lanGhiCuoi.get(0).ghiChu());
    }

    @Test
    @DisplayName("Người ghi có khoảng trắng thừa được cắt gọn trước khi lưu")
    void nguoiGhiDuocCatKhoangTrang() {
        so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, 1_000, HOM_NAY, "  Hào  ", "  chợ  ");

        assertEquals("Hào", luuTru.lanGhiCuoi.get(0).nguoiGhi());
    }

    @Test
    @DisplayName("Ghi đúng ngày hôm nay và ngày trong quá khứ đều hợp lệ")
    void ngayHomNayVaQuaKhuHopLe() {
        assertInstanceOf(KetQua.Ok.class,
                so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, 1_000, HOM_NAY, "An", null));
        assertInstanceOf(KetQua.Ok.class,
                so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, 1_000, HOM_NAY.minusYears(1), "An", null));
    }

    // ---------- trường hợp biên: dữ liệu sai ----------

    @Test
    @DisplayName("Số tiền bằng 0 hoặc âm bị từ chối, không ghi tệp")
    void soTienKhongDuongBiTuChoi() {
        assertBiTuChoi(so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, 0, HOM_NAY, "An", null));
        assertBiTuChoi(so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, -1, HOM_NAY, "An", null));
        assertEquals(0, luuTru.soLanGhi);
    }

    @Test
    @DisplayName("Số tiền NaN hoặc vô hạn bị từ chối")
    void soTienKhongHuuHanBiTuChoi() {
        assertBiTuChoi(so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, Double.NaN, HOM_NAY, "An", null));
        assertBiTuChoi(so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC,
                Double.POSITIVE_INFINITY, HOM_NAY, "An", null));
        assertBiTuChoi(so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC,
                Double.NEGATIVE_INFINITY, HOM_NAY, "An", null));
        assertEquals(0, luuTru.soLanGhi);
    }

    @Test
    @DisplayName("Ngày tương lai bị từ chối")
    void ngayTuongLaiBiTuChoi() {
        assertBiTuChoi(so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, 1_000,
                HOM_NAY.plusDays(1), "An", null));
        assertEquals(0, luuTru.soLanGhi);
    }

    @Test
    @DisplayName("Ngày null bị từ chối")
    void ngayNullBiTuChoi() {
        assertBiTuChoi(so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, 1_000, null, "An", null));
        assertEquals(0, luuTru.soLanGhi);
    }

    @Test
    @DisplayName("Người ghi null, rỗng hoặc chỉ khoảng trắng bị từ chối")
    void nguoiGhiRongBiTuChoi() {
        assertBiTuChoi(so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, 1_000, HOM_NAY, null, null));
        assertBiTuChoi(so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, 1_000, HOM_NAY, "", null));
        assertBiTuChoi(so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, 1_000, HOM_NAY, "   ", null));
        assertEquals(0, luuTru.soLanGhi);
    }

    @Test
    @DisplayName("Danh mục null bị từ chối")
    void danhMucNullBiTuChoi() {
        assertBiTuChoi(so.ghi(LoaiGiaoDich.CHI, null, 1_000, HOM_NAY, "An", null));
        assertEquals(0, luuTru.soLanGhi);
    }

    @Test
    @DisplayName("Loại giao dịch null bị từ chối")
    void loaiNullBiTuChoi() {
        assertBiTuChoi(so.ghi(null, DanhMuc.KHAC, 1_000, HOM_NAY, "An", null));
        assertEquals(0, luuTru.soLanGhi);
    }

    @Test
    @DisplayName("Lần ghi sai không tiêu tốn id: lần ghi đúng kế tiếp vẫn nhận id 1")
    void ghiSaiKhongTieuTonId() {
        so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, -5, HOM_NAY, "An", null);
        so.ghi(LoaiGiaoDich.CHI, null, 5, HOM_NAY, "An", null);

        assertEquals(1, idCua(so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, 5, HOM_NAY, "An", null)));
    }

    // ---------- trường hợp biên: lưu tệp thất bại ----------

    @Test
    @DisplayName("Lưu tệp lỗi thì trả Loi và không giữ khoản trong sổ")
    void loiLuuTruThiKhongGiuKhoan() {
        luuTru.loiKhiGhi = true;

        KetQua<Integer> ketQua = so.ghi(
                LoaiGiaoDich.CHI, DanhMuc.AN_UONG, 50_000, HOM_NAY, "Hào", null);

        assertBiTuChoi(ketQua);
        assertEquals(1, luuTru.soLanGhi);

        luuTru.loiKhiGhi = false;
        assertEquals(1, idCua(so.ghi(LoaiGiaoDich.CHI, DanhMuc.KHAC, 1_000, HOM_NAY, "An", null)));
        assertEquals(1, luuTru.lanGhiCuoi.size(), "khoản ghi lỗi không được còn lại trong sổ");
    }

    // ---------- tiện ích ----------

    private static int idCua(KetQua<Integer> ketQua) {
        assertInstanceOf(KetQua.Ok.class, ketQua, "mong đợi thành công nhưng nhận: " + ketQua);
        return ((KetQua.Ok<Integer>) ketQua).giaTri();
    }

    private static void assertBiTuChoi(KetQua<Integer> ketQua) {
        assertInstanceOf(KetQua.Loi.class, ketQua, "mong đợi bị từ chối nhưng nhận: " + ketQua);
        String thongDiep = ((KetQua.Loi<Integer>) ketQua).thongDiep();
        assertTrue(thongDiep != null && !thongDiep.isBlank(), "thông điệp lỗi không được rỗng");
    }

    /** Bản giả ghi nhận lời gọi lưu tệp, để F01 kiểm chứng được mà chưa cần F05. */
    static final class LuuTruGia extends LuuTruCsv {

        List<KhoanChi> lanGhiCuoi = List.of();
        String duongDanGhiCuoi;
        int soLanGhi;
        boolean loiKhiGhi;

        @Override
        public void ghiSoChiTieu(String duongDan, List<KhoanChi> cacKhoan) throws LoiLuuTru {
            soLanGhi++;
            if (loiKhiGhi) {
                throw new LoiLuuTru("đĩa đầy");
            }
            duongDanGhiCuoi = duongDan;
            lanGhiCuoi = List.copyOf(cacKhoan);
        }
    }
}
