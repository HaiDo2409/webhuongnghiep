# Điều chỉnh theo góp ý ngày 22 tháng 10 năm 2026

Phạm vi: các chức năng đã có trên website. Không thêm các mục 9–12 được ghi “Chưa có” trong bản góp ý. Các thay đổi dưới đây mới ở local, chưa triển khai Azure.

## Đã sửa

- Trang Trường: bỏ lời nhắn dành cho người nhập liệu khỏi giao diện học sinh. Giữ tên file, sheet và dòng nhập trong màn quản trị. Mỗi chương trình hiển thị nguồn và trạng thái đối chiếu; không tự đánh dấu Excel là dữ liệu chính thức.
- Ngành nghề: mô tả O*NET dễ hiểu hơn, giải nghĩa mã Holland, bỏ mã O*NET khỏi gợi ý tìm kiếm. Mặc định lọc toàn bộ S/T/E/M, cho phép xem tất cả lĩnh vực. API lọc STEM trước khi đếm và phân trang.
- Trang chủ: chưa có bài Holland thì hiển thị nghề nổi bật (bán dẫn, AI, an ninh mạng) bằng lựa chọn biên tập; có bài thì lấy kết quả phù hợp từ API. Không dùng lời gợi ý cá nhân khi chưa có kết quả; nếu không đọc được bài thì trở lại danh sách chung.
- Tên Bản đồ Hướng nghiệp tiếp tục được dùng thống nhất trên giao diện. Nghề ngoài STEM vẫn có thể xem và tìm kiếm.
- Mã FILE chỉ giữ nội bộ. Giao diện chỉ hiển thị mã ngành/mã xét tuyển đang có, không suy đoán mã. Bỏ tiền tố số thứ tự như (3) khi trình bày tên; không đổi khóa hoặc quan hệ trong database. Dấu * có chú thích để giữ ý nghĩa nguồn, không tự gán thành loại chương trình.
- Thẻ tra điểm: giữ một khối điểm tổ hợp, bảng điểm chuẩn, nguồn, Holland và giải thích. Bỏ thanh so sánh và số điểm lặp. Các giá trị điểm trong bảng/thẻ dùng dấu phẩy. Chỉ ghi “năm trước” nếu đúng năm trước của năm dự tuyển. Có nút làm Holland khi chưa có độ tương đồng.
- Ước lượng ba năm tiếp tục chỉ dùng lịch sử cùng tổ hợp, đã xác minh và được đánh dấu tương thích. Bảng điểm gốc tách khỏi điều kiện ước lượng; lý do thiếu điều kiện được thu gọn.
- Backend chặn tính theo công thức phổ thông nếu metadata cho biết thang khác 30, phương thức khác THPT hoặc công thức riêng. API trả `comparison.eligible` và lý do; điểm chuẩn chưa xác minh, không có nguồn hoặc chưa xác nhận công thức không được dùng để kết luận chênh lệch. Vẫn giữ dữ liệu gốc.
- Đa trí tuệ: giải thích là gợi ý tự suy ngẫm, thay gợi ý nghề/ngành bằng hoạt động trải nghiệm, bỏ lộ trình chuyên môn chọn theo điểm MI. Thuật toán tuyển sinh vẫn chỉ nhận Holland.
- Thêm trang `/du-lieu-ca-nhan`, liên kết ở chân trang, đăng nhập và yêu thích. Mô tả đúng dữ liệu khách/tài khoản, quyền admin, xóa mềm/hoàn tác và giới hạn xóa tài khoản/bản sao lưu. Không tuyên bố dữ liệu đã xóa vĩnh viễn khi tính năng chưa hỗ trợ.
- Giữ cảnh báo PTXT 2026 và không đưa xét tuyển kết hợp/IELTS trở lại giao diện.

## Nguồn và phần cần làm khi triển khai

Nguồn chính thức đã kiểm tra trong đợt này: [Thông báo UET năm 2024](https://tuyensinh.uet.vnu.edu.vn/tin-tuyen-sinh/thong-bao-diem-trung-tuyen-vao-truong-dai-hoc-cong-nghe-dhqghn-nam-2024-theo-phuong-thuc-thpt/), truy cập 22/10/2026. Thông báo có công thức riêng cho D01 dù cùng công bố thang 30; không thể chỉ dựa vào thang điểm để kết luận tính tương thích.

Không tự xác minh lại toàn bộ 1.275 chương trình bằng cách đổi nhãn. Nguồn, mã ngành chính thức và lịch sử còn thiếu phải được đối chiếu từng chương trình qua quản trị/Excel; dữ liệu chưa xác minh tiếp tục được ghi rõ và không dùng để kết luận chênh lệch. Không nhập số liệu hoặc nguồn giả để lấp khoảng trống.

HTTPS chưa được bật trên Azure trong đợt sửa local. Địa chỉ công khai hiện vẫn HTTP. Khi có yêu cầu triển khai, cần cấu hình chứng chỉ và máy chủ thực tế, kiểm tra đường dẫn và cookie; thêm trang thông tin dữ liệu không thay thế mã hóa đường truyền. Không thay đổi quy tắc tuyển sinh 2027 dựa trên nhận định chưa được xác minh trong file góp ý.

## Kiểm tra

Build frontend thành công. Backend: 94 kiểm thử, 93 đạt, 1 bỏ qua vì không có Docker. Kiểm tra bằng trình duyệt với dữ liệu mô phỏng và backend local thật: trang chủ chung/cá nhân hóa, mặc định STEM và xem tất cả, bảng AJC có đủ điểm 2024–2026, chỉ một bảng, không so sánh dữ liệu chưa xác minh, trang Trường ẩn mã nguồn nhập, kết quả MI chỉ gợi ý tự khám phá, trang dữ liệu cá nhân và bố cục điện thoại không tràn ngang. Backend local đã được khởi động lại để áp dụng thay đổi.
