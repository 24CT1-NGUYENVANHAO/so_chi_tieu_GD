package ajp201.de04.nghiepvu;

import ajp201.de04.luutru.LoiLuuTru;
import ajp201.de04.luutru.LuuTruCsv;
import ajp201.de04.model.KhoanChi;

import java.util.List;

/**
 * Bản giả của tầng lưu trữ dùng chung cho test nghiệp vụ F01–F03.
 * Ghi nhận lời gọi để kiểm chứng "lưu ngay" mà chưa cần F05 cài xong.
 */
final class LuuTruGia extends LuuTruCsv {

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
