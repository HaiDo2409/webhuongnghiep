import { useEffect, useState } from 'react';
import { api } from '@/lib/api';
import { errorMessage } from '@/services/guidance';
interface Membership { id: string; name: string; academic_year: string; status: string; active: boolean }
export function StudentClassMembership() {
  const [items, setItems] = useState<Membership[]>([]), [code, setCode] = useState(''), [busy, setBusy] = useState(false), [error, setError] = useState(''), [message, setMessage] = useState('');
  useEffect(() => { let live = true; api.get<Membership[]>('/api/me/classes').then(r => { if (live) setItems(r.data); }).catch(e => { if (live) setError(errorMessage(e)); }); return () => { live = false; }; }, []);
  async function join(e: React.FormEvent) { e.preventDefault(); setBusy(true); setError(''); setMessage(''); try { await api.post('/api/me/classes/join', { code }); const r = await api.get<Membership[]>('/api/me/classes'); setItems(r.data); setCode(''); setMessage('Đã ghi nhận mã lớp. Xem trạng thái bên dưới.'); } catch (e) { setError(errorMessage(e)); } finally { setBusy(false); } }
  return <section className="journey-panel"><h2>Lớp của em</h2><p>Nhập mã giáo viên cung cấp. Khi được duyệt vào lớp, giáo viên phụ trách được xem lịch sử và kết quả trắc nghiệm của em.</p>{error && <p role="alert" className="notice notice-error">{error}</p>}{message && <p role="status">{message}</p>}{items.map(c => <p key={c.id}><strong>{c.name} · {c.academic_year}</strong> — {c.status === 'APPROVED' ? 'Đã duyệt' : c.status === 'PENDING' ? 'Chờ giáo viên duyệt' : 'Chưa được chấp thuận; hãy liên hệ giáo viên'}{!c.active && ' · Lớp đã ngừng hoạt động'}</p>)}<form className="journey-actions" onSubmit={join}><label className="form-field">Mã lớp<input required maxLength={32} value={code} onChange={e => setCode(e.target.value)} autoCapitalize="characters"/></label><button className="action-primary" disabled={busy}>{busy ? 'Đang gửi…' : 'Gửi yêu cầu vào lớp'}</button></form></section>;
}
