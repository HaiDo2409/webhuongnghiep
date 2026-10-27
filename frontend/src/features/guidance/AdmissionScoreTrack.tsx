import { Building2, UserRound } from 'lucide-react';
import type { CSSProperties } from 'react';
import type { RecommendationItem } from '@/services/guidance';
import './admission-score-track.css';

const format = (n: number) => n.toLocaleString('vi-VN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

export function AdmissionScoreTrack({ item, year }: { item: RecommendationItem; year: number }) {
  const p = item.program, details = p.admissionDetails;
  const rows = details?.workbook?.cutoffs.filter(row => row.year === year && row.method === 'THPT') ?? [];
  const imported = rows.length === 1 ? rows[0] : undefined;
  const comparable = item.estimate.reference !== null && item.comparison?.eligible === true;
  const cutoff = comparable ? item.estimate.reference : imported ? imported.score : p.benchmarkYear === year ? p.benchmark : null;
  const personalScale = item.scoreScale ?? 30;
  const scale = comparable ? item.estimate.scale ?? personalScale : imported ? imported.scale : p.benchmarkYear === year ? details?.scale : null;
  const knownScale = scale === 30 || scale === 40;
  const validCutoff = cutoff !== null && cutoff !== undefined && knownScale && cutoff >= 0 && cutoff <= scale;
  const personal = item.admissionScore;
  const hasPersonal = personal !== null && personal >= 0 && personal <= personalScale;
  const canPlotPersonal = comparable && scale === personalScale && hasPersonal;
  const schoolPosition = validCutoff ? cutoff / scale * 100 : 0;
  const personalPosition = hasPersonal ? personal / personalScale * 100 : 0;
  const styles = { '--school-position': `${schoolPosition}%`, '--personal-position': `${personalPosition}%`, '--gap-start': `${Math.min(schoolPosition, personalPosition)}%`, '--gap-width': `${Math.abs(schoolPosition - personalPosition)}%` } as CSSProperties;

  return <section className="score-track-card" aria-label={`Đối chiếu điểm THPT năm ${year}${item.bestGroup ? `, tổ hợp ${item.bestGroup}` : ''}`}>
    <div className="score-track-heading"><span>THPT{item.bestGroup && ` · ${item.bestGroup}`}</span><span className="score-track-year">{year}</span></div>
    <div className="score-track-values">
      <span className="score-track-value is-school" title={`Điểm chuẩn ${year}`} aria-label={`Điểm chuẩn ${year}: ${cutoff == null ? 'chưa có' : format(cutoff)}${validCutoff ? ` trên ${scale}` : ''}`}><Building2 size={19} aria-hidden="true"/><strong>{cutoff == null ? '—' : format(cutoff)}{validCutoff && <small>/{scale}</small>}</strong></span>
      <span className="score-track-value is-personal" title="Điểm của bạn" aria-label={`Điểm của bạn: ${hasPersonal ? `${format(personal)} trên ${personalScale}` : 'chưa đủ dữ liệu đối chiếu'}`}><UserRound size={19} aria-hidden="true"/><strong>{hasPersonal ? format(personal) : '—'}{hasPersonal && <small>/{personalScale}</small>}</strong></span>
    </div>
    {validCutoff && <div className="score-track-visual" style={styles} aria-hidden="true"><div className="score-track-rail">{canPlotPersonal && <span className="score-track-gap"/>}<span className="score-track-marker is-school"><Building2 size={13}/></span>{canPlotPersonal && <span className="score-track-marker is-personal"><UserRound size={13}/></span>}</div><div className="score-track-limits"><span>0</span><span>{scale}</span></div></div>}
    {scale === 40 && <p className="score-track-note">Thang điểm 40</p>}
  </section>;
}
