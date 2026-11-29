package ajp201.de04.model;

/**
 * Cách diễn đạt thất bại dùng chung cho toàn hệ: thành công mang giá trị, thất bại mang thông điệp.
 * Mọi phép nghiệp vụ đều trả về kiểu này; Optional chỉ dùng cho truy vấn "không tìm thấy".
 * Phục vụ F01, F02, F03, F09, F10, F11.
 */
public sealed interface KetQua<T> permits KetQua.Ok, KetQua.Loi {

    /** Thành công, kèm giá trị kết quả. */
    record Ok<T>(T giaTri) implements KetQua<T> {
    }

    /** Thất bại, kèm thông điệp tiếng Việt nói rõ lý do. */
    record Loi<T>(String thongDiep) implements KetQua<T> {
    }
}
