# Web trên Azure Ubuntu

## Cập nhật đã xác minh ngày 23/10/2026

Bản đang chạy tại **http://52.246.142.28**: `20261023-162124-journey`, Flyway **V14**. Bao gồm trang Cha mẹ, chọn nội dung/xuất PDF kết quả, lớp học và quyền TEACHER, quản trị email Google, nguồn đề án 2026, so mốc năm trước ±0,5 trên thang 30 và sửa chuyển hướng sau đăng nhập. Google đã có trong mã nhưng vẫn tắt trên VM vì chưa có OAuth thật; mật khẩu được giữ. Nginx đã chuyển tiếp `/oauth2/` và `/login/oauth2/`. Các mô tả gỡ Google bên dưới là lịch sử bản 22/10.

Backend package trước triển khai: 113 kiểm thử, 112 đạt, 1 bỏ qua do thiếu Docker; frontend build đạt. Kiểm tra production phát hiện PostgreSQL 14 không chấp nhận alias `year` chưa đặt trong dấu nháy; đã sửa hai API nguồn đề án, bổ sung test, đóng gói lại với 7 ClassroomIntegrationTest đều đạt. Không sửa migration đã chạy. Lint toàn frontend còn 13 lỗi/8 cảnh báo cũ; lint các file sửa đăng nhập đạt.

Backup đã kiểm tra archive: `/var/backups/stem-compass/before-20261023-161731-journey.dump` và `before-20261023-162124-journey.dump`. Số bản ghi trước/sau giữ nguyên: 3 tài khoản, 378 nghề, 1.275 chương trình, 2 bộ quiz, 11 kết quả, 1 yêu thích, 3 hồ sơ, 3 bản tin. API trường công khai trả 36 mục. Không chuyển database/tài khoản mẫu local lên production; chưa tạo lớp hay duyệt email thật.

Đã kiểm tra VM: backend/Nginx/PostgreSQL active, backend NRestarts=0, V13/V14 thành công; đăng nhập admin qua loopback VM, đọc API tài khoản/lớp/email/Form/nguồn đề án, kiểm tra chặn người chưa đăng nhập. HTTP HEAD từ Internet trả 200 cho `/`, `/cha-me`, `/giao-vien`, `/ket-qua`, `/truong`, `/api/auth/config`; HTTP 200 của SPA không chứng minh nội dung/đăng nhập đúng. Chrome mở production bị `ERR_BLOCKED_BY_CLIENT`, chưa xác minh giao diện production bằng mắt đợt này. Local Chrome đã kiểm tra giáo viên và sửa chuyển hướng; chưa kiểm thử tải 350 người.

Sau xác minh đã xóa hai bản ứng dụng cũ và hai gói triển khai `/tmp/stem-release-*.tar.gz`; releases chỉ còn `20261023-162124-journey`, giữ **8 backup database**. Giữ nguyên bí mật/cấu hình/database; không còn bản ứng dụng cũ để chuyển lại trực tiếp. Còn chờ OAuth thật, 350 học sinh/10 lớp, nội dung cha mẹ, Form và rà soát nguồn đề án.

## Lịch sử triển khai và cấu hình nền

Đã triển khai ngày 21/10/2026 tại **http://52.246.142.28**. SSH: `azureuser`. VM Ubuntu 22.04 có khoảng 1 GB RAM; build Java/React tại máy phát triển, không build trên VM.

**Bản trước 22/10/2026:** `20261022-140717-student-statistics`, Flyway phiên bản 12. Bổ sung thống kê học sinh cho admin, bộ lọc cấp học/lớp, xem lịch sử kết quả từng học sinh; chọn cấp học Tiểu học/THCS/THPT/Khác và lớp 1–12. Các biểu đồ thống kê và kết quả cá nhân Holland/Đa trí tuệ dùng biểu đồ mạng nhện. Thanh quản trị chia nhóm, có biểu tượng; điện thoại dùng danh sách chọn và hỗ trợ giữ mục khi tải lại/Quay lại.

Bản sao lưu trước cập nhật: `/var/backups/stem-compass/before-20261022-140717-student-statistics.dump`, đã kiểm tra đọc danh mục archive. Bản trước: `20261022-112128-news-bookmarks`. Giữ nguyên cấu hình server, tài khoản và dữ liệu; migration V12 chỉ thêm chỉ mục kết quả. Số bản ghi trước/sau không thay đổi: 3 tài khoản, 378 nghề, 1.275 chương trình, 2 bộ quiz, 5 kết quả, 1 yêu thích, 2 hồ sơ, 2 bản tin. Không sao chép database phát triển lên server. Các asset cũ được giữ để phục vụ trình duyệt đã mở trước cập nhật.

Kiểm thử trước đóng gói: 89 kiểm thử, 88 đạt, 1 bỏ qua do không có Docker; build frontend thành công. Sau cập nhật đã đăng nhập admin qua nội bộ VM và kiểm tra API thống kê/hồ sơ, API công khai và phân quyền. Đã kiểm tra giao diện production gồm điều hướng quản trị, biểu đồ cá nhân, cấp học/lớp bằng dữ liệu mô phỏng trong trình duyệt; không lưu hồ sơ hoặc kết quả giả vào database server. Kiểm tra thực tế luồng công khai: Bản tin, Enter chuyển câu, yêu thích trường/chương trình trên hồ sơ trình duyệt tạm, thông báo PTXT và bố cục điện thoại. Không nộp bài quiz mới trên server trong đợt này.

Các tính năng bản trước tiếp tục được giữ: Bản đồ Hướng nghiệp, liên kết nghề theo tag, lương tham khảo cho 378 nghề (34 tham chiếu có nguồn, 344 khoảng giả định có nhãn), quản trị Bản tin, đổi mật khẩu, yêu thích trường/chương trình. Tra điểm gồm THPT và ĐGNL, kèm lưu ý PTXT 2026.

**Bản trước 22/10/2026:** `20261022-152051-major-codes`, Flyway 12. Bao gồm các sửa đổi theo góp ý và bổ sung mã ngành chính thức. Startup cập nhật 836 chương trình trên Azure; chưa rõ mã thì để trống trên giao diện học sinh, giữ mã FILE gốc để truy vết. Nguồn mã ngành độc lập với xác minh điểm chuẩn, không tự đánh dấu điểm chuẩn đã xác minh.

Sao lưu trước cập nhật: `/var/backups/stem-compass/before-20261022-152051-major-codes.dump`, đã kiểm tra archive. Bản trước giữ tại `20261022-140717-student-statistics`. Không sao chép database local lên server. Trước/sau giữ nguyên 3 tài khoản, 378 nghề, 1.275 chương trình, 2 bộ quiz, 10 kết quả, 1 yêu thích, 3 hồ sơ, 3 bản tin. Đối chiếu API xác nhận UUID, liên kết ngành–trường, điểm chuẩn, nguồn và trạng thái xác minh không đổi.

Đóng gói frontend thành công. Lần package backend: 98 kiểm thử, 44 đạt, 54 bỏ qua theo điều kiện môi trường; bộ kiểm thử đầy đủ trước đó đạt 97/98, 1 bỏ qua do Docker. Sau triển khai đã kiểm tra API công khai, phân quyền thống kê/hồ sơ, và trình duyệt thực tế: tra điểm, danh mục trường, mã AJC 7310201 cùng nguồn trang 16, trường hợp chưa rõ không hiện mã, điện thoại không tràn ngang, không có lỗi JavaScript. Backend/Nginx/PostgreSQL hoạt động bình thường.
**Bản trước:** `20261022-164828-public-copy` (22/10/2026), Flyway 12. Tinh gọn nội dung giao diện học sinh: bỏ giải thích kỹ thuật về lịch sử ba năm/cách khớp tag, đổi tên Chủ đề/Lĩnh vực, giữ hướng dẫn, mã ngành, bảng điểm, nguồn và lưu ý PTXT 2026. Backend giữ nguyên SHA-256 so với bản trước. Build frontend và kiểm tra trình duyệt thực tế trên Azure đạt: tra điểm, ĐGNL, trường, nghề nghiệp, bản tin, mobile; không có lỗi JavaScript. API thống kê/hồ sơ vẫn yêu cầu đăng nhập.

**Lưu trữ theo yêu cầu mới:** sau khi bản mới chạy ổn, đã xóa toàn bộ 5 bản phát hành ứng dụng cũ trong `/opt/stem-compass/releases/` và 4 gói triển khai trong `/tmp/`. Chỉ còn bản ứng dụng hiện tại; không còn bản ứng dụng cũ để chuyển lại trực tiếp. Các ghi nhận giữ bản cũ bên dưới là lịch sử tại thời điểm triển khai trước đây. Giữ nguyên cấu hình dịch vụ và database.

Giữ 6 bản sao lưu database trong `/var/backups/stem-compass/`. Bản mới nhất: `before-20261022-164828-public-copy.dump`, đã kiểm tra đọc archive trước triển khai. Trước/sau giữ nguyên 3 tài khoản, 378 nghề, 1.275 chương trình, 2 bộ quiz, 10 kết quả, 1 yêu thích, 3 hồ sơ, 3 bản tin. Các bản sao lưu hiện nằm cùng VM; chưa thiết lập sao lưu ngoài VM hoặc lịch tự động.
## Cấu hình đang chạy

- Nginx cổng 80 phục vụ React production, nén dữ liệu và chuyển `/api` sang backend.
- Java 21 chạy Spring Boot qua dịch vụ `stem-compass`, chỉ nghe `127.0.0.1:8080`.
- PostgreSQL 14 của Ubuntu, database `huongnghiep`, chỉ nghe loopback cổng 5432. Mật khẩu server được tạo ngẫu nhiên, không dùng mật khẩu PostgreSQL trên máy phát triển.
- Swap 2 GB; Java heap tối đa 320 MB; Hikari tối đa 4 kết nối, PostgreSQL tối đa 25 kết nối.
- Nginx, PostgreSQL và backend đã được bật tự khởi động cùng VM. Đã kiểm tra restart backend; chưa thực hiện reboot cả VM.
- Database server tạo riêng từ dữ liệu đóng gói trong project: 378 nghề, 35 trường, 1.275 chương trình năm 2026, 45 tag định hướng, hai bộ quiz ban đầu. Không sao chép tài khoản, lịch sử bài làm hoặc những thay đổi riêng chỉ nằm trong database local.
- Admin server riêng là `admin`. Mật khẩu lưu trong file bỏ qua bởi Git: `.cache/azure-admin-access.txt` trên máy phát triển; bản gốc trên VM: `/etc/stem-compass/admin-access.txt`, chỉ root đọc được. Không đưa các file này vào Git hoặc gửi công khai.
- Sau lần khởi tạo đầu, `SEED_ENABLED=false` và `LOCAL_ADMIN_ENABLED=false`; dữ liệu và tài khoản đã tạo vẫn giữ nguyên.
- Đổi mật khẩu tại **Menu tài khoản góc phải → Đổi mật khẩu**: nhập mật khẩu hiện tại, mật khẩu mới và xác nhận. Áp dụng cho học sinh/admin; đổi thành công sẽ đăng xuất các phiên đăng nhập bằng mật khẩu. File `admin-access.txt` chỉ chứa mật khẩu ban đầu, không tự cập nhật khi đổi trên web; giữ mật khẩu mới trong nơi quản lý mật khẩu của bạn.
- Chỉ hỗ trợ đăng ký/đăng nhập bằng tài khoản và mật khẩu. Đã gỡ tích hợp Google/OAuth khỏi giao diện, backend và thư viện phụ thuộc. Cột danh tính cũ trong database được giữ để không xóa dữ liệu lịch sử; không dùng để đăng nhập.
- Hiện dùng **HTTP**. Cổng 443 mở trong Azure chưa đồng nghĩa đã có HTTPS. Khi có địa chỉ HTTPS, cập nhật cookie secure và cấu hình Nginx tương ứng.

## Mở cổng Azure

Azure Portal → Virtual machines → VM → Networking → Network settings → Create port rule → Inbound port rule.

| Quy tắc | Source | Source ports | Destination | Destination port | Protocol | Action | Priority |
|---|---|---|---|---|---|---|---|
| Allow-HTTP | Any | * | Any | 80 | TCP | Allow | 310 |
| Allow-HTTPS | Any | * | Any | 443 | TCP | Allow | 320 |

Chọn priority chưa trùng nếu cần. Giữ SSH 22, không mở 8080/5432. UFW trên VM hiện không bật. Nếu bật về sau, cần cho phép SSH và Nginx trước khi áp dụng. Hướng dẫn: [Azure NSG](https://learn.microsoft.com/en-us/azure/virtual-network/tutorial-filter-network-traffic).

## Quản lý từ Windows

Trong PowerShell, thay đường dẫn khóa bằng vị trí khóa SSH của bạn:

```powershell
ssh -i "C:\duong-dan\vm_key.pem" azureuser@52.246.142.28
```

Sau khi vào Ubuntu:

```bash
# Trạng thái và log
sudo systemctl status stem-compass nginx postgresql --no-pager
sudo journalctl -u stem-compass -n 100 --no-pager
sudo journalctl -u stem-compass -f

# Khởi động lại backend
sudo systemctl restart stem-compass

# Kiểm tra cấu hình trước khi nạp lại Nginx
sudo nginx -t
sudo systemctl reload nginx

# Xem thông tin admin; chỉ chạy trong phiên SSH riêng
sudo cat /etc/stem-compass/admin-access.txt

# Sao lưu database; chọn tên mới cho mỗi bản
sudo -u postgres pg_dump -Fc -d huongnghiep \
  -f /var/backups/stem-compass/backup-YYYYMMDD.dump
```

Bản sao lưu đầu tiên: `/var/backups/stem-compass/initial-deployment.dump`. Hiện chưa thiết lập lịch sao lưu tự động hoặc sao lưu ngoài VM.

## Đường dẫn trên VM

| Nội dung | Vị trí |
|---|---|
| Bản chạy đang dùng | `/opt/stem-compass/current` |
| Các bản phát hành | `/opt/stem-compass/releases/<release-id>` |
| Cấu hình và mật khẩu | `/etc/stem-compass/app.env` |
| Dịch vụ backend | `/etc/systemd/system/stem-compass.service` |
| Nginx | `/etc/nginx/sites-available/stem-compass` |
| PostgreSQL tối ưu RAM | `/etc/postgresql/14/main/conf.d/90-stem-compass.conf` |
| Bản sao lưu | `/var/backups/stem-compass/` |

## Cập nhật bản chạy

1. Kiểm thử backend khi thay đổi logic; đóng gói JAR bằng Maven `package`. Backend dùng Java 21.
2. Build frontend với `VITE_USE_BACKEND=true`; không gửi `.env` phát triển lên server.
3. Đóng gói `backend.jar` và thư mục `web` chứa nội dung `frontend/dist` thành `release.tar.gz`.
4. Sao lưu database, rồi chuyển archive và ba file trong `deploy/ubuntu/` lên VM bằng SCP. Không đưa khóa PEM vào archive.
5. Chạy từ thư mục chứa `install.sh`:

```bash
sudo bash install.sh /duong-dan/release.tar.gz RELEASE_ID http://52.246.142.28
```

`RELEASE_ID` cần mới, chỉ gồm chữ/số/gạch ngang/gạch dưới. Script giữ nguyên `/etc/stem-compass/app.env` đã có, không reset tài khoản. Bản cũ được giữ lại trong `releases`; cần kiểm tra tương thích migration trước khi rollback ứng dụng.

Script cài đặt dành cho VM riêng của project: cài package nếu thiếu, cấu hình PostgreSQL/Nginx và thay site Nginx mặc định. Nếu chuyển sang HTTPS hoặc VM có nhiều ứng dụng, chỉnh script/cấu hình tương ứng trước khi chạy lại.

## Đã kiểm tra

- Truy cập từ Internet trang chủ, `/xet-tuyen`, `/trac-nghiem` và API qua cổng 80.
- Làm Holland với phiên khách, tra cứu COMBINED hai trang 15 mục, không trùng ID.
- Đăng nhập admin và đọc danh sách 35 trường, hai phiên bản quiz qua API quản trị; kiểm tra thực hiện nội bộ VM để không gửi mật khẩu qua Internet HTTP.
- Kiểm tra Java/PostgreSQL chỉ nghe loopback; dịch vụ không có lần tự khởi động lại do lỗi sau triển khai.

IP cần giữ nguyên (hoặc cấu hình DNS/IP tĩnh phù hợp) để liên kết vẫn dùng được. Lệnh Stop/Deallocate hoặc xóa tài nguyên Azure không nằm trong quy trình này.

## Cập nhật 24/10/2026 — tra điểm và công thức hệ số

- Bản đang chạy: `20261024-185358-weighted`, Flyway V14; không thay cấu hình riêng hoặc chép database local.
- Backup trước chuyển bản: `/var/backups/stem-compass/before-20261024-185358-weighted.dump`, đã kiểm tra bằng `pg_restore --list`.
- Trước/sau giữ 3 tài khoản, 11 kết quả, 378 nghề, 1275 chương trình, 2 bộ trắc nghiệm, 1 bookmark, 3 hồ sơ và 3 bản tin.
- Gói backend: 128 test, 65 đạt, 0 lỗi/thất bại, 63 bỏ qua; bộ PostgreSQL riêng trước đóng gói đã đạt62. Frontend build đạt; lint toàn dự án còn13 lỗi/8 cảnh báo cũ.
- API production xác nhận BAV Toán9/Văn9/Anh8 →26,25/30; AJC →35/40; đối chiếu đúng năm2025. Admin đăng nhập nội bộ, API lớp/quyền, trang và assets đạt; HTTP public200; services active/NRestarts0.
- Chrome public đã mở /xet-tuyen, nhập9/9/8, thấy15/1275 kết quả và thanh đối chiếu. Chưa kiểm tra mobile Azure; mobile390px đã kiểm tra local trước triển khai.
- Đã dọn bản23/10 và gói triển khai trên VM sau kiểm tra, giữ duy nhất bản chạy và9 backup database. Google tiếp tục tắt.
