package ajp201.de04.nghiepvu;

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
        throw new UnsupportedOperationException("F10: chưa cài đặt");
    }

    /** Dựng báo cáo rồi ghi ra duongDan; lỗi ghi tệp trả về Loi thay vì ném ra ngoài. */
    public KetQua<String> xuatRaTep(YearMonth thang, String duongDan) {
        throw new UnsupportedOperationException("F10: chưa cài đặt");
    }
}
