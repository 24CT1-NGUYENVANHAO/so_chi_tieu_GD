package ajp201.de04.luutru;

import ajp201.de04.model.DanhMuc;
import ajp201.de04.model.KhoanChi;
import ajp201.de04.model.LoaiGiaoDich;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Đọc và ghi sổ chi tiêu, ngân sách, báo cáo bằng tệp văn bản/CSV.
 * Mọi luồng tệp đều đóng bằng try-with-resources; tệp chưa có thì coi như rỗng.
 * Ghi theo kiểu "tệp tạm rồi đổi tên" để tệp cũ không bị hỏng dở dang.
 * Phục vụ F05 (lưu/đọc CSV) và F10 (xuất báo cáo ra tệp văn bản).
 */
public class LuuTruCsv {

    private static final String TIEU_DE_SO = "id,loai,danhMuc,soTien,ngay,nguoiGhi,ghiChu";
    private static final String TIEU_DE_NGAN_SACH = "thang,hanMuc";
    private static final int SO_COT_SO = 7;

    public List<KhoanChi> docSoChiTieu(String duongDan) throws LoiLuuTru {
        List<KhoanChi> ketQua = new ArrayList<>();
        for (List<String> dong : docCsv(duongDan, TIEU_DE_SO, SO_COT_SO)) {
            KhoanChi khoan = taoKhoanChi(dong);
            boolean trungId = ketQua.stream().anyMatch(k -> k.id() == khoan.id());
            if (trungId) {
                throw new LoiLuuTru("id bị trùng: " + khoan.id());
            }
            ketQua.add(khoan);
        }
        return List.copyOf(ketQua);
    }

    public void ghiSoChiTieu(String duongDan, List<KhoanChi> cacKhoan) throws LoiLuuTru {
        StringBuilder noiDung = new StringBuilder(TIEU_DE_SO).append('\n');
        for (KhoanChi khoan : cacKhoan) {
            noiDung.append(khoan.id()).append(',')
                    .append(khoan.loai().name()).append(',')
                    .append(khoan.danhMuc().name()).append(',')
                    .append(khoan.soTien()).append(',')
                    .append(khoan.ngay()).append(',')
                    .append(boc(khoan.nguoiGhi())).append(',')
                    .append(boc(khoan.ghiChu())).append('\n');
        }
        ghiAnToan(duongDan, noiDung.toString());
    }

    public Map<YearMonth, Double> docNganSach(String duongDan) throws LoiLuuTru {
        Map<YearMonth, Double> ketQua = new LinkedHashMap<>();
        for (List<String> dong : docCsv(duongDan, TIEU_DE_NGAN_SACH, 2)) {
            YearMonth thang;
            double hanMuc;
            try {
                thang = YearMonth.parse(dong.get(0).trim());
            } catch (DateTimeParseException e) {
                throw new LoiLuuTru("tháng không hợp lệ");
            }
            try {
                hanMuc = Double.parseDouble(dong.get(1).trim());
            } catch (NumberFormatException e) {
                throw new LoiLuuTru("hạn mức không phải số");
            }
            if (!Double.isFinite(hanMuc) || hanMuc <= 0) {
                throw new LoiLuuTru("hạn mức phải là số hữu hạn lớn hơn 0");
            }
            if (ketQua.putIfAbsent(thang, hanMuc) != null) {
                throw new LoiLuuTru("tháng bị trùng");
            }
        }
        return Map.copyOf(ketQua);
    }

    public void ghiNganSach(String duongDan, Map<YearMonth, Double> bangNganSach) throws LoiLuuTru {
        StringBuilder noiDung = new StringBuilder(TIEU_DE_NGAN_SACH).append('\n');
        for (Map.Entry<YearMonth, Double> muc : new TreeMap<>(bangNganSach).entrySet()) {
            noiDung.append(muc.getKey()).append(',').append(muc.getValue()).append('\n');
        }
        ghiAnToan(duongDan, noiDung.toString());
    }

    /**
     * Ghi đè toàn bộ nội dung văn bản vào tệp, tự tạo thư mục cha còn thiếu.
     * Dùng try-with-resources để tệp luôn được đóng dù ghi lỗi giữa chừng.
     */
    public void ghiVanBan(String duongDan, String noiDung) throws LoiLuuTru {
        Path dich = Path.of(duongDan).toAbsolutePath();
        try {
            Path thuMucCha = dich.getParent();
            if (thuMucCha != null) {
                Files.createDirectories(thuMucCha);
            }
            try (BufferedWriter ra = Files.newBufferedWriter(dich, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE)) {
                ra.write(noiDung);
            }
        } catch (IOException e) {
            throw new LoiLuuTru("không ghi được tệp " + dich + ": " + e.getMessage());
        }
    }

    // ---------- phần dùng chung ----------

    /** Đọc tệp CSV thành các dòng dữ liệu (đã bỏ dòng tiêu đề và dòng trống). */
    private static List<List<String>> docCsv(String duongDan, String tieuDe, int soCot) throws LoiLuuTru {
        Path tep = Path.of(duongDan);
        if (Files.notExists(tep)) {
            return List.of();
        }
        String noiDung;
        try {
            noiDung = Files.readString(tep, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new LoiLuuTru("không đọc được tệp " + duongDan + ": " + e.getMessage(), e);
        }
        if (noiDung.startsWith("\uFEFF")) {
            noiDung = noiDung.substring(1);
        }

        List<List<String>> tatCa = tachDong(noiDung);
        if (tatCa.isEmpty()) {
            return List.of();
        }
        List<String> dongTieuDe = tatCa.get(0);
        if (!String.join(",", dongTieuDe).equals(tieuDe)) {
            throw new LoiLuuTru("dòng tiêu đề không đúng, mong đợi: " + tieuDe);
        }

        List<List<String>> ketQua = new ArrayList<>();
        for (int i = 1; i < tatCa.size(); i++) {
            List<String> dong = tatCa.get(i);
            if (dong.size() == 1 && dong.get(0).isBlank()) {
                continue;
            }
            if (dong.size() != soCot) {
                throw new LoiLuuTru("dòng " + (i + 1) + " có " + dong.size()
                        + " cột, mong đợi " + soCot);
            }
            ketQua.add(dong);
        }
        return ketQua;
    }

    /** Tách văn bản CSV thành các dòng, hiểu trường trong ngoặc kép có thể chứa dấu phẩy và xuống dòng. */
    private static List<List<String>> tachDong(String noiDung) throws LoiLuuTru {
        List<List<String>> tatCa = new ArrayList<>();
        List<String> dong = new ArrayList<>();
        StringBuilder truong = new StringBuilder();
        boolean trongNgoac = false;

        for (int i = 0; i < noiDung.length(); i++) {
            char c = noiDung.charAt(i);
            if (trongNgoac) {
                if (c == '"') {
                    if (i + 1 < noiDung.length() && noiDung.charAt(i + 1) == '"') {
                        truong.append('"');
                        i++;
                    } else {
                        trongNgoac = false;
                    }
                } else if (c == '\r' && i + 1 < noiDung.length() && noiDung.charAt(i + 1) == '\n') {
                    // Chuẩn hoá CRLF trong lòng trường thành một ký tự xuống dòng.
                    continue;
                } else {
                    truong.append(c);
                }
            } else if (c == '"' && truong.isEmpty()) {
                trongNgoac = true;
            } else if (c == '"') {
                throw new LoiLuuTru("dấu ngoặc kép đặt sai chỗ");
            } else if (c == ',') {
                dong.add(truong.toString());
                truong.setLength(0);
            } else if (c == '\n') {
                dong.add(truong.toString());
                truong.setLength(0);
                tatCa.add(dong);
                dong = new ArrayList<>();
            } else if (c != '\r') {
                truong.append(c);
            }
        }
        if (trongNgoac) {
            throw new LoiLuuTru("thiếu dấu ngoặc kép đóng");
        }
        if (truong.length() > 0 || !dong.isEmpty()) {
            dong.add(truong.toString());
            tatCa.add(dong);
        }
        return tatCa;
    }

    private static KhoanChi taoKhoanChi(List<String> dong) throws LoiLuuTru {
        int id;
        double soTien;
        LocalDate ngay;
        try {
            id = Integer.parseInt(dong.get(0).trim());
        } catch (NumberFormatException e) {
            throw new LoiLuuTru("id không phải số nguyên");
        }
        try {
            soTien = Double.parseDouble(dong.get(3).trim());
        } catch (NumberFormatException e) {
            throw new LoiLuuTru("số tiền không phải số");
        }
        try {
            ngay = LocalDate.parse(dong.get(4).trim());
        } catch (DateTimeParseException e) {
            throw new LoiLuuTru("ngày không đúng định dạng yyyy-MM-dd");
        }
        LoaiGiaoDich loai;
        try {
            loai = LoaiGiaoDich.valueOf(dong.get(1).trim());
        } catch (IllegalArgumentException e) {
            throw new LoiLuuTru("loại giao dịch không hợp lệ: " + dong.get(1));
        }
        DanhMuc danhMuc;
        try {
            danhMuc = DanhMuc.valueOf(dong.get(2).trim());
        } catch (IllegalArgumentException e) {
            throw new LoiLuuTru("danh mục không hợp lệ: " + dong.get(2));
        }
        return new KhoanChi(id, loai, danhMuc, soTien, ngay, dong.get(5), dong.get(6));
    }

    /** Bọc trường trong ngoặc kép khi cần, nhân đôi dấu ngoặc kép bên trong. */
    private static String boc(String giaTri) {
        if (giaTri.indexOf(',') < 0 && giaTri.indexOf('"') < 0
                && giaTri.indexOf('\n') < 0 && giaTri.indexOf('\r') < 0) {
            return giaTri;
        }
        return '"' + giaTri.replace("\"", "\"\"") + '"';
    }

    /** Ghi ra tệp tạm cùng thư mục rồi đổi tên, để tệp cũ không bao giờ bị ghi dở. */
    private static void ghiAnToan(String duongDan, String noiDung) throws LoiLuuTru {
        Path dich = Path.of(duongDan).toAbsolutePath();
        Path thuMucCha = dich.getParent();
        Path tam = null;
        try {
            if (thuMucCha != null) {
                Files.createDirectories(thuMucCha);
            }
            tam = Files.createTempFile(thuMucCha, "so-chi-tieu", ".tmp");
            Files.writeString(tam, noiDung, StandardCharsets.UTF_8);
            try {
                Files.move(tam, dich,
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tam, dich, StandardCopyOption.REPLACE_EXISTING);
            }
            tam = null;
        } catch (IOException e) {
            throw new LoiLuuTru("không ghi được tệp " + duongDan + ": " + e.getMessage(), e);
        } finally {
            if (tam != null) {
                try {
                    Files.deleteIfExists(tam);
                } catch (IOException ignored) {
                    // Tệp tạm không xoá được thì bỏ qua, lỗi chính đã được báo ở trên.
                }
            }
        }
    }
}
