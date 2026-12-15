import { Link } from 'react-router-dom';
export function DataNotice() {
  return <div className="data-notice"><p>Thông tin lưu: hồ sơ, kết quả khám phá và mục yêu thích theo cách bạn sử dụng web.</p><p>Quyền xem: bạn xem dữ liệu của mình; admin và giáo viên được phân công lớp được xem thống kê và kết quả trắc nghiệm của học sinh trong phạm vi được giao.</p><p>Quản lý: sửa hồ sơ, xóa bài trắc nghiệm hoặc bỏ lưu mục yêu thích. <Link to="/du-lieu-ca-nhan">Xem chi tiết và giới hạn xóa dữ liệu</Link>.</p></div>;
}
