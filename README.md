# restaurant-management-system

# BÁO CÁO TỔNG QUAN DỰ ÁN THỰC TẬP TỐT NGHIỆP

**Tên đề tài:** Xây dựng hệ thống Web POS quản lý đặt bàn và vận hành nhà hàng thời gian thực (Hủ Tiếu RESTO)
**Sinh viên thực hiện:** Võ Cao Tấn Ngọc
**Chuyên ngành:** Công nghệ thông tin / Kỹ thuật phần mềm
**Trường:** Đại học Giao thông Vận tải
**Thời gian thực hiện:** 8 tuần (25/07/2026 – 20/09/2026)

---

## I. MỤC TIÊU DỰ ÁN
Áp dụng các kiến thức chuyên ngành để giải quyết bài toán số hóa quy trình vận hành tại quán hủ tiếu của gia đình. Hệ thống nhằm mục đích:
*   Thay thế quy trình ghi nhận order bằng giấy thủ công, giảm thiểu sai sót trong quá trình phục vụ.
*   Tối ưu hóa luồng giao tiếp giữa Nhân viên phục vụ, Bếp và Thu ngân theo thời gian thực (Real-time).
*   Cung cấp công cụ thống kê trực quan (Dashboard) giúp người quản lý kiểm soát doanh thu, chi phí và lượng nguyên liệu tiêu thụ mỗi ngày.
*   Đảm bảo hệ thống hoạt động ổn định, tốc độ phản hồi tính bằng mili-giây trên mạng nội bộ (Local Network) của quán.

---

## II. NGĂN XẾP CÔNG NGHỆ (TECH STACK)
*   **Frontend (UI/UX):** ReactJS (Xây dựng Single Page Application, thiết kế theo hệ màu chuẩn Glassline, responsive đa nền tảng Desktop/Tablet/Mobile).
*   **Backend (API & Logic):** Java Spring Boot (RESTful API).
*   **Cơ sở dữ liệu (Database):** MySQL / PostgreSQL.
*   **Kiến trúc & Triển khai:** Mô hình Client - Server nội bộ, triển khai bằng Docker. Máy chủ đặt tại quầy thu ngân, các thiết bị di động kết nối qua mạng Wi-Fi (IP LAN).
*   **Tích hợp:** Thanh toán VNPAY Gateway (Chuyển khoản VietQR/Thẻ).

---

## III. SƠ ĐỒ CƠ SỞ DỮ LIỆU CỐT LÕI (ERD SUMMARY)
Hệ thống xoay quanh các thực thể (Entities) chính để quản lý luồng dữ liệu xuyên suốt:
*   `USERS`: Quản lý tài khoản (Admin, Cashier, Chef, Waiter) phân quyền bằng `Roles`.
*   `TABLES` & `AREAS`: Quản lý sơ đồ bàn vật lý (Trong nhà, Sân vườn) và trạng thái (AVAILABLE, OCCUPIED). Mỗi bàn có một `qrUrl` riêng.
*   `PRODUCTS` & `CATEGORIES`: Quản lý thực đơn. Đặc biệt có cờ `isAvailable` để kiểm soát tình trạng còn/hết nguyên liệu.
*   `ORDERS` & `ORDERITEMS`: Quản lý vòng đời đơn hàng. `ORDERS` lưu tổng tiền, loại đơn (Ăn tại chỗ/Mang về/Giao hàng). `ORDERITEMS` lưu chi tiết từng món, số lượng, ghi chú đặc biệt ("nhiều hành", "không giá") và trạng thái từng món.
*   `PAYMENTS`: Lưu vết giao dịch, phương thức (Tiền mặt, VNPAY, POS) và trạng thái thanh toán.
*   `DAILYREPORTS`: Thống kê doanh thu và tổng số đơn hàng theo ngày.

---

## IV. PHÂN QUYỀN VÀ LUỒNG NGHIỆP VỤ (ROLES & FLOWS)
Hệ thống được thiết kế với 4 vai trò quản trị và 1 góc nhìn của khách hàng, vận hành theo một luồng khép kín:

### 1. Quản lý (Admin) - Quyền lực tối cao
Người nắm toàn quyền hệ thống, theo dõi tổng quan tình hình kinh doanh qua Dashboard trực quan.
*   **CRUD Quản lý:** Quản lý toàn diện Danh sách nhân viên, Thực đơn (Món ăn, Danh mục), Sơ đồ bàn, Chi phí.
*   **Quản lý Bật/Tắt món:** Khóa nhanh các món trên hệ thống khi có sự cố.
*   **Dashboard Báo cáo:** Theo dõi doanh thu theo ngày/giờ cao điểm, tỷ lệ phương thức thanh toán, số lượng món ăn bán chạy, xuất báo cáo (Excel).

### 2. Thu ngân (Cashier) - Chốt chặn tài chính
Người kiểm soát doanh thu và luồng thanh toán tại quầy máy tính chính.
*   **Màn hình Sơ đồ bàn (Grid):** Bao quát toàn bộ trạng thái bàn (Có khách/Trống), các đơn Mang về (Takeaway) và Giao hàng (Delivery).
*   **Xử lý Thanh toán:** Tiếp nhận yêu cầu thanh toán từ Phục vụ. Xử lý linh hoạt các phương thức: Tiền mặt, Quét mã VNPAY.
*   **Hoàn tất & In Bill:** Chuyển trạng thái đơn hàng sang "Hoàn thành" và xuất hóa đơn giấy cho khách.

### 3. Đầu bếp (Chef) - Trái tim vận hành (KDS)
Giao diện tĩnh lặng, độ tương phản cao, thao tác nhanh gọn bằng một chạm.
*   **Màn hình KDS 2 cột:** Cột trái hiển thị các món "Chờ chế biến", Cột phải hiển thị "Đã xong/Chờ cung ứng".
*   **Nút "Báo Hết Món" (Out of Stock Alert):** Trực tiếp thay đổi cờ `isAvailable` của sản phẩm. Khi bếp báo hết, hệ thống lập tức khóa món đó trên màn hình Phục vụ và Thu ngân.
*   **Xác nhận "Xong" (Ready):** Bấm nút hoàn thành để đồng bộ trạng thái, gọi Phục vụ đến lấy món.

### 4. Nhân viên phục vụ (Waiter) - Điểm chạm khách hàng
Thao tác trên Mobile/Tablet POS, giao diện Responsive lưới 2 cột gọn nhẹ.
*   **Kiểm soát trạng thái:** Xem sơ đồ bàn trực tiếp trên điện thoại để xếp chỗ cho khách.
*   **Giao diện Đặt món (Order POS):** Mở bàn, chọn món nhanh kèm hình ảnh, thêm ghi chú (Text note) cho từng món. Gửi lệnh "Gửi đơn xuống bếp".
*   **Yêu cầu Thanh toán:** Nhấn nút chuyển trạng thái bàn sang `AWAITING_PAYMENT` để thông báo lên màn hình Thu ngân mà không cần di chuyển về quầy.

### 5. Khách hàng (Customer) - Trải nghiệm tự phục vụ
*   **Quét mã QR:** Khách hàng dùng điện thoại cá nhân quét mã QR đặt tại bàn (`qrUrl`).
*   **Theo dõi Đơn hàng:** Chỉ được quyền xem chi tiết danh sách các món đang gọi của ĐÚNG bàn đó, tổng tiền và trạng thái (Đang nấu/Đã lên món) để chủ động kiểm soát bữa ăn của mình.

---

## V. CHI TIẾT LUỒNG VẬN HÀNH THỰC TẾ (REAL-TIME FLOW)
1. **Tiếp đón & Order:** Khách vào quán, Phục vụ mở Mobile POS, chọn bàn trống. Khách gọi món, Phục vụ thao tác chạm để thêm món (kèm ghi chú) và bấm **Gửi Đơn Xuống Bếp**.
2. **Chế biến:** Màn hình KDS của Đầu bếp lập tức nảy thẻ món ăn. Bếp nấu xong món nào bấm **Xong** món đó. Trạng thái cập nhật ngược lại thiết bị của Phục vụ.
3. **Lên món:** Phục vụ mang đồ ăn từ khu vực bếp ra bàn cho khách.
4. **Hết nguyên liệu đột xuất:** Đầu bếp phát hiện hết hủ tiếu, bấm **Báo Hết**. Lập tức nút "Hủ Tiếu" trên điện thoại Phục vụ và máy Thu ngân bị vô hiệu hóa, không cho nhận thêm order.
5. **Thanh toán:** Khách báo tính tiền, Phục vụ bấm **Yêu Cầu Thanh Toán** trên điện thoại.
6. **Chốt đơn:** Bàn trên màn hình Thu ngân nhấp nháy. Thu ngân in tạm tính, nhận tiền (Tiền mặt/VNPAY), bấm xác nhận. Bàn tự động chuyển về trạng thái Trống, sẵn sàng đón lượt khách mới. Dữ liệu đẩy về Admin Dashboard.