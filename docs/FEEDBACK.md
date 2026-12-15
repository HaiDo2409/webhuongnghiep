# Chat riêng với admin

## Cập nhật giao diện local 01/11/2026
- Nút tròn nổi góc phải dưới mở Hỏi đáp và Chatbot. Hỏi đáp bật hộp chat ngay trên trang, không điều hướng; học sinh nhắn admin, admin chọn hội thoại/đọc/trả lời trong cùng khung. Chatbot thông báo Đang phát triển. Đã bỏ giao diện trang chat riêng: /hoi-dap chuyển về trang chủ và mở hộp chat; /admin/hoi-dap chuyển về quản trị và mở hộp chat (vẫn kiểm tra quyền). Nút ở Cha mẹ/quản trị mở hộp chat ngay tại trang bằng tham số chat=hoi-dap; thu gọn xóa tham số này, giữ tham số khác.
- Hộp chat có nút thu gọn và Escape; mở lại giữ bản nháp/chủ đề trong bộ nhớ trang. Khi thu gọn dừng polling và không đánh dấu đã đọc tin mới. Đổi tài khoản đặt lại nội dung để không hiển thị lịch sử tài khoản trước. Khung thích ứng chiều cao/màn hình nhỏ; vẫn thao tác được trang phía sau.
- Vẫn một hội thoại cho mỗi tài khoản. Dấu + ở ô soạn tin của người dùng mở 12 chủ đề; có thể đổi/bỏ chọn. Chủ đề được gửi thành dòng đầu trong nội dung tin, không thay tiêu đề toàn hội thoại, không cần migration/API mới. Giao diện nhận diện đúng 12 tên trong định dạng cũ, bỏ tiền tố “Chủ đề:” và hiển thị nhãn xanh ngọc riêng cho cả người gửi/admin, giữ nguyên nội dung đã lưu; không sửa lịch sử database.
- Tổng chủ đề và nội dung tối đa 4000 ký tự; chỉ chọn chủ đề chưa gửi tin, cần nội dung. Gửi lỗi giữ chủ đề/nội dung, gửi thành công xóa lựa chọn cho tin kế tiếp. Chưa có tệp đính kèm hoặc Chatbot thật.
- Build và lint hai file TSX sửa đạt; diff-check đạt. Edge phiên ADMIN kiểm thử: mở hộp ngay trang chủ, xem tin đã có với nhãn mới, thu gọn/mở lại giữ bản nháp (đã xóa nháp thử, không gửi); desktop/mobile375px. Phát hiện mép trái mobile âm do scrollbar tính vào vw, đổi max-width theo % và xác nhận left14/right346 trong client360, không tràn. Ảnh .cache/chat-popup-desktop.png. Bổ sung kiểm tra STUDENT: /hoi-dap về /?chat=hoi-dap, không còn tiêu đề Chat với admin toàn trang; thu gọn về /; nút Cha mẹ giữ /cha-me và mở hộp chat. Chưa thử gửi tin mới hoặc kiểm tra redirect admin bằng phiên ADMIN lần này, chưa triển khai server.

Bản local mới ngày 31/10/2026 chuyển Hỏi đáp sang hội thoại nhiều lượt. Chưa triển khai thay đổi này lên Azure; ghi nhận triển khai cũ bên dưới chỉ áp dụng hộp thư một câu hỏi/một phản hồi V15.

- `/hoi-dap`: mỗi tài khoản có một cuộc trò chuyện riêng với nhóm admin; không cần tiêu đề. Tin nhắn tối đa 4000 ký tự, Enter gửi, Shift+Enter xuống dòng. Tin hiển thị dạng bong bóng hai phía, có giờ gửi; không giả lập trạng thái online, không hiện dấu đã đọc cho học sinh.
- `/admin/hoi-dap`: danh sách hội thoại, tìm tên và lọc Tin chưa đọc / Mới / Đang xử lý / Đã xử lý, phân trang 20. Admin chọn người để xem lịch sử và trả lời nhiều lượt. Trên điện thoại, dùng nút quay lại để về danh sách. Giáo viên không có quyền vào hộp chat admin.
- Tin được cập nhật định kỳ 5 giây, danh sách admin 7 giây khi trang đang hiển thị; khi quay lại tab sẽ cập nhật ngay. Chưa dùng WebSocket, email/push, đính kèm hoặc chỉ báo đang nhập/đã xem. Bản nháp giữ trong bộ nhớ trang khi đổi hội thoại, chưa lưu qua lần tải lại.
- API mới: GET/POST `/api/me/chat/messages`; GET `/api/admin/chat/conversations`; GET/POST `/api/admin/chat/{owner}/messages`. Backend lấy ID người dùng từ phiên, kiểm tra ADMIN ở mọi API admin, dùng cookie/CSRF chung. Không nhận ID chủ hội thoại từ người dùng thường.
- Mỗi lần đọc lấy 50 tin gần nhất, dùng `before` để tải tin cũ và `after` để cập nhật tin mới (tối đa 100/lượt). Phân trang theo số thứ tự, không tải toàn bộ lịch sử.
- POST dùng `requestId` chống gửi trùng khi thử lại. Khóa theo chủ hội thoại khi gửi để tránh bỏ sót tin do hai giao dịch commit lệch thứ tự. Tin nhắn chỉ thêm mới, không ghi đè phản hồi.
- V18 thêm `feedback_messages`, khóa ngoại người gửi/chủ hội thoại, chỉ mục và backfill câu hỏi/trả lời V15 theo thời gian. Giữ nguyên bảng cũ, tiêu đề cũ trong `legacy_subject`. API V15 vẫn hoạt động, đồng thời ghi vào lịch sử chat mới để tương thích.
- Chỉ người gửi và admin được đọc; nội dung văn bản hiển thị qua React, không thực thi HTML. Không gửi mật khẩu hoặc thông tin riêng tư không cần thiết.

Kiểm tra local31/10: build và lint hai file chat đạt; lint toàn dự án còn13lỗi/8cảnh báo cũ. Backend142:74đạt,0lỗi,68bỏqua; kiểm tra cuối6unit Feedback+3PostgreSQL riêng đạt9,0bỏqua (rollback). UI admin/học sinh gửi nhiều lượt và tự nhận phản hồi không tải lại; desktop và mobile375px không tràn. Đã dọn tài khoản/tin QA tạm; V18 đã chạy trên huongnghiep_test. Chưa kiểm thử tải nhiều hội thoại hoặc triển khai Azure.

## Ẩn cuộc trò chuyện (local 01/11/2026, V24)
- Biểu tượng thùng rác cạnh mỗi hội thoại trong danh sách admin thực hiện **ẩn tạm thời**, không xóa tin nhắn. Tooltip/nhãn trợ năng ghi rõ ẩn; không đổi trạng thái xử lý hoặc mốc đã đọc.
- Mỗi admin có mốc ẩn riêng lưu trong database (`feedback_chat_reads.hidden_through_seq`). Hội thoại ẩn không xuất hiện trong danh sách, bộ lọc hoặc các tổng số của admin đó, kể cả sau tải lại/đăng nhập lại. Admin khác và người gửi vẫn giữ quyền xem lịch sử như trước.
- Chỉ tin **mới từ người dùng** sau mốc ẩn làm hội thoại hiện lại; tải lịch sử, gửi lại cùng requestId hoặc phản hồi của admin khác không mở lại. Khi hiện lại, giữ đủ lịch sử và cách đếm chưa đọc hiện có.
- POST `/api/admin/chat/{owner}/hide` nhận `throughSeq`, yêu cầu ADMIN/CSRF. Khóa chủ hội thoại cùng cơ chế gửi tin; nếu đã có tin mới hơn mốc trong danh sách thì báo409, tải lại và yêu cầu admin xem trước khi ẩn. Không có xóa vĩnh viễn hoặc ẩn từng tin.
- V24 chỉ thêm cột mốc ẩn mặc định0, không thay nội dung tin/bản cũ. Đã áp dụng ở database thử riêng, backend local đã khởi động lại. Chưa triển khai server.
- Kiểm tra: PostgreSQL riêng7 test chat/feedback đạt,0lỗi/0bỏqua (2test mới bao gồm ẩn/hiện lại/giữ lịch sử/hai admin/summary/quyền/CSRF/mốc cũ, fixture rollback); bộ backend thường201:103đạt/0lỗi/98bỏqua. Build/lintTSX sửa/diff-check đạt; lint toàn dự án13lỗi8cảnhbáo cũ. Edge ADMIN QA trên hostname localhost riêng: biểu tượng/tooltip và bố cục desktop/mobile375px đã xem, chưa bấm ẩn dữ liệu QA có sẵn qua UI. Ảnh .cache/chat-hide-desktop.png. Lượt test thường trong môi trường hạn chế kẹt ở ApiSecurityTest, đã dừng đúng tiến trình và chạy lại ngoài đạt.

## Tin chưa đọc và xử lý (local, V19)

- Số chưa đọc chỉ đếm tin của người dùng, riêng từng admin. Tổng ở đầu danh sách bao gồm toàn bộ hội thoại, không chỉ trang đang xem. Bộ lọc chưa đọc dùng cùng mốc này.
- Giao diện chỉ gửi xác nhận đã đọc khi tab hiển thị và đang ở cuối cuộc trò chuyện, tới đúng số thứ tự đã tải. Tin đến sau vẫn chưa đọc; mốc đọc chỉ tăng. GET lịch sử không tự làm mất số chưa đọc. Chưa có cơ chế xác nhận đọc trước V19 nên tin cũ ban đầu được tính chưa đọc cho từng admin.
- Trạng thái dùng chung: Mới → Đang xử lý → Đã xử lý, admin có thể chọn lại. Đọc tin không đổi trạng thái. Admin gửi phản hồi chuyển sang Đang xử lý. Người dùng gửi thêm sau Đã xử lý sẽ đưa hội thoại về Mới; gửi lại cùng requestId không mở lại.
- Trạng thái cũ được khởi tạo theo tin cuối: người dùng → Mới, admin → Đang xử lý; không tự suy đoán đã xử lý xong. Không sửa hoặc xóa lịch sử tin nhắn.
- API admin mới: GET `/api/admin/chat/summary`, POST `/{owner}/read` (throughSeq), POST `/{owner}/status` (status,revision,throughSeq), cùng tiền tố `/api/admin/chat`. Mọi thao tác yêu cầu ADMIN/CSRF; mốc đọc phải thuộc hội thoại.
- Đổi trạng thái kiểm tra revision và mốc tin đã tải; thay đổi đồng thời/tin mới chưa tải báo409, yêu cầu xem lại. Trigger khi thêm tin cập nhật trạng thái cho cả API chat lẫn API hỏi đáp V15.
- Migration V19 thêm bảng trạng thái, mốc đọc theo admin và chỉ mục tin chưa đọc. Chỉ đã chạy ở huongnghiep_test; chưa triển khai Azure.
- Kiểm tra V19:11 test (6unit Feedback+5PostgreSQL chat) đạt,0lỗi/0bỏqua; gồm hai admin đọc riêng, không mất tin đến sau mốc đọc, không giảm mốc, quyền/CSRF, mở lại sau xử lý và chặn đóng tin chưa tải dù revision mới. Build/lint2file chat/diff-check đạt; lint toàn dự án13lỗi/8cảnh báo cũ. UI desktop/mobile375px đã xem bộ đếm, bộ lọc, đổi trạng thái và tin mới mở lại. Dữ liệu QA tạm đã dọn.

## Triển khai trước đây

Đã triển khai Azure ngày 30/10/2026, release `20261030-182602-questions`, migration V15.

- Trang riêng `/hoi-dap` (icon tin nhắn bên cạnh Yêu thích; menu điện thoại có nhãn; trang Cha mẹ giữ liên kết): đăng nhập để gửi tiêu đề (160 ký tự), nội dung (4000 ký tự) và xem danh sách câu hỏi/phản hồi riêng của tài khoản. Không thu email liên hệ bổ sung.
- Admin: icon mở trang riêng `/admin/hoi-dap` được bảo vệ quyền, mục Hỏi đáp & phản hồi trong quản trị cũng liên kết đến trang này, lọc Chờ trả lời/Đã trả lời, gửi một phản hồi tối đa4000 ký tự. Câu hỏi không công khai; giáo viên không có quyền đọc hộp thư admin.
- API `/api/me/questions` GET/POST; `/api/admin/questions` GET; `/api/admin/questions/{id}/answer` POST. Phân trang20, lấy thêm1 để nhận biết trang kế. Quyền chủ sở hữu dùng ID đăng nhập ở backend. Mọi thao tác ghi dùng CSRF chung.
- V15 thêm bảng feedback_questions và chỉ mục; giữ khóa ngoại tài khoản. Phản hồi chỉ ghi khi chưa trả lời, xung đột409 nếu người khác vừa trả lời. Không có thao tác xóa/sửa câu hỏi hoặc ghi đè phản hồi.
- Chưa có hội thoại nhiều lượt, email/push hoặc đính kèm. Người gửi quay lại cùng tài khoản để xem trả lời.
- Kiểm tra: frontend build/lint4 file đạt; backend134 test:71 đạt,63 bỏ qua,0 thất bại/lỗi. PostgreSQL riêng1 test gửi/trả lời/đọc riêng, CSRF và quyền đạt, fixture rollback. Chưa kiểm tra trực quan desktop/mobile do Chrome không khả dụng qua công cụ.

Triển khai: backup `/var/backups/stem-compass/before-20261030-182602-questions.dump` đã kiểm tra archive. Số lượng tài khoản/dữ liệu trước và sau giữ nguyên. API production xác nhận đăng nhập admin, hộp thư chờ/đã trả lời, chặn khách và routes/assets HTTP200; không tạo câu hỏi thử. Package135:71 đạt/64 bỏ qua/0 lỗi; PostgreSQL riêng1 test trước đó đạt. Dọn release/gói cũ, giữ10 backup DB. Chưa kiểm tra UI production trực quan.

## Triển khai mới nhất 01/11/2026 — server tên miền

Đã triển khai hộp chat nổi, chủ đề và ẩn hội thoại V24 lên https://bandohuongnghiep.io.vn, release `20261101-175323-chat-popup`. Giữ toàn bộ18tin nhắn/7hội thoại; 42fingerprint bảng nghiệp vụ khớp sau chuẩn hóa cột mới. Package201:200đạt/0lỗi/1Dockerbỏqua, database test riêng; build API thật đạt. API chat admin/quyền/CSRF/đăng nhập và UI public đã kiểm tra,7nút ẩn có trong danh sách; không gửi/ẩn tin thử production. Chatbot vẫn Đang phát triển. Theo yêu cầu riêng lần này đã dọn backupDB cũ, giữ1backup mới nhất đã kiểm tra; xem docs/DOMAIN_SETUP.md.
