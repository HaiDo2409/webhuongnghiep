import { MajorCodeEvidence } from '@/features/schools/MajorCodeEvidence';
import { programName, publicProgramCode } from '@/services/presentation';
import { AdmissionSource } from '../schools/AdmissionSource';
import { AdmissionBenchmarkHistory } from './AdmissionBenchmarkHistory';
import { AdmissionScoreTrack } from './AdmissionScoreTrack';
import { useEffect, useRef, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { ArrowRight, ArrowUpRight, BookOpen, Calculator, Compass, Heart, Info, ListFilter, Sparkles } from 'lucide-react';
import { useAuth } from '@/contexts/AuthContext';
import { guidance, activeResult, errorMessage, subjectLabels, type QuizResult, type RankingMode, type RecommendationItem, type RecommendationResponse } from '@/services/guidance';
import { useBookmarks } from '@/hooks/useBookmarks';
import { AdmissionMethodPreview, admissionMethods, type AdmissionMethod } from './AdmissionMethodPreview';
import { defaultPriority, PriorityFields } from './PriorityFields';

const entryGroups: Record<string,string[]> = { A00:['toan','ly','hoa'], A01:['toan','ly','anh'], B00:['toan','hoa','sinh'], D01:['toan','van','anh'], C00:['van','su','dia'], D07:['toan','hoa','anh'], D14:['van','su','anh'] };

function ProgramCard({ item, referenceYear }: { item: RecommendationItem; referenceYear: number }) {
  const { toggle, isBookmarked } = useBookmarks();
  const p = item.program, name=programName(p.major), bookmarkId=`program-${p.id}`, saved=isBookmarked(bookmarkId);
  return <article className="program-card page-enter">
    <div className="program-card-top"><span className="school-label"><BookOpen size={14} strokeWidth={1.5}/>{p.shortName}{publicProgramCode(p)&&` · ${publicProgramCode(p)}`}</span><button className={`icon-button ${saved?'is-saved':''}`} aria-label={saved?`Bỏ lưu ${name} tại ${p.shortName}`:`Lưu ${name} tại ${p.shortName}`} aria-pressed={saved} onClick={()=>toggle({id:bookmarkId,type:'program',programId:p.id,schoolCode:p.shortName,name,subtitle:p.school,tag:p.shortName})}><Heart size={16} fill={saved?'currentColor':'none'} strokeWidth={1.5}/></button></div>
    <h3>{name}</h3><p className="program-school">{p.school}</p><MajorCodeEvidence program={p}/>
    {name.includes('*')&&<p className="program-comparison-note">Dấu * theo danh mục chương trình của trường; xem chú thích trong thông báo tuyển sinh.</p>}
    <AdmissionScoreTrack item={item} year={referenceYear}/>
    <AdmissionBenchmarkHistory program={p} estimate={item.estimate} referenceYear={referenceYear}/>
    {p.admissionDetails?.secondaryCriteria&&<p className="program-comparison-note">Tiêu chí phụ: {p.admissionDetails.secondaryCriteria}</p>}
    <AdmissionSource program={p}/>
    <div className="program-metrics"><div className="program-metric"><span>TƯƠNG ĐỒNG HOLLAND</span>{item.compatibility===null?<Link className="program-holland-link" to="/trac-nghiem">Làm Holland để xem độ tương đồng →</Link>:<strong>{Math.round(item.compatibility)}<small>/100</small></strong>}</div></div>
  </article>;
}
export function BackendAdmissionsPage() {
  const auth = useAuth();
  const [params]=useSearchParams();
  const [majorFilter,setMajorFilter]=useState(params.get('nganh')??'');
  const [referenceYear,setReferenceYear]=useState(2026);
  const [year, setYear] = useState<number | null>(null);
  const [yearError, setYearError] = useState('');
  const [yearRetry, setYearRetry] = useState(0);
  const [method, setMethod] = useState<AdmissionMethod>('THPT');
  const [entryGroup, setEntryGroup] = useState('');
  const [priority, setPriority] = useState(defaultPriority);
  const [scores, setScores] = useState<Record<string, number>>({});
  const [mode, setMode] = useState<RankingMode>('BENCHMARK');
  const [quizId, setQuizId] = useState<string | null>(activeResult);
  const [history, setHistory] = useState<QuizResult[]>([]);
  const [response, setResponse] = useState<RecommendationResponse | null>(null);
  const [submitted, setSubmitted] = useState<Parameters<typeof guidance.recommend> | null>(null);
  const [loadingMore, setLoadingMore] = useState(false);
  const requestNumber = useRef(0);
  const nextOffset = useRef(0);
  const scrollToResults = useRef(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [profileStatus, setProfileStatus] = useState('');
  const [profileLoading, setProfileLoading] = useState(false);
  const editedScores = useRef(false);
  const resultAnchor = useRef<HTMLElement>(null);
  const usingQuiz = mode !== 'BENCHMARK' && quizId !== null;
  const selectedProgram=params.get('chuongtrinh');
  const visibleItems=response?.items??[];
  function resetSearch() {
    requestNumber.current++;
    setSubmitted(null); setResponse(null); setLoadingMore(false); setBusy(false);
  }
  useEffect(() => {
    let live = true;
    guidance.programYears().then(years => {
      if (!live) return;
      setYear(years.length ? Math.max(...years) : null);
      setYearError(years.length ? '' : 'Chưa có chương trình tuyển sinh công khai để tra cứu.');
    }).catch(() => { if (live) setYearError('Chưa tải được năm tuyển sinh. Vui lòng thử lại.'); });
    return () => { live = false; };
  }, [yearRetry]);
  useEffect(() => {
    if (!submitted) return;
    const generation=++requestNumber.current;
    const controller=new AbortController();
    // Wait briefly while typing a major; all filtering happens before server pagination.
    const timer=window.setTimeout(() => {
      setBusy(true); setError(''); setLoadingMore(false);
      guidance.recommend(submitted[0],submitted[1],submitted[2],submitted[3],submitted[4],
        {offset:0,limit:15,major:majorFilter,verifiedOnly:false,programId:selectedProgram,referenceYear},controller.signal)
        .then(data=>{if(generation===requestNumber.current){nextOffset.current=data.offset+data.items.length;setResponse(data);}})
        .catch(e=>{if(generation===requestNumber.current&&!controller.signal.aborted)setError(errorMessage(e));})
        .finally(()=>{if(generation===requestNumber.current)setBusy(false);});
    },majorFilter?250:0);
    return ()=>{window.clearTimeout(timer);controller.abort();};
  },[submitted,majorFilter,selectedProgram,referenceYear]);
  async function loadMore() {
    if(!submitted||!response||busy||loadingMore)return;
    const generation=requestNumber.current;
    setLoadingMore(true);setError('');
    try {
      const next=await guidance.recommend(submitted[0],submitted[1],submitted[2],submitted[3],submitted[4],
        {offset:nextOffset.current,limit:15,major:majorFilter,verifiedOnly:false,programId:selectedProgram,referenceYear});
      if(generation!==requestNumber.current)return;
      nextOffset.current=next.offset+next.items.length;
      setResponse(old=>old?{...next,id:old.id,offset:old.offset,items:[...old.items,...next.items.filter(item=>!old.items.some(existing=>existing.program.id===item.program.id))]}:old);
    } catch(e){if(generation===requestNumber.current)setError(errorMessage(e));}
    finally{if(generation===requestNumber.current)setLoadingMore(false);}
  }
  useEffect(() => {
    let live = true;
    async function loadProfile() {
    if (auth?.isAuthenticated) {
      setProfileLoading(true);
      setProfileStatus('Đang lấy điểm học tập đã lưu…');
      guidance.profile().then(({ data }) => {
        if (!live) return;
        const hasScores = data.scores && Object.keys(data.scores).length > 0;
        if (hasScores && !editedScores.current) setScores({ ...data.scores });
        setProfileStatus(hasScores ? 'Đã lấy điểm từ hồ sơ. Bạn có thể điều chỉnh cho lần tra cứu này.' : 'Bạn có thể lưu điểm tại hồ sơ để lần sau tự điền.');
      }).catch(() => { if (live) setProfileStatus('Chưa tải được điểm trong hồ sơ. Bạn vẫn có thể nhập điểm bên dưới.'); })
        .finally(() => { if (live) setProfileLoading(false); });
    }
    } void loadProfile();
    return () => { live = false; };
  }, [auth?.isAuthenticated]);
  useEffect(() => {
    let live = true;
    if (auth?.isAuthenticated) guidance.history().then(data => { if (live) setHistory(data.filter(r => r.type === 'HOLLAND')); }).catch(() => {});
    return () => { live = false; };
  }, [auth?.isAuthenticated]);
  useEffect(() => {
    if (response && scrollToResults.current) { scrollToResults.current=false; resultAnchor.current?.scrollIntoView({ behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth', block: 'start' }); }
  }, [response]);
  async function search(e: React.FormEvent) {
    if (year === null) { e.preventDefault(); return; }
    e.preventDefault(); setBusy(true); setError(''); setResponse(null);scrollToResults.current=true;
    const selectedScores = entryGroup ? Object.fromEntries(Object.entries(scores).filter(([key]) => entryGroups[entryGroup].includes(key))) : scores;
    setSubmitted([year,mode,selectedScores,usingQuiz?quizId:null,year===2026?priority:undefined]);
  }

  return <main className="page-width admissions-page page-enter">
    <header className="page-intro"><div className="intro-topline"><p className="eyebrow"><span className="status-dot" />TỪ ĐIỂM SỐ ĐẾN HƯỚNG ĐI</p><Link className="subtle-link" to="/yeu-thich"><Heart size={13} />Những ngành đã lưu<ArrowUpRight size={12} /></Link></div><h1>Hiểu điểm của mình.<br /><em>Nhìn rõ lựa chọn.</em></h1><p className="intro-description">Chọn phương thức, kết nối điểm số với sở thích.<br className="desktop-break" /> Từng bước tìm ngành và trường bạn muốn tìm hiểu.</p></header>
    <p className="notice notice-info">Kết quả dựa trên PTXT 2026, có thể thay đổi vào năm 2027.</p><div className="admission-methods" role="group" aria-label="Phương thức tuyển sinh">{admissionMethods.map(item => <button disabled={busy} key={item.id} aria-pressed={method === item.id} className={method === item.id ? 'selected' : ''} onClick={() => { setMethod(item.id); resetSearch(); setError(''); }}><span className="method-number">{item.number}</span><span><strong>{item.title}</strong><small>{item.subtitle}</small></span><span className={`method-status ${item.ready ? 'ready' : ''}`}>{item.ready ? 'Đang hoạt động' : 'Giao diện xem trước'}</span></button>)}</div>
    {method !== 'THPT' ? <AdmissionMethodPreview key={method} method={method} /> : <>
    {profileStatus && <p className="text-sm text-muted-foreground mb-5" role="status">{profileStatus}</p>}
    <div className="admissions-layout">
      <form onSubmit={search} className="soft-panel score-form">
        <div className="panel-heading"><span className="panel-icon"><Calculator size={18} strokeWidth={1.5} /></span><div><h2>Bắt đầu từ điểm của bạn</h2><p>Thang điểm 10 · Môn chưa có điểm có thể để trống</p></div><span className="form-step">01 / 02</span></div>
        <label className="form-field entry-group-select">Nhập điểm theo tổ hợp<select disabled={busy} value={entryGroup} onChange={e => { setEntryGroup(e.target.value); resetSearch(); }}><option value="">Tất cả môn — tự chọn tổ hợp tốt nhất</option>{Object.entries(entryGroups).map(([key,subjects]) => <option key={key} value={key}>{key} · {subjects.map(subject => subjectLabels[subject]).join(' – ')}</option>)}</select></label>
        <div className="score-grid">{Object.entries(subjectLabels).filter(([key]) => !entryGroup || entryGroups[entryGroup].includes(key)).map(([key, label]) => <label className="form-field" key={key}>{label}<input disabled={busy} type="number" inputMode="decimal" min={0} max={10} step="0.01" placeholder="Chưa nhập" value={scores[key] ?? ''} onChange={e => {
          const value = e.target.value; editedScores.current = true; resetSearch(); setScores(old => { const next = { ...old }; if (value === '') delete next[key]; else next[key] = Number(value); return next; });
        }} /></label>)}</div>
        {year === 2026 ? <PriorityFields value={priority} disabled={busy} onChange={p => { setPriority(p); resetSearch(); }} /> : <p className="text-sm text-muted-foreground">Năm này chỉ tính tổng ba môn; quy tắc ưu tiên hiện được đối chiếu cho năm 2026.</p>}
        <div className="score-bottom"><p role="status">{year !== null ? `Đang tra chương trình tuyển sinh ${year}` : yearError || 'Đang tải năm tuyển sinh…'}{yearError && <button type="button" className="underline ml-2" onClick={() => { setYearError(''); setYearRetry(n => n + 1); }}>Thử lại</button>}</p><button className="action-primary" disabled={busy || profileLoading || year === null}>{busy ? 'Đang tìm hướng đi…' : 'Khám phá gợi ý'}<ArrowRight size={17} /></button></div>
      </form>
      <aside className="admissions-sidebar"><section className="personalize-panel" aria-labelledby="personalize-title"><div className="personalize-top"><span className="panel-icon"><ListFilter size={20}/></span></div><h2 id="personalize-title">Sắp xếp lựa chọn.</h2><p>Ưu tiên theo điểm của bạn so với điểm chuẩn của năm bạn chọn, sở thích Holland hoặc kết hợp cả hai.</p>
        <label className="form-field">Sắp xếp theo<select disabled={busy} value={mode} onChange={e => { const next=e.target.value as RankingMode; setMode(next); setSubmitted(old=>old?[old[0],next,old[2],next==='BENCHMARK'?null:quizId,old[4]]:null); }}><option value="BENCHMARK">Chênh lệch với điểm chuẩn đã chọn</option><option value="INTEREST" disabled={!quizId}>Độ tương đồng Holland</option><option value="BALANCED" disabled={!quizId}>Kết hợp điểm & Holland</option></select></label>
        <label className="form-field">Kết quả Holland<select disabled={busy} value={quizId ?? ''} onChange={e => { const id=e.target.value||null; setQuizId(id); const next=id?mode:'BENCHMARK'; setMode(next); setSubmitted(old=>old?[old[0],next,old[2],next==='BENCHMARK'?null:id,old[4]]:null); }}><option value="">Chưa chọn kết quả</option>{quizId && !history.some(h => h.id === quizId) && <option value={quizId}>Kết quả vừa khám phá</option>}{history.map(h => <option key={h.id} value={h.id}>{h.topCodes.join('')} · {new Date(h.createdAt).toLocaleDateString('vi-VN')}</option>)}</select></label>
        {!quizId&&<p>Chọn hoặc <Link className="underline" to="/trac-nghiem">làm bài Holland</Link> để sắp xếp theo sở thích và kết hợp.</p>}
        <p>{mode==='BALANCED'?'Kết hợp thứ hạng của chênh lệch điểm và Holland với trọng số bằng nhau. Chương trình thiếu một trong hai dữ liệu được xếp sau.':mode==='INTEREST'?'Độ tương đồng Holland cao hơn được xếp trước; đây là sở thích, không đo năng lực.':'Chênh lệch điểm cao hơn được xếp trước. Chương trình chưa đủ dữ liệu so sánh được xếp sau.'}</p>
      </section><section className="search-help"><h3><Sparkles size={15} strokeWidth={1.5} />Chưa rõ mình thích gì?</h3><p>Không sao cả. Vài phút khám phá bản thân có thể giúp bạn nhìn thấy những điều thú vị.</p><Link to="/trac-nghiem">Mình thử khám phá nhé<ArrowUpRight size={13} /></Link></section></aside>
    </div>
    <div className="prediction-roadmap"><Info size={19} /><div><strong>Trước khi đăng ký nguyện vọng</strong><p>Kết quả chỉ mang tính tham khảo, không bảo đảm trúng tuyển. Hãy kiểm tra điều kiện tuyển sinh trên website của trường.</p></div></div>
    {error && <div role="alert" className="notice notice-error mt-6"><Info size={15} /><div>{error} {quizId && <button className="underline" onClick={() => { setMode('BENCHMARK'); setQuizId(null); resetSearch(); setError(''); }}>Thử chỉ dùng điểm môn học</button>}</div></div>}
    {response ? <section className="search-results" ref={resultAnchor} aria-labelledby="results-title"><div className="section-heading"><div><p className="eyebrow"><ListFilter size={12} />THÊM VÀI KHẢ NĂNG DÀNH CHO BẠN</p><h2 id="results-title">Những hướng đi để tìm hiểu.</h2></div><span className="result-count">Đang hiển thị {visibleItems.length}/{response.total} chương trình</span></div><div className="admission-data-filters"><label className="form-field">Năm điểm chuẩn đối chiếu<select disabled={busy||loadingMore} value={referenceYear} onChange={e=>setReferenceYear(Number(e.target.value))}>{[2026,2025,2024].map(y=><option key={y} value={y}>{y}</option>)}</select></label><label className="form-field">Lọc ngành<input value={majorFilter} onChange={e=>setMajorFilter(e.target.value)} placeholder="Tên ngành cần tìm" /></label></div>{busy ? <p role="status" className="mt-5">Đang cập nhật kết quả…</p> : !visibleItems.length ? <div className="empty-panel mt-5"><Compass size={28} className="mx-auto" /><p>Chưa tìm thấy chương trình phù hợp. Thử bỏ bớt bộ lọc hoặc tìm ngành khác.</p></div> : <><div id="admission-program-results" className="program-grid">{visibleItems.map(item => <ProgramCard key={item.program.id} item={item} referenceYear={referenceYear} />)}</div>{response.hasMore&&<div className="flex justify-center mt-6"><button type="button" className="action-secondary" aria-controls="admission-program-results" disabled={busy||loadingMore} onClick={loadMore}>{loadingMore?'Đang tải thêm…':`Xem thêm ${Math.min(15,response.total-visibleItems.length)} kết quả · còn ${response.total-visibleItems.length}`}</button></div>}</>}</section> : <p className="idle-results" role="status">{busy ? <span className="spinner" /> : <Compass size={18} strokeWidth={1.4} />}{busy ? 'Đang kết nối điểm số với những lựa chọn của bạn…' : 'Mọi hành trình đều bắt đầu từ một bước nhỏ. Điền điểm khi bạn sẵn sàng nhé.'}</p>}
    </>}
  </main>;
}
