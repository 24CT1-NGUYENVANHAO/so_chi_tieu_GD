package ajp201.de04.nghiepvu;

import ajp201.de04.luutru.LuuTruCsv;
import ajp201.de04.model.DanhMuc;
import ajp201.de04.model.KetQua;
import ajp201.de04.model.LoaiGiaoDich;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho luồng nền cuối ngày: chạy một lần, hẹn giờ, đóng an toàn.
 */
class DichVuNenTest {

    @TempDir
    Path thuMuc;

    private SoChiTieu so;
    private Path thuMucBaoCao;
    private DichVuNen dichVu;

    @BeforeEach
    void chuanBi() throws IOException {
        so = new SoChiTieu(new LuuTruCsv(), thuMuc.resolve("so.csv").toString(),
                thuMuc.resolve("ngan-sach.csv").toString());
        so.ghi(LoaiGiaoDich.CHI, DanhMuc.HOC_TAP, 750_000, LocalDate.now(), "An", null);
        thuMucBaoCao = Files.createDirectories(thuMuc.resolve("bao-cao"));
        dichVu = new DichVuNen(new BaoCao(so, new LuuTruCsv()), thuMucBaoCao.toString());
    }

    @AfterEach
    void donDep() {
        if (dichVu != null) {
            dichVu.close();
        }
    }

    @Test
    @DisplayName("chayMotLan ghi báo cáo của tháng hiện tại vào thư mục báo cáo")
    void chayMotLanGhiBaoCao() throws IOException {
        YearMonth thang = YearMonth.now();
        Path tep = thuMucBaoCao.resolve("bao-cao-" + thang + ".txt");

        dichVu.chayMotLan();

        assertAll(
                () -> assertTrue(Files.exists(tep), "thiếu tệp " + tep),
                () -> assertEquals(((KetQua.Ok<String>) so.taoBaoCao(thang)).giaTri(),
                        Files.readString(tep, StandardCharsets.UTF_8)));
    }

    @Test
    @DisplayName("chayMotLan hai lần chỉ ghi đè một tệp, không sinh tệp thứ hai")
    void chayMotLanHaiLan() throws IOException {
        dichVu.chayMotLan();
        dichVu.chayMotLan();

        try (var ds = Files.list(thuMucBaoCao)) {
            assertEquals(1L, ds.count());
        }
    }

    @Test
    @DisplayName("Thư mục báo cáo bị chiếm bởi tệp thường thì không ném ngoại lệ ra ngoài")
    void thuMucBaoCaoLoiKhongNem() throws IOException {
        Path tepThuong = Files.writeString(thuMuc.resolve("da-co-tap-tin"), "x");
        DichVuNen hong = new DichVuNen(new BaoCao(so, new LuuTruCsv()), tepThuong.toString());
        try {
            assertDoesNotThrow(hong::chayMotLan);
        } finally {
            hong.close();
        }
    }

    @Test
    @DisplayName("batDau không ném ngoại lệ, đóng được ngay sau đó")
    void batDauRoiDong() {
        assertDoesNotThrow(() -> {
            dichVu.batDau();
            dichVu.close();
        });
    }

    @Test
    @DisplayName("close gọi nhiều lần vẫn an toàn")
    void closeGoiNhieuLan() {
        dichVu.close();
        assertDoesNotThrow(dichVu::close);
    }
}
