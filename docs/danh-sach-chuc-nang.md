# Danh sách chức năng — Đề 04

**Tên đề:** Sổ chi tiêu dùng chung của một gia đình
**Nguồn:** `tai_lieu/main.pdf`, mục 2 (Nhóm A), đề 04.
**Phạm vi:** 12 chức năng lõi (F01–F12) + 1 chức năng mở rộng (F13).
**Cách diễn đạt thất bại dùng chung:** `sealed interface KetQua<T>` (`Ok`/`Loi`). `Optional` chỉ dùng cho truy vấn "không tìm thấy".

## Bảng chức năng

| Mã | Chức năng | Nguồn (đề 04) | Trường hợp biên | Kỹ thuật Java (chương) | Phụ thuộc | Người phụ trách |
|---|---|---|---|---|---|---|
| F01 | Ghi một khoản thu/chi: kiểm tra dữ liệu, cấp id, thêm vào sổ, lưu ngay | Ứng dụng mạng (GHI), Dữ liệu và Streams | số tiền ≤ 0; số tiền không hữu hạn; ngày tương lai; người ghi rỗng/chỉ khoảng trắng; danh mục null; ghi chú null; id tự tăng không trùng sau khi sửa/xoá | record, enum (Ch6); `java.time.LocalDate` (Ch6); `synchronized` (Ch4); `KetQua` (Ch6); try-with-resources khi lưu (Ch5) | F05 | TV1 |
| F02 | Sửa khoản theo id (danh mục, ngày, người ghi, số tiền, ghi chú) | Dữ liệu và Streams | id không tồn tại; sửa thành số tiền ≤ 0; sửa danh mục null; sửa khi khoản đã bị xoá; giữ nguyên id | record, `Optional` (Ch6); `synchronized` (Ch4); `KetQua` (Ch6) | F01 | TV1 |
| F03 | Xoá khoản theo id | Dữ liệu và Streams | id không tồn tại; xoá hai lần; tổng tháng phải giảm đúng; xoá khi luồng khác đang đọc | `Map.remove` (Ch3); `synchronized` (Ch4); `KetQua` (Ch6) | F01 | TV1 |
| F04 | Xem/tra cứu khoản: lọc theo khoảng ngày, danh mục, người ghi; sắp xếp mới nhất trước | Ứng dụng mạng (XEM), Dữ liệu và Streams | khoảng ngày đảo (từ > đến); không có kết quả → danh sách rỗng; lọc "tất cả" (null); người ghi có khoảng trắng thừa; hai khoản cùng ngày | Streams `filter`/`sorted` (Ch2); `Comparator` (Ch3); `List` (Ch3) | F01 | TV2 |
| F05 | Lưu/đọc sổ và ngân sách bằng CSV: tự tạo tệp khi chưa có, ghi an toàn, đọc lại đúng | Dữ liệu và Streams | tệp chưa tồn tại → sổ rỗng; ghi chú có dấu phẩy, ngoặc kép, xuống dòng; tiếng Việt UTF-8; tệp hỏng/thiếu cột; quyền ghi; ghi đè không làm mất dữ liệu cũ | try-with-resources (Ch5/6); `java.nio.file` (Ch6); `IOException` (Ch5); `List`/`Map` (Ch3) | F01 | TV2 |
| F06 | Tổng chi theo từng tháng, trả `TreeMap<YearMonth, List<KhoanChi>>` và tổng một tháng | Dữ liệu và Streams, Ứng dụng mạng (TONG) | tháng không có khoản → 0; chỉ tính loại CHI; tháng 13/0 không hợp lệ; nhiều năm; tháng rỗng vẫn có trong bản đồ nếu có ngân sách | `TreeMap<YearMonth, List>` (Ch3); `Collectors.summingDouble` (Ch2); `YearMonth` (Ch6) | F01 | TV2 |
| F07 | Tổng chi theo danh mục trong một tháng | Dữ liệu và Streams | tháng rỗng → map rỗng; nhiều khoản cùng danh mục; chỉ tính CHI; danh mục không có khoản không xuất hiện | `Collectors.groupingBy` + `summingDouble` (Ch2); enum (Ch6); `Map` (Ch3) | F06 | TV2 |
| F08 | Tổng chi theo người ghi trong một tháng | Dữ liệu và Streams | tháng rỗng → map rỗng; tên có khoảng trắng thừa được chuẩn hoá; phân biệt hoa/thường; chỉ tính CHI | `Collectors.groupingBy` + `summingDouble` (Ch2); `Map` (Ch3) | F06 | TV2 |
| F09 | Đặt ngân sách tháng và cảnh báo khi chi vượt | Dữ liệu và Streams | chưa đặt ngân sách → `Optional.empty`; ngân sách 0/âm; chi đúng bằng ngân sách (không vượt); vượt 1 đồng; đổi ngân sách giữa tháng | `Optional` (Ch6); `Map` (Ch3); `KetQua` (Ch6) | F06 | TV1 |
| F10 | Xuất báo cáo tháng: tổng chi, theo danh mục, theo người, trạng thái ngân sách; ghi ra tệp văn bản | Dữ liệu và Streams | tháng rỗng; chưa đặt ngân sách; tên người/tên danh mục tiếng Việt; ghi tệp lỗi | text block (Ch6); Streams (Ch2); `StringBuilder` (Ch1); try-with-resources (Ch6) | F06, F07, F08, F09 | TV2 |
| F11 | Máy chủ TCP đa luồng: nhiều thành viên ghi/xem/tổng cùng lúc bằng lệnh GHI, XEM, TONG | Ứng dụng mạng, Đồng thời | hai client ghi đồng thời; lệnh sai cú pháp; thiếu trường; số tiền không phải số; client ngắt giữa chừng; cổng bận; một client chậm không chặn client khác | `ServerSocket`, socket đa luồng (Ch5); `ExecutorService` (Ch4); `synchronized` (Ch4); `KetQua` (Ch6); try-with-resources (Ch5) | F01, F04, F06 | TV1 |
| F12 | Luồng nền cuối ngày: tự tổng hợp báo cáo và lưu tệp, không làm sập máy chủ | Đồng thời | chạy đúng giờ; lỗi ghi tệp không làm chết luồng chính; dừng máy chủ phải shutdown executor; chạy tay để kiểm thử; chạy hai lần không ghi đè sai | `ScheduledExecutorService` (Ch4); `try-with-resources`/`AutoCloseable` (Ch6); `java.time` (Ch6) | F10, F05 | TV1 |
| F13 | **Mở rộng:** ba tháng chi nhiều nhất và danh mục tăng nhanh nhất so với tháng trước | Mở rộng | ít hơn 3 tháng; tháng trước không có dữ liệu (không chia 0); tăng trưởng âm; hai danh mục bằng nhau | Streams `sorted`/`limit` (Ch2); `Comparator` (Ch3); `Optional` (Ch6) | F06, F07 | TV2 |

## Kỹ thuật bắt buộc của đề → nơi dùng

| Kỹ thuật (đề ghi) | Dùng ở | Chương |
|---|---|---|
| Enum danh mục | `model.DanhMuc`, `model.LoaiGiaoDich` | 6 |
| `TreeMap<YearMonth, List>` | `nghiepvu.SoChiTieu.theoThang()` | 3 |
| `Collectors.summingDouble` | F06, F07, F08 | 2 |
| `Optional` | `timTheoId`, `nganSachCua`, F13 | 6 |
| `synchronized` | `SoChiTieu` (ghi/sửa/xoá/đọc nhất quán) | 4 |
| `ScheduledExecutorService` | `nghiepvu.DichVuNen` | 4 |
| Socket đa luồng | `mang.MayChuTcp` + `ExecutorService` | 5 |

## Thứ tự thực hiện

F01 → F02 → F03 → F04 → F05 → F06 → F07 → F08 → F09 → F10 → F11 → F12 → F13.

Lý do: mô hình + ghi trước; sửa/xoá/xem là thao tác trên cùng sổ; lưu CSV trước khi làm thống kê để có dữ liệu tái lập; thống kê trước mạng vì lệnh `TONG` gọi thẳng nghiệp vụ; báo cáo trước luồng nền; mở rộng sau cùng.

## Ngoài phạm vi (không làm)

- Đăng nhập/phân quyền: đề chỉ nói "người ghi", không yêu cầu xác thực.
- Giao diện Swing: được phép nhưng không tính điểm; dùng client dòng lệnh.
- Cơ sở dữ liệu: đề chỉ yêu cầu tệp văn bản/CSV.
