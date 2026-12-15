import { useEffect,useState } from 'react';
import { RadarChart, Radar, PolarGrid, PolarAngleAxis, PolarRadiusAxis, ResponsiveContainer, Tooltip } from 'recharts';
import { BarChart3,Users,CheckCircle2,ClipboardList,Search,RefreshCw } from 'lucide-react';
import { Dialog,DialogContent,DialogDescription,DialogTitle } from '@/components/ui/dialog';
import { HOLLAND_LABELS } from '@/pages/trac-nghiem/data/questions';
import { MI_LABELS } from '@/pages/trac-nghiem/data/mi-questions';
import { educationLabel } from '@/services/education';
import { errorMessage } from '@/services/guidance';
import { studentStatistics,type StatisticsFilter,type StudentOverview,type StudentStatisticsRow,type StatisticsPage,type StatisticsDimension,type StudentDetail } from '@/services/student-statistics';
import './student-statistics.css';
const empty=():StatisticsFilter=>({q:'',educationLevel:'',grade:'',type:'ALL',mode:'LATEST',from:'',to:''});
const labels:Record<string,string>=Object.fromEntries([...Object.entries(HOLLAND_LABELS),...Object.entries(MI_LABELS)].map(([key,value])=>[key,value.name]));
function date(value:string|null){return value?new Date(value).toLocaleString('vi-VN',{timeZone:'Asia/Ho_Chi_Minh',dateStyle:'short',timeStyle:'short'}):'Chưa có bài';}
const axisLabels:Record<string,string> = { R:'R', I:'I', A:'A', S:'S', E:'E', C:'C', linguistic:'Ngôn ngữ', logical:'Logic', spatial:'Không gian', musical:'Âm nhạc', bodily:'Vận động', interpersonal:'Giao tiếp', intrapersonal:'Nội tâm', naturalist:'Tự nhiên' };
function DimensionChart({title,rows,samples,distribution=false}:{title:string;rows:StatisticsDimension[];samples:number;distribution?:boolean}){
  const data=rows.map(d=>({...d,axis:axisLabels[d.code]??d.code,value:distribution?d.topPercent:d.observations?d.average:0}));
  const unit=distribution?'%':'/100';
  return <section className="statistics-chart"><h3>{title}</h3><p>{samples} {distribution?'bài trong mẫu Holland':'bài trong mẫu'} · {distribution?'Tỷ lệ có điểm cao nhất (%)':'Điểm chuẩn hóa trung bình /100'}</p>
    {!samples?<div className="statistics-empty">Chưa có bài phù hợp để vẽ biểu đồ.</div>:<div className="statistics-radar-layout">
      <div className="statistics-radar" role="img" aria-label={`${title}. Biểu đồ mạng nhện, thang 0–100. Số liệu chi tiết bên dưới.`}>
        <ResponsiveContainer width="100%" height="100%" minWidth={0}>
          <RadarChart data={data} outerRadius="62%" margin={{top:25,right:30,bottom:25,left:30}} accessibilityLayer={false}>
            <PolarGrid stroke="#dce7ef"/>
            <PolarAngleAxis dataKey="axis" tick={{fill:'#4b6480',fontSize:11}}/>
            <PolarRadiusAxis domain={[0,100]} ticks={[0,25,50,75,100]} angle={90} axisLine={false} tick={{fill:'#8193a7',fontSize:9}}/>
            <Radar name={distribution?'Tỷ lệ nổi bật':'Điểm trung bình'} dataKey="value" stroke={distribution?'#315596':'#208c80'} fill={distribution?'#315596':'#25ad9b'} fillOpacity={0.18} strokeWidth={2} dot={{r:3}} isAnimationActive={false}/>
            <Tooltip content={({active,payload})=>{const d=payload?.[0]?.payload as typeof data[number]|undefined;return active&&d?<div className="statistics-radar-tooltip"><strong>{labels[d.code]??d.code}</strong><span>{distribution?`${d.topCount} bài · ${d.topPercent}%`:d.observations?`${d.average.toFixed(1)}/100 · ${d.observations} bài`:'Chưa có dữ liệu'}</span></div>:null;}}/>
          </RadarChart>
        </ResponsiveContainer>
      </div>
      <dl className="statistics-radar-values" aria-label={`Số liệu ${title}`}>{data.map(d=><div key={d.code}><dt>{labels[d.code]??d.code}{distribution&&` (${d.code})`}</dt><dd><strong>{!distribution&&!d.observations?'Chưa có dữ liệu':`${d.value.toFixed(1)}${unit}`}</strong><small>{distribution?`${d.topCount} bài nổi bật`:`${d.observations} bài có điểm`}</small></dd></div>)}</dl>
    </div>}
    {distribution&&samples>0&&<small>Một bài có nhiều nhóm đồng điểm cao nhất được tính vào từng nhóm. Tổng tỷ lệ có thể vượt 100%.</small>}
  </section>;
}
function StudentHistory({id,filter}:{id:string;filter:StatisticsFilter}){
  const [data,setData]=useState<StudentDetail|null>(null),[error,setError]=useState(''),[busy,setBusy]=useState(true),[page,setPage]=useState(0),[all,setAll]=useState(false);
  useEffect(()=>{let live=true;setData(null);setBusy(true);setError('');studentStatistics.detail(id,all?{...filter,type:'ALL',from:'',to:''}:filter,page).then(v=>{if(live)setData(v);}).catch(e=>{if(live)setError(errorMessage(e));}).finally(()=>{if(live)setBusy(false);});return()=>{live=false;};},[id,filter.type,filter.from,filter.to,page,all]);
  return <><DialogTitle>{data?.student.displayName??'Kết quả học sinh'}</DialogTitle><DialogDescription>Chỉ quản trị viên được xem. {all?'Đang xem toàn bộ lịch sử còn lưu.':'Đang áp dụng loại bài và thời gian của bộ lọc.'}</DialogDescription>
    {error&&<p role="alert" className="notice notice-error">{error}</p>}
    {data&&<><div className="statistics-student-meta"><span>Tài khoản: {data.student.username||'Chưa có tên đăng nhập'}</span><span>{educationLabel(data.student.educationLevel)} · {data.student.grade||'Chưa khai báo lớp'}</span><span>{data.student.active?'Đang hoạt động':'Đã khóa'} · {data.history.total} lượt làm trong phạm vi đang xem</span></div>
      <label className="flex gap-2 items-center text-sm"><input type="checkbox" checked={all} onChange={e=>{setAll(e.target.checked);setPage(0);}}/>Xem toàn bộ lịch sử, bỏ lọc loại bài và ngày</label>
      <div className="statistics-history" aria-busy={busy}>{data.history.items.map(attempt=><details key={attempt.id} className="statistics-attempt"><summary><strong>{attempt.title} · Phiên bản {attempt.version}</strong><span>{date(attempt.createdAt)} · {attempt.type==='HOLLAND'?'Holland':'Đa trí tuệ'}</span><span>Nhóm nổi bật: {attempt.topCodes.map(c=>labels[c]??c).join(' · ')}</span></summary><div className="statistics-score-list">{Object.entries(attempt.normalizedScores).map(([code,score])=><div key={code}><span>{labels[code]??code}</span><strong>{score.toFixed(1)}/100</strong><small>Điểm gốc: {attempt.scores[code]??'—'}</small></div>)}</div><p className="text-xs text-muted-foreground">Hiển thị điểm đã lưu của lần làm này; không chấm lại theo bộ câu hỏi hiện tại.</p></details>)}{!busy&&!data.history.items.length&&<p className="statistics-empty">Học sinh chưa có bài trong phạm vi đã chọn.</p>}</div>
      <div className="statistics-pagination"><button className="action-secondary" disabled={busy||page===0} onClick={()=>setPage(p=>p-1)}>Trang trước</button><span>Trang {page+1}/{Math.max(1,Math.ceil(data.history.total/20))}</span><button className="action-secondary" disabled={busy||(page+1)*20>=data.history.total} onClick={()=>setPage(p=>p+1)}>Trang sau</button></div>
    </>}{busy&&<p role="status">Đang tải lịch sử…</p>}</>;
}
export function StudentStatistics(){
  const [filter,setFilter]=useState<StatisticsFilter>(empty),[inputQ,setInputQ]=useState(''),[options,setOptions]=useState<{educationLevels:string[];grades:string[]}>({educationLevels:[],grades:[]});
  const [overview,setOverview]=useState<StudentOverview|null>(null),[rows,setRows]=useState<StatisticsPage<StudentStatisticsRow>|null>(null),[page,setPage]=useState(0),[selected,setSelected]=useState<string|null>(null);
  const [busy,setBusy]=useState(true),[error,setError]=useState(''),[optionsError,setOptionsError]=useState(''),[refresh,setRefresh]=useState(0);
  function change<K extends keyof StatisticsFilter>(key:K,value:StatisticsFilter[K]){setFilter(f=>({...f,[key]:value}));setPage(0);setSelected(null);}
  useEffect(()=>{const timer=setTimeout(()=>{if(filter.q!==inputQ)change('q',inputQ);},250);return()=>clearTimeout(timer);},[inputQ,filter.q]);
  useEffect(()=>{let live=true;studentStatistics.options().then(v=>{if(live){setOptions(v);setOptionsError('');}}).catch(()=>{if(live)setOptionsError('Chưa tải được danh mục cấp học/lớp. Bạn vẫn có thể tìm học sinh theo tên.');});return()=>{live=false;};},[refresh]);
  useEffect(()=>{let live=true;setError('');if(filter.from&&filter.to&&filter.from>filter.to){setBusy(false);setError('Ngày bắt đầu không được sau ngày kết thúc.');return;}
    setBusy(true);Promise.all([studentStatistics.overview(filter),studentStatistics.students(filter,page)]).then(([o,r])=>{if(live){setOverview(o);setRows(r);}}).catch(e=>{if(live)setError(errorMessage(e));}).finally(()=>{if(live)setBusy(false);});return()=>{live=false;};},[filter,page,refresh]);
  const cards=overview?[{label:'Tài khoản học sinh',value:overview.students,Icon:Users},{label:'Đã làm bài trong bộ lọc',value:overview.completedStudents,Icon:CheckCircle2},{label:'Chưa có bài trong bộ lọc',value:overview.notCompletedStudents,Icon:Users},{label:'Tổng lượt làm phù hợp',value:overview.attempts,Icon:ClipboardList}]:[];
  return <section className="student-statistics space-y-6"><header className="statistics-heading"><div><p className="eyebrow"><BarChart3 size={15}/>THEO DÕI HÀNH TRÌNH HỌC SINH</p><h2>Thống kê học sinh</h2><p>Tổng hợp kết quả đã lưu, tìm học sinh và xem lịch sử từng lần làm.</p></div><button className="action-secondary" disabled={busy} onClick={()=>setRefresh(v=>v+1)}><RefreshCw size={16}/>Làm mới</button></header>
    <section className="statistics-filters" aria-label="Bộ lọc thống kê"><label className="form-field statistics-search">Tên hoặc tài khoản<Search size={15}/><input maxLength={200} value={inputQ} onChange={e=>setInputQ(e.target.value)} placeholder="Tìm học sinh…"/></label><label className="form-field">Cấp học<select value={filter.educationLevel} onChange={e=>change('educationLevel',e.target.value)}><option value="">Tất cả cấp học / chưa khai báo</option>{options.educationLevels.map(s=><option key={s} value={s}>{educationLabel(s)}</option>)}</select></label><label className="form-field">Lớp<select value={filter.grade} onChange={e=>change('grade',e.target.value)}><option value="">Tất cả lớp / chưa khai báo</option>{options.grades.map(g=><option key={g}>{g}</option>)}</select></label><label className="form-field">Loại trắc nghiệm<select value={filter.type} onChange={e=>change('type',e.target.value as StatisticsFilter['type'])}><option value="ALL">Cả hai loại</option><option value="HOLLAND">Holland RIASEC</option><option value="MI">Đa trí tuệ</option></select></label><label className="form-field">Từ ngày<input type="date" min="2000-01-01" max="2100-12-31" value={filter.from} onChange={e=>change('from',e.target.value)}/></label><label className="form-field">Đến hết ngày<input type="date" min="2000-01-01" max="2100-12-31" value={filter.to} onChange={e=>change('to',e.target.value)}/></label><label className="form-field">Mẫu tính biểu đồ<select value={filter.mode} onChange={e=>change('mode',e.target.value as StatisticsFilter['mode'])}><option value="LATEST">Bài gần nhất của mỗi học sinh</option><option value="ALL">Tất cả lượt làm bài</option></select></label><button className="text-link" onClick={()=>{setInputQ('');setFilter(empty());setPage(0);setSelected(null);}}>Xóa bộ lọc</button></section>
    <p className="statistics-note">{filter.mode==='LATEST'?'Biểu đồ lấy tối đa một bài gần nhất cho mỗi học sinh, mỗi loại trong khoảng đã lọc.':'Biểu đồ tính tất cả lượt làm; học sinh làm nhiều lần sẽ đóng góp nhiều mẫu hơn.'} Số tài khoản theo bộ lọc tên/cấp học/lớp; số lượt và người đã làm bài theo cả loại bài và thời gian. Ngày tính theo giờ Việt Nam.</p>
    {optionsError&&<p className="notice notice-info">{optionsError}</p>}{error&&<p role="alert" className="notice notice-error">{error}</p>}
    {busy&&<p role="status">Đang tổng hợp thống kê…</p>}
    {!error&&overview&&<div aria-busy={busy} className={busy?'statistics-loading':''}>
      <div className="statistics-summary">{cards.map(({label,value,Icon})=><article key={label}><Icon size={21}/><strong>{value.toLocaleString('vi-VN')}</strong><span>{label}</span></article>)}</div>
      <p className="statistics-note">Holland: {overview.hollandAttempts} lượt · Đa trí tuệ: {overview.miAttempts} lượt · Mẫu biểu đồ: {overview.samples} bài. Không tính tài khoản admin, bài khách chưa nhận vào tài khoản hoặc bài đã xóa.</p>
      <div className="statistics-chart-grid">{filter.type!=='MI'&&<><DimensionChart title="Phân bố nhóm Holland nổi bật" rows={overview.holland} samples={overview.hollandSamples} distribution/><DimensionChart title="Điểm trung bình Holland" rows={overview.holland} samples={overview.hollandSamples}/></>}{filter.type!=='HOLLAND'&&<DimensionChart title="Điểm trung bình Đa trí tuệ" rows={overview.mi} samples={overview.miSamples}/>}</div>
      <p className="statistics-note">Điểm chuẩn hóa 0–100 là thông tin tham khảo về sở thích và hướng phát triển. Các phiên bản câu hỏi có thể khác nội dung; không dùng bảng này để xếp hạng năng lực học sinh.</p>
      <div className="statistics-section-title"><h3>Danh sách học sinh</h3><span>{rows?.total??0} tài khoản · gồm cả tài khoản đã khóa</span></div>
      <div className="statistics-table-wrap"><table className="statistics-table"><thead><tr><th>Học sinh</th><th>Cấp học / lớp</th><th>Lượt làm trong bộ lọc</th><th>Lần gần nhất</th><th>Kết quả</th></tr></thead><tbody>{rows?.items.map(s=><tr key={s.id}><td><strong>{s.displayName}</strong><small>{s.username||'Chưa có tên tài khoản'}{!s.active?' · Đã khóa':''}</small></td><td>{educationLabel(s.educationLevel)}<small>{s.grade||'Chưa khai báo lớp'}</small></td><td>{s.attempts}<small>Holland {s.hollandAttempts} · Đa trí tuệ {s.miAttempts}</small></td><td>{date(s.lastAttemptAt)}</td><td><button className="action-secondary" disabled={busy} onClick={()=>setSelected(s.id)}>Xem kết quả<span className="sr-only"> của {s.displayName}</span></button></td></tr>)}</tbody></table></div>
      {!rows?.items.length&&<p className="statistics-empty">Chưa có học sinh phù hợp. Tài khoản quản trị không xuất hiện trong danh sách này.</p>}
      {!!rows&&rows.total>20&&<div className="statistics-pagination"><button className="action-secondary" disabled={busy||page===0} onClick={()=>setPage(p=>p-1)}>Trang trước</button><span>Trang {page+1}/{Math.ceil(rows.total/20)}</span><button className="action-secondary" disabled={busy||(page+1)*20>=rows.total} onClick={()=>setPage(p=>p+1)}>Trang sau</button></div>}
    </div>}
    <Dialog open={!!selected} onOpenChange={open=>{if(!open)setSelected(null);}}><DialogContent className="statistics-dialog">{selected&&<StudentHistory key={selected} id={selected} filter={filter}/>}</DialogContent></Dialog>
  </section>;
}
