# Đăng nhập nhân viên

Các API dùng tiền tố `/api/auth`. Khách gọi món qua QR vẫn dùng API công khai.

## Cấu hình

- Đặt `JWT_SECRET` bằng một khóa Base64 ngẫu nhiên có ít nhất 32 byte sau khi giải mã. Các tiến trình cùng triển khai dùng chung khóa. Nếu bỏ trống, mỗi lần khởi động sẽ tạo khóa tạm mới, khiến access token cũ mất hiệu lực. Phiên refresh hợp lệ vẫn có thể cấp lại token.
- Trước lần chạy đầu tiên, đặt `ADMIN_INITIAL_USERNAME` và `ADMIN_INITIAL_PASSWORD` trong `backend/.env`, mỗi biến một dòng theo dạng `TÊN_BIẾN=giá_trị`, không bọc dấu nháy. Tên đăng nhập tối đa 20 ký tự. Mật khẩu cần ít nhất 8 ký tự và tối đa 72 byte UTF-8. Có thể khởi động từ thư mục gốc dự án hoặc `backend/`. Biến môi trường của tiến trình được ưu tiên hơn tệp.
- `DataInitializer` chỉ tạo Admin khi bảng `users` trống. Đổi hai biến này không đổi tên, đặt lại mật khẩu hoặc tạo thêm Admin khi đã có tài khoản. Sau khi tạo thành công có thể bỏ hai biến khỏi `backend/.env`.
- `FRONTEND_URL` là origin được phép gửi request và mở WebSocket, mặc định `http://localhost:5173`. Dùng cùng hostname cho web và API khi chạy cục bộ. Cookie dùng `SameSite=Strict` nên hai bên cần cùng site.
- `AUTH_COOKIE_SECURE` mặc định là `true`. Chỉ đặt `false` khi thử nghiệm qua HTTP cục bộ nếu trình duyệt không nhận cookie. Dùng HTTPS khi triển khai.
- Hibernate đang dùng `ddl-auto=update`. Cần quyền thêm bảng `auth_sessions` và các cột `failed_login_attempts`, `locked_until`, `last_login_at` vào `users`. JWT từ phiên bản cũ thiếu mã phiên nên nhân viên cần đăng nhập lại một lần sau nâng cấp.

## API

| Method | Đường dẫn | Dữ liệu và kết quả |
| --- | --- | --- |
| POST | `/login` | JSON gồm `username`, `password`, `rememberMe` tùy chọn. Mỗi lần đăng nhập tạo một phiên riêng. |
| POST | `/refresh-token` | Gửi cookie và header bên dưới. Nhận access token mới cùng cookie mới. |
| GET | `/me` | Dùng Bearer để lấy thông tin và vai trò hiện tại. |
| GET | `/sessions` | Dùng Bearer để liệt kê phiên còn hiệu lực của chính mình. `current` đánh dấu phiên hiện tại. |
| DELETE | `/sessions/{id}` | Dùng Bearer để thu hồi một phiên của mình. ID lấy từ `/sessions`. |
| POST | `/logout` | Dùng Bearer còn hạn hoặc gửi cookie cùng header khi access token hết hạn. |
| POST | `/logout-all` | Dùng Bearer để thu hồi mọi phiên của mình. |

Chỉ Admin có thể đặt lại mật khẩu nhân viên qua `PUT /api/admin/staff/{id}`. Thao tác này thu hồi toàn bộ phiên của nhân viên.

Các API cấp token trả `data.token`, `data.type`, `data.user`, `data.expiryTime` và `data.refreshTokenExpiryTime`. Dùng `Authorization: Bearer <token>` cho API nhân viên. Access token có hạn tối đa 15 phút. Refresh token chỉ nằm trong cookie HttpOnly `resto_refresh` với `Path=/api/auth`. Database lưu giá trị băm của refresh token.

Mặc định `rememberMe=false` tạo cookie phiên và giới hạn phiên trên server ở 12 giờ. Với `rememberMe=true`, cookie và phiên có hạn tối đa 7 ngày. Thời hạn tính từ lúc đăng nhập, không kéo dài khi refresh. Mỗi lần refresh thay cả mã access token và giá trị băm refresh trong cùng giao dịch. Thu hồi phiên vô hiệu hóa cả hai. Job chạy mỗi 5 phút để xóa các dòng đã qua thời hạn phiên.

## Tích hợp trình duyệt

Bật `withCredentials: true` khi dùng Axios để trình duyệt nhận và gửi cookie trên các API auth. Các yêu cầu xác thực bằng cookie cần header `X-Requested-With: XMLHttpRequest`. Không gửi JWT cũ khi gọi login hoặc refresh. Ví dụ làm mới phiên bằng Fetch khi frontend và backend chạy cục bộ:

```js
const result = await fetch("http://localhost:8080/api/auth/refresh-token", {
  method: "POST",
  credentials: "include",
  headers: { "X-Requested-With": "XMLHttpRequest" }
});
```

- Khi mở lại web, chờ khôi phục phiên rồi mới hiển thị trang nội bộ. Giữ access token trong bộ nhớ. Kết nối lại STOMP bằng token mới sau mỗi lần cấp lại. Backend chặn tin nội bộ gửi tới kết nối có phiên hết hạn, bị thay thế hoặc thu hồi.
- Khi API nghiệp vụ trả `401`, dùng chung một yêu cầu refresh cho các request đang chờ. Đồng bộ giữa các tab nếu dùng chung cookie. Chỉ thử lại API ban đầu một lần. Không tự refresh khi chính API login hoặc refresh trả lỗi.
- Nếu refresh trả `401`, xóa trạng thái đăng nhập và về trang login. Với lỗi mạng hoặc lỗi máy chủ, giữ trạng thái để thử lại. `403` có thể là thiếu quyền hoặc thiếu header khi dùng cookie.
- Lần nhập sai thứ 5 sẽ khóa tạm 30 giây. Sau mỗi lần hết khóa mà tiếp tục sai, thời gian chờ tăng gấp đôi đến tối đa 5 phút. Đọc số giây còn lại ở header `Retry-After` của phản hồi `429`. Đăng nhập đúng sẽ đặt lại bộ đếm.
- Admin vô hiệu hóa, đổi username, đổi quyền hoặc đặt lại mật khẩu của nhân viên sẽ thu hồi toàn bộ phiên của nhân viên đó. Khôi phục tài khoản không khôi phục phiên cũ.

## Kiểm thử

Chạy `./mvnw test` hoặc `.\mvnw.cmd test` trong thư mục backend. Các test tích hợp xác thực dùng MockMvc, H2 và PayOS giả lập. Xem `AuthIntegrationTest` và `WebSocketAuthInterceptorTest`.
