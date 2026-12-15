# Tên miền và HTTPS — server mới

Đã cấu hình và kiểm tra ngày 01/11/2026 trên server **103.200.23.85**. Website chính: **https://bandohuongnghiep.io.vn**. Tài liệu Azure chỉ ghi lại server cũ; không áp dụng cấu hình HTTP cũ lên server mới.

## Cấu hình đang chạy

- Bản hiện hành `20261101-175323-chat-popup`, database V24; cập nhật từ `20261101-165713-excel-years` sau sao lưu. Chi tiết kiểm tra ở phần cập nhật bên dưới; không chép database local lên server.
- DNS tại `ns1.dotvndns.vn` và resolver công khai 1.1.1.1 trả A về server mới; 8.8.8.8 xác nhận bộ NS `ns1.dotvndns.vn`, `ns2.dotvndns.vn`, `nsbak.dotvndns.com`. Resolver máy kiểm tra còn lưu NS Vietnix cũ và đôi lúc không phân giải được; chưa xác nhận DNS đã đồng nhất toàn bộ.
- Nginx `/etc/nginx/sites-available/stem-compass`: HTTPS tên miền chính, HTTP và HTTPS `www` chuyển 301 về tên miền chính, giữ đường dẫn/tham số. HTTP vẫn phục vụ riêng `/.well-known/acme-challenge/` để gia hạn.
- Giữ cấu hình proxy API, tải PDF tối đa 11m, routes SPA và assets. Chỉ TLS 1.2/1.3; backend/PostgreSQL vẫn nghe loopback. UFW đang tắt; không thay đổi tường lửa hoặc mở cổng backend/database.
- `/etc/stem-compass/app.env`: `APP_ORIGIN=https://bandohuongnghiep.io.vn`, `COOKIE_SECURE=true`, `SERVER_FORWARD_HEADERS_STRATEGY=framework`. Không lưu giá trị bí mật trong tài liệu.
- Bản cấu hình trước đổi được giữ trong `/var/backups/stem-compass/domain-20261101-https/`, thư mục 700/file 600. Không xóa các backup database.

## Chứng chỉ và gia hạn

- Let's Encrypt qua Certbot webroot `/var/lib/letsencrypt`, chứng chỉ cho tên miền chính và `www`; hết hạn 30/01/2027 (chứng chỉ ban đầu).
- Certificate/key nằm dưới `/etc/letsencrypt/live/bandohuongnghiep.io.vn/`; không sao chép khóa vào Git hoặc tài liệu.
- `certbot.timer` đang active; hook `/etc/letsencrypt/renewal-hooks/deploy/reload-nginx.sh` kiểm tra cấu hình và reload Nginx sau gia hạn.
- Đã chạy `certbot renew --dry-run --no-random-sleep-on-renew`: thành công. Đăng ký ACME không kèm email; việc gia hạn dựa vào timer, chưa cấu hình cảnh báo email.
- Kiểm tra định kỳ: `systemctl status certbot.timer`, `certbot certificates`, `journalctl -u certbot.service`. Giữ HTTP 80 phục vụ xác thực và HTTPS 443 phục vụ website.

## Bằng chứng kiểm tra

- HTTPS từ máy ngoài với tên miền/SNI thật và IP chỉ định trả 200; chứng chỉ được xác thực bình thường, không bỏ kiểm tra TLS. HTTP `/xet-tuyen` và HTTPS `www` `/hoi-dap` trả 301 đúng đích.
- Kiểm tra API qua HTTPS tại server với tên miền/SNI thật, phân giải trực tiếp loopback để tránh DNS cũ: đăng nhập admin bằng cấu hình riêng hiện có, duy trì phiên, đọc API quản trị và đăng xuất đều đạt. Cookie phiên Secure; thiếu CSRF bị 403; khách vào API riêng bị 401.
- Trang chủ, đăng nhập, tra điểm, hỏi đáp, kỹ năng và assets trả 200; API nghề tải được. Không tạo tài khoản/nội dung thử production; chỉ tạo rồi đăng xuất phiên kiểm tra.
- Nginx/backend/PostgreSQL active, backend `NRestarts=0`. Chưa kiểm tra giao diện bằng trình duyệt desktop/mobile trong lượt cấu hình này; không chạy lại lint/build vì không sửa mã ứng dụng.
- Lượt kiểm tra đầu bị DNS cũ và đường dẫn `admin-access.txt` không có trên server mới; đã dùng cấu hình quản trị hiện hữu trong `app.env` và phân giải trực tiếp cho phép thử, không in bí mật hoặc đổi mật khẩu.

## Khi cập nhật ứng dụng

Giữ nguyên cấu hình HTTPS và `app.env` trên server mới. Script `deploy/ubuntu/install.sh` hiện vẫn chép mẫu Nginx HTTP; không chạy nguyên trạng để ghi đè cấu hình HTTPS. Chỉ thay release sau quy trình sao lưu/kiểm tra đã thống nhất, hoặc điều chỉnh quy trình triển khai để bảo toàn cấu hình tên miền. Không thay database bằng bản local; không dừng/xóa Azure cũ trong phạm vi cấu hình tên miền này.

Tham khảo vận hành: [tài liệu Certbot](https://eff-certbot.readthedocs.io/en/stable/using.html).


## Cập nhật ứng dụng 01/11/2026 — Excel v2 và chọn năm HSA/TSA

- Server mới `103.200.23.85`, website `https://bandohuongnghiep.io.vn`, release `20261101-165713-excel-years`; không truy cập hoặc thay đổi Azure cũ trong lượt này.
- Đưa lên đủ mục Nhập / Xuất dữ liệu riêng, Excel hợp nhất v2, bản quy tắc tải riêng, chọn mốc HSA/TSA 2026/2025/2024 và thông báo thiếu dữ liệu đúng năm. Chưa bổ sung điểm 2024/2025.
- Gói ứng dụng chỉ có `backend.jar` và `web`; SHA256 local/VM khớp: `dd2e04b7daa2976ab640a9669dfc67f07dd611ed091a1c32ff8fbca8cdcbde82`. Build frontend với API thật; backend package 199 test: 198 đạt, 0 lỗi, 1 Docker bỏ qua; PostgreSQL test chạy trên database thử riêng.
- Backup trước migration: `/var/backups/stem-compass/before-20261101-165713-excel-years.dump`, đã kiểm tra archive bằng `pg_restore --list`. Backup cấu hình tại `/var/backups/stem-compass/config-before-20261101-165713-excel-years/`, quyền thư mục 700/file 600. Không đưa bí mật vào gói hoặc tài liệu.
- V23 chỉ mở giới hạn lưu mốc THPT hiện tại lên 40. Trước/sau chuyển bản, fingerprint 42 bảng nghiệp vụ khớp; giữ 17 tài khoản, 24 bài làm, 378 nghề, 1275 chương trình, 12 bookmark, 7 bản tin, 36 trường, 381 tag. Giữ nguyên checksum `app.env`, Nginx HTTPS và systemd service; không chạy script install.sh ghi đè cấu hình HTTP.
- Sau các kiểm tra API/UI, bảng lượt tra cứu tăng từ 235 lên 237. Quy trình dọn đã dừng để đối chiếu; đọc backup và so từng bản ghi xác nhận đủ 235 lượt cũ còn nguyên, 0 mất/0 đổi. Các lượt mới được giữ lại. Lưu bằng chứng tổng hợp tại `after-20261101-165713-excel-years-history-check.json` trong thư mục backup; không xuất dữ liệu cá nhân.
- API production: HSA 2026 có 430, TSA 2026 có 426 chương trình và ba sort đúng; 2025/2024 trả 0 cùng `referenceYearAvailable=false`, không dùng mốc 2026 thay thế. Đăng nhập/đăng xuất admin qua HTTPS, chặn khách và kiểm tra CSRF đạt.
- Tải Excel qua API quản trị đạt: quy tắc 4 sheet; mẫu/bản xuất 13 sheet; bản xuất có 378 nghề, 1275 chương trình, 36 trường, 381 tag, 793 liên kết tag nghề, 1808 liên kết tag chương trình và 12397 dòng mốc lưu (gồm cả ô thiếu/nguồn). Chỉ tải/đọc; không preview/commit file hoặc tạo tài khoản/bài làm thử production.
- Routes/assets và HTTPS public trả 200; HTTP/www chuyển 301 đúng tên miền chính, giữ đường dẫn. UI public đã mở HSA134 năm2026→15/430, đổi2025 báo thiếu; TSA65 năm2024 trên mobile375 báo đúng năm, không tràn ngang. Ảnh local `.cache/production-exam-years-desktop.png`, `.cache/production-exam-years-mobile.png`. UI quản trị production được xác minh bằng API; bố cục quản trị đã kiểm tra local trước triển khai.
- Đã dọn release cũ `20261101-103335-exam-tags-sort`, archive ứng dụng mới và helper tạm trên VM sau kiểm tra. Trong `releases` chỉ còn bản đang chạy; giữ 1 backup database trên server mới cùng backup cấu hình. Không xóa backup ở nơi khác hoặc cache/source local. Backend/Nginx/PostgreSQL/certbot.timer active, backend `NRestarts=0`. Chưa kiểm thử tải 350 người.

## Cập nhật ứng dụng 01/11/2026 — hộp chat nổi và ẩn hội thoại

- Đã triển khai `20261101-175323-chat-popup` lên server mới, V24. Hỏi đáp mở ngay trong hộp chat nổi; đường dẫn cũ mở hộp chat thay cho trang riêng. Dấu + có 12 chủ đề, nhãn xanh ngọc không hiện tiền tố “Chủ đề:”. Chatbot vẫn báo Đang phát triển, chưa tích hợp OpenAI.
- Admin có biểu tượng thùng rác để ẩn hội thoại riêng cho từng admin. Giữ nguyên lịch sử; người dùng gửi tin mới thì hiện lại. API ADMIN/CSRF, kiểm tra mốc tin/khóa đồng thời. Không thực hiện ẩn/gửi tin thử production trong lượt triển khai.
- Backend package201:200đạt/0lỗi/1Dockerbỏqua, có PostgreSQL database thử riêng; frontend build API thật đạt. Lint phần sửa đã đạt ở lượt local; lint toàn dự án còn13lỗi8cảnhbáo cũ. SHA256 gói local/VM khớp `d36e74d08a3274f03b3d3db5084c652fa8ad5bbc8e17113a15532a0df8873a00`; gói chỉ có backend.jar/web, không chứa database local hoặc cấu hình bí mật.
- Backup trước V24: `/var/backups/stem-compass/before-20261101-175323-chat-popup.dump`, đã kiểm tra `pg_restore --list`. Backup cấu hình tại `/var/backups/stem-compass/config-before-20261101-175323-chat-popup/`. Giữ checksum app.env, Nginx HTTPS, systemd service; không chạy install.sh.
- 42 fingerprint bảng nghiệp vụ trước/sau khớp; phép so loại cột mới `hidden_through_seq` khỏi JSON ở cả hai phía và xác nhận giá trị ban đầu đều0. Giữ17tài khoản/24bài làm/18tin nhắn/7hội thoại/378nghề/1275chương trình/12bookmark/7bản tin/36trường/381tag. Đối chiếu trực tiếp backup xác nhận đủ237lượt tra cứu cũ,0mất/0đổi.
- HTTPS public200, HTTP→301 đúng tên miền; API HSA/TSA/năm/sort, tải3fileExcel, đăng nhập/đăng xuất admin qua HTTPS loopback, quyền/CSRF, chat summary/conversations và routes/assets đạt. Không nhập Excel hoặc tạo nội dung QA production. Backend/Nginx/PostgreSQL/certbot.timer active, NRestarts=0.
- Edge public desktop: /hoi-dap→/?chat=hoi-dap, không còn trang Chat với admin, danh sách ADMIN có7nút ẩn; không mở từng cuộc trò chuyện hoặc đánh dấu đã đọc. Viewport375px: khungchat left14/right346/client360, không tràn; menu hỗ trợ/Chatbot Đang phát triển đã kiểm tra. Ảnh `.cache/production-chat-popup.png`. Chưa bấm ẩn/gửi tin production hoặc kiểm thử tải350người.
- Sau kiểm tra đã xóa release cũ và gói/helper tạm trên VM, chỉ giữ release đang chạy (giữ assets cũ bên trong để tương thích tab còn mở). Theo yêu cầu riêng “lần này” của người dùng, đã xóa backup database cũ `before-20261101-165713-excel-years.dump`; giữ đúng1backup database mới nhất đã xác minh cùng các backup cấu hình. Không xóa database đang chạy, không truy cập/dọn Azure cũ hoặc cache/source local.
