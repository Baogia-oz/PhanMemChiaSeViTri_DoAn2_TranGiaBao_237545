# Phần mềm chia sẻ vị trí — HERE Desktop
Java 17 / Swing / Maven / SQL Server. Không có website hoặc trình duyệt nhúng.
1. Chạy database.sql bằng SSMS. Nếu đã tạo database trước đó thì không chạy lại.
2. Sửa config.properties: db.url, db.user, db.password, here.key, gemini.key.
3. Tạo HERE API key tại https://platform.here.com/ và cấp quyền Raster Tile API v3, Geocoding & Search, Routing v8. Gemini key tại https://aistudio.google.com/apikey.
4. Eclipse: File > Import > Maven > Existing Maven Projects; chọn thư mục chứa pom.xml. JDK 17. Run As > Java Application trên app.Main. Working directory là thư mục chứa config.properties.
5. Đăng ký hai tài khoản (nhập email và mật khẩu ít nhất 8 ký tự rồi bấm Đăng ký), tạo nhóm, mời email thứ hai, chấp nhận lời mời. Nhập tọa độ thủ công và bật chia sẻ. Chọn nhóm và xem bản đồ HERE; cuộn chuột để zoom. Tìm điểm hẹn AI dùng tối đa 5 kết quả tìm kiếm, thời gian đi ô tô, chấm điểm 40% trung bình + 40% tối đa + 20% chênh lệch. Gemini giải thích kết quả nếu có khóa.
## Giới hạn
Chưa kiểm thử API thật, SQL Server hoặc Eclipse. Không có GPS điện thoại tự động, không có backend bảo mật cho Internet. Chỉ dùng SQL Server trong môi trường thử nghiệm tin cậy. Không công khai cổng SQL. Không gửi khóa API hoặc mật khẩu cho người khác. Bản đồ raster có thể cần gói dịch vụ HERE phù hợp. Gemini nhận tên địa điểm và thống kê thời gian, không nhận tọa độ thành viên. Cập nhật vị trí theo chu kỳ 10 giây, không phải WebSocket. Không vẽ tuyến đường chi tiết. API có thể phát sinh chi phí.


## Mã nguồn tách lớp
Main: khởi động và áp dụng giao diện; UITheme: bảng màu, font, icon vector, component bo góc và hộp thoại hiện đại; BaseFrame: trạng thái và tiện ích chung; LoginFrame: màn hình đăng nhập/đăng ký (chuyển tab mượt, thanh độ mạnh mật khẩu, ẩn/hiện mật khẩu); DashboardFrame: giao diện chính (header, sidebar nhóm/GPS/AI, danh sách thành viên); MeetingFrame: tìm điểm hẹn AI; Database: JDBC; PasswordService: mật khẩu; ApiClient: HTTP; HereMap: bản đồ (kéo thả, thu phóng, nút điều khiển nổi). Các lớp giao diện kế thừa nhau để giữ nguyên trạng thái phiên.
