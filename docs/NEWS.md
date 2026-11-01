# Bản tin hướng nghiệp

## Học sinh

Mở **Bản tin** trên thanh điều hướng. Trang hiển thị một bài nổi bật mới nhất, các hạn đăng ký còn hiệu lực, danh sách bài và mục video khi có video thật. Tìm theo tiêu đề/tóm tắt; lọc chuyên mục, trường, năm, định dạng hoặc tag. Mỗi lượt lấy tối đa 9 bài; nút **Xem thêm bản tin** tải trang kế tiếp từ server.

Trang chi tiết phân biệt bài biên soạn và bài giới thiệu từ nguồn ngoài; ngày hiển thị là ngày xuất bản trên website này. Nội dung chỉ là văn bản, không thực thi HTML hoặc script. Link nguồn mở tab mới. Ở chế độ Nhúng, khung YouTube và ảnh xem trước hiển thị ngay khi mở bài; người xem bấm nút phát của YouTube để xem, video không tự phát. Trình phát dùng youtube-nocookie.com; luôn có nút mở YouTube dự phòng. Video ở nguồn khác vẫn mở tại nguồn.

Học sinh có thể đi từ bản tin đến trường, chương trình tra điểm hoặc nghề có chung tag. Chi tiết nghề có các bản tin cùng tag; trang trường có các bài gắn với trường. Các liên kết tới dữ liệu đã ẩn không được công khai.

## Quản trị

Đăng nhập admin → **Quản trị nội dung → Bản tin**. Có thể truy cập `/admin?tab=news`.

1. Chọn **Thêm bản tin**, nhập tiêu đề, tóm tắt, chuyên mục và loại bài.
2. Với bài tổng hợp, nhập tên nguồn và URL bài gốc cụ thể. Với bài tự viết, đánh dấu tự biên soạn, điền tên tác giả/đơn vị và nội dung. Video bắt buộc có URL nguồn hoặc link YouTube khi xuất bản; với loại Video, link YouTube có thể dùng làm nguồn nếu ô nguồn trống.
3. Ảnh đại diện dùng URL HTTP/HTTPS có quyền sử dụng, hoặc để trống để dùng nền biểu tượng của giao diện. Chưa có tính năng tải ảnh lên server.
4. Ô **Link video YouTube** nhận link HTTPS chia sẻ `youtu.be/...`, `youtube.com/watch?v=...`, `/shorts/...` hoặc `/embed/...`; mỗi bài tối đa một video, dùng được cả với loại Bài viết. Không dán HTML/iframe hoặc link kênh/playlist. Có khung xem trước dưới ô nhập; link sai bị chặn khi lưu ở cả giao diện và API. Ảnh đại diện vẫn dùng cho thẻ bản tin. Video cần được chủ kênh cho phép nhúng; video bị xóa/riêng tư/hạn chế có thể phải mở trên YouTube.
5. Có thể gắn trường, chương trình và tag từ danh mục. Hạn đăng ký là trường tùy chọn; hệ thống hiện **Sắp hết hạn** trong 7 ngày cuối và **Đã hết hạn** khi quá hạn. Mục Mốc cần nhớ chỉ hiện hạn chưa qua.
6. Chọn **Xem trước** để kiểm tra nội dung chưa lưu. Chọn trạng thái rồi **Lưu bản tin**.

Trạng thái **Nháp** và **Lưu trữ/ẩn** không có trong API công khai, kể cả truy cập trực tiếp ID. **Công khai** với giờ xuất bản trong tương lai sẽ tự xuất hiện khi đến giờ, không cần một job chạy nền. Nhập thời gian theo giờ thiết bị; lưu UTC. Nếu nhiều bài nổi bật, website chọn bài công khai có ngày xuất bản mới nhất. Xóa là xóa mềm; các thao tác được ghi audit. Bản đang sửa bị cập nhật ở nơi khác sẽ báo xung đột để tránh ghi đè.

## Dữ liệu và triển khai

Migration mới `V16__news_youtube_video.sql` thêm cột tùy chọn `video_url`; không sửa dữ liệu nguồn/bài cũ. Backend chuẩn hóa link thành URL watch từ mã video hợp lệ, chỉ cho tên miền YouTube đã định trước. Link nguồn YouTube của bài Video cũ được nhận diện khi hiển thị, không cần ghi lại hàng loạt. Không cần API key hoặc tải video lên server.

Migration `V11__news_editorial.sql` thêm `news_posts` và ba bảng liên kết `news_schools`, `news_programs`, `news_tags` có khóa ngoại. Bài được phân trang/lọc ngay trong PostgreSQL; không tải toàn bộ nội dung về trình duyệt để lọc.

Hai liên kết ban đầu được tổng hợp từ trang chính thức, không sử dụng các tiêu đề/video mẫu cũ:

- [Thông tin tuyển sinh UET 2026](https://tuyensinh.uet.vnu.edu.vn/ban-nen-biet/thong-tin-tuyen-sinh-dai-hoc-chinh-quy-nam-2026/).
- [Phương án dự kiến HUST 2026](https://www.hust.edu.vn/vi/tuyen-sinh/dai-hoc/thong-tin-tuyen-sinh-dai-hoc-nam-2026-651881.html). Có ghi rõ tính chất dự kiến và yêu cầu đối chiếu cập nhật chính thức.

Không tạo video hoặc thời hạn học bổng giả. Những mục chưa có dữ liệu thật được ẩn hoặc hiện trạng thái trống. Nội dung mới được cập nhật qua quản trị; chưa có tự lấy tin/RSS, tự đăng, hoặc cá nhân hóa theo kết quả Holland.

Sau khi thay backend cần khởi động lại tiến trình đang chạy để Flyway tạo bảng và nạp bản mới. Không cần xóa hay tạo lại database. Bản tin đã được triển khai Azure theo yêu cầu ngày 22/10/2026; xem `AZURE_DEPLOYMENT.md` để biết bản phát hành và bản sao lưu.

Chọn **Cách hiển thị video**: **1. Nhúng video trong bài** chỉ nhận YouTube; **2. Đường dẫn tới video** hiện nút mở tab mới, nhận URL HTTP/HTTPS của YouTube hoặc nguồn khác và không tạo trình phát. Migration V17 thêm video_mode; bài đã có giữ chế độ EMBED. Có thể đổi cách hiển thị khi chỉnh sửa mà không mất link.

## Tài liệu PDF — local 31/10/2026
- Admin chọn file trực tiếp trong trình soạn bản tin/khóa học (nhóm kỹ năng cũng hỗ trợ). Tối đa10file mỗi nội dung,10MiB/file; hiển thị tên/dung lượng, gỡ tài liệu khi sửa; học sinh có Mở PDF và Tải xuống. Bản tin có loại DOCUMENT (Tài liệu PDF), vẫn cho đính kèm ở ARTICLE/VIDEO; DOCUMENT công khai cần ít nhất1PDF, tên nguồn/tác giả và tóm tắt, không bắt buộc URL nguồn.
- POST /api/admin/documents (multipart file), DELETE /api/admin/documents/{id} cho file chưa từng gắn nội dung: ADMIN+CSRF; GET /api/documents/{id}[?download=true]. Payload soạn nội dung thêm documentIds; bỏ trường này giữ đính kèm cũ, mảng rỗng gỡ toàn bộ. Trả metadata documents ở chi tiết bản tin/cây kỹ năng, không tải blob trong danh sách.
- V21 lưu PDF bytea trong PostgreSQL, liên kết news_documents/learning_documents. File mới tải chưa gắn chỉ admin xem; công khai khi có ít nhất1bản tin đã xuất bản (không hẹn tương lai/xóa) hoặc khóa học cùng toàn bộ cha công khai/chưa xóa. Ẩn/gỡ hết liên kết công khai thì URL trả404; admin vẫn đọc. File đã tải về trước đó không thể thu hồi khỏi thiết bị người đọc.
- PDFBox3.0.8 đọc cấu trúc: chặn file giả/hỏng/mật khẩu,0hoặc>2000trang, JavaScript/hành động nguy hiểm và file nhúng đã nhận diện; giới hạn độ phức tạp. Đây không phải quét antivirus. Phản hồi application/pdf, nosniff, no-store, Content-Disposition UTF8; CSP chỉ giới hạn frame-ancestors để không chặn trình xem PDF tích hợp Chromium.
- Gỡ file đã lưu chỉ bỏ liên kết; blob giữ lại, không ghi đè file cũ. File tải lên rồi bỏ đóng form vẫn riêng tư nhưng chưa có tác vụ dọn tự động; cần theo dõi dung lượng DB/backup. Backup DB bao gồm PDF; lượng tài liệu lớn nên chuyển sang object storage và bổ sung quét mã độc/dọn staging.
- Multipart backend10MB/file,11MB/request; mẫu Nginx client_max_body_size11m. Excel vẫn kiểm tra2MB tại dịch vụ. Khi triển khai phải áp cấu hình proxy mới, backup trước migration; chưa thay đổi Azure.
- Kiểm thử local:14đạt/0lỗi/0bỏqua (4unit PDF,10PostgreSQL gồm bản tin/khóa học/PDF), build đạt; lint13lỗi/8cảnh báo cũ, thành phần PDF và phần lộ trình0lỗi/0cảnh báo. Chọn file qua tự động trình duyệt bị chặn do extension chưa có quyền file URL; đã tải multipart qua API thật và đối chiếu byte PDF trả về. Không tự bật quyền extension.
- UI desktop/mobile375px đã xem bản tin và khóa học có PDF, không tràn ngang; nút Tải xuống tải file thật khớp byte gốc. Trình xem PDF tích hợp Edge chỉ trả ảnh xám cho công cụ, chưa xác minh hiển thị trang PDF bằng mắt. Kiểm thử cuối7PDF đạt/0lỗi/0bỏqua, bổ sung Range bytes=0-4 trả206 và header; không cộng trùng với14test trước.
