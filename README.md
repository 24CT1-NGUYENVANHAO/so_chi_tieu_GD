# Đề 04 — Sổ chi tiêu dùng chung của một gia đình

Bài tập lớn môn AJP201. Ứng dụng cho phép các thành viên trong gia đình cùng ghi, sửa, xoá và tra cứu
các khoản thu/chi qua mạng TCP; số liệu được tổng hợp theo tháng, theo danh mục, theo người ghi;
ngân sách tháng được cảnh báo khi chi vượt; cuối mỗi ngày luồng nền tự xuất báo cáo ra tệp.

**Trạng thái:** bộ khung (Bước 2). Các lớp đã có trường và chữ ký hàm, thân hàm còn ném
`UnsupportedOperationException`. Logic được cài dần ở Bước 5 theo thứ tự F01 → F13.

- Danh sách chức năng: `docs/danh-sach-chuc-nang.md`
- Sơ đồ: `docs/so-do/`

## Yêu cầu môi trường

- JDK 17 trở lên (đang dùng JDK 21 Temurin). Kiểm tra: `javac -version`
- Không cần Maven/Gradle. Không thư viện ngoài, chỉ JUnit 5 cho phần kiểm thử.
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
├── test/ajp201/de04/   kiểm thử JUnit 5 (điền ở Bước 4–5)
├── lib/                junit-platform-console-standalone.jar (thêm ở Bước 4)
├── bin/                đầu ra .class, không commit
├── data/               so-chi-tieu.csv, ngan-sach.csv, bao-cao-YYYY-MM.txt
├── docs/               danh-sach-chuc-nang.md, so-do/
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
java -cp bin ajp201.de04.mang.MayChuTcp 9000
```

Cửa sổ 2 — client:

```bash
java -cp bin ajp201.de04.giaodien.ClientTcp localhost 9000
```

## Cú pháp lệnh của client

| Lệnh | Dạng đầy đủ | Ý nghĩa |
|---|---|---|
| `GHI` | `GHI <THU\|CHI> <DANH_MUC> <SỐ_TIỀN> <yyyy-MM-dd> <NGƯỜI_GHI> [GHI_CHÚ]` | Thêm một khoản, trả về id vừa cấp |
| `XEM` | `XEM <yyyy-MM> [DANH_MUC] [NGƯỜI_GHI]` | Liệt kê khoản trong tháng, mới nhất trước |
| `TONG` | `TONG <yyyy-MM>` | Tổng chi tháng, tổng theo danh mục, cảnh báo ngân sách |
| `THOAT` | `THOAT` | Đóng kết nối |

Danh mục hợp lệ: `AN_UONG`, `DI_LAI`, `HOC_TAP`, `Y_TE`, `GIA_DINH`, `GIAI_TRI`, `KHAC`.

Ví dụ:

```
GHI CHI AN_UONG 120000 2026-11-28 Hào đi chợ
XEM 2026-11 AN_UONG
TONG 2026-11
```

## Dữ liệu

- `data/so-chi-tieu.csv` — sổ chi tiêu, ghi lại sau mỗi lần thêm/sửa/xoá.
- `data/ngan-sach.csv` — hạn mức theo tháng.
- `data/bao-cao-YYYY-MM.txt` — báo cáo do luồng nền sinh ra.

Tệp chưa tồn tại được coi là sổ rỗng; chương trình tự tạo khi ghi lần đầu.
Các tệp dữ liệu không được commit (xem `.gitignore`).

## Quy ước chung

- Cách diễn đạt thất bại dùng chung: `sealed interface KetQua<T>` với `Ok`/`Loi`.
  `Optional` chỉ dùng cho truy vấn "không tìm thấy".
- Tầng `nghiepvu` không import `mang` hay `giaodien`, nhờ vậy kiểm thử được độc lập.
- Mọi luồng tệp và socket đóng bằng try-with-resources.
- Chỉ dùng kỹ thuật có trong slide chương 1–6.

## Kiểm thử

Chưa có. Ở Bước 4–6 sẽ thêm `lib/junit-platform-console-standalone.jar` và `kiemthu.bat`;
kết quả ghi ra `docs/ket-qua-kiem-thu.txt`, dòng cuối là `ĐẠT` hoặc `HỎNG`.
