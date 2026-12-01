package ajp201.de04.mang;

import ajp201.de04.model.DanhMuc;
import ajp201.de04.model.KetQua;
import ajp201.de04.model.KhoanChi;
import ajp201.de04.model.LoaiGiaoDich;
import ajp201.de04.nghiepvu.SoChiTieu;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Tách một dòng lệnh nhận từ client thành lệnh và tham số, gọi nghiệp vụ, rồi định dạng câu trả lời.
 * Các lệnh: GHI, SUA, XOA, XEM, TONG (và THOAT để đóng phiên).
 * Phục vụ F11 (máy chủ TCP đa luồng) và F03 (sửa), F05 (xoá).
 */
public class XuLyLenh {

    private static final String LOI = "LỖI: ";

    private final SoChiTieu soChiTieu;

    public XuLyLenh(SoChiTieu soChiTieu) {
        this.soChiTieu = soChiTieu;
    }

    /** Nhận đúng một dòng lệnh, trả về văn bản phản hồi (nhiều dòng ngăn bằng '\n'). */
    public String xuLyMotDong(String dong) {
        if (dong == null || dong.isBlank()) {
            return LOI + "lệnh trống, hãy gõ GHI / SUA / XOA / XEM / TONG / THOAT";
        }
        String[] phan = dong.trim().split("\\s+");
        if (laThoat(phan[0])) {
            return "Tạm biệt";
        }
        return switch (phan[0].toUpperCase(Locale.ROOT)) {
            case "GHI" -> xuLyGhi(phan);
            case "SUA" -> xuLySua(phan);
            case "XOA" -> xuLyXoa(phan);
            case "XEM" -> xuLyXem(phan);
            case "TONG" -> xuLyTong(phan);
            default -> LOI + "lệnh không hợp lệ: " + phan[0];
        };
    }

    /** Dòng có phải lệnh thoát (nhận cả "thoát" có dấu và "THOAT" không dấu). */
    public boolean laThoat(String dong) {
        if (dong == null) {
            return false;
        }
        String gon = dong.trim();
        return gon.equalsIgnoreCase("thoat") || gon.equalsIgnoreCase("thoát");
    }

    // ---------- GHI ----------

    private String xuLyGhi(String[] phan) {
        String[] tenTruong = {"loại giao dịch", "danh mục", "số tiền", "ngày", "người ghi"};
        for (int i = 0; i < tenTruong.length; i++) {
            if (phan.length < i + 2) {
                return LOI + "thiếu " + tenTruong[i]
                        + " — cú pháp: GHI <THU|CHI> <danh mục> <số tiền> <yyyy-MM-dd> <người ghi> [ghi chú]";
            }
        }

        LoaiGiaoDich loai;
        try {
            loai = LoaiGiaoDich.valueOf(phan[1].toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return LOI + "loại giao dịch không hợp lệ: " + phan[1] + " (chỉ nhận THU hoặc CHI)";
        }

        DanhMuc danhMuc;
        try {
            danhMuc = DanhMuc.valueOf(phan[2].toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return LOI + "danh mục không hợp lệ: " + phan[2];
        }

        double soTien;
        try {
            soTien = Double.parseDouble(phan[3]);
        } catch (NumberFormatException e) {
            return LOI + "số tiền không phải số: " + phan[3];
        }

        LocalDate ngay;
        try {
            ngay = LocalDate.parse(phan[4]);
        } catch (DateTimeParseException e) {
            return LOI + "ngày không hợp lệ (định dạng yyyy-MM-dd): " + phan[4];
        }

        String nguoiGhi = phan[5];
        String ghiChu = phan.length > 6 ? String.join(" ", Arrays.copyOfRange(phan, 6, phan.length)) : null;

        KetQua<Integer> ketQua = soChiTieu.ghi(loai, danhMuc, soTien, ngay, nguoiGhi, ghiChu);
        if (ketQua instanceof KetQua.Loi<Integer> loi) {
            return LOI + loi.thongDiep();
        }
        return "Đã ghi khoản #" + ((KetQua.Ok<Integer>) ketQua).giaTri();
    }

    // ---------- SUA ----------

    /** Sửa khoản theo mã. Giữ nguyên loại giao dịch (THU/CHI) vì nghiệp vụ chỉ cho đổi nội dung. */
    private String xuLySua(String[] phan) {
        String cuPhap = "SUA <id> <danh mục> <số tiền> <yyyy-MM-dd> <người ghi> [ghi chú]";
        String[] tenTruong = {"mã khoản", "danh mục", "số tiền", "ngày", "người ghi"};
        for (int i = 0; i < tenTruong.length; i++) {
            if (phan.length < i + 2) {
                return LOI + "thiếu " + tenTruong[i] + " — cú pháp: " + cuPhap;
            }
        }

        int id;
        try {
            id = Integer.parseInt(phan[1]);
        } catch (NumberFormatException e) {
            return LOI + "mã khoản không phải số: " + phan[1];
        }

        DanhMuc danhMuc;
        try {
            danhMuc = DanhMuc.valueOf(phan[2].toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return LOI + "danh mục không hợp lệ: " + phan[2];
        }

        double soTien;
        try {
            soTien = Double.parseDouble(phan[3]);
        } catch (NumberFormatException e) {
            return LOI + "số tiền không phải số: " + phan[3];
        }

        LocalDate ngay;
        try {
            ngay = LocalDate.parse(phan[4]);
        } catch (DateTimeParseException e) {
            return LOI + "ngày không hợp lệ (định dạng yyyy-MM-dd): " + phan[4];
        }

        String nguoiGhi = phan[5];
        String ghiChu = phan.length > 6 ? String.join(" ", Arrays.copyOfRange(phan, 6, phan.length)) : null;

        KetQua<KhoanChi> ketQua = soChiTieu.sua(id, danhMuc, soTien, ngay, nguoiGhi, ghiChu);
        if (ketQua instanceof KetQua.Loi<KhoanChi> loi) {
            return LOI + loi.thongDiep();
        }
        return "Đã sửa khoản #" + ((KetQua.Ok<KhoanChi>) ketQua).giaTri().id();
    }

    // ---------- XOA ----------

    private String xuLyXoa(String[] phan) {
        if (phan.length != 2) {
            return LOI + "XOA cần đúng một mã khoản: XOA <id>";
        }
        int id;
        try {
            id = Integer.parseInt(phan[1]);
        } catch (NumberFormatException e) {
            return LOI + "mã khoản không phải số: " + phan[1];
        }

        KetQua<KhoanChi> ketQua = soChiTieu.xoa(id);
        if (ketQua instanceof KetQua.Loi<KhoanChi> loi) {
            return LOI + loi.thongDiep();
        }
        return "Đã xóa khoản #" + id;
    }

    // ---------- XEM ----------

    private String xuLyXem(String[] phan) {
        LocalDate tuNgay = null;
        LocalDate denNgay = null;
        if (phan.length == 3) {
            try {
                tuNgay = "*".equals(phan[1]) ? null : LocalDate.parse(phan[1]);
                denNgay = "*".equals(phan[2]) ? null : LocalDate.parse(phan[2]);
            } catch (DateTimeParseException e) {
                return LOI + "ngày không hợp lệ (định dạng yyyy-MM-dd, hoặc * cho không giới hạn)";
            }
        } else if (phan.length != 1) {
            return LOI + "XEM chỉ nhận 0 hoặc 2 mốc ngày: XEM [<từ ngày> <đến ngày>]";
        }

        List<KhoanChi> cacKhoan = soChiTieu.xem(tuNgay, denNgay, null, null);
        if (cacKhoan.isEmpty()) {
            return "Không có khoản nào";
        }

        StringBuilder ketQua = new StringBuilder("Có ").append(cacKhoan.size()).append(" khoản:");
        for (KhoanChi khoan : cacKhoan) {
            ketQua.append('\n')
                    .append('#').append(khoan.id()).append("  ")
                    .append(khoan.loai().name()).append("  ")
                    .append(khoan.danhMuc().nhan()).append("  ")
                    .append(dinhDangTien(khoan.soTien())).append(" đồng  ")
                    .append(khoan.ngay()).append("  ")
                    .append(khoan.nguoiGhi());
            if (khoan.ghiChu() != null && !khoan.ghiChu().isBlank()) {
                ketQua.append("  (").append(khoan.ghiChu()).append(')');
            }
        }
        return ketQua.toString();
    }

    // ---------- TONG ----------

    private String xuLyTong(String[] phan) {
        if (phan.length != 2) {
            return LOI + "TONG cần đúng một tháng: TONG <yyyy-MM>";
        }
        YearMonth thang;
        try {
            thang = YearMonth.parse(phan[1]);
        } catch (DateTimeParseException e) {
            return LOI + "tháng không hợp lệ (định dạng yyyy-MM): " + phan[1];
        }
        return "Tổng chi tháng " + thang.getMonthValue() + "/" + thang.getYear() + ": "
                + dinhDangTien(soChiTieu.tongThang(thang)) + " đồng";
    }

    /** Định dạng tiền kiểu Việt Nam, giống phần báo cáo: nhóm bằng dấu chấm. */
    private static String dinhDangTien(double soTien) {
        DecimalFormatSymbols ky = new DecimalFormatSymbols(Locale.ROOT);
        ky.setGroupingSeparator('.');
        ky.setDecimalSeparator(',');
        return new DecimalFormat("#,##0.##", ky).format(soTien);
    }
}
