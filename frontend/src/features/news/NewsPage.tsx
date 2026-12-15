import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { BookOpen, Search, CalendarDays } from 'lucide-react';
import { newsApi, NEWS_CATEGORIES, type NewsOptions, type NewsPage as Page } from '@/services/news';
import { errorMessage } from '@/services/guidance';
import { useAuth } from '@/contexts/AuthContext';
import { NewsCard, Deadline } from './NewsContent';
import './news.css';
export function NewsPage() {
  const [params,setParams]=useSearchParams(),auth=useAuth();
  const [q,setQ]=useState(params.get('q')??''),[data,setData]=useState<Page|null>(null),[options,setOptions]=useState<NewsOptions>({schools:[],tags:[],years:[]});
  const [highlights,setHighlights]=useState<Awaited<ReturnType<typeof newsApi.highlights>>|null>(null),[busy,setBusy]=useState(true),[error,setError]=useState(''),[extraError,setExtraError]=useState('');
  const category=params.get('category')??'',kind=params.get('kind')??'',school=params.get('school')??'',year=params.get('year')??'',tag=params.get('tag')??'';
  const rawPage=Number(params.get('page')??0),page=Number.isInteger(rawPage)&&rawPage>=0?rawPage:0;
  function filter(key:string,value:string){setParams(old=>{const next=new URLSearchParams(old);value?next.set(key,value):next.delete(key);next.delete('page');return next;});}
  useEffect(()=>{const timer=setTimeout(()=>{if((params.get('q')??'')!==q)filter('q',q);},250);return()=>clearTimeout(timer);},[q]);
  useEffect(()=>{setQ(params.get('q')??'');},[params.get('q')]);
  useEffect(()=>{let live=true;Promise.all([newsApi.options(),newsApi.highlights()]).then(([o,h])=>{if(live){setOptions(o);setHighlights(h);}}).catch(()=>{if(live)setExtraError('Chưa tải được mục nổi bật và bộ lọc mở rộng. Danh sách bài vẫn có thể sử dụng.');});return()=>{live=false;};},[]);
  useEffect(()=>{let live=true;setBusy(true);setError('');newsApi.list({q:params.get('q')??'',category,kind,schoolId:school||undefined,year:year||undefined,tagId:tag||undefined,page,size:9}).then(value=>{if(live)setData(old=>page&&old?{...value,items:[...old.items.filter(p=>!value.items.some(v=>v.id===p.id)),...value.items]}:value);}).catch(e=>{if(live)setError(errorMessage(e));}).finally(()=>{if(live)setBusy(false);});return()=>{live=false;};},[params.toString()]);
  const filtered=!!(q||category||kind||school||year||tag),featured=!filtered?highlights?.featured[0]:null;
  return <main className="page-width news-page page-enter">
    <header className="compass-page-intro"><p className="eyebrow"><BookOpen size={15}/>BẢN TIN HƯỚNG NGHIỆP</p><h1>Thêm thông tin.<br/><span>Rõ hơn hướng đi.</span></h1><p>Tuyển sinh, học bổng và những trải nghiệm giúp bạn chuẩn bị cho bước tiếp theo.</p></header>
    {extraError&&<p role="status" className="notice notice-info">{extraError}</p>}
    {!filtered&&featured&&<section aria-label="Bài nổi bật"><NewsCard post={featured} featured/></section>}
    {!filtered&&!!highlights?.deadlines.length&&<section className="news-milestones"><h2><CalendarDays size={19}/>Mốc cần nhớ</h2><div>{highlights.deadlines.map(p=><Link key={p.id} to={`/ban-tin/${p.id}`}><strong>{p.title}</strong><Deadline value={p.deadline}/></Link>)}</div></section>}
    <section className="news-filter-panel" aria-label="Tìm và lọc bản tin"><label className="news-search"><Search size={19}/><input aria-label="Tìm bản tin" maxLength={200} value={q} onChange={e=>setQ(e.target.value)} placeholder="Tìm tuyển sinh, học bổng, nghề bạn quan tâm…"/></label>
      <div className="news-category-tabs"><button aria-pressed={!category} onClick={()=>filter('category','')}>Tất cả</button>{Object.entries(NEWS_CATEGORIES).map(([key,label])=><button key={key} aria-pressed={category===key} onClick={()=>filter('category',key)}>{label}</button>)}</div>
      <div className="news-filter-grid"><label className="form-field">Trường<select value={school} onChange={e=>filter('school',e.target.value)}><option value="">Tất cả trường</option>{options.schools.map(s=><option key={s.id} value={s.id}>{s.code} · {s.name}</option>)}</select></label><label className="form-field">Năm tuyển sinh<select value={year} onChange={e=>filter('year',e.target.value)}><option value="">Tất cả năm</option>{options.years.map(y=><option key={y.year}>{y.year}</option>)}</select></label><label className="form-field">Định dạng<select value={kind} onChange={e=>filter('kind',e.target.value)}><option value="">Bài viết và video</option><option value="ARTICLE">Bài viết</option><option value="VIDEO">Video</option><option value="DOCUMENT">Tài liệu PDF</option></select></label><label className="form-field">Chủ đề<select value={tag} onChange={e=>filter('tag',e.target.value)}><option value="">Tất cả chủ đề</option>{options.tags.map(t=><option key={t.id} value={t.id}>{t.name}</option>)}</select></label></div>
      {filtered&&<button className="text-link" onClick={()=>{setQ('');setParams({});}}>Xóa bộ lọc</button>}
    </section>
    <section aria-label="Danh sách bản tin" aria-busy={busy}><div className="news-section-heading"><h2>{kind==='VIDEO'?'Video & chia sẻ':kind==='DOCUMENT'?'Tài liệu PDF':'Bài viết & thông tin'}</h2><span role="status">{busy?'Đang tải…':`${data?.total??0} bài`}</span></div>
      {error&&<p role="alert" className="notice notice-error">{error}</p>}
      <div className="news-grid">{!error&&data?.items.filter(p=>p.id!==featured?.id).map(p=><NewsCard key={p.id} post={p}/>)}</div>
      {!busy&&!error&&!data?.total&&<div className="empty-panel"><h3>Chưa có bản tin phù hợp</h3><p>Thử thay đổi bộ lọc hoặc quay lại khi có thông tin mới.</p>{auth?.isAuthenticated&&(auth.user.permissions&1n)===1n&&<Link className="action-secondary" to="/admin?tab=news">Thêm bản tin trong quản trị</Link>}</div>}
      {data&&((page+1)*9<data.total)&&<div className="news-more"><button disabled={busy} className="action-secondary" onClick={()=>setParams(old=>{const n=new URLSearchParams(old);n.set('page',String(page+1));return n;})}>{busy?'Đang tải…':'Xem thêm bản tin'}</button></div>}
    </section>
    {!filtered&&!!highlights?.videos.length&&<section><div className="news-section-heading"><h2>Video & trải nghiệm</h2><button className="text-link" onClick={()=>filter('kind','VIDEO')}>Xem tất cả →</button></div><div className="news-grid">{highlights.videos.map(p=><NewsCard key={p.id} post={p}/>)}</div></section>}
  </main>;
}
