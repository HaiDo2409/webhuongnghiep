# Hành trình học sinh, cha mẹ và giáo viên — mã nguồn 23/10/2026

## Phạm vi

Giữ React/Spring Boot/PostgreSQL hiện có, thêm các module riêng và migration V13–V14. Không thay database người dùng bằng dữ liệu mẫu. Chưa triển khai bản này lên Azure; việc có mã nguồn không chứng minh Google đã kết nối hoặc đáp ứng 350 truy cập đồng thời.

## Trang và thao tác

- `/`: bản đồ STEM, ba bước Hiểu mình – Hiểu nghề – Chọn đường, gợi ý nghề hiện có và khối Cha mẹ.
- `/trac-nghiem`: đăng nhập trước khi bắt đầu. Mỗi lần làm có mã lượt riêng; nộp lại cùng lượt không nhân đôi kể cả đổi phiên, làm lại dù trùng đáp án vẫn lưu lượt mới. Chưa có lưu nháp từng câu.
- `/ket-qua`: lịch sử phân trang 20 bài; chọn bài qua nhiều trang, chọn nhóm nổi bật/biểu đồ/bảng điểm/hướng dẫn đọc; xem trước và tải PDF A4. Trước mỗi lần xuất, API kiểm tra lại từng kết quả theo tài khoản. PDF chứa hình ảnh có tiếng Việt, chưa có lớp văn bản tìm kiếm hoặc thẻ trợ năng.
- `/cha-me`: đọc công khai, mốc chuẩn bị lớp 12 theo giai đoạn, nguồn tuyển sinh và học bổng, hướng dẫn đọc Holland/MI, tình huống và hỏi đáp. Nội dung cơ bản cần đối chiếu/thay thế theo file giáo viên cung cấp; chưa có ngày tuyển sinh 2027 tự suy diễn.
- `/giao-vien`: admin tạo các lớp thực tế, phân công/bỏ phân công giáo viên, đổi mã và đóng/mở lớp. Không tạo sẵn 10 tên lớp giả. Học sinh nhập mã trong Hồ sơ để xin tham gia, giáo viên/admin duyệt hoặc từ chối. Yêu cầu bị từ chối không tự xin lại bằng mã; liên hệ giáo viên để được xem xét.
- Giáo viên chỉ xem lớp đang hoạt động được phân công, thống kê và lịch sử từng học sinh đã duyệt; không xem đáp án từng câu, mật khẩu, điểm môn học hoặc lớp khác. Admin xem cả lớp ngừng hoạt động. Đổi quyền/khóa tài khoản/bỏ phân công được kiểm tra lại tại API.

Thống kê lớp lấy tài khoản STUDENT được duyệt, giữ cả tài khoản đã khóa để theo dõi lịch sử. Tổng lượt đếm mọi bài chưa xóa mềm; trung bình và nhóm đứng đầu dùng bài gần nhất mỗi người/mỗi loại. Đồng điểm cao nhất tính vào tất cả nhóm; không xếp hạng năng lực. Khối 1–12 trong hồ sơ vẫn tách khỏi lớp cụ thể do trường quản lý.

## Google và danh sách học sinh

1. Admin mở **Tài khoản & lớp học**, dán tối đa 500 dòng dạng `email;họ tên;tên tài khoản mật khẩu cũ (nếu có)`.
2. Bấm **Kiểm tra và xem trước**, rà đúng người và liên kết, rồi **Xác nhận duyệt**. API chuẩn hóa email, kiểm tra trùng và thực hiện cả đợt trong một giao dịch. Không tự đoán tài khoản cũ theo họ tên/email.
3. Email chưa có tài khoản được tạo STUDENT khi đăng nhập Google lần đầu. Tài khoản cũ được liên kết giữ ID, mật khẩu và lịch sử. Email đã liên kết không được chuyển sang học sinh khác bằng cập nhật danh sách.
4. Muốn giáo viên dùng Google: tạo tài khoản mật khẩu, admin cấp TEACHER, liên kết email được duyệt tới đúng tài khoản. Danh sách email không tự cấp quyền giáo viên/admin.
5. Thu hồi Google chặn cả phiên Google đang có; đăng nhập mật khẩu vẫn giữ. Khóa tài khoản để ngừng toàn bộ truy cập.

Google mặc định tắt. Tạo OAuth **Web application** trong Google Cloud; cấu hình consent và test users nếu ứng dụng còn Testing. Truyền `GOOGLE_ENABLED=true`, `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `GOOGLE_REDIRECT_URI` vào môi trường riêng, không đưa bí mật vào frontend/Git. Callback local mặc định `http://localhost:5173/login/oauth2/code/google`; phải trùng chính xác callback đã đăng ký và hostname trình duyệt. Production cần callback HTTPS tại tên miền thực tế, proxy các đường `/oauth2` và `/login/oauth2`, cookie secure. Chưa có thông tin kết nối thật nên chưa kiểm tra đăng nhập với Google thật.

Luồng dùng Spring Security OIDC, kiểm tra state/nonce/token của nhà cung cấp và email đã xác minh; khóa dòng danh sách duyệt khi tạo/liên kết tài khoản. Tài khoản và quyền được đọc từ database, không tin vai trò do trình duyệt hoặc Google gửi lên. [Spring Security OIDC](https://docs.spring.io/spring-security/reference/servlet/oauth2/login/advanced.html).

## Nguồn trường, so sánh điểm và hỏi đáp

Admin chọn trường trong **Tài khoản & lớp học**, lưu URL HTTPS đề án 2026 và chỉ đánh dấu xác minh sau khi đối chiếu thực tế. Nguồn đề án được lưu riêng với nguồn điểm chuẩn. Trang Trường luôn có lưu ý 2026/2027; chưa có URL thì nói rõ, không chuyển link điểm chuẩn thành link đề án. Cần tiếp tục rà soát dữ liệu từng trường, chưa bảo đảm đủ link đề án 2026 của cả 35 trường.

M5 chỉ dùng mốc năm dự tuyển trừ một, cùng tổ hợp/THPT/công thức và thang 30 đã xác minh, xác nhận tương thích. Sát trong khoảng −0,5 đến +0,5 gồm hai đầu mút; ngoài khoảng là Cao hơn/Thấp hơn. Không dùng mốc trọng số ba năm, dự báo hoặc xác suất. Thang khác chờ quy tắc riêng. Xem [Quy tắc tuyển sinh](ADMISSIONS_ENGINE.md).

Admin gắn Google Form và xác nhận đã tắt thu email, không có câu hỏi yêu cầu email, mở được khi không đăng nhập. Chỉ sau xác nhận mới công khai liên kết; ứng dụng không tự sửa cài đặt Google Form. Không tạo hay gửi biểu mẫu bên ngoài thay người dùng. Nguồn học bổng: [Nghị định 179/2026/NĐ-CP](https://chinhphu.vn/?classid=1&docid=218222&pageid=27160&typegroupid=4); trang hiện dẫn văn bản, chưa tự tính quyền hưởng hay số tiền học bổng.

## Kiểm tra và phần chờ đầu vào

Kiểm thử dùng database local **huongnghiep_test** riêng, có rollback; không trỏ test vào database học sinh/production. Dữ liệu QA giao diện dùng tài khoản ghi rõ KIỂM THỬ trong database thử và được dọn sau khi kiểm tra. Xem NOTES.md cho số kiểm tra cuối cùng và giới hạn xác nhận.

Còn cần file nội dung cô gửi, 350 email/họ tên/tài khoản cũ, 10 tên lớp/năm học và giáo viên phụ trách, Google Form đã cấu hình, cấu hình OAuth riêng và liên kết đề án chính thức. Hạ tầng, triển khai, sao lưu production và kiểm thử tải 350 người không thuộc đợt này.
