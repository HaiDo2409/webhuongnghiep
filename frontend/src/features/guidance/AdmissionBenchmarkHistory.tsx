import { sourceUrl } from '@/services/presentation';
import type { HistoryEstimate, Program } from '@/services/guidance';
import { benchmarkBand } from '@/services/benchmark-order';
import './admission-benchmark-history.css';

const format=(score:number)=>score.toLocaleString('vi-VN',{minimumFractionDigits:2,maximumFractionDigits:2});
const methodNames:Record<string,string>={THPT:'THPT',TSA:'TSA',HSA:'HSA',SPT:'SPT',VACT:'V-ACT'};

export function AdmissionBenchmarkHistory({program,estimate,referenceYear}:{program:Program;estimate:HistoryEstimate;referenceYear?:number}) {
  const imported=program.admissionDetails?.workbook?.cutoffs??[];
  // Show the original scores independently of eligibility for trend calculation.
  // Markers such as GM stay as text and never become numeric zeroes.
  const available=imported.length ? imported.filter(p=>p.raw?.trim()&&!['-','–','—'].includes(p.raw.trim())) : estimate.points.map(p=>({year:p.year,method:'THPT',raw:String(p.score),score:p.score,scale:estimate.scale??30,status:'REFERENCE'}));
  const methods=Object.keys(methodNames).filter(method=>available.some(p=>p.method===method));
  const years=[...new Set(available.map(p=>p.year))].sort((a,b)=>b-a);
  return <div className="admission-benchmark-history">
    {available.length>0&&<details className="admission-imported-cutoffs"><summary>Xem lịch sử điểm chuẩn</summary>
      {program.admissionDetails?.workbook?.formula&&<p className="admission-cutoff-formula"><strong>Cách tính THPT:</strong> {program.admissionDetails.workbook.formula}</p>}
      <div className="admission-cutoff-scroll"><table><caption className="sr-only">Điểm chuẩn gốc theo năm và phương thức tuyển sinh</caption><thead><tr><th scope="col">Năm</th>{methods.map(m=><th scope="col" key={m}>{methodNames[m]}</th>)}</tr></thead><tbody>{years.map(year=><tr key={year}><th scope="row">{year}</th>{methods.map(method=>{const point=available.find(p=>p.year===year&&p.method===method);return <td key={method}>{point?typeof point.score==='number'?format(point.score):point.raw:'—'}{point?.scale!=null&&<small>thang {point.scale}</small>}</td>;})}</tr>)}</tbody></table></div>
      {estimate.points.some(point=>sourceUrl(point.sourceUrl))&&<ul className="score-history-sources">{estimate.points.filter(point=>sourceUrl(point.sourceUrl)).map(point=><li key={`${point.year}-${point.group}`}><a href={sourceUrl(point.sourceUrl)??undefined} target="_blank" rel="noopener noreferrer">Nguồn {point.year} · {point.group} ↗</a></li>)}</ul>}
    </details>}
    {estimate.reference!==null&&<p className="score-comparison-status"><span className={`comparison-label tone-${(referenceYear&&estimate.difference!==null?benchmarkBand(estimate.difference):estimate.band).toLowerCase()}`}>{referenceYear&&estimate.difference!==null?{BELOW:'Thấp hơn mốc',NEAR:'Sát mốc',ABOVE:'Cao hơn mốc'}[benchmarkBand(estimate.difference)]:(referenceYear ? {BELOW:'Thấp hơn mốc',NEAR:'Sát mốc',ABOVE:'Cao hơn mốc',NO_SCORE:'Điểm chuẩn tham khảo',INSUFFICIENT_DATA:'Chưa đủ dữ liệu đối chiếu'} : {BELOW:'Thấp hơn điểm chuẩn trung bình',NEAR:'Sát điểm chuẩn trung bình',ABOVE:'Cao hơn điểm chuẩn trung bình',NO_SCORE:'Điểm chuẩn trung bình tham khảo',INSUFFICIENT_DATA:'Chưa đủ dữ liệu so sánh'})[estimate.band]}</span></p>}
  </div>;
}
