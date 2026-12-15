# Đánh giá nhập Excel — 01/11/2026

Đây là bản đánh giá trước triển khai. Sau khi người dùng chấp thuận, chức năng v2 đã được bổ sung và kiểm thử local ngày 01/11/2026; xem EXCEL_IMPORT.md và NOTES.md để biết trạng thái hiện hành. Các hạn chế bên dưới mô tả mẫu v1 ở thời điểm đánh giá. Phạm vi là danh mục trường, nghề, ngành/chương trình, điểm chuẩn và tag; không phải xuất/nhập toàn bộ database hay dữ liệu học sinh.

## Kết luận

Nên tách **Nhập / Xuất dữ liệu** thành mục riêng trong quản trị và dùng một workbook nhiều sheet. Nền tảng xem trước → xác nhận, quyền admin, CSRF, lịch sử và hoàn tác đã có; cần mở rộng dữ liệu và kiểm tra tính toàn vẹn, không chỉ chuyển vị trí giao diện.

## Hiện trạng và vấn đề

1. `CareerImportPanel` chứa cả `CareerEditor`; mục quản trị hiện là **Nghề nghiệp & Excel**. Xem trước hiển thị chi tiết thay đổi nghề, còn ngành/chương trình/điểm chuẩn chỉ có tổng số dòng, chưa đủ để duyệt thay đổi toàn bộ danh mục.
2. Mẫu v1 không đọc/ghi danh mục tag hoặc quan hệ tag–nghề/tag–chương trình. Đổi `career_groups` không cập nhật các bảng tag dùng để gợi ý. `WorkbookTagBootstrap` chỉ là nâng cấp nguồn đóng gói một lần, không phải chức năng nhập Excel cho admin.
3. Không có sheet trường độc lập. Trường được tìm/tạo theo mã từ dòng chương trình; không nhập được đầy đủ trường chưa có chương trình, website, trạng thái và nguồn đề án. Khi trường đã tồn tại, `SchoolService.ensure` giữ bản ghi hiện hữu, nên đổi tên trường trong file chương trình không sửa danh mục trường.
4. Tuyển sinh trong mẫu nhập v1 chỉ hỗ trợ THPT tổng ba môn, thang 30 và tám tổ hợp trong danh sách cũ. `DIEM_TU_FILE` xuất điểm gốc/công thức, có HSA/TSA, nhưng reader không nhập sheet này. Sửa sheet rồi nhập lại không cập nhật các điểm đó.
5. Bản xuất chưa đầy đủ để chuyển toàn bộ danh mục: chỉ xuất nghề đang công khai; bỏ chương trình thiếu liên kết ngành/nguồn URL, không hỗ trợ tính hoặc thiếu tổ hợp. Không có tag, loại trừ gợi ý hoặc thông tin trường độc lập.
6. Với chương trình được chọn xuất, `CatalogWorkbookExport` ghi cố định `THPT / 30 / THPT_STANDARD_30`; `CatalogSupplementService.apply` cũng ghi các giá trị này khi xác nhận. Có nguy cơ làm sai chương trình dùng công thức/thang khác nếu lọt điều kiện xuất. Đây là rủi ro xác định từ mã; chưa tái hiện ghi đè công thức trên một chương trình hệ số cụ thể. Không nên coi bản xuất hiện tại là bản có thể nhập lại mà bảo toàn toàn bộ dữ liệu.
7. Luồng tra HSA/TSA hiện chỉ nhận bộ dữ liệu gốc năm 2026; cần đồng bộ hợp đồng dữ liệu với luồng nhập mới. Thêm dòng vào một sheet mới chưa đủ để đảm bảo kết quả tra điểm đọc được.

## Phương án đề xuất, chưa triển khai

- Tách mục **Nghề nghiệp** để sửa từng nghề và mục **Nhập / Xuất dữ liệu** để tải mẫu, xuất dữ liệu hiện tại, xem trước, xác nhận và xem lịch sử/hoàn tác.
- Một file `.xlsx` nhiều sheet: `HUONG_DAN`, `TRUONG`, `NGHE_NGHIEP`, `NGANH_DAO_TAO`, `CHUONG_TRINH`, `DIEM_CHUAN`, `TAG`, `TAG_NGHE`, `TAG_CHUONG_TRINH`. Cân nhắc sheet tùy chọn giữ các quan hệ tham khảo/loại trừ nếu yêu cầu xuất–nhập bảo toàn các quan hệ này; phải điều chỉnh giới hạn số sheet phù hợp.
- Sheet trường có mã ổn định, tên, website, công khai/ẩn và nguồn đề án theo năm. Chương trình tham chiếu mã trường và khóa ngành, không gõ lại tên trường làm khóa.
- Điểm chuẩn lưu tách theo chương trình/năm/phương thức/tổ hợp khi áp dụng/thang điểm. Giữ THPT 30/40, HSA 150, TSA 100 theo đúng hợp đồng từng loại; ô thiếu là thiếu dữ liệu, không thay bằng 0. Không tự đổi công thức hoặc cộng ưu tiên khi nhập điểm HSA/TSA cuối cùng đã được chủ dữ liệu xác nhận.
- Tag dùng mã ổn định và sheet liên kết rõ ràng. Không gộp bằng tên gần giống, không tự xóa tag ADMIN hay các quyết định loại trừ; quy tắc thêm/giữ/gỡ quan hệ phải hiển thị trong xem trước.
- Cho phép cập nhật một phần: sheet không có thì giữ nguyên; dòng vắng không xóa; ô trống không được ngầm hiểu là xóa. Muốn xóa giá trị/gỡ liên kết cần thao tác rõ ràng. Không tự chuyển trạng thái xác minh thành TRUE.
- Xem trước thêm/sửa/giữ nguyên theo từng loại dữ liệu, giá trị cũ/mới và lỗi đúng sheet/dòng/cột. Xác nhận chung một giao dịch; xung đột hoặc liên kết sai thì không ghi dở. Lịch sử và hoàn tác phải bao phủ trường/tag/quan hệ mới, có kiểm tra sửa đổi sau nhập.
- Xuất được cả nội dung đang ẩn khi admin chọn và có trạng thái rõ ràng. Tiêu chí bắt buộc: xuất → nhập lại không sửa file phải bảo toàn ID, điểm, công thức, tag, quan hệ và trạng thái; không tạo thay đổi giả hoặc mất dữ liệu.

## Phạm vi kiểm tra

Đã đọc giao diện quản trị, controller, parser, exporter, dịch vụ nhập/hoàn tác, quản lý trường/tag và hợp đồng tra HSA/TSA. Chạy lại 4 kiểm thử nhập hiện có trên PostgreSQL thử riêng: 4 đạt, 0 lỗi, 0 bỏ qua (nhập lặp, xung đột/hoàn tác, mẫu v1, xuất → xem trước và kiểm tra quyền). Kiểm thử bản xuất hiện có chỉ xác nhận xem trước không lỗi, chưa xác nhận ghi lại bảo toàn mọi trường. Lượt chạy đầu qua PowerShell cũ bị lỗi thu stderr cảnh báo Mockito; chạy lại bằng shell hiện tại đạt BUILD SUCCESS, không cộng trùng kết quả. Chưa thao tác giao diện desktop/mobile, chưa nhập file lên production và chưa kiểm thử chức năng hợp nhất vì chưa được triển khai. Không chạy lint/build do không sửa mã ứng dụng.
