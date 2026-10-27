import { BookOpenCheck, Building2, Database, GraduationCap, Newspaper, ChartNoAxesCombined } from 'lucide-react';
export const adminSections = [
  { id:'access',label:'Tài khoản & lớp học',description:'Duyệt Google, giáo viên, biểu mẫu và đề án',Icon:GraduationCap,group:'Nội dung & học sinh' },
  { id:'programs',label:'Chương trình đào tạo',description:'Ngành học và điểm chuẩn',Icon:GraduationCap,group:'Danh mục & dữ liệu' },
  { id:'schools',label:'Trường đại học',description:'Thông tin và danh sách trường',Icon:Building2,group:'Danh mục & dữ liệu' },
  { id:'careers',label:'Nghề nghiệp & Excel',description:'Danh mục nghề, nhập và xuất dữ liệu',Icon:Database,group:'Danh mục & dữ liệu' },
  { id:'quizzes',label:'Bộ trắc nghiệm',description:'Câu hỏi và phiên bản đánh giá',Icon:BookOpenCheck,group:'Nội dung & học sinh' },
  { id:'news',label:'Bản tin',description:'Bài viết, video và thông báo',Icon:Newspaper,group:'Nội dung & học sinh' },
  { id:'statistics',label:'Thống kê học sinh',description:'Kết quả và lịch sử làm bài',Icon:ChartNoAxesCombined,group:'Nội dung & học sinh' },
] as const;
export type AdminSection = typeof adminSections[number]['id'];
export function adminSection(value:string|null):AdminSection {
  return adminSections.find(s=>s.id===value)?.id??'programs';
}

