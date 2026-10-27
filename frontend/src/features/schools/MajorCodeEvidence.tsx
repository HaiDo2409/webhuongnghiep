import type { Program } from '@/services/guidance';
import { sourceUrl } from '@/services/presentation';
export function MajorCodeEvidence({program}:{program:Program}) {
  const reference=program.admissionDetails?.majorCodeReference;
  if(!reference||reference.code!==program.majorCode)return null;
  const url=sourceUrl(reference.sourceUrl);if(!url)return null;
  return <details className="major-code-evidence"><summary>Nguồn mã ngành</summary><p>Mã ngành: {reference.name} · {reference.code}. {reference.matchType==='SCHOOL_DOCUMENT'?'Đối chiếu chương trình do trường công bố.':'Mã ngành đào tạo; mã xét tuyển riêng xem tại website của trường.'}</p><a href={`${url.split('#')[0]}#page=${reference.sourcePage}`} target="_blank" rel="noopener noreferrer">{reference.sourceName} · Trang {reference.sourcePage} ↗</a></details>;
}
