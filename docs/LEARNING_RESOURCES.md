# Lộ trình STEM: khóa học và cổng thông tin

Bản local ngày 31/10/2026, chưa triển khai Azure.

## Quản trị
- Mở Quản trị → Lộ trình STEM (`/admin?tab=learning`). Thêm nhóm kỹ năng, khóa học/nội dung hoặc cổng thông tin.
- Khóa học: chọn nhóm cha, tên, mô tả nhiều dòng (tối đa20000 ký tự), link khóa học tùy chọn; thêm tối đa50 link bài học có tên, URL, tên nền tảng và nhãn miễn phí tự khai. Nhóm cũng có thể có mô tả và tài liệu.
- Cổng thông tin: nhập tên, chuyên mục, mô tả và URL bắt buộc; có thể chọn chuyên mục gợi ý hoặc nhập chuyên mục mới.
- Thứ tự hiển thị tăng dần theo số admin nhập, sau đó theo tên/ID. Chọn Công khai để hiển thị; khóa học chỉ xuất hiện khi toàn bộ nhóm cha cũng công khai và chưa xóa.
- Sửa lưu theo revision để không ghi đè sửa đổi đồng thời. Loại mục không đổi sau khi tạo; có thể chuyển nhóm cha, nhưng không tạo vòng lặp hoặc sâu quá8 cấp.
- Xóa mềm; xem Mục đã xóa để khôi phục. Xóa nhóm không xóa con; các mục con tạm ẩn. Khôi phục nhóm giữ trạng thái công khai/ẩn trước đó; cần khôi phục nhóm cha trước khi khôi phục con.
- Các thay đổi tạo/sửa/xóa/khôi phục được ghi audit. API kiểm tra ADMIN và CSRF, không chỉ ẩn nút.

## Hiển thị và dữ liệu
- `/ky-nang` tải GET `/api/learning-resources` ở chế độ backend. Bản đồ giữ dạng mở rộng các mục; mở khóa học để đọc mô tả đầy đủ và bấm link bài học. Cổng thông tin nhóm theo chuyên mục, mở tab mới.
- Nội dung chỉ là văn bản, không chạy HTML/script. URL chỉ nhận HTTP/HTTPS có hostname, không chấp nhận thông tin đăng nhập trong URL hoặc javascript/file/đường dẫn tương đối. Không tự đánh dấu link mới là nguồn chính thức/đã xác minh.
- V20 tạo learning_resources; nhập một lần toàn bộ cây SKILL_MAP và12 cổng thông tin đang có, giữ slug neo trang và các link/mô tả gốc. Không sửa migration đã chạy hay nội dung trong database khi ứng dụng khởi động lại.
- API admin GET/POST `/api/admin/learning-resources`, PUT/DELETE `/{id}`, POST `/{id}/restore?revision=...`.
- Chế độ demo vẫn dùng dữ liệu tĩnh cũ. Khi bật backend mà API lỗi, trang báo lỗi/thử lại, không âm thầm dùng dữ liệu demo.
- Chưa có upload video, theo dõi tiến độ học, chứng chỉ hoặc tự kiểm tra nội dung link. Đây là quản lý nội dung và liên kết học tập.

## Kiểm tra local31/10
- V20 đã chạy trên huongnghiep_test;2test tích hợp PostgreSQL đạt,0lỗi/0bỏqua, rollback. Kiểm tra dữ liệu gốc, vòng lặp, link/CSRF/quyền, revision và khôi phục nhóm giữ bài học.
- Build/lint6file sửa/diff-check đạt; lint toàn dự án13lỗi/8cảnh báo cũ. Admin đã tạo/lưu khóa học có mô tả và link bài học quaUI; phía học sinh mở xem đúng; cổng có link và trườngURL bắt buộc; desktop/mobile375px không tràn. Đã sửa cách xếp nhãn bài học trên mobile.
- Đã dọn nhóm/khóa/cổngQA tạm; giữ dữ liệu cũ. Chưa triển khai Azure.

## Tài liệu PDF — local 31/10/2026
- Admin chọn file trực tiếp trong trình soạn bản tin/khóa học (nhóm kỹ năng cũng hỗ trợ). Tối đa10file mỗi nội dung,10MiB/file; hiển thị tên/dung lượng, gỡ tài liệu khi sửa; học sinh có Mở PDF và Tải xuống. Bản tin có loại DOCUMENT (Tài liệu PDF), vẫn cho đính kèm ở ARTICLE/VIDEO; DOCUMENT công khai cần ít nhất1PDF, tên nguồn/tác giả và tóm tắt, không bắt buộc URL nguồn.
- POST /api/admin/documents (multipart file), DELETE /api/admin/documents/{id} cho file chưa từng gắn nội dung: ADMIN+CSRF; GET /api/documents/{id}[?download=true]. Payload soạn nội dung thêm documentIds; bỏ trường này giữ đính kèm cũ, mảng rỗng gỡ toàn bộ. Trả metadata documents ở chi tiết bản tin/cây kỹ năng, không tải blob trong danh sách.
- V21 lưu PDF bytea trong PostgreSQL, liên kết news_documents/learning_documents. File mới tải chưa gắn chỉ admin xem; công khai khi có ít nhất1bản tin đã xuất bản (không hẹn tương lai/xóa) hoặc khóa học cùng toàn bộ cha công khai/chưa xóa. Ẩn/gỡ hết liên kết công khai thì URL trả404; admin vẫn đọc. File đã tải về trước đó không thể thu hồi khỏi thiết bị người đọc.
- PDFBox3.0.8 đọc cấu trúc: chặn file giả/hỏng/mật khẩu,0hoặc>2000trang, JavaScript/hành động nguy hiểm và file nhúng đã nhận diện; giới hạn độ phức tạp. Đây không phải quét antivirus. Phản hồi application/pdf, nosniff, no-store, Content-Disposition UTF8; CSP chỉ giới hạn frame-ancestors để không chặn trình xem PDF tích hợp Chromium.
- Gỡ file đã lưu chỉ bỏ liên kết; blob giữ lại, không ghi đè file cũ. File tải lên rồi bỏ đóng form vẫn riêng tư nhưng chưa có tác vụ dọn tự động; cần theo dõi dung lượng DB/backup. Backup DB bao gồm PDF; lượng tài liệu lớn nên chuyển sang object storage và bổ sung quét mã độc/dọn staging.
- Multipart backend10MB/file,11MB/request; mẫu Nginx client_max_body_size11m. Excel vẫn kiểm tra2MB tại dịch vụ. Khi triển khai phải áp cấu hình proxy mới, backup trước migration; chưa thay đổi Azure.
- Kiểm thử local:14đạt/0lỗi/0bỏqua (4unit PDF,10PostgreSQL gồm bản tin/khóa học/PDF), build đạt; lint13lỗi/8cảnh báo cũ, thành phần PDF và phần lộ trình0lỗi/0cảnh báo. Chọn file qua tự động trình duyệt bị chặn do extension chưa có quyền file URL; đã tải multipart qua API thật và đối chiếu byte PDF trả về. Không tự bật quyền extension.
- UI desktop/mobile375px đã xem bản tin và khóa học có PDF, không tràn ngang; nút Tải xuống tải file thật khớp byte gốc. Trình xem PDF tích hợp Edge chỉ trả ảnh xám cho công cụ, chưa xác minh hiển thị trang PDF bằng mắt. Kiểm thử cuối7PDF đạt/0lỗi/0bỏqua, bổ sung Range bytes=0-4 trả206 và header; không cộng trùng với14test trước.
