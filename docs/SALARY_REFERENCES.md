# Lương tham khảo

Danh mục hiện có khoảng lương cho 378/378 nghề: 34 tham chiếu đối chiếu nguồn trong `backend/src/main/resources/reference/vn-salary-2026-v1.json`, và 344 khoảng giả định do ứng dụng biên soạn trong `backend/src/main/resources/reference/vn-salary-app-estimates-2026-v1.json`. Cả hai bộ có phiên bản, được đọc một lần khi khởi động. Không gọi mạng khi người dùng tìm nghề.

## Nguồn và phạm vi

- [Adecco Vietnam Salary Guide 2026](https://www.adecco.com/-/jssmedia/project/adecco/adeccovn/pdf/adecco-vietnam-salary-guide-2026.pdf): các trang 18, 23, 27, 31, 35, 48–49; dùng cột Hà Nội, nhóm kinh nghiệm 1–5 năm, lương trước thuế theo tháng. Mã nghề O*NET và vị trí tuyển dụng không tương đương hoàn toàn, nên ứng dụng gắn nhãn **Ước tính tham khảo**, giữ tên vị trí đối chiếu và đường dẫn trang nguồn. Đặc biệt nhóm kinh nghiệm này không có nghĩa là lương mới ra trường, hoặc chỉ cần 1–5 năm đi làm để thành quản lý.
- [Tin tuyển dụng R&D thực phẩm và đồ uống của APBEV](https://apbev.vn/nghe-nghiep/chuyen-vien-rd-thuc-pham-do-uong-hcm): TP. Hồ Chí Minh, kinh nghiệm 3–4 năm, hạn 05/07/2026, đã hết hạn. Chỉ là một ví dụ tuyển dụng, không phải trung bình thị trường. Nguồn không nêu rõ trước/sau thuế nên ứng dụng giữ trạng thái chưa rõ.

Ngày đối chiếu nguồn: 22/10/2026. Không chuyển lương Hoa Kỳ thành lương Việt Nam. Chỉ các mã được liệt kê có tham chiếu.

## Khoảng giả định của ứng dụng

Theo yêu cầu bổ sung cả những nghề chưa tìm được nguồn, bộ `APP_ESTIMATE` gồm 344 nghề được chia thành 41 nhóm. Khoảng thấp/cao được biên soạn thủ công theo nhóm chuyên môn và cấp bậc, không phải kết quả khảo sát hay mô hình học máy. Mã nghề chỉ dùng để xác định nhóm, không dùng lương O*NET của Hoa Kỳ.

Nhãn công khai: **Ước tính của ứng dụng · Chưa có số liệu khảo sát**. Không gắn URL nguồn hoặc ngày đối chiếu nguồn; thay vào đó ghi ngày lập ước tính 22/10/2026. Năm 2026 của bộ này là năm lập giả định, không phải năm báo cáo thị trường.

Giả định chung: Việt Nam, khu vực đô thị, trước thuế, chưa tính thưởng, phụ cấp và hoa hồng. Phần lớn nhóm dùng 2–5 năm kinh nghiệm chuyên môn; quản lý, điều hành, giảng dạy và nghề cần điều kiện hành nghề có mô tả riêng trong từng quy tắc. Thu nhập nghệ thuật theo dự án chỉ được giả định quy đổi theo tháng. Khoảng này không thay thế bảng lương theo ngạch/bậc hoặc dữ liệu riêng của doanh nghiệp.

Các con số có chủ ý mang tính minh họa, chưa được xác minh. Có thể sửa khoảng hoặc gắn nguồn thực tế khi có dữ liệu mới. Nghề mới ngoài 378 mã phải bổ sung quy tắc riêng hoặc nhập lương qua Excel, không tự nhận một mức ngẫu nhiên.

## Cách hoạt động

`SalaryReferenceService` bổ sung vào bản sao trả về API danh mục/chi tiết và màn quản trị. Áp dụng ngay cả với cơ sở dữ liệu đã nhập trước đó, không phụ thuộc seed và không ghi đè dữ liệu đã lưu. Nếu nghề có mức lương được nhập riêng qua Excel, dữ liệu đó được ưu tiên; cả mức lương nhập dở cũng không bị trộn với nguồn tham chiếu.

Bộ lọc lương dùng mức cao nhất của khoảng tham khảo, gồm cả hai loại ước tính. Chi tiết hiển thị năm, khu vực, kinh nghiệm, gross hoặc chưa rõ, phương pháp; có nguồn thì hiển thị nguồn, không có nguồn thì ghi rõ do ứng dụng biên soạn. Khoảng lương không bảo đảm thu nhập của người học.

Excel xuất dữ liệu vẫn xuất thông tin đã lưu trong database; không biến ước tính ứng dụng thành dữ liệu khảo sát khi xuất rồi nhập lại. Các tham chiếu được quản lý trong file JSON riêng ở trên. Khi có số liệu xác minh riêng cho nghề, quản trị viên nhập đủ mức thấp/cao, đơn vị MONTH, khu vực, năm và URL bằng mẫu Excel hiện có; dữ liệu này thay thế phần tham chiếu khi hiển thị.

## Bổ sung sau này

Thêm mã nghề cụ thể vào quy tắc phù hợp, ghi khu vực, kinh nghiệm, phương pháp rõ ràng. Khi có nguồn cho mã đang thuộc bộ giả định, chuyển mã khỏi bộ giả định sang bộ có nguồn để không trùng. Giữ đúng phiên bản/năm; không đổi năm báo cáo thành năm hiện tại. Chạy `SalaryReferenceTest` để kiểm tra toàn bộ 378 mã có khoảng lương, không trùng mã, đủ ngữ cảnh, không gán nguồn giả và không ghi đè dữ liệu đã nhập.
