# Mã ngành trong danh mục chương trình

Đợt bổ sung ngày 22/10/2026 chạy ở local, chưa cập nhật Azure. Theo dữ liệu tại thời điểm kiểm tra: 1.276 chương trình công khai, bổ sung mã cho 834 chương trình đang dùng FILE, 419 chương trình còn mã nhập chưa xác định rõ; các mã đã có trước đó được giữ nguyên.

## Nguồn

- Danh mục đại học trong [Phụ lục I Thông tư 09/2022/TT-BGDĐT trên Công báo Chính phủ](https://congbaocdn.chinhphu.vn/CongBaoCP/VanBan/2022/6/37383/40906-1-2022485-48609-2022-tt-bgddt.pdf), tra cứu 22/10/2026. Trích xuất 371 mã với tên ngành và trang nguồn; loại khỏi tự gán mã 7140207 đã chuyển nhóm, dùng 7810302 cho Huấn luyện thể thao theo ghi chú văn bản.
- Phạm vi đối chiếu của bộ tham chiếu này: khóa tuyển sinh 2022–2026. Không tự áp mã danh mục này cho chương trình 2027. [Thông tin chính thức về Thông tư 74/2026](https://chinhphu.vn/?classid=1&docid=219455&pageid=27160&typegroupid=6) và [hướng dẫn phạm vi áp dụng từ khóa 2027](https://xaydungchinhsach.chinhphu.vn/chi-tiet-danh-muc-nganh-dao-tao-cac-trinh-do-cua-giao-duc-dai-hoc-tu-10-12-2026-119260920110238283.htm) được ghi riêng, không trộn hai hệ mã.
- Nguồn mã ngành không phải nguồn xác minh điểm chuẩn, công thức tuyển sinh hoặc mã xét tuyển riêng của một trường. Tài liệu AJC cũ tìm thấy qua tìm kiếm trả 404 khi tải trực tiếp, vì vậy không dùng liên kết đó trên giao diện; chương trình Chính trị học được đối chiếu mã ngành gốc 7310201 trong danh mục Chính phủ, trang PDF 16.

Dữ liệu có cấu trúc và SHA-256 của tài liệu gốc nằm trong `backend/src/main/resources/reference/official-major-codes-2026-v1.json`.

## Quy tắc đối chiếu

Chỉ tự bổ sung cho `programs.major_code` dạng FILE-số. So tên chính xác sau chuẩn hóa dấu, khoảng trắng, dấu câu và một số biến thể chính tả; bỏ số thứ tự đầu tên. Có thể bỏ phần mô tả chương trình trong ngoặc hoặc đọc phần ghi rõ “thuộc ngành ...”, “chuyên ngành ...”. Chỉ nhận khi toàn bộ cách đối chiếu dẫn đến một mã duy nhất. Chương trình ghép, liên ngành hoặc tên chưa khớp không được chọn mã gần giống hay lấy mã đầu tiên.

Ví dụ `Chính trị học, chuyên ngành Công tác tư tưởng - văn hóa` thuộc ngành gốc `Chính trị học`, mã `7310201`. `Công nghệ thông tin` có mã `7480201`; đây không tự động trở thành mã xét tuyển riêng của từng trường.

## Lưu trữ và hiển thị

- `major_code`: mã ngành đã bổ sung; mã do admin nhập hoặc mã đã có không bị ghi đè tự động.
- `admission_details.originalImportCode`: giữ mã FILE ban đầu.
- `admission_details.majorCodeReference`: tên ngành gốc, mã, cách khớp, tài liệu, trang PDF, năm tài liệu, ngày tra cứu, năm tuyển sinh và phiên bản danh mục.
- Giữ nguyên ID chương trình, `major_id`, `school_id`, các quan hệ, điểm chuẩn, tổ hợp, hồ sơ Holland và trạng thái xác minh điểm chuẩn. Chỉ tăng revision do cập nhật bản ghi.
- Chương trình có mã được đối chiếu hiển thị mã và mục mở “Nguồn mã ngành”. Không tự coi mã xét tuyển alphanumeric là mã ngành. Mã chưa rõ để trống; không hiện FILE thay thế ở phía học sinh. Admin vẫn xem được mã nhập gốc.
- `MajorCodeEnrichment` chạy sau dữ liệu ban đầu, kể cả khi `SEED_ENABLED=false`, chỉ cập nhật chương trình còn mã FILE. Báo cáo lưu ở `catalog_dataset_upgrades` với khóa `official-major-codes-2026-v1`. Khởi động lại không cập nhật lặp những mã đã bổ sung.
- Khi admin tạo/sửa một chương trình còn dùng mã FILE, hệ thống có thể đối chiếu ngay. Khi đổi ngữ cảnh chương trình hoặc thay mã thủ công, tham chiếu cũ không được tiếp tục hiển thị như chứng cứ cho thông tin mới.

## Kiểm tra

98 kiểm thử backend: 97 đạt, 1 bỏ qua vì không có Docker. Sau khi bỏ liên kết AJC không tải được, kiểm thử bộ đối chiếu chạy lại: 4/4 đạt. Build frontend thành công. Đối chiếu API local trước/sau xác nhận không đổi số lượng chương trình, ID, quan hệ ngành/trường, tổ hợp, điểm chuẩn, nguồn điểm chuẩn và trạng thái xác minh. Kiểm tra bằng trình duyệt trên database local thật: mã AJC 7310201 và liên kết trang 16, mã chưa rõ không hiện, thống nhất trang Trường/Tra điểm, bố cục điện thoại không tràn ngang.
