package ajp201.de04.nghiepvu;

import ajp201.de04.luutru.LoiLuuTru;
import ajp201.de04.luutru.LuuTruCsv;
import ajp201.de04.model.KetQua;

import java.time.YearMonth;

/**
 * Dựng báo cáo tháng từ số liệu của SoChiTieu rồi ghi ra tệp văn bản.
 * Phục vụ F10 (xuất báo cáo tháng); DichVuNen gọi lại theo giờ hẹn.
 */
public class BaoCao {

    private final SoChiTieu soChiTieu;
    private final LuuTruCsv luuTru;

    public BaoCao(SoChiTieu soChiTieu, LuuTruCsv luuTru) {
        this.soChiTieu = soChiTieu;
        this.luuTru = luuTru;
    }

    /** Nội dung báo cáo dạng văn bản: tổng chi, theo danh mục, theo người, trạng thái ngân sách. */
    public String dungBaoCaoThang(YearMonth thang) {
        KetQua<String> ketQua = soChiTieu.taoBaoCao(thang);
        if (ketQua instanceof KetQua.Loi<String> loi) {
            return "Không thể tạo báo cáo: " + loi.thongDiep();
        }
        return ((KetQua.Ok<String>) ketQua).giaTri();
    }

    /** Dựng báo cáo rồi ghi ra duongDan; lỗi ghi tệp trả về Loi thay vì ném ra ngoài. */
    public KetQua<String> xuatRaTep(YearMonth thang, String duongDan) {
        if (thang == null) {
            return new KetQua.Loi<>("tháng không được để trống");
        }
        if (duongDan == null || duongDan.isBlank()) {
            return new KetQua.Loi<>("đường dẫn tệp không được để trống");
        }
        KetQua<String> baoCaoThang = soChiTieu.taoBaoCao(thang);
        if (baoCaoThang instanceof KetQua.Loi<String> loi) {
            return new KetQua.Loi<>(loi.thongDiep());
        }
        String noiDung = ((KetQua.Ok<String>) baoCaoThang).giaTri();
        try {
            luuTru.ghiVanBan(duongDan, noiDung);
        } catch (LoiLuuTru e) {
            return new KetQua.Loi<>(e.getMessage());
        }
        return new KetQua.Ok<>(noiDung);
    }
}
