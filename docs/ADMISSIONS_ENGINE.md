# Tính điểm tuyển sinh và đề xuất quản trị quy tắc

Cập nhật 21/10/2026. Phần tính điểm bên dưới đã triển khai; phần quản trị công thức cuối tài liệu là đề xuất, chưa triển khai.

Bổ sung cùng ngày: đã có 20 chương trình UET 2026 với điểm chuẩn chính thức và lịch sử theo nguồn, nhập/cập nhật Excel nhiều sheet và mức phù hợp từ nghề liên quan. Xem [EXCEL_IMPORT.md](EXCEL_IMPORT.md). Các bộ quy đổi riêng FTU bên dưới vẫn giữ phạm vi đã nêu; chưa có bộ quy đổi HSA riêng UET trong bản này.

## Cập nhật 01/11/2026 — gợi ý bằng điểm HSA/TSA cuối cùng

Đã triển khai Azure bản `20261101-103335-exam-tags-sort`, V22; xác minh API và UI public desktop/mobile. Chi tiết sao lưu, bảo toàn dữ liệu và kiểm tra tại [AZURE_DEPLOYMENT.md](AZURE_DEPLOYMENT.md).

Theo xác nhận trực tiếp của chủ dữ liệu, các cột HSA/TSA trong file 35 trường là điểm cuối cùng dùng để đối chiếu. Hai mục Tra điểm hiện dùng `ExamRecommendations`: HSA nhập 0–150, TSA nhập 0–100, tối đa hai chữ số thập phân. Không quy đổi lại, không cộng lại ưu tiên/thưởng; THPT giữ nguyên luồng và công thức hiện có. Đây là hợp đồng dữ liệu của bộ file được cung cấp, không phải suy luận từ trị số hoặc quy tắc chung cho trường/năm khác; không đổi cờ xác minh hoặc JSON điểm gốc.

API `POST /api/admissions/exam-recommendations` chỉ đọc mốc số có trạng thái `AVAILABLE`, cùng phương thức/năm 2026, từ `admissions-35-schools-v1`; nếu có thang khai báo rõ thì phải khớp HSA150/TSA100. Bỏ qua ô trống, ký hiệu, mốc trùng phương thức/năm, ngoài thang hoặc khác bộ dữ liệu; không lấy THPT hay phương thức khác thay thế. Ngành thiếu mốc không xuất hiện và không có thông báo riêng. Nguồn hiện có 430 chương trình HSA và 426 TSA; HUST chưa có mốc TSA trong file.

Kết quả hiển thị mốc2026, điểm cuối cùng, chênh lệch và nhãn Cao hơn/Sát/Thấp hơn mốc. Nhãn Sát mốc vẫn là [-0,5;+0,5] điểm; đây không phải bộ lọc kết quả. Lọc theo ngành/trường (hỗ trợ không dấu). Chốt mới nhất ngày01/11: cả THPT/HSA/TSA dùng đúng ba lựa chọn **Điểm chuẩn cao→thấp**, **Điểm chuẩn thấp→cao**, **Thích hợp**. Thích hợp sắp theo trị tuyệt đối của chênh lệch hiển thị tăng dần, không phân biệt âm/dương; không dùng quy tắc ưu tiên khoảng ±1 hoặc đưa âm xuống cuối nữa. Hai lựa chọn còn lại sắp theo mốc điểm chuẩn, không phải chênh lệch; riêng THPT thang30/40 vẫn quy mốc về cùng thang30 để sắp cao/thấp. Thiếu khóa so sánh xếp cuối, không thay bằng0. Tên ngành/ID làm khóa phụ ổn định; sắp xếp toàn bộ trước phân trang15kết quả (API≤50). Chọn cách sắp xếp không làm giảm số kết quả.

**Kết hợp Holland** là công tắc riêng, mặc định tắt. Tắt không gửi bài Holland, chỉ sắp theo lựa chọn điểm. Bật hiện danh sách bài Holland; cần chọn bài hợp lệ trước khi tra. Khi bật, kết hợp thứ hạng của lựa chọn điểm đang chọn và Holland với trọng số bằng nhau; không cộng Holland vào điểm và không dự báo trúng tuyển. Bỏ chọn bài khi công tắc đang bật sẽ ẩn kết quả cũ và yêu cầu chọn lại, không âm thầm dùng chế độ chỉ điểm.

Chỉ hiển thị chương trình/trường công khai; kiểm tra quyền sở hữu bài Holland (hoặc phiên khách), đúng loại bài và chưa xóa. Có CSRF. Khi đăng nhập, trang đầu lưu snapshot request/kết quả với phiên bản `final-exam-cutoff-sort-2026-v3` cho HSA/TSA, `thpt-cutoff-sort-v10` cho luồng sắp xếp THPT mới; giữ lịch sử các phiên bản cũ. Giữ mã API `ABOVE`=cao→thấp, `BELOW`=thấp→cao, `NEAR`=Thích hợp để các form đang mở tương thích; `band` của request HSA/TSA là khóa sắp xếp, không lọc nhãn. THPT gửi lựa chọn qua `page.preference` khi bật Holland (`mode=BALANCED`); các chế độ API cũ POINTS/COMBINED/BENCHMARK vẫn giữ để tương thích. Các API quy đổi FTU và quản trị công thức vẫn giữ.

## Bổ sung local 31/10/2026 — cấu hình công thức theo trường

Đoạn sau mô tả trạng thái trước thay đổi HSA/TSA ngày01/11; phần quản trị vẫn giữ, giao diện học sinh HSA/TSA áp dụng mục cập nhật phía trên.

Đã bổ sung, chưa triển khai Azure: mục **Đánh giá tư duy** trên Tra điểm; TSA trong catalog Ngoại thương chuyển sang mục này ở giao diện, ĐGNL giữ HSA/V-ACT. Hai bộ tính cũ không thay công thức; cấu hình mới tính bằng engine riêng, không dùng công thức FTU cho trường khác.

Admin mở `/admin?tab=admission-rules` (**Công thức xét tuyển**):
1. Chọn trường (danh mục trường hiện có), THPT/ĐGNL/Đánh giá tư duy, năm tuyển sinh, tên cấu hình và ghi rõ phạm vi ngành/nhóm chương trình. Trường chưa có thì thêm ở Trường đại học.
2. Nhập link quy định và điều kiện/lưu ý. Link này do admin cung cấp, không tự đánh dấu đã xác minh; điều kiện văn bản không được engine tự kiểm tra.
3. Khai báo 1–20 ô điểm: tên biến ASCII duy nhất, nhãn hiển thị, min/max. Thêm công thức, thang điểm đầu ra (0–10000, lớn hơn0), làm tròn HALF_UP0–4chữ số.
4. Công thức hỗ trợ số thập phân dấu chấm, biến, `+ - * /`, ngoặc, `min(a,b)`, `max(a,b)`, `round(a,2)`. Ví dụ số học `tsa*30/100` chỉ là minh họa, không phải công thức một trường. Không chạy JavaScript/SpEL/SQL, không gọi hàm tùy ý; giới hạn độ dài/độ sâu/giá trị.
5. Nhập tối đa20 bộ điểm thử có tên, giá trị đầy đủ và kết quả mong đợi. Chạy thử; ít nhất1bộ, tất cả đạt mới được công khai. Nên nhập cả hai đầu thang và ngưỡng. Các bộ tự khai này không chứng minh công thức đúng quy định hoặc đúng trên mọi điểm.
6. Lưu nháp → Kiểm tra & công khai (lưu thay đổi trước rồi server chạy lại bộ thử). Bản đã công khai/lưu trữ không sửa trực tiếp; Sao chép thành nháp để cập nhật. Khi công khai cùng trường–năm–phương thức–tên (không phân biệt hoa thường/viền trống), bản đang công khai trước đó chuyển lưu trữ. Tên khác giữ cấu hình song song cho nhóm khác; admin cần mô tả phạm vi rõ. Lưu trữ/ẩn không xóa lịch sử.

Ở `/xet-tuyen`, chọn phương thức rồi chọn cấu hình trường/năm/nhóm đã công khai; nhập điểm theo các ô admin khai báo để tính. Có thể quay về bộ tính có sẵn. Engine tính server, chặn thiếu điểm/ngoài khoảng/chia0/điểm kết quả ngoài thang; không âm thầm thay bằng0 hoặc ép về trần. Làm tròn cuối cùng trừ `round` admin viết rõ trong công thức. Không tự cộng ưu tiên ngoài công thức; nếu cần phải khai báo ô/cách tính rõ trong công thức. Không tự áp công thức mới vào xếp hạng THPT, không tự gắn/so sánh với điểm chuẩn lịch sử hoặc kết luận trúng tuyển. Phạm vi ngành là mô tả cho người dùng chọn, chưa ràng buộc tự động theo mã chương trình.

V22 `admission_score_rules`: FK trường, definition JSONB, trạng thái/revision/thời gian; unique partial một bản PUBLISHED cùng phạm vi nêu trên. Trường có công thức không được xóa hẳn, dùng ẩn; ẩn trường ẩn cấu hình công khai ở API và chặn tính. Công thức đã lưu không bị sửa khi đổi tên trường. Khi người dùng đăng nhập tính, `recommendation_runs` lưu snapshot toàn cấu hình/ID/revision/đầu vào/kết quả, không tính lại lịch sử khi cập nhật. Chưa có UI lịch sử các lần quy đổi; engine không tự tính điều kiện học lực/giấy tờ từ ghi chú.

API: ADMIN+CSRF cho POST/PUT `/api/admin/admission-rules`, POST `/test`, `/{id}/publish?revision`, `/{id}/archive?revision`; GET danh sách admin kiểm quyền. Public GET `/api/admissions/custom-rules`; POST `/api/admissions/custom-calculate` kiểm cấu hình đã công khai/trường đang hiện và revision, cũng cần CSRF. Quy tắc nháp/lưu trữ không tính được qua API công khai. Public không nhận công thức từ client; chỉ ruleId/revision/values.

Còn giới hạn: chưa có bảng tra IELTS/phân vị/nội suy nhiều đoạn hoặc điều kiện rẽ nhánh tổng quát; không diễn giải công thức tự do thành quy định tuyển sinh. Công thức có phép toán cơ bản và min/max/round phù hợp cấu hình tuyến tính/trọng số/các đoạn viết được bằng min/max; công thức ngoài khả năng này cần mở rộng engine và test riêng. Chưa phát hành bộ công thức chính thức mới của các trường.

Kiểm tra local:13đạt/0lỗi/0bỏqua (6biểu thức,4engine,3PostgreSQL); gồm quyền/CSRF/revision, nháp/công khai/lưu trữ, snapshot giữ công thức, ẩn trường và chặn xóa trường có cấu hình. Build đạt, lint toàn dự án13lỗi/8cảnh báo cũ;2component mới0lỗi/0cảnh báo. UI admin tạo/lưu/công khai cấu hình số học minh họa, phía học sinh80→24/30; desktop/mobile375px không tràn. Đã sửa kết quả mobile bị notice-flex chia thành các cột hẹp, đã dọn cấu hình/snapshotQA. Lượt test đầu chưa flushJPA trước đếm bằng JDBC nên kiểm tra snapshot báo thiếu; thêm flush vào test rồi chạy lại đạt. Không động Azure.

## Phạm vi hiện tại

| Nhánh | Đã thực hiện | Giới hạn |
|---|---|---|
| THPT phổ thông | Chọn tổ hợp đủ ba môn, tổng thang 30, ưu tiên 2026, mốc năm trước theo tổ hợp | Không suy luận hệ số/công thức riêng từ tên trường. Chưa tính giải thưởng, điều kiện phụ |
| Ngoại thương 2026: ĐGNL | HSA, V-ACT thang 30; HSA, V-ACT, TSA cho nhóm tích hợp Khoa học máy tính/AI/Khoa học dữ liệu thang 40 | Chỉ nhóm chương trình hiển thị trong bộ chọn; không áp dụng mặc định cho mọi ngành |
| Ngoại thương 2026: kết hợp | Điểm trung bình từng môn qua lớp 10–12 + IELTS Academic, thang 30 hoặc Toán hệ số 2 thang 40 | Không áp dụng cho nhóm ngôn ngữ, luật; chưa tính thưởng giải thưởng, TOEFL, SAT, ACT, ĐGNL kết hợp chứng chỉ |
| Trường khác | Danh mục tra cứu THPT phổ thông hiện có | Chưa có bộ quy đổi riêng cho Bách khoa Hà Nội, UET, NEU. Không dùng công thức FTU cho các trường này |

Nguồn đã đối chiếu:

- [Chính sách ưu tiên 2026 — Cổng Thông tin Chính phủ](https://xaydungchinhsach.chinhphu.vn/chinh-sach-uu-tien-trong-tuyen-sinh-dai-hoc-119260227153842885.htm).
- [Thông tin xét tuyển Ngoại thương 2026](https://thongtintuyensinh.ftu.edu.vn/admissions-methods): mục 2.2, 2.3.2, 4.1, 4.2.1, III, IV. Đây là nguồn của catalog `FTU-2026-v1`; cần tái đối chiếu trước mỗi lần cập nhật quy tắc. Không coi bảng công thức là bảng điểm chuẩn từng ngành.

## Cách tính và giải thích kết quả

### THPT và ưu tiên

1. Chỉ tính tổ hợp có đủ ba điểm. Điểm thiếu không được thay bằng 0; nếu chọn một tổ hợp trên giao diện, chỉ gửi ba môn tương ứng.
2. Ưu tiên khu vực gốc: KV1 = 0,75; KV2NT = 0,50; KV2 = 0,25; KV3 = 0. Chỉ áp dụng trong năm tốt nghiệp và năm kế tiếp.
3. Ưu tiên đối tượng chọn một nhóm: ƯT1 = 2; ƯT2 = 1; không thuộc diện = 0. Không cộng nhiều nhóm cùng lúc.
4. Với tổng từ 22,5/30: ưu tiên thực = `(30 − tổng) / 7,5 × ưu tiên gốc`. Dưới ngưỡng giữ mức gốc. Thang 40 quy về thang 30 để xác định mức giảm, sau đó đổi ưu tiên về thang 40.
5. Dùng BigDecimal, giữ độ chính xác nội bộ 12 chữ số thập phân khi chia; ưu tiên và kết quả làm tròn HALF_UP đến 2 chữ số. Giới hạn tổng ở mức tối đa của thang điểm.
6. Kết quả THPT hiển thị riêng điểm ba môn, ưu tiên, tổng sau ưu tiên; so sánh dùng tổng điểm hiện được hỗ trợ với mốc năm trước đã xác minh. Không đổi nhãn mốc mẫu thành dữ liệu đã kiểm chứng.

Ưu tiên 2026 không tự áp dụng cho năm khác. Đây là điểm theo công thức phổ thông, không phải kết luận điểm xét tuyển cuối cùng cho mọi trường.

### Công thức bổ sung theo workbook (local 24/10/2026)

`ThptScoringPlan` nhận diện công thức đầy đủ, tạo cấu hình tính khi đọc DTO; không viết lại JSON gốc, khóa, revision, nguồn/cờ xác minh hoặc lịch sử đã lưu. Cấu hình phương thức/thang/công thức khác đã khai báo không bị ghi đè. Các công thức hỗ trợ thêm:
- D01 và “Toán + Văn + Tiếng Anh”: tổng ba môn thang 30.
- BAV: `(Toán × 2 + Văn + Anh) × 3/4` hoặc `(Văn × 2 + Toán + Anh) × 3/4`, thang 30.
- AJC: `Văn × 2 + Toán + Anh`, thang 40.
- “Văn + Sử + Tiếng Anh”: D14, thang 30. Chỉ suy thang từ công thức cho mốc của năm chương trình đang dùng; không áp công thức hiện tại lên năm cũ thiếu thang (dữ liệu có mốc >30).

Thiếu môn không thay bằng 0. “Toán, Ngoại ngữ × 2”/“Văn, Ngoại ngữ × 2” thiếu môn/phép chuẩn hóa vẫn để sau, cùng các tổ hợp cần năng khiếu/ngoại ngữ chưa nhập. Điểm ưu tiên dùng thang thực (30 hoặc 40); giữ độ chính xác phép tính trước khi làm tròn tổng cuối. API trả `scoreScale` và `estimate.scale`; thanh hiển thị đúng thang, không chặn điểm học sinh ở 30.

Đối chiếu công thức có hệ số dùng mốc workbook đúng năm, THPT và đúng thang; không dùng lịch sử cũ chỉ có tổng ba môn vì chưa nhận diện công thức hệ số. Các mốc thang 40 không bị ép về 30. Sắp xếp điểm/chênh lệch quy về cùng đơn vị thang 30 để so thứ hạng, trong khi số hiển thị vẫn giữ thang gốc. Ngưỡng nhãn thang 40 dùng tương đương của −0,5/+1 trên thang 30. Phiên bản lượt gợi ý mới `thpt-weighted-input-v7`. Không sinh % đỗ.

### Đối chiếu theo năm điểm chuẩn (mã nguồn local 24/10/2026)

Trang THPT bỏ ô nhập năm tuyển sinh, tự dùng năm mới nhất có chương trình công khai của trường đang hoạt động. Bộ lọc kết quả “Năm điểm chuẩn đối chiếu” gồm 2026/2025/2024, truyền `page.referenceYear`; chọn 2025 đối chiếu đúng mốc 2025, không dùng 2024 hay trung bình. Nếu thiếu mốc hợp lệ, hiển thị thiếu dữ liệu và xếp sau khi sắp xếp theo điểm.

Theo xác nhận của chủ dữ liệu ngày 24/10, đối chiếu theo năm dùng dữ liệu đã nhập mà không bắt buộc URL nguồn hoặc cờ verified/benchmarkVerified. Không tự bật các cờ xác minh hay sửa nguồn đã lưu. Vẫn yêu cầu đúng chương trình/tổ hợp, phương thức THPT, công thức không hệ số và thang 30; loại dòng trùng năm/tổ hợp, dữ liệu thiếu/sai thang. Mốc hiện tại qua ThptComparisonPolicy; mốc năm cũ có thể lấy trực tiếp từ workbook.cutoffs khi không có dòng lịch sử cùng năm/tổ hợp. Dòng lịch sử đã có nhưng không tương thích không được thay bằng workbook. Không bù mốc thiếu bằng 0 hay suy đoán tương thích từ điểm dưới 30.

Chênh lệch = tổng điểm đang hỗ trợ − mốc đúng năm (hai chữ số). Dưới −0,5: “Cần cân nhắc”; từ −0,5 đến dưới +1: “Gần mốc tham khảo”; từ +1: “Có lợi thế về điểm”. Khoảng +0,5 đến dưới +1 vẫn thuộc nhóm giữa để không bỏ sót. Không dùng % đỗ. Bỏ khung đỏ lớn; điểm trình bày bằng thanh và biểu tượng, lịch sử/nguồn bấm mở. Không hiện thông báo thiếu nguồn, chưa xác minh hay chưa hỗ trợ trong thẻ học sinh; bỏ checkbox lọc nguồn của trang tra điểm. Chú thích thang 40 giữ ngắn gọn.

BENCHMARK xếp chênh lệch giảm dần; INTEREST xếp Holland; BALANCED cộng thứ hạng hai yếu tố với trọng số bằng nhau, đồng hạng cho giá trị bằng nhau. Thiếu một trong hai dữ liệu xếp sau trong BALANCED. Sắp xếp trước phân trang và tính lại khi đổi năm. API không truyền `referenceYear` vẫn giữ trung bình lịch sử để tương thích; `estimate` mốc năm trước còn giữ cho luồng cũ. Phiên bản lưu lượt mới: `thpt-selected-year-input-v6`.

Giao diện thanh điểm 24/10: bỏ khối tổng điểm lớn và các dòng chênh lệch/cách đối chiếu lặp lại. Hai biểu tượng tòa nhà/hình người và số điểm thay nhãn dài; dấu mốc đặt đúng tỷ lệ trên thanh 0–30, lệch dọc để không che nhau khi trùng điểm. Giữ năm tốt nghiệp cho quy tắc ưu tiên. Số điểm học sinh vẫn hiện khi đã tính được; dấu mốc trên thanh chỉ đặt khi API xác nhận đối chiếu tương thích. Mốc THPT gốc thang 40 dùng thanh 0–40 kèm chú thích nhỏ, không quy đổi điểm học sinh từ thang 30 hoặc gán mức cơ hội. Thiếu thang/mốc hợp lệ không vẽ mốc giả; nguồn lịch sử nằm trong phần mở chi tiết.

Lịch sử lưu trong `programs.benchmark_history` (JSONB), bổ sung bằng migration V5; không xóa dữ liệu trước đó. Khi admin đổi trường, ngành, mã, năm dự tuyển hoặc tổ hợp, toàn bộ xác nhận tương thích cũ bị tắt để rà soát lại. Cập nhật có kiểm tra revision, ghi audit, chỉ admin được thực hiện.

### ĐGNL và học bạ kết hợp của Ngoại thương

Catalog hiện có 7 quy tắc được chọn ở server, không cho client gửi công thức hoặc sửa thang điểm:

- HSA thang 30: `27 + (điểm − 100) × 3 / 50`.
- V-ACT thang 30: `27 + (điểm − 850) × 3 / 350`.
- Hai công thức trên đổi thang 40 bằng nhân `4/3` cho nhóm tích hợp STEM được liệt kê.
- TSA cho nhóm tích hợp STEM: `[27 + (điểm − 70) × 3 / 30] × 4/3`.
- Học bạ: trung bình cả năm lớp 10–12 môn Toán + trung bình môn Vật lý/Hóa học/Ngữ văn + IELTS quy đổi. Nhóm tích hợp STEM nhân Toán hệ số 2.
- IELTS Academic: 6,5 → 8,5; 7 → 9; 7,5 → 9,5; từ 8 → 10. Không dùng bảng này cho trường khác.

Sau quy đổi mới tính ưu tiên trên đúng thang. Bản hiện tại áp dụng **không có điểm thưởng giải thưởng**; nếu thêm thưởng phải cộng trước ưu tiên, giới hạn và kiểm tra điều kiện đúng quy định FTU.

Kiểm tra điểm trong thang, năm thi 2026, ngưỡng HSA/V-ACT/TSA, phần 3 HSA, học tập và rèn luyện tự khai. Với học bạ: kiểm tra đủ sáu điểm cả năm, trung bình hai môn ≥ 8,5, nhóm học sinh chuyên/đạt giải phù hợp, tốt nghiệp 2026, IELTS theo bước 0,5, hiệu lực đến ít nhất 02/07/2026 và ngày cấp không sau hạn hồ sơ 23/06/2026. Nhập hai điểm thi THPT để kiểm tra đường ngưỡng hai môn + chứng chỉ quy đổi + ưu tiên ≥ 24. Chưa thực hiện đường kiểm tra ngưỡng bằng tổ hợp ba môn THPT thay thế, thẩm định giấy tờ, điều kiện chung, điều kiện ngưỡng bổ sung hoặc điều chỉnh sau công bố.

Điểm cao vẫn có thể đi kèm điều kiện chưa đạt. Trạng thái `declaredRequirementsMet` chỉ nói về các kiểm tra đã liệt kê, không phải xác nhận đủ điều kiện nộp hồ sơ của trường. Điểm và công thức vẫn hiển thị để người dùng hiểu số học; không phân loại cơ hội cho hai phương thức này khi chưa gắn lịch sử đúng mã chương trình.

### Hướng nghiệp và lưu kết quả

Holland chỉ ảnh hưởng thứ tự gợi ý THPT; không thay đổi điểm ba môn, ưu tiên hay Est. Bật/tắt cá nhân hóa vẫn hoạt động. Khi đăng nhập, yêu cầu và kết quả tính điểm được lưu snapshot trong `recommendation_runs`, gồm phiên bản, nguồn, phép tính, điều kiện và kết quả. Hiện chưa có giao diện lịch sử các lần tính điểm; lịch sử trắc nghiệm là chức năng riêng.

## Cấu trúc và API hiện tại

```mermaid
classDiagram
  RecommendationService --> SubjectScoreCalculator
  RecommendationService --> PriorityCalculator
  RecommendationService --> BenchmarkHistoryService
  RecommendationService --> CompatibilityCalculator
  SchoolScoreController --> SchoolScoreCalculator
  SchoolScoreCalculator --> PriorityCalculator
  BenchmarkHistoryController --> BenchmarkHistoryService
  BenchmarkHistoryService --> ProgramRepository
  BenchmarkHistoryService --> CurrentActor
  BenchmarkHistoryService --> AuditService
  SchoolScoreController --> RecommendationRunRepository
```

- `POST /api/recommendations`: bổ sung `priority` tùy chọn; trả `priorityScore`, `admissionScore`, `estimate` cùng dữ liệu cũ.
- `GET /api/admissions/policies`: catalog quy tắc đang hỗ trợ, có phạm vi, thang, năm, nguồn và version.
- `POST /api/admissions/calculate`: tính theo ID quy tắc server; yêu cầu CSRF, cho khách dùng, lưu snapshot nếu đăng nhập.
- `GET/PUT /api/admin/programs/{id}/benchmarks`: đọc/lưu toàn bộ lịch sử của chương trình, gồm revision, kiểm tra quyền ADMIN và CSRF khi ghi.

Các bộ tính là lớp Java độc lập với HTTP/database, được unit test trực tiếp; controller và service quản lý phiên, quyền và giao dịch. Catalog đang cố định trong code, chưa phải hệ thống plugin hay công thức tùy ý.

### Kiểm tra đã thực hiện

- Unit test: biên ưu tiên 22,49/22,50/27/30; hạn ưu tiên khu vực; thang 40; trung bình lịch sử và biên ±0,50; loại dữ liệu thiếu/chưa xác minh/khác tổ hợp; công thức HSA/V-ACT/TSA; sai năm/thang; IELTS và điểm học bạ thiếu.
- Integration test trên PostgreSQL riêng `huongnghiep_test`: migration V5, lưu/đọc lịch sử, revision cũ bị từ chối, quyền admin/student/khách và CSRF, tra cứu dùng lịch sử thật trong transaction, lưu snapshot quy tắc khi đăng nhập. Các dữ liệu kiểm thử nghiệp vụ được rollback, không đưa điểm chuẩn giả vào database sử dụng.
- Trình duyệt: tra cứu THPT 27 + KV1 → 27,30; HSA 125 → 28,50; học bạ Toán/Lý trung bình 9 + IELTS 6,5 → 26,50; kiểm tra biểu mẫu lịch sử admin và kết quả trên viewport 390 × 844, không tràn ngang.
- Frontend build TypeScript/Vite. Các cảnh báo chunk editor lớn có sẵn chưa được xử lý trong phạm vi tính điểm.

## Đề xuất: cho admin tạo và sửa cách tính điểm

**Chưa triển khai trong đợt này.** Nên dùng cấu hình có phiên bản thay vì cho nhập mã Java/JavaScript hoặc chuỗi công thức chạy trực tiếp.

### Luồng quản trị đề xuất

1. Chọn trường, cơ sở, mã chương trình, năm và phương thức; tạo nháp từ mẫu có sẵn.
2. Chọn loại công thức: tổng môn có trọng số; trung bình học bạ; quy đổi bảng bậc thang; quy đổi tuyến tính theo đoạn; tổng các thành phần.
3. Cấu hình môn/hệ số, thang điểm, bảng IELTS theo loại chứng chỉ, khoảng điểm ĐGNL, thời hạn, điều kiện nộp hồ sơ, điểm thưởng và thứ tự cộng ưu tiên.
4. Nhập nguồn chính thức, ngày hiệu lực và ghi chú thay đổi. Chỉ hỗ trợ các phép tính được định nghĩa trước, cấm script, hàm gọi mạng hoặc truy vấn database.
5. Chạy thử với bộ hồ sơ mẫu. Hiển thị từng bước và chênh lệch so với phiên bản hiện tại, kiểm tra biên, thang và điểm thiếu.
6. Xuất bản sau khi kiểm tra đạt. Mỗi phạm vi chỉ có một bản hiệu lực; giữ bản cũ để xem kết quả lịch sử và chọn phục hồi.

### Mô hình dữ liệu đề xuất

```mermaid
erDiagram
  ADMISSION_PROGRAM ||--o{ POLICY_VERSION : applies
  POLICY_VERSION ||--o{ CONVERSION_TABLE : contains
  POLICY_VERSION ||--o{ ELIGIBILITY_RULE : requires
  POLICY_VERSION ||--o{ POLICY_TEST_CASE : validates
  POLICY_VERSION ||--o{ PREDICTION_RUN : snapshots
  ADMISSION_PROGRAM ||--o{ BENCHMARK_SERIES : has
  BENCHMARK_SERIES ||--o{ BENCHMARK_POINT : contains
```

`POLICY_VERSION` có ID, phạm vi trường/chương trình/năm/phương thức, schemaVersion, engineVersion, config JSONB, status DRAFT/PUBLISHED/ARCHIVED, revision, nguồn, ngày hiệu lực, người tạo/xuất bản. Phiên bản đã xuất bản bất biến. Mỗi lần tính lưu cả ID và nội dung quy tắc được dùng.

`BENCHMARK_SERIES` lưu phương thức, thang, tổ hợp và phiên bản cách tính; chỉ cho so sánh qua các năm sau khi có xác nhận tương thích. Không mặc định rằng hai số cùng thang 30 có cùng ý nghĩa.

### Cấu trúc OOP đề xuất

```mermaid
classDiagram
  class AdmissionScoringStrategy { <<interface>> calculate(context, policy) }
  AdmissionScoringStrategy <|.. WeightedSubjectsStrategy
  AdmissionScoringStrategy <|.. TranscriptCertificateStrategy
  AdmissionScoringStrategy <|.. AptitudeConversionStrategy
  PredictionEngine --> AdmissionScoringStrategy
  PredictionEngine --> EligibilityEvaluator
  PredictionEngine --> PriorityPolicy
  PredictionEngine --> HistoricalEstimator
  PolicyPublishingService --> PolicyValidator
  PolicyPublishingService --> PolicyTestRunner
  PolicyPublishingService --> PolicyVersionRepository
```

Nên làm theo ba đợt: (1) chuẩn hóa phạm vi trường/chương trình và chuyển catalog hiện tại thành cấu hình; (2) trang nháp/chạy thử/xuất bản/khôi phục với audit và kiểm tra đồng thời; (3) thêm loại công thức và trường sau khi có bộ ví dụ chuẩn. Mỗi loại phép tính mới vẫn cần lập trình và kiểm thử; admin chỉ ghép/cấu hình các thành phần đã hỗ trợ.

Phần này độc lập với quản lý logic chấm quiz. Nếu mở rộng quiz, cần một `QuizScoringPolicy` riêng cho trọng số câu, đảo điểm và chuẩn hóa; không dùng chung cấu hình xét tuyển đại học.

### Nếu admin muốn đổi cách chấm trắc nghiệm

Giữ hai loại Holland/Đa trí tuệ hiện có, thêm chính sách chấm gắn chặt với từng phiên bản bộ câu hỏi. Admin có thể chọn thang trả lời, điểm từng đáp án, trọng số câu, câu đảo chiều, nhóm nhận điểm, cách chuẩn hóa và số nhóm nổi bật. Chỉ cho xuất bản nếu mọi nhóm có câu hợp lệ, trọng số không âm, mẫu số chuẩn hóa dương và các ca thử đạt.

Luồng vẫn là **tạo nháp → sửa câu và quy tắc → chạy thử đáp án → xem bảng điểm theo nhóm → xuất bản**. Bài làm đã nộp giữ nguyên phiên bản câu hỏi, chính sách và snapshot kết quả; đổi công thức không chấm lại lịch sử tự động. Hệ thống hướng nghiệp dùng điểm đã chuẩn hóa theo schema chung; nếu admin tạo loại quiz mới có nhóm khác RIASEC thì không tự dùng kết quả đó để tính tương đồng Holland. Cần khai báo cách gợi ý ngành tương ứng hoặc để kết quả chỉ dùng cho khám phá bản thân.


## Chọn năm đối chiếu HSA/TSA — 01/11/2026 local

- Tra điểm HSA và TSA có bộ chọn **Năm điểm chuẩn đối chiếu**: 2026, 2025, 2024, mặc định 2026. Đổi năm giữ điểm đã nhập và các tùy chọn, xóa kết quả/phân trang cũ, hủy yêu cầu cũ rồi tra lại theo năm mới.
- Giống THPT, dùng danh mục chương trình công khai năm mới nhất; năm đối chiếu chỉ chọn mốc điểm, không ép chương trình hiện hành thành năm 2024/2025. Mốc phải đúng phương thức/năm/thang, số hợp lệ và AVAILABLE; thiếu hoặc trùng mốc thì không dùng. Không mượn 2026, không trung bình hoặc thay điểm thiếu bằng 0.
- API thêm `referenceYearAvailable`, kiểm tra trong các chương trình hiện hành đang công khai trước khi lọc tên ngành/trường. Năm chưa có dữ liệu hiển thị rõ “Chưa có điểm chuẩn HSA/TSA năm … để đối chiếu”; năm có dữ liệu nhưng bộ lọc không khớp vẫn hướng dẫn đổi bộ lọc.
- Giữ HSA thang 150, TSA thang 100; không cộng ưu tiên/thưởng hay thay cách sắp xếp, Holland, quyền sở hữu bài làm. Mốc đúng năm bổ sung bằng Excel v2 được tra trực tiếp; không cần tạo chương trình cũ để lưu mốc lịch sử.
- Snapshot mới dùng `final-exam-cutoff-sort-v4`, lưu đúng năm yêu cầu/kết quả; không sửa snapshot cũ. Không thay schema/dữ liệu trong lượt này. Dữ liệu thực đã kiểm tra hiện chỉ có mốc 2026 (430 HSA/426 TSA); 2024/2025 chờ người dùng bổ sung.
