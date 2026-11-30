package ajp201.de04.nghiepvu;

import ajp201.de04.luutru.LoiLuuTru;
import ajp201.de04.luutru.LuuTruCsv;
import ajp201.de04.model.DanhMuc;
import ajp201.de04.model.KetQua;
import ajp201.de04.model.KhoanChi;
import ajp201.de04.model.LoaiGiaoDich;
import ajp201.de04.model.NganSach;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Sổ chi tiêu dùng chung của gia đình: nơi giữ toàn bộ khoản và ngân sách trong bộ nhớ.
 * Mọi thao tác ghi/sửa/xoá/đọc đều synchronized để nhiều luồng client không giẫm lên nhau,
 * và mỗi thay đổi đều ghi ngay ra CSV để không mất dữ liệu khi tắt máy.
 * Phục vụ F01–F09 và F13. Tầng này không import gói mang hay giaodien.
 */
public class SoChiTieu {

    private final Map<Integer, KhoanChi> cacKhoan = new LinkedHashMap<>();
    private final Map<YearMonth, Double> bangNganSach = new HashMap<>();
    private int idKeTiep = 1;

    private final LuuTruCsv luuTru;
    private final String duongDanSo;
    private final String duongDanNganSach;

    public SoChiTieu(LuuTruCsv luuTru, String duongDanSo, String duongDanNganSach) {
        this.luuTru = luuTru;
        this.duongDanSo = duongDanSo;
        this.duongDanNganSach = duongDanNganSach;
    }

    // ---------- F01–F03: ghi, sửa, xoá ----------

    public synchronized KetQua<Integer> ghi(
            LoaiGiaoDich loai,
            DanhMuc danhMuc,
            double soTien,
            LocalDate ngay,
            String nguoiGhi,
            String ghiChu) {
        if (loai == null) {
            return new KetQua.Loi<>("loại giao dịch không được để trống");
        }
        String loi = loiDuLieu(danhMuc, soTien, ngay, nguoiGhi);
        if (loi != null) {
            return new KetQua.Loi<>(loi);
        }

        int id = idKeTiep;
        KhoanChi khoan = new KhoanChi(
                id, loai, danhMuc, soTien, ngay,
                nguoiGhi.trim(),
                ghiChu == null ? "" : ghiChu.trim());
        cacKhoan.put(id, khoan);
        idKeTiep = id + 1;
        try {
            luuTru.ghiSoChiTieu(duongDanSo, List.copyOf(cacKhoan.values()));
        } catch (LoiLuuTru e) {
            // Ghi tệp hỏng thì trả sổ về trạng thái trước đó, để bộ nhớ và tệp không lệch nhau.
            cacKhoan.remove(id);
            idKeTiep = id;
            return new KetQua.Loi<>("không lưu được sổ: " + e.getMessage());
        }
        return new KetQua.Ok<>(id);
    }

    public synchronized KetQua<KhoanChi> sua(
            int id,
            DanhMuc danhMuc,
            double soTien,
            LocalDate ngay,
            String nguoiGhi,
            String ghiChu) {
        KhoanChi cu = cacKhoan.get(id);
        if (cu == null) {
            return new KetQua.Loi<>("không tìm thấy khoản có id " + id);
        }
        String loi = loiDuLieu(danhMuc, soTien, ngay, nguoiGhi);
        if (loi != null) {
            return new KetQua.Loi<>(loi);
        }

        KhoanChi moi = new KhoanChi(
                id, cu.loai(), danhMuc, soTien, ngay,
                nguoiGhi.trim(),
                ghiChu == null ? "" : ghiChu.trim());
        cacKhoan.put(id, moi);
        try {
            luuTru.ghiSoChiTieu(duongDanSo, List.copyOf(cacKhoan.values()));
        } catch (LoiLuuTru e) {
            cacKhoan.put(id, cu);
            return new KetQua.Loi<>("không lưu được sổ: " + e.getMessage());
        }
        return new KetQua.Ok<>(moi);
    }

    public synchronized KetQua<KhoanChi> xoa(int id) {
        List<KhoanChi> truocKhiXoa = List.copyOf(cacKhoan.values());
        KhoanChi cu = cacKhoan.remove(id);
        if (cu == null) {
            return new KetQua.Loi<>("không tìm thấy khoản có id " + id);
        }
        try {
            luuTru.ghiSoChiTieu(duongDanSo, List.copyOf(cacKhoan.values()));
        } catch (LoiLuuTru e) {
            // Dựng lại sổ theo đúng thứ tự cũ: put lại một khoá đã xoá sẽ đẩy nó xuống cuối.
            cacKhoan.clear();
            for (KhoanChi khoan : truocKhiXoa) {
                cacKhoan.put(khoan.id(), khoan);
            }
            return new KetQua.Loi<>("không lưu được sổ: " + e.getMessage());
        }
        return new KetQua.Ok<>(cu);
    }

    // ---------- F04: tra cứu ----------

    public synchronized Optional<KhoanChi> timTheoId(int id) {
        return Optional.ofNullable(cacKhoan.get(id));
    }

    /** Lọc theo khoảng ngày, danh mục, người ghi; tham số null nghĩa là "tất cả". */
    public synchronized List<KhoanChi> xem(
            LocalDate tuNgay,
            LocalDate denNgay,
            DanhMuc danhMuc,
            String nguoiGhi) {
        if (tuNgay != null && denNgay != null && tuNgay.isAfter(denNgay)) {
            return List.of();
        }
        // Người ghi rỗng hoặc toàn khoảng trắng cũng là "tất cả", để client không phải tự chuẩn hoá.
        String nguoiLoc = nguoiGhi == null ? "" : nguoiGhi.trim();
        Comparator<KhoanChi> moiNhatTruoc = Comparator
                .comparing(KhoanChi::ngay)
                .thenComparingInt(KhoanChi::id)
                .reversed();

        return cacKhoan.values().stream()
                .filter(k -> tuNgay == null || !k.ngay().isBefore(tuNgay))
                .filter(k -> denNgay == null || !k.ngay().isAfter(denNgay))
                .filter(k -> danhMuc == null || k.danhMuc() == danhMuc)
                .filter(k -> nguoiLoc.isEmpty() || k.nguoiGhi().equals(nguoiLoc))
                .sorted(moiNhatTruoc)
                .toList();
    }

    // ---------- F05: nạp lại từ tệp ----------

    /** Đọc sổ và ngân sách từ tệp vào bộ nhớ; tệp lỗi thì giữ nguyên sổ đang có. */
    public synchronized KetQua<Integer> nap() {
        List<KhoanChi> khoanDoc;
        Map<YearMonth, Double> nganSachDoc;
        try {
            khoanDoc = luuTru.docSoChiTieu(duongDanSo);
            nganSachDoc = luuTru.docNganSach(duongDanNganSach);
        } catch (LoiLuuTru e) {
            // Đọc hỏng thì không đụng vào bộ nhớ, sổ đang dùng vẫn nguyên vẹn.
            return new KetQua.Loi<>("không đọc được dữ liệu: " + e.getMessage());
        }

        cacKhoan.clear();
        for (KhoanChi khoan : khoanDoc) {
            cacKhoan.put(khoan.id(), khoan);
        }
        bangNganSach.clear();
        bangNganSach.putAll(nganSachDoc);

        idKeTiep = 1;
        for (int id : cacKhoan.keySet()) {
            idKeTiep = Math.max(idKeTiep, id + 1);
        }
        return new KetQua.Ok<>(cacKhoan.size());
    }

    // ---------- F06–F08: tổng hợp ----------

    /**
     * Gom mọi khoản theo tháng, khoá tăng dần. Tháng đã đặt ngân sách mà chưa chi gì
     * vẫn có mặt với danh sách rỗng để báo cáo không bỏ sót tháng.
     */
    public synchronized TreeMap<YearMonth, List<KhoanChi>> theoThang() {
        TreeMap<YearMonth, List<KhoanChi>> banDo = new TreeMap<>();
        for (YearMonth thang : bangNganSach.keySet()) {
            banDo.put(thang, new ArrayList<>());
        }
        for (KhoanChi khoan : cacKhoan.values()) {
            banDo.computeIfAbsent(YearMonth.from(khoan.ngay()), thang -> new ArrayList<>()).add(khoan);
        }
        banDo.replaceAll((thang, cacKhoanTrongThang) -> List.copyOf(cacKhoanTrongThang));
        return banDo;
    }

    /** Tổng tiền chi trong tháng; tháng rỗng hoặc null thì bằng 0. */
    public synchronized double tongThang(YearMonth thang) {
        if (thang == null) {
            return 0.0;
        }
        return cacKhoan.values().stream()
                .filter(khoan -> khoan.loai() == LoaiGiaoDich.CHI)
                .filter(khoan -> YearMonth.from(khoan.ngay()).equals(thang))
                .collect(Collectors.summingDouble(KhoanChi::soTien));
    }

    /**
     * Tổng chi theo từng danh mục trong tháng; danh mục không có khoản chi nào
     * thì không xuất hiện. Tháng null hoặc tháng rỗng trả bản đồ rỗng.
     */
    public synchronized Map<DanhMuc, Double> tongTheoDanhMuc(YearMonth thang) {
        if (thang == null) {
            return Map.of();
        }
        return cacKhoan.values().stream()
                .filter(khoan -> khoan.loai() == LoaiGiaoDich.CHI)
                .filter(khoan -> YearMonth.from(khoan.ngay()).equals(thang))
                .collect(Collectors.groupingBy(
                        KhoanChi::danhMuc,
                        Collectors.summingDouble(KhoanChi::soTien)));
    }

    /**
     * Tổng chi theo từng người ghi trong tháng. Tên được cắt khoảng trắng thừa
     * nhưng vẫn phân biệt hoa/thường; người chỉ có khoản thu thì không xuất hiện.
     */
    public synchronized Map<String, Double> tongTheoNguoi(YearMonth thang) {
        if (thang == null) {
            return Map.of();
        }
        return Map.copyOf(cacKhoan.values().stream()
                .filter(khoan -> khoan.loai() == LoaiGiaoDich.CHI)
                .filter(khoan -> YearMonth.from(khoan.ngay()).equals(thang))
                .collect(Collectors.groupingBy(
                        khoan -> khoan.nguoiGhi().trim(),
                        Collectors.summingDouble(KhoanChi::soTien))));
    }

    // ---------- F09: ngân sách ----------

    /**
     * Đặt hoặc đổi hạn mức chi của một tháng, ghi ngay xuống tệp.
     * Hạn mức phải là số hữu hạn lớn hơn 0; ghi tệp lỗi thì trả về giá trị cũ
     * như trước khi gọi để bộ nhớ không lệch với đĩa.
     */
    public synchronized KetQua<NganSach> datNganSach(YearMonth thang, double hanMuc) {
        if (thang == null) {
            return new KetQua.Loi<>("tháng không được để trống");
        }
        if (!Double.isFinite(hanMuc) || hanMuc <= 0) {
            return new KetQua.Loi<>("hạn mức phải là số dương hữu hạn");
        }

        boolean daCo = bangNganSach.containsKey(thang);
        Double hanMucCu = bangNganSach.put(thang, hanMuc);
        try {
            luuTru.ghiNganSach(duongDanNganSach, bangNganSach);
        } catch (LoiLuuTru e) {
            if (daCo) {
                bangNganSach.put(thang, hanMucCu);
            } else {
                bangNganSach.remove(thang);
            }
            return new KetQua.Loi<>("không lưu được ngân sách: " + e.getMessage());
        }
        return new KetQua.Ok<>(new NganSach(thang, hanMuc));
    }

    /** Ngân sách đã đặt cho tháng; rỗng nếu tháng đó chưa đặt. */
    public synchronized Optional<NganSach> nganSachCua(YearMonth thang) {
        if (thang == null) {
            return Optional.empty();
        }
        Double hanMuc = bangNganSach.get(thang);
        return hanMuc == null ? Optional.empty() : Optional.of(new NganSach(thang, hanMuc));
    }

    /** Tháng đã có ngân sách và tổng chi đã vượt hạn mức (bằng đúng thì chưa vượt). */
    public synchronized boolean vuotNganSach(YearMonth thang) {
        if (thang == null) {
            return false;
        }
        Double hanMuc = bangNganSach.get(thang);
        return hanMuc != null && tongThang(thang) > hanMuc;
    }

    // ---------- F10: báo cáo tháng ----------

    /**
     * Soạn báo cáo tháng dạng văn bản: tổng chi, ngân sách và trạng thái,
     * chi theo danh mục, chi theo người ghi (hai bảng xếp giảm dần theo số tiền).
     */
    public synchronized KetQua<String> taoBaoCao(YearMonth thang) {
        if (thang == null) {
            return new KetQua.Loi<>("tháng không được để trống");
        }
        double tongChi = tongThang(thang);
        StringBuilder baoCao = new StringBuilder();
        baoCao.append("BÁO CÁO CHI TIÊU THÁNG ")
                .append(String.format(Locale.ROOT, "%02d/%d", thang.getMonthValue(), thang.getYear()))
                .append('\n')
                .append("--------------------------------\n")
                .append("Tổng chi: ").append(dinhDangTien(tongChi)).append(" đồng\n");

        Optional<NganSach> nganSach = nganSachCua(thang);
        if (nganSach.isPresent()) {
            double hanMuc = nganSach.get().hanMuc();
            baoCao.append("Ngân sách: ").append(dinhDangTien(hanMuc)).append(" đồng\n")
                    .append("Trạng thái: ").append(trangThaiNganSach(tongChi, hanMuc)).append('\n');
        } else {
            baoCao.append("Ngân sách: chưa đặt\n")
                    .append("Trạng thái: chưa đặt ngân sách\n");
        }

        baoCao.append("\nChi theo danh mục:\n");
        List<Map.Entry<DanhMuc, Double>> theoDanhMuc = tongTheoDanhMuc(thang).entrySet().stream()
                .sorted(Map.Entry.<DanhMuc, Double>comparingByValue().reversed()
                        .thenComparing(muc -> muc.getKey().name()))
                .toList();
        if (theoDanhMuc.isEmpty()) {
            baoCao.append("- Chưa có khoản chi nào\n");
        } else {
            for (Map.Entry<DanhMuc, Double> muc : theoDanhMuc) {
                baoCao.append("- ").append(muc.getKey().nhan()).append(": ")
                        .append(dinhDangTien(muc.getValue())).append(" đồng\n");
            }
        }

        baoCao.append("\nChi theo người ghi:\n");
        List<Map.Entry<String, Double>> theoNguoi = tongTheoNguoi(thang).entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed()
                        .thenComparing(muc -> muc.getKey()))
                .toList();
        if (theoNguoi.isEmpty()) {
            baoCao.append("- Chưa có khoản chi nào\n");
        } else {
            for (Map.Entry<String, Double> muc : theoNguoi) {
                baoCao.append("- ").append(muc.getKey()).append(": ")
                        .append(dinhDangTien(muc.getValue())).append(" đồng\n");
            }
        }
        return new KetQua.Ok<>(baoCao.toString());
    }

    /** Xuất báo cáo tháng ra tệp văn bản; trả về chính nội dung đã ghi. */
    public synchronized KetQua<String> xuatBaoCao(YearMonth thang, String duongDan) {
        if (duongDan == null || duongDan.isBlank()) {
            return new KetQua.Loi<>("đường dẫn tệp không được để trống");
        }
        KetQua<String> ketQua = taoBaoCao(thang);
        if (ketQua instanceof KetQua.Loi<String> loi) {
            return new KetQua.Loi<>(loi.thongDiep());
        }
        String noiDung = ((KetQua.Ok<String>) ketQua).giaTri();
        try {
            luuTru.ghiVanBan(duongDan, noiDung);
        } catch (LoiLuuTru e) {
            return new KetQua.Loi<>(e.getMessage());
        }
        return new KetQua.Ok<>(noiDung);
    }

    private static String trangThaiNganSach(double tongChi, double hanMuc) {
        double chenhLech = hanMuc - tongChi;
        if (chenhLech < -1e-9) {
            return "vượt " + dinhDangTien(-chenhLech) + " đồng";
        }
        if (chenhLech <= 1e-9) {
            return "vừa đủ ngân sách";
        }
        return "còn " + dinhDangTien(chenhLech) + " đồng";
    }

    /** Định dạng tiền kiểu Việt Nam: nhóm bằng dấu chấm, thập phân bằng dấu phẩy. */
    private static String dinhDangTien(double soTien) {
        DecimalFormatSymbols ky = new DecimalFormatSymbols(Locale.ROOT);
        ky.setGroupingSeparator('.');
        ky.setDecimalSeparator(',');
        return new DecimalFormat("#,##0.##", ky).format(soTien);
    }

    // ---------- F13: thống kê mở rộng ----------

    /** Ba tháng chi nhiều nhất, nhiều nhất đứng đầu. */
    public synchronized List<YearMonth> baThangChiNhieuNhat() {
        Map<YearMonth, Double> tongChiTheoThang = new HashMap<>();
        for (YearMonth thang : theoThang().keySet()) {
            double tong = tongThang(thang);
            if (tong > 0) {
                tongChiTheoThang.put(thang, tong);
            }
        }
        return tongChiTheoThang.entrySet().stream()
                .sorted((x, y) -> {
                    int theoTien = Double.compare(y.getValue(), x.getValue());
                    return theoTien != 0 ? theoTien : y.getKey().compareTo(x.getKey());
                })
                .limit(3)
                .map(Map.Entry::getKey)
                .toList();
    }

    /** Danh mục tăng chi nhanh nhất so với tháng liền trước; rỗng nếu không so được. */
    public synchronized Optional<DanhMuc> danhMucTangNhanhNhat() {
        YearMonth thangGanNhat = null;
        for (YearMonth thang : theoThang().keySet()) {
            if (tongThang(thang) > 0) {
                thangGanNhat = thang;
            }
        }
        if (thangGanNhat == null) {
            return Optional.empty();
        }
        Map<DanhMuc, Double> thangNay = tongTheoDanhMuc(thangGanNhat);
        Map<DanhMuc, Double> thangTruoc = tongTheoDanhMuc(thangGanNhat.minusMonths(1));

        DanhMuc tangNhanhNhat = null;
        double mucTangLonNhat = 0;
        for (DanhMuc danhMuc : DanhMuc.values()) {
            double mucTang = thangNay.getOrDefault(danhMuc, 0.0) - thangTruoc.getOrDefault(danhMuc, 0.0);
            if (tangNhanhNhat == null ? mucTang > 1e-9 : mucTang > mucTangLonNhat + 1e-9) {
                tangNhanhNhat = danhMuc;
                mucTangLonNhat = mucTang;
            }
        }
        return Optional.ofNullable(tangNhanhNhat);
    }

    // ---------- kiểm tra dữ liệu dùng chung cho ghi/sửa ----------

    /** Trả về thông điệp lỗi đầu tiên gặp phải, hoặc null nếu dữ liệu hợp lệ. */
    private static String loiDuLieu(DanhMuc danhMuc, double soTien, LocalDate ngay, String nguoiGhi) {
        if (danhMuc == null) {
            return "danh mục không được để trống";
        }
        if (!Double.isFinite(soTien) || soTien <= 0) {
            return "số tiền phải là số hữu hạn lớn hơn 0";
        }
        if (ngay == null) {
            return "ngày không được để trống";
        }
        if (ngay.isAfter(LocalDate.now())) {
            return "ngày không được ở tương lai";
        }
        if (nguoiGhi == null || nguoiGhi.isBlank()) {
            return "người ghi không được để trống";
        }
        return null;
    }
}
