package ajp201.de04.luutru;

import ajp201.de04.model.KhoanChi;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;

/**
 * Đọc và ghi sổ chi tiêu, ngân sách, báo cáo bằng tệp văn bản/CSV.
 * Mọi luồng tệp đều đóng bằng try-with-resources; tệp chưa có thì coi như rỗng.
 * Phục vụ F05 (lưu/đọc CSV) và F10 (xuất báo cáo ra tệp văn bản).
 */
public class LuuTruCsv {

    public List<KhoanChi> docSoChiTieu(String duongDan) throws LoiLuuTru {
        throw new UnsupportedOperationException("F05: chưa cài đặt");
    }

    public void ghiSoChiTieu(String duongDan, List<KhoanChi> cacKhoan) throws LoiLuuTru {
        throw new UnsupportedOperationException("F05: chưa cài đặt");
    }

    public Map<YearMonth, Double> docNganSach(String duongDan) throws LoiLuuTru {
        throw new UnsupportedOperationException("F05: chưa cài đặt");
    }

    public void ghiNganSach(String duongDan, Map<YearMonth, Double> bangNganSach) throws LoiLuuTru {
        throw new UnsupportedOperationException("F05: chưa cài đặt");
    }

    public void ghiVanBan(String duongDan, String noiDung) throws LoiLuuTru {
        throw new UnsupportedOperationException("F10: chưa cài đặt");
    }
}
