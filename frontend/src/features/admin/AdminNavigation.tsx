import { Check } from 'lucide-react';
import { adminSections, type AdminSection } from './admin-sections';
import './admin-navigation.css';

export function AdminNavigation({value,onChange}:{value:AdminSection;onChange:(value:AdminSection)=>void}) {
  const selected=adminSections.find(s=>s.id===value)!;
  return <nav className="admin-navigation" aria-label="Chuyên mục quản trị">
    <div className="admin-navigation-desktop">{['Danh mục & dữ liệu','Nội dung & học sinh'].map(group=><div className="admin-navigation-group" key={group}>
      <p>{group}</p><div className="admin-navigation-items">{adminSections.filter(s=>s.group===group).map(({id,label,Icon})=><button type="button" key={id} className={`admin-navigation-item${value===id?' is-selected':''}`} aria-current={value===id?'page':undefined} onClick={()=>onChange(id)}>
        <Icon size={20} strokeWidth={1.7} aria-hidden="true"/><span>{label}</span>{value===id&&<Check size={13} className="admin-navigation-check" aria-hidden="true"/>}
      </button>)}</div>
    </div>)}</div>
    <div className="admin-navigation-mobile"><label htmlFor="admin-section">Chuyên mục quản trị</label><div className="admin-navigation-select"><selected.Icon size={20} aria-hidden="true"/><select id="admin-section" value={value} onChange={e=>onChange(e.target.value as AdminSection)}>{['Danh mục & dữ liệu','Nội dung & học sinh'].map(group=><optgroup label={group} key={group}>{adminSections.filter(s=>s.group===group).map(s=><option key={s.id} value={s.id}>{s.label}</option>)}</optgroup>)}</select></div><p>{selected.description}</p></div>
  </nav>;
}
