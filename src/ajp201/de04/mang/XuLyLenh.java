package ajp201.de04.mang;

import ajp201.de04.model.DanhMuc;
import ajp201.de04.model.KetQua;
import ajp201.de04.model.KhoanChi;
import ajp201.de04.model.LoaiGiaoDich;
import ajp201.de04.model.NganSach;
import ajp201.de04.nghiepvu.SoChiTieu;

import java.nio.file.Path;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Tách một dòng lệnh nhận từ client thành lệnh và tham số, gọi nghiệp vụ, rồi định dạng câu trả lời.
 * Các lệnh: GHI, SUA, XOA, XEM, TONG, TONGDM, TONGNGUOI, NGANSACH, BAOCAO (và THOAT để đóng phiên).
 * Phục vụ F11 (máy chủ TCP đa luồng), F03 (sửa), F05 (xoá), F07 (tổng theo danh mục),
 * F08 (tổng theo người), F09 (ngân sách) và F10 (xuất báo cáo).
 */
public class XuLyLenh {

    private static final String LOI = "LỖI: ";

    private final SoChiTieu soChiTieu;
    private final String thuMucBaoCao;

    public XuLyLenh(SoChiTieu soChiTieu) {
        this(soChiTieu, "data");
    }

    /** @param thuMucBaoCao thư mục chứa tệp báo cáo do lệnh BAOCAO sinh ra. */
    public XuLyLenh(SoChiTieu soChiTieu, String thuMucBaoCao) {
        this.soChiTieu = soChiTieu;
        this.thuMucBaoCao = thuMucBaoCao == null || thuMucBaoCao.isBlank() ? "data" : thuMucBaoCao;
    }

    /** Nhận đúng một dòng lệnh, trả về văn bản phản hồi (nhiều dòng ngăn bằng '\n'). */
    public String xuLyMotDong(String dong) {
        if (dong == null || dong.isBlank()) {
            return LOI + "lệnh trống, hãy gõ GHI / SUA / XOA / XEM / TONG / TONGDM / TONGNGUOI / NGANSACH / BAOCAO / THOAT";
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
            case "TONGDM" -> xuLyTongDanhMuc(phan);
            case "TONGNGUOI" -> xuLyTongNguoi(phan);
            case "NGANSACH" -> xuLyNganSach(phan);
            case "BAOCAO" -> xuLyBaoCao(phan);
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

        String chuaCoNganSach = batBuocNganSach(YearMonth.from(ngay));
        if (chuaCoNganSach != null) {
            return chuaCoNganSach;
        }

        KetQua<Integer> ketQua = soChiTieu.ghi(loai, danhMuc, soTien, ngay, nguoiGhi, ghiChu);
        if (ketQua instanceof KetQua.Loi<Integer> loi) {
            return LOI + loi.thongDiep();
        }
        return "Đã ghi khoản #" + ((KetQua.Ok<Integer>) ketQua).giaTri() + canhBaoVuot(YearMonth.from(ngay));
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

        String chuaCoNganSach = batBuocNganSach(YearMonth.from(ngay));
        if (chuaCoNganSach != null) {
            return chuaCoNganSach;
        }

        KetQua<KhoanChi> ketQua = soChiTieu.sua(id, danhMuc, soTien, ngay, nguoiGhi, ghiChu);
        if (ketQua instanceof KetQua.Loi<KhoanChi> loi) {
            return LOI + loi.thongDiep();
        }
        return "Đã sửa khoản #" + ((KetQua.Ok<KhoanChi>) ketQua).giaTri().id()
                + canhBaoVuot(YearMonth.from(ngay));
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

    // ---------- TONGDM / TONGNGUOI ----------

    private String xuLyTongDanhMuc(String[] phan) {
        YearMonth thang = docThang(phan, "TONGDM <yyyy-MM>");
        if (thang == null) {
            return LOI + "TONGDM cần đúng một tháng: TONGDM <yyyy-MM>";
        }
        Map<DanhMuc, Double> theoDanhMuc = soChiTieu.tongTheoDanhMuc(thang);
        if (theoDanhMuc.isEmpty()) {
            return "Tháng " + tenThang(thang) + " không có khoản chi nào";
        }
        StringBuilder ketQua = new StringBuilder("Tổng chi theo danh mục tháng ")
                .append(tenThang(thang)).append(':');
        theoDanhMuc.entrySet().stream()
                .sorted(Map.Entry.<DanhMuc, Double>comparingByValue().reversed()
                        .thenComparing(muc -> muc.getKey().name()))
                .forEach(muc -> ketQua.append('\n')
                        .append(muc.getKey().nhan()).append(": ")
                        .append(dinhDangTien(muc.getValue())).append(" đồng"));
        return ketQua.toString();
    }

    private String xuLyTongNguoi(String[] phan) {
        YearMonth thang = docThang(phan, "TONGNGUOI <yyyy-MM>");
        if (thang == null) {
            return LOI + "TONGNGUOI cần đúng một tháng: TONGNGUOI <yyyy-MM>";
        }
        Map<String, Double> theoNguoi = soChiTieu.tongTheoNguoi(thang);
        if (theoNguoi.isEmpty()) {
            return "Tháng " + tenThang(thang) + " không có khoản chi nào";
        }
        StringBuilder ketQua = new StringBuilder("Tổng chi theo người ghi tháng ")
                .append(tenThang(thang)).append(':');
        theoNguoi.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed()
                        .thenComparing(Map.Entry::getKey))
                .forEach(muc -> ketQua.append('\n')
                        .append(muc.getKey()).append(": ")
                        .append(dinhDangTien(muc.getValue())).append(" đồng"));
        return ketQua.toString();
    }

    // ---------- NGANSACH ----------

    private String xuLyNganSach(String[] phan) {
        if (phan.length != 2 && phan.length != 3) {
            return LOI + "NGANSACH cần một tháng và hạn mức tùy chọn: NGANSACH <yyyy-MM> [<hạn mức>]";
        }
        YearMonth thang;
        try {
            thang = YearMonth.parse(phan[1]);
        } catch (DateTimeParseException e) {
            return LOI + "tháng không hợp lệ (định dạng yyyy-MM): " + phan[1];
        }

        if (phan.length == 3) {
            double hanMuc;
            try {
                hanMuc = Double.parseDouble(phan[2]);
            } catch (NumberFormatException e) {
                return LOI + "hạn mức không phải số: " + phan[2];
            }
            KetQua<NganSach> ketQua = soChiTieu.datNganSach(thang, hanMuc);
            if (ketQua instanceof KetQua.Loi<NganSach> loi) {
                return LOI + loi.thongDiep();
            }
            return "Đã đặt ngân sách tháng " + tenThang(thang) + ": "
                    + dinhDangTien(((KetQua.Ok<NganSach>) ketQua).giaTri().hanMuc()) + " đồng";
        }

        return soChiTieu.nganSachCua(thang)
                .map(nganSach -> {
                    double tongChi = soChiTieu.tongThang(thang);
                    return "Ngân sách tháng " + tenThang(thang) + ": "
                            + dinhDangTien(nganSach.hanMuc()) + " đồng"
                            + "\nĐã chi: " + dinhDangTien(tongChi) + " đồng"
                            + "\nTrạng thái: " + trangThai(tongChi, nganSach.hanMuc());
                })
                .orElse("Tháng " + tenThang(thang) + " chưa đặt ngân sách");
    }

    private static String trangThai(double tongChi, double hanMuc) {
        double chenhLech = hanMuc - tongChi;
        if (chenhLech < -1e-9) {
            return "vượt " + dinhDangTien(-chenhLech) + " đồng";
        }
        if (chenhLech <= 1e-9) {
            return "vừa đủ ngân sách";
        }
        return "còn " + dinhDangTien(chenhLech) + " đồng";
    }

    // ---------- BAOCAO ----------

    private String xuLyBaoCao(String[] phan) {
        YearMonth thang = docThang(phan, "BAOCAO <yyyy-MM>");
        if (thang == null) {
            return LOI + "BAOCAO cần đúng một tháng: BAOCAO <yyyy-MM>";
        }
        Path tep = Path.of(thuMucBaoCao).resolve("bao-cao-" + thang + ".txt");
        KetQua<String> ketQua = soChiTieu.xuatBaoCao(thang, tep.toString());
        if (ketQua instanceof KetQua.Loi<String> loi) {
            return LOI + "không xuất được báo cáo: " + loi.thongDiep();
        }
        return ((KetQua.Ok<String>) ketQua).giaTri()
                + "\nĐã ghi báo cáo vào " + tep;
    }

    // ---------- tiện ích ----------

    /** Đọc tháng từ phan[1] khi đúng hai phần; trả null nếu sai cú pháp. */
    private static YearMonth docThang(String[] phan, String cuPhap) {
        if (phan.length != 2) {
            return null;
        }
        try {
            return YearMonth.parse(phan[1]);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String tenThang(YearMonth thang) {
        return thang.getMonthValue() + "/" + thang.getYear();
    }

    /**
     * Quy tắc của phiên làm việc: tháng phải có ngân sách trước khi ghi/sửa khoản.
     * Trả về câu lỗi nếu tháng chưa đặt ngân sách, null nếu đã có.
     */
    private String batBuocNganSach(YearMonth thang) {
        if (soChiTieu.nganSachCua(thang).isPresent()) {
            return null;
        }
        return LOI + "tháng " + tenThang(thang) + " chưa đặt ngân sách"
                + " — gõ NGANSACH " + thang + " <hạn mức> trước khi ghi thu chi";
    }

    /** Cảnh báo thêm sau GHI/SUA khi tháng của khoản đã vượt hạn mức; rỗng nếu chưa vượt. */
    private String canhBaoVuot(YearMonth thang) {
        if (!soChiTieu.vuotNganSach(thang)) {
            return "";
        }
        double hanMuc = soChiTieu.nganSachCua(thang).map(NganSach::hanMuc).orElse(0.0);
        double vuot = soChiTieu.tongThang(thang) - hanMuc;
        return "\nĐã vượt ngân sách tháng " + tenThang(thang) + " " + dinhDangTien(vuot) + " đồng";
    }

    /** Định dạng tiền kiểu Việt Nam, giống phần báo cáo: nhóm bằng dấu chấm. */
    private static String dinhDangTien(double soTien) {
        DecimalFormatSymbols ky = new DecimalFormatSymbols(Locale.ROOT);
        ky.setGroupingSeparator('.');
        ky.setDecimalSeparator(',');
        return new DecimalFormat("#,##0.##", ky).format(soTien);
    }
}
