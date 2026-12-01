# Đề 04 — Sổ chi tiêu dùng chung của một gia đình

Bài tập lớn môn AJP201. Ứng dụng cho phép các thành viên trong gia đình cùng ghi, sửa, xoá và tra cứu
các khoản thu/chi qua mạng TCP; số liệu được tổng hợp theo tháng, theo danh mục, theo người ghi;
ngân sách tháng được cảnh báo khi chi vượt; cuối mỗi ngày luồng nền tự xuất báo cáo ra tệp.

**Trạng thái:** hoàn thành 13/13 chức năng F01–F13. Toàn bộ kiểm thử tự động đạt (172 test), chạy lặp
5 lần liên tiếp đều đạt — xem `docs/ket-qua-kiem-thu.txt`.

- Danh sách chức năng: `docs/danh-sach-chuc-nang.md`
- Sơ đồ: `docs/so-do/`

## Yêu cầu môi trường

- JDK 17 trở lên (đang dùng JDK 21 Temurin). Kiểm tra: `javac -version`
- Không cần Maven/Gradle. Không thư viện ngoài; chỉ JUnit Jupiter cho phần kiểm thử,
  dùng tệp `lib/junit-platform-console-standalone-6.1.3.jar` (đã có sẵn trong `lib/`).
  Bản 6.x giữ nguyên gói `org.junit.jupiter.api` của JUnit 5 nên mã kiểm thử không đổi.
- Chạy lệnh dưới đây tại thư mục gốc dự án.

## Cây thư mục

```
sổ_chi_tiêu/
├── src/ajp201/de04/
│   ├── model/       LoaiGiaoDich, DanhMuc (enum) · KhoanChi, NganSach (record) · KetQua
│   ├── nghiepvu/    SoChiTieu (F01–F09, F13) · BaoCao (F10) · DichVuNen (F12)
│   ├── luutru/      LuuTruCsv (F05, F10) · LoiLuuTru (ngoại lệ tự định nghĩa)
│   ├── mang/        MayChuTcp, XuLyLenh (F11)
│   └── giaodien/    ClientTcp (F11)
├── test/ajp201/de04/   kiểm thử JUnit Jupiter (172 test)
├── lib/                junit-platform-console-standalone-6.1.3.jar
├── bin/                đầu ra .class, không commit
├── data/               so.csv, ngan-sach.csv, bao-cao-YYYY-MM.txt
├── docs/               danh-sach-chuc-nang.md, so-do/, ket-qua-kiem-thu.txt
├── kiemthu.bat         chạy toàn bộ kiểm thử bằng một lệnh
└── README.md
```

## Biên dịch

bash / Git Bash:

```bash
mkdir -p bin
javac -encoding UTF-8 -d bin $(find src -name "*.java")
```

Windows cmd:

```bat
if not exist bin mkdir bin
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d bin @sources.txt
```

## Chạy

Mở hai cửa sổ dòng lệnh tại thư mục gốc.

Cửa sổ 1 — máy chủ (tham số là cổng):

```bash
chcp 65001
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
java -cp bin ajp201.de04.mang.MayChuTcp 9000
```

Cửa sổ 2 — client:

```bash
chcp 65001
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
java -cp bin ajp201.de04.giaodien.ClientTcp localhost 9000
```

Trên Windows, nếu tiếng Việt hiện thành ký tự rác (`M├íy chß╗º`), gõ `chcp 65001` trong mỗi cửa sổ trước khi chạy —
console đang ở bảng mã 437. Đây chỉ là lỗi hiển thị, dữ liệu ghi ra tệp vẫn đúng UTF-8.

## Cú pháp lệnh của client

Thứ tự làm việc: **đặt ngân sách tháng → ghi thu chi → xem, tổng hợp, báo cáo**.
Tháng chưa đặt ngân sách thì `GHI`/`SUA` bị từ chối (xem lệnh `NGANSACH`).

| Lệnh | Dạng đầy đủ | Ý nghĩa |
|---|---|---|
| `NGANSACH` | `NGANSACH <yyyy-MM> <hạn mức>` | **Bắt buộc làm trước**: đặt hạn mức chi cho tháng |
| `NGANSACH` | `NGANSACH <yyyy-MM>` | Xem ngân sách, đã chi và trạng thái của tháng |
| `GHI` | `GHI <THU\|CHI> <DANH_MUC> <SỐ_TIỀN> <yyyy-MM-dd> <NGƯỜI_GHI> [GHI_CHÚ]` | Thêm một khoản, trả về id vừa cấp (cảnh báo nếu vượt hạn mức) |
| `SUA` | `SUA <id> <DANH_MUC> <SỐ_TIỀN> <yyyy-MM-dd> <NGƯỜI_GHI> [GHI_CHÚ]` | Sửa nội dung một khoản theo id (giữ nguyên THU/CHI) |
| `XOA` | `XOA <id>` | Xoá một khoản theo id |
| `XEM` | `XEM [<từ ngày> <đến ngày>]` | Liệt kê khoản trong khoảng ngày, mới nhất trước; bỏ trống = tất cả, `*` = không giới hạn đầu đó |
| `TONG` | `TONG <yyyy-MM>` | Tổng chi của tháng |
| `TONGDM` | `TONGDM <yyyy-MM>` | Tổng chi theo từng danh mục trong tháng |
| `TONGNGUOI` | `TONGNGUOI <yyyy-MM>` | Tổng chi theo từng người ghi trong tháng |
| `BAOCAO` | `BAOCAO <yyyy-MM>` | In báo cáo tháng và ghi `data/bao-cao-YYYY-MM.txt` |
| `THOAT` | `THOAT` (hoặc `THOÁT`) | Đóng kết nối |

Danh mục hợp lệ: `AN_UONG`, `DI_LAI`, `HOC_TAP`, `Y_TE`, `GIA_DINH`, `GIAI_TRI`, `KHAC`.

Ví dụ:

```
NGANSACH 2026-11 2000000
NGANSACH 2026-11
GHI CHI AN_UONG 120000 2026-11-28 Hào đi chợ
SUA 1 KHAC 150000 2026-11-28 Hào sửa lại số tiền
XOA 2
XEM 2026-11-01 2026-11-30
XEM
TONG 2026-11
TONGDM 2026-11
TONGNGUOI 2026-11
BAOCAO 2026-11
THOAT
```

## Dữ liệu

- `data/so.csv` — sổ chi tiêu, ghi lại sau mỗi lần thêm/sửa/xoá.
- `data/ngan-sach.csv` — hạn mức theo tháng.
- `data/bao-cao-YYYY-MM.txt` — báo cáo do luồng nền sinh ra lúc 23:55 mỗi ngày,
  hoặc do lệnh `BAOCAO` xuất ngay.

Tệp chưa tồn tại được coi là sổ rỗng; chương trình tự tạo khi ghi lần đầu.
Các tệp dữ liệu không được commit (xem `.gitignore`).

## Quy ước chung

- Cách diễn đạt thất bại dùng chung: `sealed interface KetQua<T>` với `Ok`/`Loi`.
  `Optional` chỉ dùng cho truy vấn "không tìm thấy".
- Tầng `nghiepvu` không import `mang` hay `giaodien`, nhờ vậy kiểm thử được độc lập.
- Mọi luồng tệp và socket đóng bằng try-with-resources.
- Chỉ dùng kỹ thuật có trong slide chương 1–6.

## Kiểm thử

Biên dịch cả `src/` và `test/` (cần `-cp` trỏ tới tệp jar JUnit):

```bash
javac -encoding UTF-8 -cp "lib/junit-platform-console-standalone-6.1.3.jar" -d bin $(find src test -name "*.java")
```

Chạy toàn bộ kiểm thử:

```bash
java -jar lib/junit-platform-console-standalone-6.1.3.jar execute -cp bin --scan-class-path
```

Chạy một lớp cụ thể:

```bash
java -jar lib/junit-platform-console-standalone-6.1.3.jar execute -cp bin --select-class ajp201.de04.model.KhoanChiTest
```

Windows cmd:

```bat
dir /s /b src\*.java test\*.java > sources.txt
javac -encoding UTF-8 -cp "lib\junit-platform-console-standalone-6.1.3.jar" -d bin @sources.txt
java -jar lib\junit-platform-console-standalone-6.1.3.jar execute -cp bin --scan-class-path
```

## Một lệnh kiểm thử

```bat
.\kiemthu.bat
```

Tệp này xoá `bin/`, biên dịch lại toàn bộ `src/` và `test/`, chạy JUnit 5 **5 lần** (đề 04 là đề đa luồng),
ghi chi tiết từng lần ra `docs/ket-qua-kiem-thu.txt` và in dòng tổng kết `ĐẠT`/`HỎNG` ở cuối.
Nếu có phép thử hỏng, tệp trả mã thoát khác 0.

Kết quả hiện tại: 172/172 test đạt, cả 5 lần chạy đều `ĐẠT`.

## Đóng gói jar

```bat
jar --create --file so-chi-tieu.jar --main-class ajp201.de04.mang.MayChuTcp -C bin .
```

Chạy từ jar (tham số là cổng, giống chạy bằng `-cp bin`):

```bash
java -jar so-chi-tieu.jar 9000
java -cp so-chi-tieu.jar ajp201.de04.giaodien.ClientTcp localhost 9000
```
