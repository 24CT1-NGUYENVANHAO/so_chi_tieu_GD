package ajp201.de04.giaodien;

import ajp201.de04.mang.MayChuTcp;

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
        System.out.println("Bước 1 — đặt ngân sách tháng (bắt buộc trước khi ghi thu chi):");
        System.out.println("      NGANSACH <yyyy-MM> <hạn mức>   |   NGANSACH <yyyy-MM>  (xem lại)");
        System.out.println("Bước 2 — ghi thu chi:");
        System.out.println("      GHI <THU|CHI> <danh mục> <số tiền> <yyyy-MM-dd> <người ghi> [ghi chú]");
        System.out.println("      SUA <id> <danh mục> <số tiền> <yyyy-MM-dd> <người ghi> [ghi chú]");
        System.out.println("      XOA <id>");
        System.out.println("Bước 3 — xem và báo cáo:");
        System.out.println("      XEM [<từ ngày> <đến ngày>]   |   TONG <yyyy-MM>");
        System.out.println("      TONGDM <yyyy-MM>   |   TONGNGUOI <yyyy-MM>   |   BAOCAO <yyyy-MM>");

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

                // Máy chủ kết thúc mỗi phản hồi bằng dòng đánh dấu, nên cứ đọc tới đó.
                boolean conKetNoi = true;
                String phanHoi;
                while ((phanHoi = nhanVe.readLine()) != null) {
                    if (MayChuTcp.KET_THUC_DONG.equals(phanHoi)) {
                        break;
                    }
                    System.out.println(phanHoi);
                }
                if (phanHoi == null) {
                    System.out.println("Máy chủ đã đóng kết nối.");
                    conKetNoi = false;
                }
                String gon = dong.trim();
                if (!conKetNoi || gon.equalsIgnoreCase("thoat") || gon.equalsIgnoreCase("thoát")) {
                    break;
                }
            }
        } catch (IOException e) {
            System.err.println("Không kết nối được tới " + may + ":" + cong + " — " + e.getMessage());
        }
    }
}
