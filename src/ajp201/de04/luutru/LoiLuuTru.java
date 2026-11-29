package ajp201.de04.luutru;

/**
 * Ngoại lệ tự định nghĩa bắt buộc của đề: lỗi khi đọc/ghi tệp CSV.
 * Chỉ tầng lưu trữ ném ra; tầng nghiệp vụ bắt lại và đổi thành KetQua.Loi.
 * Phục vụ F05 (lưu/đọc sổ bằng CSV) và F10 (xuất báo cáo ra tệp).
 */
public class LoiLuuTru extends Exception {

    private static final long serialVersionUID = 1L;

    public LoiLuuTru(String thongDiep) {
        super(thongDiep);
    }

    public LoiLuuTru(String thongDiep, Throwable nguyenNhan) {
        super(thongDiep, nguyenNhan);
    }
}
