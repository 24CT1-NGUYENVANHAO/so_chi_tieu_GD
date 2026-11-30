package ajp201.de04.luutru;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho phần ghi tệp văn bản của F10 trong tầng lưu trữ.
 */
class LuuTruCsvVanBanTest {

    @TempDir
    Path thuMuc;

    private LuuTruCsv luuTru;

    @BeforeEach
    void chuanBi() {
        luuTru = new LuuTruCsv();
    }

    @Test
    @DisplayName("Ghi rồi đọc lại đúng nội dung, giữ nguyên tiếng Việt có dấu")
    void ghiRoiDocLai() throws IOException, LoiLuuTru {
        Path tep = thuMuc.resolve("bao-cao.txt");

        luuTru.ghiVanBan(tep.toString(), "Tổng chi: 1.000.000 đồng\nXong.\n");

        assertEquals("Tổng chi: 1.000.000 đồng\nXong.\n",
                Files.readString(tep, StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Tự tạo thư mục cha còn thiếu")
    void taoThuMucCha() throws LoiLuuTru {
        Path tep = thuMuc.resolve("a/b/c/bao-cao.txt");

        luuTru.ghiVanBan(tep.toString(), "noi dung");

        assertTrue(Files.exists(tep));
    }

    @Test
    @DisplayName("Ghi đè toàn bộ nội dung cũ, không nối thêm")
    void ghiDeNoiDungCu() throws IOException, LoiLuuTru {
        Path tep = thuMuc.resolve("bao-cao.txt");
        Files.writeString(tep, "noi dung rat dai cua lan truoc", StandardCharsets.UTF_8);

        luuTru.ghiVanBan(tep.toString(), "moi");

        assertEquals("moi", Files.readString(tep, StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Đường dẫn là thư mục thì ném LoiLuuTru có thông điệp tiếng Việt")
    void duongDanLaThuMucThiNemLoi() throws IOException {
        Path laThuMuc = Files.createDirectories(thuMuc.resolve("thu-muc"));

        LoiLuuTru loi = assertThrows(LoiLuuTru.class,
                () -> luuTru.ghiVanBan(laThuMuc.toString(), "noi dung"));

        assertTrue(loi.getMessage().contains("không ghi được"), loi.getMessage());
    }
}
