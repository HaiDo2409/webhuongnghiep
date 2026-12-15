import type { Program } from '@/services/guidance';
import { sourceUrl } from '@/services/presentation';
export function AdmissionSource({program}:{program:Program}) {
  const url=sourceUrl(program.admissionDetails?.benchmarkSourceUrl??program.sourceUrl);
  const retrieved=program.admissionDetails?.retrievedAt;
  const date=retrieved&&!Number.isNaN(Date.parse(retrieved))?new Date(retrieved).toLocaleDateString('vi-VN'):null;
  return <p className="admission-source">{url?<><a href={url} target="_blank" rel="noopener noreferrer">Nguồn: thông tin tuyển sinh {program.benchmarkYear??program.admissionYear} · {program.shortName} ↗</a>{date&&<><br/><span>Truy cập {date}</span></>}</>:null}</p>;
}
