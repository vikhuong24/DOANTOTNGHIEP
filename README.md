# DOANTOTNGHIEP
Hệ thống Website gây quỹ trường phổ thông chuyên biệt Nguyễn Đình Chiểu (Backend - Spring Boot 3 & MySQL)

## Chạy cục bộ

Đặt thư mục làm việc của IntelliJ hoặc terminal là DATN_BE. Spring Boot tự đọc tệp .env.properties tại đây nếu có. Tệp này được Git bỏ qua và không đóng gói vào JAR. Không chia sẻ hoặc commit tệp.

Trên máy mới, cấu hình DB_PASSWORD và JWT_SECRET qua biến môi trường hoặc hai dòng KEY=value trong .env.properties. JWT_SECRET là khóa Base64 của môi trường tương ứng. Biến môi trường ưu tiên hơn tệp. Đảm bảo MySQL đang chạy và schema đã sẵn sàng trước khi chạy GayQuyApplication hoặc mvn spring-boot:run.

## Phân bổ kinh phí dùng chung

Với MySQL đã có dữ liệu, sao lưu và chọn đúng schema trước khi chạy một lần shared-distribution.sql trong thư mục DATN_BE. Không chạy lại schema.sql. Bản cài mới dùng schema.sql đã cập nhật. Không đổi mahocsinh về NOT NULL nếu đã có dòng dùng chung.

Cán bộ chọn Phân bổ kinh phí → Hạng mục dùng chung, nhập tên công trình và tổng tiền một lần. Một đợt chỉ dùng một hình thức. API nhận soTienChung từ 1.000 đồng, ghiChuChung tùy chọn và chiTietPhanBo rỗng. Hình thức cá nhân vẫn dùng chiTietPhanBo như cũ. Dòng chi chung không có mã học sinh, không tăng số học sinh nhận tiền, không tạo khoản nhận cho từng phụ huynh. Vẫn áp dụng kiểm tra số dư và duyệt trước khi xác nhận đã trao.

## Tệp và minh chứng trên Swagger

- Guest → GET /guest/distributions là sao kê các khoản đã trao.
- Files → POST /files/upload chỉ lưu tệp, trả url và fileName. Dùng folder campaigns cho ảnh bìa, receipts cho biên lai chuyển khoản. Ứng dụng gửi URL trong bước lưu chiến dịch hoặc thông báo chuyển khoản.
- Fundraiser → POST /fundraiser/evidences/upload tạo một minh chứng. POST /fundraiser/evidences/uploads nhận nhiều tệp, mỗi tệp tạo một bản ghi riêng. Đăng nhập với vai trò cán bộ hoặc admin, nhấn Try it out, thêm các tệp ở files, nhập madotphanbo hoặc mabaitaitro. Nếu nhập cả hai phải cùng chiến dịch.
- Ví dụ chọn ảnh trước, PDF sau, nhập HINHANH,HOADON ở loaitailieu rồi nhấn Execute. Bỏ trống để tự phân loại PDF là hóa đơn và ảnh là hình ảnh. Ảnh chụp hóa đơn cần chọn HOADON. Mỗi tệp tối đa 20 MB, tổng request tối đa 25 MB. Đọc result theo index bắt đầu từ 0 và kiểm tra saved từng tệp trước khi gửi lại.
