# Nhập / Xuất dữ liệu Excel hợp nhất v2

Chức năng v2 được triển khai trong mã ngày 01/11/2026. Xem NOTES.md để biết bản local/production nào đã được kiểm tra; phần mô tả v1 bên dưới chỉ áp dụng cho file cũ.

## Sử dụng mẫu mới

1. Đăng nhập admin → **Nhập / Xuất dữ liệu** (tách khỏi **Nghề nghiệp**).
2. Chọn **Xuất dữ liệu hiện tại** để cập nhật đúng mã, hoặc **Tải mẫu Excel mới** để bổ sung. Bản xuất gồm cả nội dung đang ẩn và mọi chương trình, không ép các công thức về THPT tổng ba môn.
3. Sửa một hay nhiều sheet trong cùng một file `.xlsx`, tối đa 10 MB và 20.000 dòng mỗi sheet. Giữ `HUONG_DAN` với phiên bản mẫu; `QUY_TAC_COT` giải thích các cột. Không nhận công thức Excel, macro, liên kết workbook ngoài, ô lỗi hoặc sheet lạ.
4. Chọn file → **Kiểm tra & xem trước**. Xem tổng thêm/sửa/giữ nguyên của từng loại; mở chi tiết trước/sau, lọc theo loại. Lỗi được báo theo sheet/dòng/cột. Bước này chỉ lưu kế hoạch xem trước, chưa cập nhật danh mục.
5. Chọn **Xác nhận nhập…** sau khi kiểm tra. Các sheet được áp dụng chung một giao dịch; thay đổi bản ghi, tham chiếu hoặc liên kết sau preview sẽ chặn ghi. Gọi xác nhận lại cùng lượt không nhập trùng.
6. Trong lịch sử, chọn **Hoàn tác → Xác nhận hoàn tác**. Hoàn tác phục hồi bản cũ khi dữ liệu và các liên kết phụ thuộc chưa bị sửa thêm. Nội dung mới có thể được giữ dưới dạng ẩn để bảo toàn tham chiếu/lịch sử; không xóa database người dùng.

| Sheet | Nội dung |
|---|---|
| `TRUONG` | Mã/tên trường, website, công khai/ẩn, nguồn đề án/năm/trạng thái xác minh |
| `NGANH_DAO_TAO` | Khóa ngành ổn định, tên, mã chính thức nếu có, nguồn và trạng thái xác minh |
| `NGHE_NGHIEP` | Mã nghề, tên Việt/Anh, Holland, mô tả, nhóm/ngành tham khảo, kỹ năng, STEM, lương ước tính và nguồn, triển vọng |
| `CHUONG_TRINH` | Khóa chương trình, mã trường/khóa ngành, tên/mã ngành, năm, tổ hợp, công thức/thang, nguồn/trạng thái |
| `DIEM_CHUAN` | Chương trình, vị trí lưu, năm, phương thức, tổ hợp nếu có, thang, điểm và nguồn/trạng thái |
| `TAG` | Mã/tên tag, hoạt động/ngừng sử dụng |
| `TAG_NGHE` / `TAG_CHUONG_TRINH` | Liên kết theo mã và thao tác `GAN` hoặc `GO` |
| `LOAI_TRU_GOI_Y` | `LOAI_TRU` hoặc `KHOI_PHUC` cho cặp nghề–chương trình |

## Bản quy tắc tải riêng

Trong **Nhập / Xuất dữ liệu**, chọn **Tải bản quy tắc** để nhận `Quy_tac_nhap_Excel_v2.xlsx`. Đây là tài liệu đọc khi điền file, không phải file dữ liệu để tải lên nhập.

Bản quy tắc có bốn sheet và dùng cùng nội dung với hướng dẫn đi kèm file mẫu/file xuất:

- `HUONG_DAN`: quy trình, giới hạn, mã liên kết, ô trống/#XOA, trạng thái, nguồn và cách xác nhận.
- `QUY_TAC_COT`: từng cột của từng sheet, bắt buộc khi thêm mới, điều kiện đi kèm và ví dụ định dạng.
- `VI_DU_DUNG_SAI`: các tình huống mã, tổ hợp, điểm/thang, tag, lương và nguồn; đánh dấu rõ là minh họa, không phải dữ liệu đã xác minh.
- `KIEM_TRA_TRUOC_NHAP`: 10 bước tự rà trước khi tải lên và xác nhận.

Các sheet hướng dẫn không được nhập thành dữ liệu danh mục, nhưng vẫn bị kiểm tra nếu có công thức Excel/ô lỗi. Endpoint tải quy tắc `/api/admin/catalog-imports/rules` yêu cầu ADMIN như các nút tải mẫu/xuất dữ liệu. Bản tải riêng không chứa dữ liệu danh mục thực tế hoặc dữ liệu học sinh.

## Quy tắc bảo toàn dữ liệu

- Cột mã giữ dạng văn bản. Trường, tag giữ mã đã có; nghề dùng O*NET và bản ghi cũ chưa có O*NET giữ khóa từ bản xuất. Ngành/chương trình dùng khóa ổn định từ file xuất, không ghép theo tên gần giống. Có thể tham chiếu bản ghi đã có trong database, không bắt buộc lặp lại mọi dòng trong file.
- Sheet/dòng không có trong file giữ nguyên. Ô trống giữ giá trị cũ. `#XOA` chỉ xóa giá trị tùy chọn hoặc bỏ một mốc điểm, không xóa trường/nghề/chương trình và không thay đổi khóa. Muốn ẩn một nội dung, nhập `FALSE` ở cột trạng thái.
- `GAN` thêm đúng một quan hệ, `GO` gỡ đúng quan hệ đó; không thay toàn bộ danh sách tag. Tag ADMIN, nguồn gốc tag, các quan hệ khác và loại trừ gợi ý được giữ lại. Tag hoạt động hay không vẫn được xuất đầy đủ; chỉ tag đang hoạt động mới tham gia gợi ý công khai.
- Nghề/chương trình mới mặc định chưa công khai; trường/tag mới mặc định hoạt động. Muốn thay trạng thái cần điền rõ TRUE/FALSE. Không tự đánh dấu đã xác minh; TRUE là xác nhận do admin nhập sau khi đối chiếu.
- Nghề có lương cần cả thấp/cao, kỳ MONTH, khu vực/năm/nguồn; giữ nhãn ước tính trên giao diện học sinh. Không biến Holland, mức khớp tag hay chênh lệch điểm thành xác suất đỗ.
- Một số thông tin nguồn/metadata và hồ sơ Holland của chương trình nằm trong cột JSON ẩn `du_lieu_bo_sung`/`ho_so_holland` để xuất–nhập cùng database không mất thông tin. Các trường thông thường được sửa bằng cột riêng; không cần chỉnh cột JSON. Không sửa công thức không hiểu rõ hoặc dùng file Excel để chạy mã.
- Bản xuất → nhập nguyên trạng phải giữ nguyên dữ liệu, ID, revision, công thức, điểm, tag và quan hệ. File danh mục không chứa tài khoản, bài làm học sinh, bản tin, PDF hay cấu hình/bí mật; không thay thế bản sao lưu PostgreSQL và không được xem là công cụ sao chép toàn bộ database.

## Điểm chuẩn và công thức

- `vi_tri=WORKBOOK`: điểm gốc theo phương thức, giữ trạng thái thiếu/ngoài thang và dữ liệu gốc khi xuất lại. Dòng sửa/nhập mới có điểm phải phù hợp thang và tối đa hai chữ số thập phân. `HISTORY`: lịch sử THPT theo năm/tổ hợp. `CURRENT`: mốc THPT hiện tại của chương trình. Không lấy mốc phương thức khác làm điểm THPT.
- THPT thang 30/40; HSA thang 150; TSA thang 100. HSA/TSA là điểm cuối cùng theo hợp đồng hiện tại, không quy đổi hoặc cộng ưu tiên/thưởng khi nhập. SPT/VACT được lưu tham khảo với thang khai rõ, chưa có giao diện tra riêng.
- Không thay ô thiếu bằng 0. Khi muốn bỏ một mốc hiện có, nhập `#XOA` ở `diem`; không tự lấy điểm của năm khác.
- Giữ nguyên công thức và thang khi chỉ sửa nội dung hoặc điểm. Công thức THPT nội bộ hỗ trợ các kế hoạch đã có; mô tả công thức khác được giữ để tham khảo và không tự chạy như mã. Cấu hình quy đổi tùy biến có phiên bản/kiểm thử vẫn quản lý riêng ở **Công thức xét tuyển**, không nằm trong file danh mục.
- Dữ liệu HSA/TSA sửa bằng v2 được luồng tra cứu đọc theo phương thức/năm/thang hợp lệ, không phụ thuộc khóa bộ dữ liệu seed gốc. Giao diện học sinh chọn mốc 2026/2025/2024; chỉ dùng điểm được lưu đúng năm, không dùng bộ seed 2026 thay cho năm khác.
- V23 mở giới hạn lưu mốc THPT hiện tại từ 30 lên 40. Việc được lưu không tự xác nhận đủ điều kiện so sánh; tiếp tục áp dụng `ThptComparisonPolicy` và `ThptScoringPlan`.

## Tương thích và vận hành

API v2: `/api/admin/catalog-imports/{template,export,preview}`, lịch sử tại `/api/admin/catalog-imports`, xác nhận/hoàn tác tại `/{id}/commit` và `/{id}/revert`. Mọi API kiểm tra ADMIN; thao tác ghi cần CSRF. Dùng bảng lịch sử hiện có với phiên bản v2 riêng, lưu snapshot trước/sau, kiểm tra revision/tham chiếu và nhật ký. Không đưa nội dung file vào log.

Phần **Nhập mẫu cũ v1 hoặc file nghề 7 cột** vẫn có trong mục nhập/xuất. Lịch sử v1/v2 tách riêng, không dùng API v1 xác nhận/hoàn tác kế hoạch v2. Mẫu v1 chỉ cập nhật THPT tổng ba môn thang 30; backend chặn v1 ghi đè chương trình công thức riêng, bản xuất v1 bỏ các chương trình không tương thích. Để quản lý toàn bộ danh mục, dùng v2.

---

## Tài liệu mẫu cũ v1


Đã bổ sung **tag dùng chung giữa nghề và chương trình** và loại trừ/khôi phục gợi ý trong admin. Xem [cách dùng và quy tắc khớp tag](TAG_MATCHING.md). Excel v1 giữ nguyên các tag đã gắn khi cập nhật trên cùng database, nhưng chưa xuất/nhập bộ tag; cần sao lưu PostgreSQL để giữ đầy đủ dữ liệu.

Đã triển khai mẫu **STEM_COMPASS_CATALOG_V1**, ngày 21/10/2026. PostgreSQL là nơi lưu dữ liệu; Excel là định dạng nhập/cập nhật, không phải file thay thế toàn bộ database.

## Sử dụng trên web

Ngoài Excel, tab **Dữ liệu nghề & Excel** có phần **Quản lý nghề và chương trình liên quan**. Chọn **Sửa nghề & tag**, lưu thông tin nghề và gắn tag chung với chương trình. Web tự gợi ý chương trình khi có tag chung; admin có thể loại trừ hoặc bỏ loại trừ. Không cần chọn ngành/chương trình thủ công và không cần xác nhận từng gợi ý.

Danh sách ngành tham khảo từ Excel vẫn được giữ. Ô ngành đại học trong sheet nghề được phép trống; tag và loại trừ không nằm trong file Excel v1 nên cần sao lưu PostgreSQL để giữ đầy đủ.

1. Đăng nhập admin, vào **Quản trị nội dung → Dữ liệu nghề & Excel**.
2. Lần đầu chọn **Tải mẫu Excel và quy tắc**. Mẫu có sheet hướng dẫn, bảng quy tắc từng cột và các dòng ví dụ có nguồn. Nếu cập nhật dữ liệu đã có, chọn **Xuất dữ liệu hiện tại để cập nhật** để giữ đúng mã/khóa hiện hành.
3. Sửa dữ liệu, giữ dòng 1 làm tiêu đề. Có thể đổi thứ tự cột nhưng giữ tên cột. Lưu `.xlsx`, tối đa 2 MB và 10.000 dòng mỗi sheet.
4. Chọn file, bấm **Kiểm tra & xem trước**. Xem số nghề thêm/cập nhật/giữ nguyên và số ngành/chương trình/điểm chuẩn; kiểm tra các trường sẽ thay đổi.
5. Có lỗi thì sửa đúng sheet/dòng/cột được báo rồi tải lại. Chưa có dữ liệu nào được ghi vào danh mục ở bước xem trước.
6. Bấm **Xác nhận nhập các thay đổi trên**. Mọi sheet được áp dụng cùng một transaction. Nếu dữ liệu đã đổi sau preview, hệ thống trả xung đột và không ghi dở.
7. Trong lịch sử có nút **Hoàn tác lần nhập**. Chỉ hoàn tác khi các bản ghi liên quan chưa bị sửa tiếp; nếu có xung đột hệ thống giữ dữ liệu mới. Bản ghi mới có thể được lưu trữ thay vì xóa để giữ tham chiếu.

Giữ ID nội bộ và mã nghề khi cập nhật. Dòng vắng khỏi file không xóa dữ liệu. Ô tùy chọn trống giữ giá trị cũ; nội dung nhóm/ngành của dòng nghề được thay theo danh sách trong preview. Chưa có thao tác xóa riêng một trường tùy chọn bằng ô trống.

## Bảy sheet trong mẫu

| Sheet | Vai trò |
|---|---|
| `HUONG_DAN` | Cách nhập, quy ước và giới hạn |
| `QUY_TAC_COT` | Mức bắt buộc, kiểu dữ liệu và quy tắc của từng trường |
| `NGHE_NGHIEP` | Một dòng một nghề |
| `NGANH_DAO_TAO` | Danh mục ngành có khóa ổn định |
| `LIEN_KET_NGHE_NGANH` | Một dòng một quan hệ nghề–ngành |
| `CHUONG_TRINH` | Ngành được tuyển tại trường theo năm |
| `DIEM_CHUAN` | Điểm chuẩn từng chương trình/năm/tổ hợp, có nguồn |

Vẫn nhận file 7 cột tiếng Việt người dùng đã gửi. Nếu không có sheet `NGHE_NGHIEP`, mặc định đọc sheet đầu hoặc sheet admin chỉ định. Các sheet dữ liệu phụ là tùy chọn nhưng khi có phải đủ tiêu đề và đúng tham chiếu. File chỉ cập nhật chương trình cũng dùng cấu trúc mẫu, để sheet nghề trống và điền đủ ngành/chương trình cần tham chiếu.

## Quy tắc cột

### NGHE_NGHIEP

| Cột | Yêu cầu |
|---|---|
| `onet_soc_code` | Bắt buộc, chuỗi theo mẫu `15-1252.00`, duy nhất trong file; không lưu thành số |
| `holland_code` | Bắt buộc, 1–6 ký tự R/I/A/S/E/C, không lặp, giữ thứ tự nguồn |
| `job_title_en`, `job_title_vi` | Bắt buộc, tối đa 255 ký tự; cùng tên nhưng khác mã là hai nghề |
| `description_vi` | Bắt buộc, tối đa 2.000 ký tự |
| `vn_university_majors` | Tên ngành ngăn bằng dấu phẩy; có thể bỏ cột nếu đã khai sheet liên kết hợp lệ. Khi có liên kết theo mã cho nghề, danh sách đó được ưu tiên |
| `career_groups` | Bắt buộc; nhiều nhóm ngăn bằng dấu `;`, không dùng dấu phẩy để tách nhóm |
| `stem_groups` | Tùy chọn; S/T/E/M/OTHER, nhiều mã ngăn `;`; đây là phân nhóm ứng dụng |
| `skills_vi` | Tùy chọn; các kỹ năng ngăn `;` |
| `salary_min_vnd`, `salary_max_vnd` | Nếu nhập lương thì cần cả hai; số nguyên VND, tối đa 12 chữ số, min ≤ max; không ghi “triệu” trong ô |
| `salary_period`, `salary_region`, `salary_year`, `salary_source_url` | Bắt buộc khi có lương; kỳ hiện hỗ trợ `MONTH`, khu vực, năm và nguồn HTTP/HTTPS. Không chuyển lương Mỹ sang Việt Nam bằng tỷ giá |
| `outlook_vi` | Triển vọng từ nguồn; nếu có phải kèm `outlook_region`, `outlook_year`, `outlook_source_url` |
| `source_url`, `data_year` | Nguồn nội dung và năm dữ liệu, khuyến nghị điền; URL hợp lệ, năm nguyên 2000–2099 |
| `published` | `TRUE`/`FALSE`; bỏ trống giữ trạng thái cũ, nghề mới mặc định công khai khi admin xác nhận |

Các ô dữ liệu tùy chọn có giới hạn 2.000 ký tự. Không chạy công thức, macro, liên kết workbook ngoài hoặc ô Excel đang lỗi. Điểm số và tiền phải là giá trị, không phải công thức.

### NGANH_DAO_TAO và LIEN_KET_NGHE_NGANH

| Cột | Yêu cầu |
|---|---|
| `major_key` | Mã nội bộ ngành ổn định, tối đa 100 ký tự, duy nhất; dùng khóa từ file xuất để sửa ngành đang có |
| `major_name` | Tên ngành tối đa 255 ký tự; không trùng sau chuẩn hóa khoảng trắng/Unicode và chữ hoa thường |
| `major_code` | Mã ngành chính thức nếu đã đối chiếu; không dùng mã O*NET làm mã ngành |
| `source_url`, `data_year`, `verified` | Năm và trạng thái xác minh bắt buộc; `verified=TRUE` cần mã ngành và URL nguồn. Chưa đủ nguồn dùng FALSE |
| `onet_soc_code`, `major_key` ở sheet liên kết | Mỗi dòng một cặp mã; cả hai phải có trong workbook; không trùng cặp |

Tên ngành chưa chuẩn hóa trong file nghề cũ được tạo với trạng thái chưa xác minh. Không tự gộp tên gần giống hoặc tự gán mã ngành chính thức. Quan hệ nghề–ngành là gợi ý học tập, không có nghĩa chỉ ngành đó mới có thể làm nghề.

### CHUONG_TRINH

| Cột | Yêu cầu |
|---|---|
| `program_key` | Khóa chương trình/năm ổn định; giữ từ file xuất để cập nhật, mỗi dòng duy nhất |
| `school`, `short_name`, `program_code` | Tên trường, viết tắt và mã xét tuyển do trường quy định; tối đa 255 ký tự |
| `major_key` | Phải có trong NGANH_DAO_TAO |
| `admission_year` | Năm tuyển sinh, số nguyên 2000–2099 |
| `subject_groups` | Danh sách không trùng, ngăn `;`. Hỗ trợ A00, A01, A02, B00, D01, D07, C00, X06 |
| `method`, `scale`, `formula` | V1 chỉ nhận `THPT`, `30`, `THPT_STANDARD_30`: tổng ba môn không hệ số |
| `source_url`, `verified`, `published` | URL nguồn, xác nhận đối chiếu và trạng thái công khai; hai trạng thái TRUE/FALSE độc lập |

Mẫu chưa nhập công thức HSA/IELTS, môn nhân hệ số, quy đổi riêng theo trường, điểm thưởng hoặc điều kiện tuyển sinh tùy ý. Không nhập các dữ liệu đó dưới nhãn THPT_STANDARD_30. Các bộ tính Ngoại thương hiện tại vẫn là catalog có phiên bản riêng trong backend.

### DIEM_CHUAN

| Cột | Yêu cầu |
|---|---|
| `program_key` | Phải có trong CHUONG_TRINH của workbook |
| `benchmark_year` | Không sau admission_year; năm trước là lịch sử, cùng năm là điểm chuẩn đã công bố |
| `subject_group` | Một tổ hợp có trong chương trình; không dùng chuỗi nhiều tổ hợp trong ô này |
| `method`, `scale` | V1 chỉ THPT và 30 |
| `benchmark` | Số từ 0 đến 30, tối đa hai chữ số thập phân; dùng dấu chấm, không phải % |
| `source_url`, `verified` | URL thông báo điểm chuẩn đúng phương thức; TRUE chỉ khi đã đối chiếu |
| `comparable` | TRUE sau khi rà soát khả năng so sánh với chương trình hiện tại; không tự bật chỉ vì cùng thang 30 |

Khóa chống trùng là chương trình + năm + tổ hợp. Điểm chuẩn cùng năm của các tổ hợp trong một chương trình cần bằng nhau trong mẫu v1; nếu trường có độ lệch điểm, phải bổ sung mô hình đó trước khi nhập. Không nhập điểm sàn thành điểm chuẩn, không lấy năm 2026 làm dữ liệu lịch sử để dự báo chính 2026.

## Dữ liệu đã nạp và nguồn

- 378 mã nghề từ file người dùng; 41 nhóm và các liên kết ngành theo tên trong file. Chưa coi toàn bộ danh sách tên ngành là mã ngành chính thức.
- Hồ sơ sở thích sáu nhóm cho 378 mã nghề và kỹ năng cho 372 mã từ [O*NET 31.0](https://www.onetcenter.org/database.html). Tên kỹ năng được dịch. Dữ liệu có nguồn gốc Hoa Kỳ; không phải dữ liệu lương Việt Nam. Sáu mã chưa có bảng kỹ năng được để trống.
- 20 chương trình UET năm 2026, điểm chuẩn công bố năm 2026 và các năm 2023–2025 khi có. [Điểm chuẩn 2026](https://tuyensinh.uet.vnu.edu.vn/uncategorized/thong-bao-diem-trung-tuyen-dai-hoc-chinh-quy-vao-truong-dai-hoc-cong-nghe-dhqghn-nam-2026/), [2025](https://tuyensinh.uet.vnu.edu.vn/uncategorized/thong-bao-diem-trung-tuyen-dai-hoc-chinh-quy-vao-truong-dai-hoc-cong-nghe-dhqghn-nam-2025/), [2024](https://tuyensinh.uet.vnu.edu.vn/tin-tuyen-sinh/thong-bao-diem-trung-tuyen-vao-truong-dai-hoc-cong-nghe-dhqghn-nam-2024-theo-phuong-thuc-thpt/), [2023](https://tuyensinh.uet.vnu.edu.vn/uncategorized/thong-bao-diem-trung-tuyen-vao-truong-dh-cong-nghe-dhqghn-nam-2023-theo-phuong-thuc-thpt/).
- Tổ hợp A00/A01 và phương thức được đối chiếu theo [thông tin tuyển sinh UET 2026](https://tuyensinh.uet.vnu.edu.vn/wp-content/images/Thong-tin-tuyen-sinh-DHCQ-nam-2026-cap-nhat.pdf). Chưa nạp mọi tổ hợp/phương thức của trường. Chương trình đổi tên/phạm vi hoặc thiếu năm không tự bật so sánh ba năm.

Các nguồn Bách khoa đã tìm được nhưng chưa tải/đối chiếu đủ bảng và công thức trong lần này, nên chưa thêm dữ liệu chưa kiểm chứng của trường đó. Dữ liệu mẫu trước đây vẫn được giữ riêng; tra điểm mặc định lọc bản ghi đã kiểm tra nguồn, có thể tắt bộ lọc để xem dữ liệu cũ.

## Cách tính độ phù hợp nghề

Ưu tiên hồ sơ sáu nhóm O*NET đã chuẩn hóa về 0–100: `cosine(hồ sơ Holland của học sinh, hồ sơ nghề) × 100`. Công thức có phiên bản `onet31-cosine-v1`. Khi không có hồ sơ số từ nguồn, dùng trung bình điểm học sinh ở các nhóm có trong mã nghề, trọng số theo thứ tự mã (3–2–1 cho ba mã), phiên bản `holland-code-weighted-v1`.

Không có bài Holland, bài không thuộc người dùng/phiên khách hoặc hồ sơ toàn 0 thì không tự tạo điểm phù hợp. API kiểm tra quyền sử dụng bài, không tin điểm do trình duyệt gửi. Người dùng có thể bật/tắt và chọn bài Holland trong danh mục.

Với chương trình đã liên kết ngành nhưng chưa có hồ sơ Holland biên tập riêng, dùng trung bình tối đa ba nghề liên quan có độ tương đồng cao nhất để sắp xếp. Đây là quy tắc tư vấn của ứng dụng, không phải xác suất việc làm/trúng tuyển. Điểm xét tuyển, ưu tiên và điểm chuẩn không được cộng với độ phù hợp.

## Vận hành

Migration V6 bổ sung bảng nhóm/ngành/liên kết/import, cột mã nghề và revision. Các ID cũ không bị xóa; nghề cũ chưa có mã O*NET chưa xuất hiện trong danh mục mới, nhưng bookmark snapshot cũ vẫn giữ được thông tin. Seed nguồn chỉ chạy một lần theo checksum khi SEED_ENABLED=true, không ghi đè lại sau mỗi lần khởi động.

Nội dung đọc chung từ database ở trang chủ, danh mục nghề, phần gợi ý nghề sau quiz và phần liên kết chương trình. API cũ `/api/careers` được giữ để tương thích; giao diện mới dùng `/api/career-catalog` có phân trang, bộ lọc và kiểm tra bài Holland.

Import dùng Apache POI 5.5.1. Chỉ admin có thể tải mẫu/xuất/preview/commit/revert; các thao tác ghi cần CSRF. Staging lưu toàn bộ kế hoạch và revision, commit có khóa giao dịch, nhật ký và kiểm tra đồng thời. Bản mới còn phụ thuộc được lưu trữ khi hoàn tác, không xóa cứng.
