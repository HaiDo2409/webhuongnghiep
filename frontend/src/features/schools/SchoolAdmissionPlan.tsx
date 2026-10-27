import { useEffect, useState } from 'react';
import { api } from '@/lib/api';
export function SchoolAdmissionPlan({ schoolId }: { schoolId: string }) {
  const [plan, setPlan] = useState<{ url: string | null; year: number | null; verified: boolean } | null>(null);
  const [failed, setFailed] = useState(false);
  useEffect(() => { let live = true; async function load() { setPlan(null); setFailed(false); api.get(`/api/schools/${schoolId}/admission-plan`).then(r => { if (live) setPlan(r.data); }).catch(() => { if (live) setFailed(true); }); } void load(); return () => { live = false; }; }, [schoolId]);
  return <div className="journey-panel"><h2>Đề án tuyển sinh năm 2026</h2>{plan?.url && plan.year === 2026 ? <><a className="text-link" href={plan.url} target="_blank" rel="noopener noreferrer">Mở đề án tuyển sinh 2026 của trường ↗</a><p className="micro-copy">{plan.verified ? 'Đã đối chiếu nguồn.' : 'Liên kết chưa được xác minh đầy đủ; hãy đối chiếu thông báo chính thức của trường.'}</p></> : <p>{failed ? 'Chưa tải được liên kết đề án. Vui lòng thử lại.' : plan ? 'Chưa có liên kết đề án 2026 đã bổ sung cho trường này. Hãy tìm tại website tuyển sinh chính thức của trường.' : 'Đang tải liên kết đề án…'}</p>}</div>;
}
