# Chat riêng với admin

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
