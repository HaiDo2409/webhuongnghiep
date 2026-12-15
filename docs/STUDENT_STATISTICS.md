# Thống kê học sinh

Admin mở **Quản trị nội dung → Thống kê học sinh**, hoặc `/admin?tab=statistics`.

## Nội dung

- Tổng số tài khoản học sinh theo tên/tài khoản, cấp học và lớp; số đã/chưa có bài phù hợp; tổng lượt Holland và Đa trí tuệ.
- Biểu đồ mạng nhện dùng thang cố định 0–100, có bảng số liệu chi tiết: phân bố nhóm Holland có điểm cao nhất, điểm trung bình từng nhóm Holland và Đa trí tuệ trên thang chuẩn hóa 0–100.
- Danh sách phân trang 20 học sinh, số lượt làm và ngày gần nhất trong bộ lọc. Học sinh chưa làm bài hoặc tài khoản đã khóa vẫn được hiển thị, với trạng thái rõ ràng.
- Bấm **Xem kết quả** để mở lịch sử từng học sinh. Mở một lượt để xem điểm chuẩn hóa và điểm gốc đã lưu, tên bộ câu hỏi, phiên bản và thời gian. Lịch sử phân trang 20 lượt, không giới hạn ở 50 lượt như API hồ sơ cá nhân.
- Trong cửa sổ lịch sử có thể bỏ lọc ngày/loại bài để xem toàn bộ lịch sử còn lưu của học sinh.

## Quy tắc đếm

Chỉ tính `app_users.role='STUDENT'`. Không tính tài khoản admin, kết quả khách có `user_id=null`, hoặc kết quả đã xóa mềm. Bài khách đã được học sinh nhận vào tài khoản sau đăng nhập được tính bình thường. Kết quả cũ vẫn được tính khi phiên bản câu hỏi đã lưu trữ/xóa mềm; không chấm lại điểm theo bộ câu hỏi hiện tại.

**Bài gần nhất** là mặc định: lấy một lượt mới nhất cho mỗi học sinh, mỗi loại trắc nghiệm, **sau khi lọc thời gian**. Xem cả hai loại có thể có hai mẫu cho một học sinh. Khi trùng thời gian, dùng ID giảm dần để chọn ổn định. **Tất cả lượt làm** dùng mọi lượt phù hợp; người làm nhiều lần sẽ có trọng số lớn hơn.

Số tài khoản chỉ phụ thuộc tên/cấp học/lớp; số đã làm và số lượt phụ thuộc cả loại bài và thời gian. Vì vậy, chọn một khoảng ngày cũ vẫn thấy học sinh hiện có nhưng chưa có bài trong khoảng đó. Mẫu biểu đồ khác số tài khoản và số lượt gốc khi chọn chế độ gần nhất.

Ngày bắt đầu lấy từ 00:00 và ngày kết thúc lấy đến trước 00:00 ngày kế tiếp, theo `Asia/Ho_Chi_Minh` (giờ Việt Nam). Lọc cấp học/lớp từ thông tin học sinh tự khai trong hồ sơ; thiếu thông tin không loại học sinh khỏi danh sách mặc định.

Với phân bố Holland, mỗi bài được tính vào tất cả nhóm đồng điểm cao nhất; tổng tỷ lệ có thể vượt 100%. Trung bình chỉ dùng bài có điểm của nhóm đó. Các phiên bản bộ câu hỏi có thể khác nội dung; biểu đồ chỉ tham khảo, không dùng để xếp hạng năng lực học sinh.

## Phân quyền và dữ liệu

Các endpoint dưới `/api/admin/student-statistics` đều gọi kiểm tra vai trò admin từ database, không chỉ dựa vào giao diện. Học sinh bị từ chối kể cả gọi API trực tiếp. Endpoint chi tiết chỉ nhận ID tài khoản STUDENT; không dùng để xem tài khoản quản trị.

Phản hồi chỉ chứa tên hiển thị, tên đăng nhập, cấp học/lớp, trạng thái, các số đếm và kết quả cần thiết. Không trả mật khẩu/băm mật khẩu, email, phiên đăng nhập, hồ sơ điểm môn học hoặc đáp án từng câu. Tính năng chỉ đọc dữ liệu, không sửa/xóa bài học sinh.

Tổng hợp và phân trang thực hiện ở PostgreSQL, không tải toàn bộ lịch sử về trình duyệt. `V12__student_statistics_index.sql` thêm chỉ mục cho kết quả đã gắn tài khoản và chưa bị xóa; không thay đổi dữ liệu hiện có. Bộ lọc hợp lệ trước khi truy vấn, phân trang giới hạn 50 mục/lượt.

## Trạng thái triển khai

Đã kiểm tra local và cập nhật lên **Azure ngày 22/10/2026**, bản `20261022-140717-student-statistics`, theo yêu cầu triển khai của người dùng. Không thêm dữ liệu học sinh giả vào database thật; dữ liệu kiểm thử nằm trong database test và được rollback.

## Hồ sơ học tập

Cấp học lưu riêng ở `student_profiles.data.educationLevel`: `PRIMARY` (Tiểu học), `LOWER_SECONDARY` (THCS), `UPPER_SECONDARY` (THPT), `OTHER` (Khác). Tên trường cũ `schoolName` được giữ nguyên; không tự coi tên trường là cấp học. Hồ sơ chưa chọn cấp học vẫn xuất hiện trong thống kê chung.

Lớp dùng danh sách 1–12. Server chỉ nhận chuỗi số nguyên 1–12 hoặc để trống/chưa khai báo; từ chối 0, 13, số lẻ, tên lớp như 12A. Dữ liệu lớp cũ ngoài phạm vi cần được người dùng chọn lại khi lưu hồ sơ.
