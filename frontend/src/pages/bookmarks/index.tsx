import { DataNotice } from '@/components/DataNotice';
import { Link } from 'react-router-dom';
import { Heart,Trash2,GraduationCap,Briefcase,BookOpen,ArrowUpRight } from 'lucide-react';
import { useBookmarks,type BookmarkItem } from '@/hooks/useBookmarks';
function destination(item:BookmarkItem) {
  if(item.type==='program') {
    const id=item.programId??(item.id.startsWith('program-')?item.id.slice(8):'');
    return `/xet-tuyen?nganh=${encodeURIComponent(item.name)}${id?`&chuongtrinh=${encodeURIComponent(id)}`:''}`;
  }
  if(item.type==='school') {
    const code=item.schoolCode??(item.id.startsWith('school-')?item.id.slice(7):'');
    return code?`/truong?truong=${encodeURIComponent(code)}`:'/truong';
  }
  return '/nganh-nghe';
}
export function BookmarksPage() {
  const {bookmarks,remove,clearAll}=useBookmarks();
  const groups=[{type:'career',title:'Nghề nghiệp',Icon:Briefcase},{type:'school',title:'Trường đại học',Icon:GraduationCap},{type:'program',title:'Chương trình đào tạo',Icon:BookOpen}] as const;
  return <main className="page-width bookmarks-page page-enter"><header className="compass-page-intro"><p className="eyebrow"><Heart size={15}/>YÊU THÍCH CỦA BẠN</p><h1>Giữ lại lựa chọn.<br/><span>Khám phá khi sẵn sàng.</span></h1><p>Lưu nghề, trường và chương trình đào tạo để dễ tìm lại và đối chiếu.</p></header>
    <DataNotice/>
    {!bookmarks.length?<div className="empty-panel"><Heart size={30}/><h2>Chưa có mục yêu thích nào</h2><p>Bấm biểu tượng trái tim trên thẻ trường, chương trình hoặc nút lưu trên thẻ nghề.</p><div className="flex gap-3 flex-wrap justify-center"><Link className="action-secondary" to="/truong">Khám phá trường & ngành</Link><Link className="action-secondary" to="/nganh-nghe">Khám phá nghề</Link></div></div>:<>
      <div className="flex gap-3 justify-between items-center"><span>{bookmarks.length} lựa chọn đã lưu</span><button className="subtle-link" onClick={()=>{if(window.confirm('Xóa toàn bộ danh sách yêu thích?'))clearAll();}}>Xóa tất cả</button></div>
      {groups.map(({type,title,Icon})=>{const items=bookmarks.filter(b=>b.type===type).sort((a,b)=>b.savedAt-a.savedAt);return !items.length?null:<section className="space-y-4" key={type}><h2 className="text-xl font-semibold flex gap-2 items-center"><Icon size={21}/>{title} ({items.length})</h2><div className="saved-items-grid">{items.map(item=><article key={item.id} className="saved-item"><div>{item.tag&&<span className="school-code">{item.tag}</span>}<h3><Link to={destination(item)}>{item.name}</Link></h3>{item.subtitle&&<p>{item.subtitle}</p>}<small>Lưu ngày {new Date(item.savedAt).toLocaleDateString('vi-VN')}</small><Link className="text-link" to={destination(item)}>Mở lại lựa chọn<ArrowUpRight size={14}/></Link></div><button type="button" className="icon-button" aria-label={`Bỏ lưu ${item.name}`} onClick={()=>remove(item.id)}><Trash2 size={17}/></button></article>)}</div></section>;})}
    </>}
  </main>;
}
