package ajp201.de04.nghiepvu;

import ajp201.de04.luutru.LoiLuuTru;
import ajp201.de04.luutru.LuuTruCsv;
import ajp201.de04.model.KhoanChi;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;

/**
 * Bản giả của tầng lưu trữ dùng chung cho test nghiệp vụ F01–F03, F09.
 * Ghi nhận lời gọi để kiểm chứng "lưu ngay" mà chưa cần F05 cài xong.
 */
final class LuuTruGia extends LuuTruCsv {

    List<KhoanChi> lanGhiCuoi = List.of();
    String duongDanGhiCuoi;
    int soLanGhi;
    boolean loiKhiGhi;

    Map<YearMonth, Double> lanGhiNganSachCuoi = Map.of();
    int soLanGhiNganSach;
    boolean loiKhiGhiNganSach;

    @Override
    public void ghiSoChiTieu(String duongDan, List<KhoanChi> cacKhoan) throws LoiLuuTru {
        soLanGhi++;
        if (loiKhiGhi) {
            throw new LoiLuuTru("đĩa đầy");
        }
        duongDanGhiCuoi = duongDan;
        lanGhiCuoi = List.copyOf(cacKhoan);
    }

    @Override
    public void ghiNganSach(String duongDan, Map<YearMonth, Double> bangNganSach) throws LoiLuuTru {
        soLanGhiNganSach++;
        if (loiKhiGhiNganSach) {
            throw new LoiLuuTru("đĩa đầy");
        }
        duongDanGhiCuoi = duongDan;
        lanGhiNganSachCuoi = Map.copyOf(bangNganSach);
    }
}
