import type { QuizResult } from '@/services/guidance';
import './holland-control.css';
interface Props { enabled: boolean; value: string | null; history: QuizResult[]; disabled?: boolean; onEnabledChange: (enabled: boolean) => void; onResultChange: (value: string | null) => void }
export function HollandControl({ enabled, value, history, disabled = false, onEnabledChange, onResultChange }: Props) {
  return <section className="holland-control" aria-label="Kết hợp sở thích Holland">
    <label className="holland-switch"><span><strong>Kết hợp Holland</strong><small>{enabled ? 'Cân nhắc thêm sở thích của bạn' : 'Chỉ sắp xếp theo điểm'}</small></span><input type="checkbox" role="switch" aria-label="Kết hợp Holland" checked={enabled} disabled={disabled} onChange={e => onEnabledChange(e.target.checked)} /><span className="holland-switch-track" aria-hidden="true"><span /></span></label>
    {enabled && <div className="holland-control-details space-y-3"><label className="form-field">Kết quả Holland<select disabled={disabled} value={value ?? ''} onChange={e => onResultChange(e.target.value || null)}><option value="">Chọn bài Holland của bạn</option>{value && !history.some(r => r.id === value) && <option value={value}>Kết quả vừa khám phá</option>}{history.map(r => <option key={r.id} value={r.id}>{r.topCodes.join('')} · {new Date(r.createdAt).toLocaleDateString('vi-VN')}</option>)}</select></label></div>}
  </section>;
}
