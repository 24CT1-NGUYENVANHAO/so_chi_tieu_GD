package ajp201.de04.giaodien;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Client dòng lệnh: người dùng gõ lệnh GHI / XEM / TONG, client gửi qua TCP và in phản hồi.
 * Phục vụ F11 (phía giao diện của máy chủ TCP).
 */
public class ClientTcp {

    /** Cách chạy: java -cp bin ajp201.de04.giaodien.ClientTcp localhost 9000 */
    public static void main(String[] args) {
        String may = args.length > 0 ? args[0] : "localhost";
        int cong = 9000;
        if (args.length > 1) {
            try {
                cong = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.err.println("Cổng không hợp lệ: " + args[1]);
                return;
            }
        }

        System.out.println("Kết nối tới " + may + ":" + cong + " (gõ THOAT để thoát)");
        System.out.println("Lệnh: GHI <THU|CHI> <danh mục> <số tiền> <yyyy-MM-dd> <người ghi> [ghi chú]");
        System.out.println("      SUA <id> <danh mục> <số tiền> <yyyy-MM-dd> <người ghi> [ghi chú]");
        System.out.println("      XOA <id>   |   XEM [<từ ngày> <đến ngày>]   |   TONG <yyyy-MM>");

        try (Socket socket = new Socket(may, cong);
             BufferedReader banPhim = new BufferedReader(
                     new InputStreamReader(System.in, StandardCharsets.UTF_8));
             BufferedWriter guiDi = new BufferedWriter(
                     new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
             BufferedReader nhanVe = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

            String dong;
            while ((dong = banPhim.readLine()) != null) {
                guiDi.write(dong);
                guiDi.write('\n');
                guiDi.flush();
                if (dong.trim().equalsIgnoreCase("thoat") || dong.trim().equalsIgnoreCase("thoát")) {
                    System.out.println(nhanVe.readLine());
                    break;
                }
                String phanHoi = nhanVe.readLine();
                if (phanHoi == null) {
                    System.out.println("Máy chủ đã đóng kết nối.");
                    break;
                }
                System.out.println(phanHoi);
                // XEM trả về nhiều dòng: dòng đầu "Có n khoản:" cho biết còn phải đọc bao nhiêu dòng nữa.
                int soDongThem = soDongThemCua(phanHoi);
                for (int i = 0; i < soDongThem; i++) {
                    String dongThem = nhanVe.readLine();
                    if (dongThem == null) {
                        break;
                    }
                    System.out.println(dongThem);
                }
            }
        } catch (IOException e) {
            System.err.println("Không kết nối được tới " + may + ":" + cong + " — " + e.getMessage());
        }
    }

    /** Dòng "Có 3 khoản:" nghĩa là còn 3 dòng chi tiết phải đọc tiếp. */
    private static int soDongThemCua(String phanHoi) {
        if (!phanHoi.startsWith("Có ") || !phanHoi.endsWith("khoản:")) {
            return 0;
        }
        String giua = phanHoi.substring(3, phanHoi.length() - "khoản:".length()).trim();
        try {
            return Integer.parseInt(giua);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
