import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '@/lib/api';
import { useAuth } from '@/contexts/AuthContext';
import { guidance, errorMessage, type QuizResult } from '@/services/guidance';
import { dimensionName, downloadReport, renderReport, reportSections, type ReportSection } from './result-report';

export function MyResultsPage() {
  const auth = useAuth();
  const [page, setPage] = useState(0), [items, setItems] = useState<QuizResult[]>([]), [total, setTotal] = useState(0);
  const [selected, setSelected] = useState<Record<string, QuizResult>>({});
  const [sections, setSections] = useState<ReportSection[]>(['summary', 'chart', 'scores', 'reflection']);
  const [preview, setPreview] = useState<string[]>([]), [error, setError] = useState(''), [busy, setBusy] = useState(false), [loading, setLoading] = useState(true);
  useEffect(() => { let live = true; async function load() { setLoading(true); setError(''); api.get<{ items: QuizResult[]; total: number }>('/api/me/quiz-results/page', { params: { page } }).then(r => { if (live) { setItems(r.data.items); setTotal(r.data.total); } }).catch(e => { if (live) setError(errorMessage(e)); }).finally(() => { if (live) setLoading(false); }); } void load(); return () => { live = false; }; }, [page]);
  async function report(download: boolean) {
    setBusy(true); setError('');
    try {
      const current = await Promise.all(Object.keys(selected).map(id => guidance.result(id)));
      const pages = await renderReport(current, auth?.isAuthenticated ? auth.user.displayName ?? '' : '', sections);
      if (download) await downloadReport(pages); else setPreview(pages.map(p => p.toDataURL('image/png')));
    } catch { setError('Chưa tạo được báo cáo. Hãy tải lại danh sách; bài đã xóa hoặc không còn quyền xem sẽ không được xuất.'); } finally { setBusy(false); }
  }
  return <main className="page-width journey-page"><header className="compass-page-intro"><p className="eyebrow">HÀNH TRÌNH CỦA RIÊNG EM</p><h1>Kết quả của em</h1><p>Xem lại từng lần khám phá và chọn những phần em muốn giữ trong báo cáo PDF.</p></header>
    {error && <p role="alert" className="notice notice-error">{error}</p>}
    <div className="journey-columns"><section className="journey-panel"><h2>Lịch sử trắc nghiệm · {total} bài</h2>
      {loading && <p role="status">Đang tải kết quả…</p>}{!loading && !items.length && <p>Em chưa có kết quả. <Link className="text-link" to="/trac-nghiem">Bắt đầu khám phá →</Link></p>}
      {items.map(item => <article className="journey-result" key={item.id}><label><input type="checkbox" disabled={busy || loading} checked={!!selected[item.id]} onChange={e => { setSelected(old => { const next = { ...old }; if (e.target.checked) next[item.id] = item; else delete next[item.id]; return next; }); setPreview([]); }}/><span><strong>{item.title}</strong><small>{new Date(item.createdAt).toLocaleString('vi-VN')} · Phiên bản {item.version}</small><span>{item.topCodes.map(dimensionName).join(' · ')}</span></span></label><Link className="text-link" to={`/dashboard/results/${item.id}`}>Xem chi tiết →</Link></article>)}
      <div className="journey-actions"><button className="action-secondary" disabled={loading || page === 0} onClick={() => setPage(p => p - 1)}>Trang trước</button><span>{page + 1}/{Math.max(1, Math.ceil(total / 20))}</span><button className="action-secondary" disabled={loading || (page + 1) * 20 >= total} onClick={() => setPage(p => p + 1)}>Trang sau</button></div>
    </section><section className="journey-panel"><h2>Chuẩn bị báo cáo PDF</h2><p>Đã chọn {Object.keys(selected).length} bài. Em có thể chọn bài ở nhiều trang.</p><button className="text-link" disabled={busy} onClick={() => { setSelected({}); setPreview([]); }}>Bỏ chọn tất cả</button><fieldset disabled={busy}><legend>Nội dung đưa vào báo cáo</legend>{Object.entries(reportSections).map(([key, label]) => <label className="journey-check" key={key}><input type="checkbox" checked={sections.includes(key as ReportSection)} onChange={e => { setSections(old => e.target.checked ? [...old, key as ReportSection] : old.filter(s => s !== key)); setPreview([]); }}/>{label}</label>)}</fieldset><p className="micro-copy">Báo cáo chứa kết quả cá nhân. Chỉ chia sẻ với người em tin tưởng.</p><div className="journey-actions"><button className="action-secondary" disabled={busy || !Object.keys(selected).length || !sections.length} onClick={() => void report(false)}>Xem trước</button><button className="action-primary" disabled={busy || !Object.keys(selected).length || !sections.length} onClick={() => void report(true)}>{busy ? 'Đang tạo báo cáo…' : 'Tải PDF'}</button></div></section></div>
    {!!preview.length && <section className="report-preview"><h2>Xem trước báo cáo · {preview.length} trang</h2>{preview.map((url, i) => <img key={i} src={url} alt={`Báo cáo kết quả, trang ${i + 1}`}/>)}</section>}
  </main>;
}
