import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, ArrowUpRight, Calculator, Compass } from 'lucide-react';
import { useAuth } from '@/contexts/AuthContext';
import { SaveBookmarkButton } from '@/components/SaveBookmarkButton';
import { MajorCodeEvidence } from '@/features/schools/MajorCodeEvidence';
import { activeResult, errorMessage, guidance, type QuizResult } from '@/services/guidance';
import { programName, publicProgramCode } from '@/services/presentation';
import { examRecommendations, type Exam, type ExamBand, type ExamResponse } from '@/services/exam-recommendations';
import { benchmarkSortOptions, type BenchmarkSort } from '@/services/benchmark-order';
import { HollandControl } from './HollandControl';
import './exam-recommendations.css';

const labels: Record<ExamBand, string> = { ABOVE: 'Cao hơn mốc', NEAR: 'Sát mốc', BELOW: 'Thấp hơn mốc' };
const number = (value: number) => value.toLocaleString('vi-VN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
export function ExamRecommendations({ exam, initialQuery = '' }: { exam: Exam; initialQuery?: string }) {
  const auth = useAuth();
  const scale = exam === 'HSA' ? 150 : 100;
  const [score, setScore] = useState(''), [submittedScore, setSubmittedScore] = useState<number | null>(null);
  const [query, setQuery] = useState(initialQuery), [sort, setSort] = useState<BenchmarkSort>('NEAR');
  const [referenceYear, setReferenceYear] = useState(2026);
  const [combineHolland, setCombineHolland] = useState(false);
  const [quizId, setQuizId] = useState<string | null>(activeResult), [history, setHistory] = useState<QuizResult[]>([]);
  const [offset, setOffset] = useState(0), [data, setData] = useState<ExamResponse | null>(null), [busy, setBusy] = useState(false), [error, setError] = useState(''), [retry, setRetry] = useState(0);
  useEffect(() => {
    let live = true;
    if (auth?.isAuthenticated) guidance.history().then(rows => { if (live) setHistory(rows.filter(r => r.type === 'HOLLAND')); }).catch(() => {});
    return () => { live = false; };
  }, [auth?.isAuthenticated]);
  useEffect(() => {
    if (submittedScore === null || combineHolland && !quizId) return;
    const controller = new AbortController(); let live = true;
    const timer = setTimeout(() => {
      setBusy(true); setError('');
      examRecommendations({ exam, score: submittedScore, referenceYear, query, band: sort, sort: combineHolland ? 'BALANCED' : 'SCORE', quizResultId: combineHolland ? quizId : null, offset, limit: 15 }, controller.signal)
        .then(value => { if (live) setData(old => ({ ...value, items: offset > 0 && old ? [...old.items, ...value.items] : value.items })); })
        .catch(e => { if (live) setError(errorMessage(e)); })
        .finally(() => { if (live) setBusy(false); });
    }, 200);
    return () => { live = false; clearTimeout(timer); controller.abort(); };
  }, [exam, submittedScore, referenceYear, query, sort, combineHolland, quizId, offset, retry]);
  function resetResults() { setOffset(0); setData(null); setError(''); setBusy(false); }
  function search(e: React.FormEvent) {
    e.preventDefault(); if (combineHolland && !quizId) return; resetResults(); setSubmittedScore(Number(score)); setRetry(n => n + 1);
  }
  return <section className="exam-recommendations space-y-6" aria-label={`Gợi ý ngành và trường theo ${exam}`}>
    <div className="admissions-layout">
      <form onSubmit={search} className="soft-panel score-form">
        <div className="panel-heading"><span className="panel-icon"><Calculator size={19} /></span><div><h2>Nhập điểm {exam} cuối cùng</h2><p>Tìm ngành và trường theo điểm của bạn</p></div></div>
        <label className="form-field">Điểm {exam} cuối cùng<input required type="number" inputMode="decimal" min={0} max={scale} step="0.01" value={score} placeholder={`Từ 0 đến ${scale}`} onChange={e => { setScore(e.target.value); setSubmittedScore(null); resetResults(); }} /><small>Thang {scale} · Điểm đã hoàn tất ưu tiên và điểm thưởng nếu có.</small></label>
        <label className="form-field">Năm điểm chuẩn đối chiếu<select value={referenceYear} onChange={e => { setReferenceYear(Number(e.target.value)); resetResults(); }}>{[2026, 2025, 2024].map(year => <option key={year} value={year}>{year}</option>)}</select></label>
        <button className="action-primary mt-5" disabled={busy || score === '' || combineHolland && !quizId}>{busy && offset === 0 ? 'Đang tìm gợi ý…' : 'Khám phá gợi ý'}<ArrowRight size={17} /></button>
      </form>
      <aside className="admissions-sidebar"><section className="personalize-panel space-y-4"><h2>Tìm lựa chọn của bạn</h2>
        <label className="form-field">Tìm ngành hoặc trường<input value={query} onChange={e => { setQuery(e.target.value); resetResults(); }} placeholder="Tên ngành, tên trường hoặc tên viết tắt" /></label>
        <label className="form-field">Sắp xếp theo<select value={sort} onChange={e => { setSort(e.target.value as BenchmarkSort); resetResults(); }}>{benchmarkSortOptions.map(option => <option key={option.value} value={option.value}>{option.label}</option>)}</select></label>
        <HollandControl enabled={combineHolland} value={quizId} history={history} onEnabledChange={value => { setCombineHolland(value); resetResults(); }} onResultChange={value => { setQuizId(value); resetResults(); }} />
        <p className="text-sm">Cách sắp xếp không loại các ngành ngoài khoảng ưu tiên. Kết quả đối chiếu không bảo đảm trúng tuyển.</p>
      </section></aside>
    </div>
    {error && <p role="alert" className="notice notice-error">{error} <button className="underline" onClick={() => setRetry(n => n + 1)}>Thử lại</button>{combineHolland && <button className="underline ml-3" onClick={() => { setCombineHolland(false); setQuizId(null); resetResults(); }}>Chỉ dùng điểm {exam}</button>}</p>}
    {data && <section className="search-results" aria-label={`Kết quả gợi ý ${exam}`}><div className="section-heading"><h2>Những hướng đi để tìm hiểu</h2><span className="result-count">Đang hiển thị {data.items.length}/{data.total} chương trình</span></div>
      {!data.items.length ? <div className="empty-panel"><Compass className="mx-auto" size={28} /><p>{data.referenceYearAvailable === false ? `Chưa có điểm chuẩn ${exam} năm ${data.referenceYear} để đối chiếu.` : 'Chưa tìm thấy kết quả theo bộ lọc. Thử tên ngành hoặc trường khác.'}</p></div> : <div className="program-grid mt-5">{data.items.map(item => {
        const p = item.program, name = programName(p.major);
        return <article className="program-card" key={p.id}>
          <div className="program-card-top"><span className="school-label">{p.shortName}{publicProgramCode(p) && ` · ${publicProgramCode(p)}`}</span><SaveBookmarkButton item={{ id: `program-${p.id}`, type: 'program', programId: p.id, schoolCode: p.shortName, name, subtitle: p.school, tag: p.shortName }} /></div>
          <h3>{name}</h3><p className="program-school">{p.school}</p><MajorCodeEvidence program={p} />
          <div className="exam-score-summary"><span>Mốc {exam} · {data.referenceYear}<strong>{number(item.cutoff)}<small>/{data.scale}</small></strong></span><span>Điểm của bạn<strong>{number(data.score)}<small>/{data.scale}</small></strong></span></div>
          <p className={`exam-score-band is-${item.band.toLowerCase()}`}>{labels[item.band]} · {item.difference > 0 ? '+' : ''}{number(item.difference)} điểm</p>
          {item.compatibility !== null && <p className="text-sm">Tương đồng Holland: {number(item.compatibility)}/100</p>}
          <Link className="text-link mt-4" to={`/truong?truong=${encodeURIComponent(p.shortName)}`}>Tìm hiểu ngành và trường<ArrowUpRight size={14} /></Link>
        </article>;
      })}</div>}
      {data.hasMore && <div className="flex justify-center mt-6"><button type="button" className="action-secondary" disabled={busy} onClick={() => setOffset(data.items.length)}>{busy ? 'Đang tải thêm…' : `Xem thêm ${Math.min(15, data.total - data.items.length)} kết quả`}</button></div>}
    </section>}
    {busy && offset === 0 && <p role="status" className="idle-results">Đang tìm gợi ý theo điểm {exam}…</p>}
  </section>;
}
