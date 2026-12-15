# Hướng dẫn làm việc trong dự án

## Mục tiêu và cách tiếp tục công việc
- Website Bản đồ Hướng nghiệp dành cho học sinh THPT; giao diện và trao đổi với người dùng bằng tiếng Việt, rõ ràng, phù hợp điện thoại.
- Đọc `NOTES.md` trước khi tiếp tục; đọc mã và tài liệu liên quan đến nhiệm vụ, không cần đọc lại toàn bộ dự án mỗi lượt.
- Cập nhật `NOTES.md` sau công việc có ý nghĩa: đã làm, bằng chứng kiểm tra, phần còn thiếu và cách đã thử không hiệu quả. Giữ file dưới 30 dòng, thay thông tin cũ; không bịa kết quả hoặc ghi đề xuất thành đã triển khai.
- Kiểm tra `git status --short` trước khi sửa. Working tree có nhiều thay đổi sẵn; giữ nguyên thay đổi ngoài phạm vi, không reset/ghi đè hoặc tự commit chúng.
- Yêu cầu đánh giá khả thi chỉ là đánh giá; không tự triển khai các tính năng mới từ bản đánh giá.
- Nội dung giao diện học sinh ưu tiên hướng dẫn thao tác, kết quả và nguồn tham khảo; tránh giải thích xử lý nội bộ, mã FILE, tỷ lệ khớp tag hoặc lời hứa tính năng chưa có. Giữ lưu ý PTXT 2026/2027, nhãn lương ước tính và thông tin quyền riêng tư cần thiết.

## Cấu trúc chính
- `frontend/`: React 19, TypeScript, Vite, Tailwind CSS 4, React Router; alias `@/` trỏ tới `src/`.
- `frontend/src/App.tsx`: tuyến trang và bảo vệ truy cập; `layouts/`: bố cục và giao diện chung.
- `frontend/src/features/`: chức năng thực tế (guidance, profile, careers, schools, admin, news); `pages/` có cả trang hiện hành và luồng demo.
- `frontend/src/services/`: hợp đồng/gọi API; dùng instance chung ở `frontend/src/lib/api.ts` để giữ cookie phiên và CSRF.
- `backend/`: Java 21, Spring Boot 3.5, Spring Security, JPA, PostgreSQL, Flyway, Spring Session JDBC, Apache POI.
- `backend/src/main/java/vn/edu/huongnghiep/`: `modules/` chia theo nghiệp vụ; `infrastructure/` lưu trữ; `config/` bảo mật/cấu hình; `shared/` xử lý dùng chung.
- `backend/src/main/resources/db/migration/`: migration Flyway; `seed/`, `reference/`, `templates/`: dữ liệu nguồn, tham chiếu và mẫu Excel.
- `backend/src/test/`: kiểm thử Java; `scripts/backend.ps1`: chạy/kiểm thử/đóng gói backend trên Windows.
- `docs/`: tài liệu nghiệp vụ và triển khai; `deploy/ubuntu/`: cấu hình máy chủ. `README.md` là điểm vào tổng quan.

## Chạy và kiểm tra
- Frontend cần Node 20.19+ thuộc nhánh 20 hoặc 22.12+; backend cần JDK 21 và PostgreSQL cho các luồng thật.
- Từ thư mục gốc: `npm run dev --prefix frontend`; backend: `./scripts/backend.ps1 -Task run`.
- Script backend đọc `backend/.env`; chạy trực tiếp từ IDE phải tự truyền biến môi trường. Không ghi đè file cấu hình riêng đã có.
- `frontend/.env.local`: `VITE_USE_BACKEND=true` dùng API thật; `false` dùng demo. Kiểm tra chế độ trước khi kết luận một chức năng đã hoạt động.
- Cổng phát triển mặc định frontend 5173, backend 8080; dùng nhất quán hostname để cookie phiên hoạt động.
- Kiểm tra frontend khi sửa mã: `npm run lint --prefix frontend`, `npm run build --prefix frontend`.
- Kiểm thử backend: `./scripts/backend.ps1 -Task test`; đóng gói: `./scripts/backend.ps1 -Task package`.
- `LocalPostgresTest` chỉ bật khi `LOCAL_POSTGRES_TEST=true` và cấu hình `TEST_DATABASE_URL`, `TEST_DATABASE_USERNAME`, `TEST_DATABASE_PASSWORD` cho database thử riêng. Không trỏ test vào database người dùng/production.
- `PostgresIntegrationTest` cần Docker/Testcontainers và có thể bị bỏ qua. Báo riêng số đạt, thất bại, bỏ qua; không gọi test bị bỏ qua là đã đạt.
- Thay đổi tài liệu đơn thuần chỉ cần kiểm tra nội dung, diff và ràng buộc số dòng; không cần chạy lại toàn bộ ứng dụng.
- Khi sửa giao diện, kiểm tra luồng liên quan trên desktop và điện thoại nếu có môi trường; nếu chưa kiểm tra phải nói rõ.

## Quy tắc nghiệp vụ và dữ liệu
- Chấm Holland/Đa trí tuệ tại backend; giữ phiên bản câu hỏi và điểm lịch sử. Holland hỗ trợ gợi ý sở thích; MI dùng gợi ý tự khám phá/hoạt động, không kết luận năng lực hay thay Holland trong xét tuyển.
- Kết quả của học sinh phải được kiểm tra quyền sở hữu tại backend; giới hạn quyền admin/giáo viên phải thực thi ở API, không chỉ ẩn giao diện.
- Hiện backend có STUDENT/ADMIN và đăng nhập mật khẩu; Google và quyền giáo viên theo lớp là yêu cầu mới, chưa có trong mã hiện tại.
- Phân biệt khối 1–12 với lớp cụ thể (12A1...). Thống kê hiện tại dựa trên hồ sơ tự khai, chưa phải danh sách 10 lớp do trường quản lý.
- Không tạo xác suất đỗ, bảo đảm trúng tuyển hoặc suy diễn quy định 2027 từ dữ liệu 2026. Yêu cầu mới chỉ dùng “Cao hơn / Sát / Thấp hơn mốc năm trước”; cách tính hiện tại cần được sửa và kiểm tra trước khi mô tả là đã đáp ứng.
- Điểm chỉ được so sánh khi nguồn, năm, tổ hợp, phương thức và công thức/thang điểm phù hợp; thiếu dữ liệu phải thông báo, không thay bằng 0 hay số liệu giả.
- Đối chiếu `ThptComparisonPolicy`, lịch sử điểm và quy tắc tuyển sinh trước khi sửa tính toán. Không áp dụng tổng ba môn phổ thông cho công thức riêng.
- Không tự đánh dấu dữ liệu nhập là đã xác minh. Giữ nguồn và trạng thái xác minh; không đoán mã ngành hoặc đưa mã FILE nội bộ ra giao diện học sinh.
- Lương ước tính phải giữ nhãn; độ tương đồng Holland, độ khớp tag và chênh lệch điểm tuyển sinh là các đại lượng khác nhau.
- Giữ khóa/quan hệ, lịch sử và cơ chế xóa mềm/hoàn tác; nhập Excel theo luồng xem trước → xác nhận, không phá dữ liệu người dùng.
- Thay đổi schema bằng migration mới, kiểm tra số phiên bản hiện có (lúc tạo hướng dẫn là V12); không sửa migration đã chạy hoặc dùng `ddl-auto=update`.

## Tài liệu, bí mật và triển khai
- Một số nội dung trong `docs/DEVELOPMENT.md` và `docs/IMPLEMENTATION.md` đã cũ (Google, số migration, trạng thái triển khai). Đối chiếu mã hiện tại, cấu hình mẫu và ghi nhận mới nhất; ghi rõ bất đồng thay vì sao chép mô tả cũ.
- Tra cứu sâu theo việc: `STUDENT_STATISTICS.md`, `ADMISSIONS_ENGINE.md`, `ADMISSION_SEARCH_PERFORMANCE.md`, `EXCEL_IMPORT.md`, `SCHOOL_MANAGEMENT.md`, `NEWS.md`, `MAJOR_CODES.md`, `SALARY_REFERENCES.md` trong `docs/`.
- Không đưa nội dung `.env`, mật khẩu, khóa, cookie hoặc file truy cập trong `.cache/` vào output, tài liệu hay Git. Chỉ dùng cấu hình mẫu không có bí mật để mô tả cách thiết lập.
- `docs/AZURE_DEPLOYMENT.md` ghi lại lần triển khai trước, không chứng minh máy chủ hiện đang hoạt động. Chỉ kiểm tra/triển khai máy chủ khi nhiệm vụ cần và được người dùng cho phép.
- Sao lưu trước migration/cập nhật dữ liệu production; không sao chép database local đè lên production. Không tuyên bố hỗ trợ 350 người đồng thời nếu chưa kiểm thử tải tương ứng.
- Theo yêu cầu người dùng, sau khi bản mới được kiểm tra chạy ổn trên Azure, chỉ giữ bản ứng dụng đang chạy; xóa bản phát hành ứng dụng cũ và gói triển khai trên VM, giữ các bản sao lưu database. Xác minh đường dẫn và bản đang chạy trước khi xóa; không xóa cấu hình, bí mật hay database. Quy tắc này không yêu cầu xóa mã nguồn hoặc tự dọn cache local.
- Kết thúc công việc báo ngắn gọn: đã đổi gì, kiểm tra nào thực sự chạy, giới hạn còn lại; phân biệt local, dữ liệu trong tài liệu và production đã xác minh.
