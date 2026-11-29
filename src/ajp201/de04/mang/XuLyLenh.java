package ajp201.de04.mang;

import ajp201.de04.nghiepvu.SoChiTieu;

/**
 * Tách một dòng lệnh nhận từ client thành lệnh và tham số, gọi nghiệp vụ, rồi định dạng câu trả lời.
 * Ba lệnh của đề: GHI, XEM, TONG.
 * Phục vụ F11 (máy chủ TCP đa luồng).
 */
public class XuLyLenh {

    private final SoChiTieu soChiTieu;

    public XuLyLenh(SoChiTieu soChiTieu) {
        this.soChiTieu = soChiTieu;
    }

    /** Nhận đúng một dòng lệnh, trả về văn bản phản hồi (nhiều dòng ngăn bằng '\n'). */
    public String xuLyMotDong(String dong) {
        throw new UnsupportedOperationException("F11: chưa cài đặt");
    }
}
