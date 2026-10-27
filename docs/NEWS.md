# Bản tin hướng nghiệp

## Học sinh

Mở **Bản tin** trên thanh điều hướng. Trang hiển thị một bài nổi bật mới nhất, các hạn đăng ký còn hiệu lực, danh sách bài và mục video khi có video thật. Tìm theo tiêu đề/tóm tắt; lọc chuyên mục, trường, năm, định dạng hoặc tag. Mỗi lượt lấy tối đa 9 bài; nút **Xem thêm bản tin** tải trang kế tiếp từ server.

Trang chi tiết phân biệt bài biên soạn và bài giới thiệu từ nguồn ngoài; ngày hiển thị là ngày xuất bản trên website này. Nội dung chỉ là văn bản, không thực thi HTML hoặc script. Link nguồn mở tab mới. Video mở tại nguồn, không tự phát hoặc tải iframe bên thứ ba.

Học sinh có thể đi từ bản tin đến trường, chương trình tra điểm hoặc nghề có chung tag. Chi tiết nghề có các bản tin cùng tag; trang trường có các bài gắn với trường. Các liên kết tới dữ liệu đã ẩn không được công khai.

## Quản trị

Đăng nhập admin → **Quản trị nội dung → Bản tin**. Có thể truy cập `/admin?tab=news`.

1. Chọn **Thêm bản tin**, nhập tiêu đề, tóm tắt, chuyên mục và loại bài.
2. Với bài tổng hợp, nhập tên nguồn và URL bài gốc cụ thể. Với bài tự viết, đánh dấu tự biên soạn, điền tên tác giả/đơn vị và nội dung. Video bắt buộc có URL nguồn khi xuất bản.
3. Ảnh đại diện dùng URL HTTP/HTTPS có quyền sử dụng, hoặc để trống để dùng nền biểu tượng của giao diện. Chưa có tính năng tải ảnh lên server.
4. Có thể gắn trường, chương trình và tag từ danh mục. Hạn đăng ký là trường tùy chọn; hệ thống hiện **Sắp hết hạn** trong 7 ngày cuối và **Đã hết hạn** khi quá hạn. Mục Mốc cần nhớ chỉ hiện hạn chưa qua.
5. Chọn **Xem trước** để kiểm tra nội dung chưa lưu. Chọn trạng thái rồi **Lưu bản tin**.

Trạng thái **Nháp** và **Lưu trữ/ẩn** không có trong API công khai, kể cả truy cập trực tiếp ID. **Công khai** với giờ xuất bản trong tương lai sẽ tự xuất hiện khi đến giờ, không cần một job chạy nền. Nhập thời gian theo giờ thiết bị; lưu UTC. Nếu nhiều bài nổi bật, website chọn bài công khai có ngày xuất bản mới nhất. Xóa là xóa mềm; các thao tác được ghi audit. Bản đang sửa bị cập nhật ở nơi khác sẽ báo xung đột để tránh ghi đè.

## Dữ liệu và triển khai

Migration `V11__news_editorial.sql` thêm `news_posts` và ba bảng liên kết `news_schools`, `news_programs`, `news_tags` có khóa ngoại. Bài được phân trang/lọc ngay trong PostgreSQL; không tải toàn bộ nội dung về trình duyệt để lọc.

Hai liên kết ban đầu được tổng hợp từ trang chính thức, không sử dụng các tiêu đề/video mẫu cũ:

- [Thông tin tuyển sinh UET 2026](https://tuyensinh.uet.vnu.edu.vn/ban-nen-biet/thong-tin-tuyen-sinh-dai-hoc-chinh-quy-nam-2026/).
- [Phương án dự kiến HUST 2026](https://www.hust.edu.vn/vi/tuyen-sinh/dai-hoc/thong-tin-tuyen-sinh-dai-hoc-nam-2026-651881.html). Có ghi rõ tính chất dự kiến và yêu cầu đối chiếu cập nhật chính thức.

Không tạo video hoặc thời hạn học bổng giả. Những mục chưa có dữ liệu thật được ẩn hoặc hiện trạng thái trống. Nội dung mới được cập nhật qua quản trị; chưa có tự lấy tin/RSS, tự đăng, hoặc cá nhân hóa theo kết quả Holland.

Sau khi thay backend cần khởi động lại tiến trình đang chạy để Flyway tạo bảng và nạp bản mới. Không cần xóa hay tạo lại database. Bản tin đã được triển khai Azure theo yêu cầu ngày 22/10/2026; xem `AZURE_DEPLOYMENT.md` để biết bản phát hành và bản sao lưu.
