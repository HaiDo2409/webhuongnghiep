import { Heart } from 'lucide-react';
import { useBookmarks,type BookmarkItem } from '@/hooks/useBookmarks';
export function SaveBookmarkButton({item}:{item:Omit<BookmarkItem,'savedAt'>}) {
  const {toggle,isBookmarked}=useBookmarks();const saved=isBookmarked(item.id);
  return <button type="button" className={`icon-button ${saved?'is-saved':''}`} aria-label={`${saved?'Bỏ lưu':'Lưu'} ${item.name}${item.subtitle?` · ${item.subtitle}`:''}`} aria-pressed={saved} onClick={()=>toggle(item)}><Heart size={18} fill={saved?'currentColor':'none'} strokeWidth={1.5}/></button>;
}
