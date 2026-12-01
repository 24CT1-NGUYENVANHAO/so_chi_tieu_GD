package ajp201.de04.mang;

import ajp201.de04.luutru.LuuTruCsv;
import ajp201.de04.model.DanhMuc;
import ajp201.de04.model.KhoanChi;
import ajp201.de04.model.LoaiGiaoDich;
import ajp201.de04.nghiepvu.SoChiTieu;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho F11 — tầng phân tích lệnh GHI / XEM / TONG của máy chủ TCP.
 * Chỉ kiểm tra chuỗi vào/ra, chưa cần mở cổng mạng nên chạy rất nhanh.
 */
class XuLyLenhTest {

    @TempDir
    Path thuMuc;

    private SoChiTieu so;
    private XuLyLenh xuLy;

    @BeforeEach
    void chuanBi() {
        so = new SoChiTieu(
                new LuuTruCsv(),
                thuMuc.resolve("so.csv").toString(),
                thuMuc.resolve("ngan-sach.csv").toString());
        xuLy = new XuLyLenh(so, thuMuc.toString());
        // Quy tắc mới: tháng phải có ngân sách rồi mới được ghi thu chi.
        xuLy.xuLyMotDong("NGANSACH 2026-10 100000000");
        xuLy.xuLyMotDong("NGANSACH 2026-11 100000000");
    }

    // ---------- GHI ----------

    @Test
    @DisplayName("GHI hợp lệ trả về mã khoản và lưu đúng dữ liệu, ghi chú gộp các từ còn lại")
    void ghiHopLe() {
        String phanHoi = xuLy.xuLyMotDong("GHI CHI AN_UONG 1000000 2026-11-02 Me an sang");

        List<KhoanChi> cacKhoan = so.xem(null, null, null, null);
        assertAll(
                () -> assertEquals("Đã ghi khoản #1", phanHoi),
                () -> assertEquals(1, cacKhoan.size()),
                () -> assertEquals(LoaiGiaoDich.CHI, cacKhoan.get(0).loai()),
                () -> assertEquals(1_000_000, cacKhoan.get(0).soTien()),
                () -> assertEquals(LocalDate.parse("2026-11-02"), cacKhoan.get(0).ngay()),
                () -> assertEquals("Me", cacKhoan.get(0).nguoiGhi()),
                () -> assertEquals("an sang", cacKhoan.get(0).ghiChu()));
    }

    @Test
    @DisplayName("Lệnh không phân biệt chữ hoa chữ thường")
    void ghiKhongPhanBietHoaThuong() {
        String phanHoi = xuLy.xuLyMotDong("ghi chi an_uong 500000 2026-11-02 An");

        assertAll(
                () -> assertEquals("Đã ghi khoản #1", phanHoi),
                () -> assertEquals(1, so.xem(null, null, null, null).size()));
    }

    @Test
    @DisplayName("GHI thiếu trường bị từ chối và không ghi gì vào sổ")
    void ghiThieuTruong() {
        String phanHoi = xuLy.xuLyMotDong("GHI CHI AN_UONG");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(phanHoi.contains("thiếu"), phanHoi),
                () -> assertTrue(so.xem(null, null, null, null).isEmpty()));
    }

    @Test
    @DisplayName("GHI thiếu người ghi bị từ chối")
    void ghiThieuNguoiGhi() {
        String phanHoi = xuLy.xuLyMotDong("GHI CHI AN_UONG 1000 2026-11-02");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(phanHoi.contains("thiếu"), phanHoi));
    }

    @Test
    @DisplayName("Số tiền không phải số bị từ chối kèm thông điệp rõ ràng")
    void ghiSoTienKhongPhaiSo() {
        String phanHoi = xuLy.xuLyMotDong("GHI CHI AN_UONG mot-tram 2026-11-02 An");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(phanHoi.contains("số tiền"), phanHoi));
    }

    @Test
    @DisplayName("Danh mục không tồn tại bị từ chối")
    void ghiDanhMucLa() {
        String phanHoi = xuLy.xuLyMotDong("GHI CHI AN_CHOI 1000 2026-11-02 An");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(phanHoi.contains("danh mục"), phanHoi));
    }

    @Test
    @DisplayName("Loại giao dịch không tồn tại bị từ chối")
    void ghiLoaiLa() {
        String phanHoi = xuLy.xuLyMotDong("GHI VAY AN_UONG 1000 2026-11-02 An");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(phanHoi.contains("loại"), phanHoi));
    }

    @Test
    @DisplayName("Ngày sai định dạng bị từ chối")
    void ghiNgaySai() {
        String phanHoi = xuLy.xuLyMotDong("GHI CHI AN_UONG 1000 02-11-2026 An");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(phanHoi.contains("ngày"), phanHoi));
    }

    @Test
    @DisplayName("Số tiền âm bị nghiệp vụ từ chối, không ghi vào sổ")
    void ghiSoTienAm() {
        String phanHoi = xuLy.xuLyMotDong("GHI CHI AN_UONG -5 2026-11-02 An");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(so.xem(null, null, null, null).isEmpty()));
    }

    // ---------- XEM ----------

    @Test
    @DisplayName("XEM khi sổ rỗng báo rõ không có khoản nào")
    void xemRong() {
        assertEquals("Không có khoản nào", xuLy.xuLyMotDong("XEM"));
    }

    @Test
    @DisplayName("XEM liệt kê đủ khoản với nhãn tiếng Việt và tiền định dạng Việt Nam")
    void xemCoDuLieu() {
        xuLy.xuLyMotDong("GHI CHI AN_UONG 1000000 2026-11-02 An");
        xuLy.xuLyMotDong("GHI CHI DI_LAI 2250000 2026-11-03 Bình");

        String phanHoi = xuLy.xuLyMotDong("XEM");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("Có 2 khoản:"), phanHoi),
                () -> assertTrue(phanHoi.contains("Ăn uống"), phanHoi),
                () -> assertTrue(phanHoi.contains("Đi lại"), phanHoi),
                () -> assertTrue(phanHoi.contains("1.000.000 đồng"), phanHoi),
                () -> assertTrue(phanHoi.contains("Bình"), phanHoi));
    }

    @Test
    @DisplayName("XEM lọc theo khoảng ngày, hai đầu tính cả")
    void xemLocKhoangNgay() {
        xuLy.xuLyMotDong("GHI CHI AN_UONG 100000 2026-11-01 An");
        xuLy.xuLyMotDong("GHI CHI AN_UONG 200000 2026-11-15 An");
        xuLy.xuLyMotDong("GHI CHI AN_UONG 300000 2026-11-30 An");

        String phanHoi = xuLy.xuLyMotDong("XEM 2026-11-01 2026-11-15");

        assertTrue(phanHoi.startsWith("Có 2 khoản:"), phanHoi);
    }

    @Test
    @DisplayName("Dấu * ở một đầu nghĩa là không giới hạn đầu đó")
    void xemSaoNghiaLaKhongGioiHan() {
        xuLy.xuLyMotDong("GHI CHI AN_UONG 100000 2026-10-20 An");
        xuLy.xuLyMotDong("GHI CHI AN_UONG 200000 2026-11-15 An");

        assertTrue(xuLy.xuLyMotDong("XEM * 2026-11-01").startsWith("Có 1 khoản:"));
        assertTrue(xuLy.xuLyMotDong("XEM 2026-11-01 *").startsWith("Có 1 khoản:"));
    }

    @Test
    @DisplayName("XEM với ngày sai bị từ chối")
    void xemNgaySai() {
        String phanHoi = xuLy.xuLyMotDong("XEM 2026-13-01 2026-11-15");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(phanHoi.contains("ngày"), phanHoi));
    }

    @Test
    @DisplayName("XEM chỉ có một mốc ngày là sai cú pháp")
    void xemThieuMotMocNgay() {
        String phanHoi = xuLy.xuLyMotDong("XEM 2026-11-01");

        assertTrue(phanHoi.startsWith("LỖI:"), phanHoi);
    }

    // ---------- TONG ----------

    @Test
    @DisplayName("TONG chỉ cộng khoản CHI của đúng tháng, bỏ qua khoản THU")
    void tongThang() {
        xuLy.xuLyMotDong("GHI CHI AN_UONG 1000000 2026-11-02 An");
        xuLy.xuLyMotDong("GHI CHI DI_LAI 2250000 2026-11-03 Bình");
        xuLy.xuLyMotDong("GHI THU KHAC 9000000 2026-11-04 An");

        assertEquals("Tổng chi tháng 11/2026: 3.250.000 đồng", xuLy.xuLyMotDong("TONG 2026-11"));
    }

    @Test
    @DisplayName("TONG tháng chưa có khoản nào trả 0 đồng")
    void tongThangRong() {
        assertEquals("Tổng chi tháng 12/2026: 0 đồng", xuLy.xuLyMotDong("TONG 2026-12"));
    }

    @Test
    @DisplayName("TONG thiếu tham số hoặc sai định dạng bị từ chối")
    void tongSaiCuPhap() {
        assertAll(
                () -> assertTrue(xuLy.xuLyMotDong("TONG").startsWith("LỖI:")),
                () -> assertTrue(xuLy.xuLyMotDong("TONG thang-11").startsWith("LỖI:")),
                () -> assertTrue(xuLy.xuLyMotDong("TONG 2026-11 2026-12").startsWith("LỖI:")));
    }

    // ---------- SUA ----------

    @Test
    @DisplayName("SUA đổi được danh mục, tiền, ngày, người ghi, ghi chú; giữ mã và loại khoản")
    void suaHopLe() {
        xuLy.xuLyMotDong("GHI CHI AN_UONG 1000000 2026-11-02 Me an sang");

        String phanHoi = xuLy.xuLyMotDong("SUA 1 KHAC 2500000 2026-11-20 Bo tien dien");

        KhoanChi sau = so.timTheoId(1).orElseThrow();
        assertAll(
                () -> assertEquals("Đã sửa khoản #1", phanHoi),
                () -> assertEquals(LoaiGiaoDich.CHI, sau.loai()),
                () -> assertEquals(DanhMuc.KHAC, sau.danhMuc()),
                () -> assertEquals(2_500_000, sau.soTien()),
                () -> assertEquals(LocalDate.parse("2026-11-20"), sau.ngay()),
                () -> assertEquals("Bo", sau.nguoiGhi()),
                () -> assertEquals("tien dien", sau.ghiChu()),
                () -> assertEquals(1, so.xem(null, null, null, null).size()));
    }

    @Test
    @DisplayName("SUA mã khoản không tồn tại bị từ chối")
    void suaIdKhongTonTai() {
        String phanHoi = xuLy.xuLyMotDong("SUA 99 AN_UONG 1000 2026-11-02 An");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(phanHoi.contains("không tìm thấy"), phanHoi));
    }

    @Test
    @DisplayName("SUA thiếu trường bị từ chối và không đổi dữ liệu cũ")
    void suaThieuTruong() {
        xuLy.xuLyMotDong("GHI CHI AN_UONG 1000000 2026-11-02 Me");

        String phanHoi = xuLy.xuLyMotDong("SUA 1 AN_UONG 1000");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(phanHoi.contains("thiếu"), phanHoi),
                () -> assertEquals(1_000_000, so.timTheoId(1).orElseThrow().soTien()));
    }

    @Test
    @DisplayName("SUA mã khoản không phải số bị từ chối")
    void suaIdKhongPhaiSo() {
        String phanHoi = xuLy.xuLyMotDong("SUA mot CHI AN_UONG 1000 2026-11-02 An");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(phanHoi.contains("mã khoản"), phanHoi));
    }

    @Test
    @DisplayName("SUA danh mục không tồn tại bị từ chối và dữ liệu cũ giữ nguyên")
    void suaDanhMucLa() {
        xuLy.xuLyMotDong("GHI CHI AN_UONG 1000000 2026-11-02 Me");

        String phanHoi = xuLy.xuLyMotDong("SUA 1 AN_CHOI 1000 2026-11-02 An");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(phanHoi.contains("danh mục"), phanHoi),
                () -> assertEquals(DanhMuc.AN_UONG, so.timTheoId(1).orElseThrow().danhMuc()));
    }

    // ---------- XOA ----------

    @Test
    @DisplayName("XOA xoá đúng khoản theo mã, các khoản khác còn nguyên")
    void xoaHopLe() {
        xuLy.xuLyMotDong("GHI CHI AN_UONG 1000 2026-11-02 Me");
        xuLy.xuLyMotDong("GHI CHI DI_LAI 2000 2026-11-03 Bo");

        String phanHoi = xuLy.xuLyMotDong("XOA 1");

        List<KhoanChi> con = so.xem(null, null, null, null);
        assertAll(
                () -> assertEquals("Đã xóa khoản #1", phanHoi),
                () -> assertEquals(1, con.size()),
                () -> assertEquals(2, con.get(0).id()));
    }

    @Test
    @DisplayName("XOA mã khoản không tồn tại bị từ chối")
    void xoaIdKhongTonTai() {
        String phanHoi = xuLy.xuLyMotDong("XOA 99");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(phanHoi.contains("không tìm thấy"), phanHoi));
    }

    @Test
    @DisplayName("XOA sai cú pháp bị từ chối")
    void xoaSaiCuPhap() {
        assertAll(
                () -> assertTrue(xuLy.xuLyMotDong("XOA").startsWith("LỖI:")),
                () -> assertTrue(xuLy.xuLyMotDong("XOA 1 2").startsWith("LỖI:")));
    }

    @Test
    @DisplayName("XOA mã khoản không phải số bị từ chối")
    void xoaIdKhongPhaiSo() {
        String phanHoi = xuLy.xuLyMotDong("XOA mot");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(phanHoi.contains("mã khoản"), phanHoi));
    }

    // ---------- TONGDM / TONGNGUOI ----------

    @Test
    @DisplayName("TONGDM cộng chi theo từng danh mục, bỏ khoản THU và danh mục rỗng")
    void tongTheoDanhMuc() {
        xuLy.xuLyMotDong("GHI CHI AN_UONG 100000 2026-11-02 Me");
        xuLy.xuLyMotDong("GHI CHI AN_UONG 50000 2026-11-03 Bo");
        xuLy.xuLyMotDong("GHI CHI DI_LAI 30000 2026-11-04 Bo");
        xuLy.xuLyMotDong("GHI THU KHAC 900000 2026-11-05 Me");

        String phanHoi = xuLy.xuLyMotDong("TONGDM 2026-11");

        assertAll(
                () -> assertTrue(phanHoi.contains("Ăn uống"), phanHoi),
                () -> assertTrue(phanHoi.contains("150.000"), phanHoi),
                () -> assertTrue(phanHoi.contains("Đi lại"), phanHoi),
                () -> assertTrue(phanHoi.contains("30.000"), phanHoi),
                () -> assertFalse(phanHoi.contains("900.000"), phanHoi));
    }

    @Test
    @DisplayName("TONGDM tháng không có khoản chi nào thì báo rỗng, không ném lỗi")
    void tongTheoDanhMucRong() {
        String phanHoi = xuLy.xuLyMotDong("TONGDM 2026-11");

        assertAll(
                () -> assertFalse(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(phanHoi.contains("không có khoản chi"), phanHoi));
    }

    @Test
    @DisplayName("TONGDM tháng sai định dạng bị từ chối")
    void tongTheoDanhMucSaiThang() {
        assertAll(
                () -> assertTrue(xuLy.xuLyMotDong("TONGDM").startsWith("LỖI:")),
                () -> assertTrue(xuLy.xuLyMotDong("TONGDM 2026-13").startsWith("LỖI:")),
                () -> assertTrue(xuLy.xuLyMotDong("TONGDM 11-2026").startsWith("LỖI:")));
    }

    @Test
    @DisplayName("TONGNGUOI cộng chi theo từng người ghi trong tháng")
    void tongTheoNguoi() {
        xuLy.xuLyMotDong("GHI CHI AN_UONG 100000 2026-11-02 Me");
        xuLy.xuLyMotDong("GHI CHI DI_LAI 40000 2026-11-03 Me");
        xuLy.xuLyMotDong("GHI CHI KHAC 60000 2026-11-04 Bo");

        String phanHoi = xuLy.xuLyMotDong("TONGNGUOI 2026-11");

        assertAll(
                () -> assertTrue(phanHoi.contains("Me"), phanHoi),
                () -> assertTrue(phanHoi.contains("140.000"), phanHoi),
                () -> assertTrue(phanHoi.contains("Bo"), phanHoi),
                () -> assertTrue(phanHoi.contains("60.000"), phanHoi));
    }

    // ---------- NGANSACH ----------

    @Test
    @DisplayName("NGANSACH đặt hạn mức rồi xem lại được trạng thái chi tiêu")
    void datVaXemNganSach() {
        xuLy.xuLyMotDong("GHI CHI AN_UONG 120000 2026-11-02 Me");

        String dat = xuLy.xuLyMotDong("NGANSACH 2026-11 100000");
        String xem = xuLy.xuLyMotDong("NGANSACH 2026-11");

        assertAll(
                () -> assertEquals("Đã đặt ngân sách tháng 11/2026: 100.000 đồng", dat),
                () -> assertTrue(xem.contains("100.000"), xem),
                () -> assertTrue(xem.contains("120.000"), xem),
                () -> assertTrue(xem.contains("vượt 20.000"), xem));
    }

    @Test
    @DisplayName("NGANSACH chỉ có tháng nghĩa là xem, tháng chưa đặt báo rõ")
    void xemNganSachChuaDat() {
        String phanHoi = xuLy.xuLyMotDong("NGANSACH 2026-09");

        assertAll(
                () -> assertFalse(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(phanHoi.contains("chưa đặt"), phanHoi));
    }

    @Test
    @DisplayName("NGANSACH hạn mức không dương hoặc sai cú pháp bị từ chối")
    void nganSachSaiCuPhap() {
        assertAll(
                () -> assertTrue(xuLy.xuLyMotDong("NGANSACH").startsWith("LỖI:")),
                () -> assertTrue(xuLy.xuLyMotDong("NGANSACH 2026-11 0").startsWith("LỖI:")),
                () -> assertTrue(xuLy.xuLyMotDong("NGANSACH 2026-11 -5").startsWith("LỖI:")),
                () -> assertTrue(xuLy.xuLyMotDong("NGANSACH 2026-11 abc").startsWith("LỖI:")),
                () -> assertTrue(xuLy.xuLyMotDong("NGANSACH 2026-11 1000 2000").startsWith("LỖI:")));
    }

    @Test
    @DisplayName("GHI cảnh báo ngay khi khoản vừa ghi làm vượt ngân sách tháng")
    void ghiCanhBaoVuotNganSach() {
        xuLy.xuLyMotDong("NGANSACH 2026-11 100000");

        String phanHoi = xuLy.xuLyMotDong("GHI CHI AN_UONG 150000 2026-11-02 Me");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("Đã ghi khoản #1"), phanHoi),
                () -> assertTrue(phanHoi.contains("vượt ngân sách"), phanHoi),
                () -> assertTrue(phanHoi.contains("50.000"), phanHoi));
    }

    @Test
    @DisplayName("Tháng chưa đặt ngân sách thì GHI bị từ chối, chưa ghi gì vào sổ")
    void ghiBiTuChoiKhiChuaDatNganSach() {
        String phanHoi = xuLy.xuLyMotDong("GHI CHI AN_UONG 50000 2026-09-02 Me");

        assertAll(
                () -> assertTrue(phanHoi.startsWith("LỖI:"), phanHoi),
                () -> assertTrue(phanHoi.contains("chưa đặt ngân sách"), phanHoi),
                () -> assertTrue(phanHoi.contains("NGANSACH 2026-09"), phanHoi),
                () -> assertTrue(so.xem(null, null, null, null).isEmpty()));
    }

    @Test
    @DisplayName("GHI không cảnh báo khi còn trong hạn mức tháng")
    void ghiKhongCanhBaoKhiConTrongHanMuc() {
        xuLy.xuLyMotDong("NGANSACH 2026-11 100000");
        String conHan = xuLy.xuLyMotDong("GHI CHI AN_UONG 40000 2026-11-03 Bo");

        assertAll(
                () -> assertTrue(conHan.startsWith("Đã ghi khoản #"), conHan),
                () -> assertFalse(conHan.contains("vượt ngân sách"), conHan));
    }

    // ---------- BAOCAO ----------

    @Test
    @DisplayName("BAOCAO in báo cáo tháng và ghi ra tệp trong thư mục dữ liệu")
    void baoCaoThang() throws Exception {
        xuLy.xuLyMotDong("GHI CHI AN_UONG 120000 2026-11-02 Me");
        xuLy.xuLyMotDong("NGANSACH 2026-11 100000");

        String phanHoi = xuLy.xuLyMotDong("BAOCAO 2026-11");

        Path tep = thuMuc.resolve("bao-cao-2026-11.txt");
        assertAll(
                () -> assertTrue(phanHoi.contains("BÁO CÁO CHI TIÊU THÁNG 11/2026"), phanHoi),
                () -> assertTrue(phanHoi.contains("Tổng chi: 120.000 đồng"), phanHoi),
                () -> assertTrue(phanHoi.contains("vượt 20.000"), phanHoi),
                () -> assertTrue(java.nio.file.Files.exists(tep), "chưa ghi tệp báo cáo"),
                () -> assertTrue(java.nio.file.Files.readString(tep).contains("Ăn uống")));
    }

    @Test
    @DisplayName("BAOCAO thiếu tháng hoặc tháng sai bị từ chối")
    void baoCaoSaiCuPhap() {
        assertAll(
                () -> assertTrue(xuLy.xuLyMotDong("BAOCAO").startsWith("LỖI:")),
                () -> assertTrue(xuLy.xuLyMotDong("BAOCAO 2026-11 12").startsWith("LỖI:")),
                () -> assertTrue(xuLy.xuLyMotDong("BAOCAO 2026-13").startsWith("LỖI:")));
    }

    // ---------- lệnh khác ----------

    @Test
    @DisplayName("Lệnh lạ và dòng rỗng bị từ chối nhưng không ném ngoại lệ")
    void lenhLa() {
        assertAll(
                () -> assertTrue(xuLy.xuLyMotDong("ABC").startsWith("LỖI:")),
                () -> assertTrue(xuLy.xuLyMotDong("").startsWith("LỖI:")),
                () -> assertTrue(xuLy.xuLyMotDong("   ").startsWith("LỖI:")),
                () -> assertTrue(xuLy.xuLyMotDong(null).startsWith("LỖI:")));
    }

    @Test
    @DisplayName("GHI chưa đủ trường thì thông điệp nói rõ thiếu gì")
    void thongDiepThieuTruongCoTenTruong() {
        assertTrue(xuLy.xuLyMotDong("GHI CHI AN_UONG 1000").contains("ngày"));
    }

    @Test
    @DisplayName("THOAT được nhận diện để máy chủ đóng kết nối")
    void thoat() {
        assertAll(
                () -> assertEquals("Tạm biệt", xuLy.xuLyMotDong("THOAT")),
                () -> assertTrue(xuLy.laThoat("thoát")),
                () -> assertTrue(xuLy.laThoat("THOAT")),
                () -> assertFalse(xuLy.laThoat("XEM")));
    }
}
