package ajp201.de04.model;

/**
 * Danh mục chi tiêu cố định của gia đình (kỹ thuật enum bắt buộc của đề 04).
 * Hằng số viết không dấu để an toàn khi ghi CSV; nhãn tiếng Việt dùng khi hiển thị.
 * Phục vụ F01 (ghi khoản) và F07 (tổng theo danh mục).
 */
public enum DanhMuc {
    AN_UONG("Ăn uống"),
    DI_LAI("Đi lại"),
    HOC_TAP("Học tập"),
    Y_TE("Y tế"),
    GIA_DINH("Gia đình"),
    GIAI_TRI("Giải trí"),
    KHAC("Khác");

    private final String nhan;

    DanhMuc(String nhan) {
        this.nhan = nhan;
    }

    /** Nhãn tiếng Việt để in ra màn hình và ghi báo cáo. */
    public String nhan() {
        return nhan;
    }
}
