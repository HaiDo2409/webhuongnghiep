import { useAuth } from '@/contexts/AuthContext';
import { activeResult, guidance } from '@/services/guidance';
import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, ArrowUpRight, Atom, BookOpen, Compass, Cpu, Fingerprint, GraduationCap, Network, ScanLine, Sparkles } from 'lucide-react';
import { stemGroups, type StemGroup } from '@/features/careers/data';
import { careersApi, type CareerRecord } from '@/services/careers';

const resources = [
  { label: 'TUYỂN SINH', title: 'Thông tin chính thức, lựa chọn có cơ sở.', text: 'Theo dõi thông báo và hướng dẫn tại Cổng thông tin tuyển sinh của Bộ GD&ĐT.', link: 'https://tuyensinh.moet.gov.vn', source: 'Cổng tuyển sinh Bộ GD&ĐT', Icon: GraduationCap },
  { label: 'LỘ TRÌNH KỸ NĂNG', title: 'Một kỹ năng nhỏ. Nhiều cánh cửa mới.', text: 'Tìm tài nguyên học lập trình, kỹ thuật, toán học và ngoại ngữ theo từng bước.', link: '/ky-nang', source: 'Khám phá lộ trình', Icon: BookOpen },
];
export function LandingPage() {
  const auth=useAuth();
  const [personalized,setPersonalized]=useState(false);
  const [active, setActive] = useState<StemGroup>('T');
  const [featured,setFeatured]=useState<CareerRecord[]>([]);
  const [careerCount,setCareerCount]=useState<number|null>(null);
  useEffect(()=>{let live=true;async function loadCount(){setCareerCount(null);await careersApi.search({stem:active,size:1,page:0}).then(result=>{if(live)setCareerCount(result.total);}).catch(()=>{if(live)setCareerCount(null);});}void loadCount();return()=>{live=false;};},[active]);
  useEffect(()=>{let live=true;
    async function general(){
      const topics=[{q:'bán dẫn',preferred:'onet-17-2072.00'},{q:'trí tuệ nhân tạo',preferred:'onet-15-1221.00'},{q:'an ninh mạng',preferred:'onet-15-1299.05'}];
      const results=await Promise.allSettled(topics.map(t=>careersApi.search({q:t.q,stem:'STEM',size:20,page:0})));
      const unique=new Map<string,CareerRecord>();results.forEach((r,index)=>{if(r.status==='fulfilled'){const career=r.value.items.find(c=>c.id===topics[index].preferred)??r.value.items[0];if(career)unique.set(career.id,career);}});
      if(live){setFeatured([...unique.values()].slice(0,3));setPersonalized(false);}
    }
    async function load(){
      setFeatured([]);setPersonalized(false);
      let quiz=activeResult();
      if(!quiz&&auth?.isAuthenticated){try{quiz=(await guidance.history()).find(r=>r.type==='HOLLAND')?.id??null;}catch{/* Keep the public career suggestions when personalization is unavailable. */}}
      if(quiz){try{const result=await careersApi.search({quizResultId:quiz,stem:'STEM',size:3,page:0});if(live&&result.items.some(c=>c.fit.score!==null)){setFeatured(result.items);setPersonalized(true);return;}}catch{/* Keep the public career suggestions when personalization is unavailable. */}}
      await general();
    }
    void load();return()=>{live=false;};
  },[auth?.isAuthenticated]);
  const selected = stemGroups.find(item => item.id === active)!;
  return <main className="compass-home page-enter">
    <section className="stem-hero"><div className="stem-hero-copy"><p className="eyebrow"><span className="status-dot" />LA BÀN HƯỚNG NGHIỆP CHO THẾ HỆ MỚI</p><h1>Tìm ngành <span>STEM</span><br />hợp với chính bạn.</h1><p>Hiểu thế mạnh. Khám phá nghề nghiệp. Kết nối sở thích với những lựa chọn học tập của mình.</p><div className="hero-actions"><Link className="action-primary" to="/trac-nghiem">Khám phá bản thân<ArrowRight size={18} /></Link><Link className="hero-secondary" to="/xet-tuyen">Tra cứu điểm<ArrowUpRight size={17} /></Link></div><div className="hero-smallprint"><Fingerprint size={17} /><span>Hành trình của bạn, theo cách của bạn.</span></div></div>
      <div className="stem-map-panel"><div className="map-kicker"><span><Network size={14} />BẢN ĐỒ THẾ GIỚI STEM</span><span>TƯƠNG TÁC ĐỂ KHÁM PHÁ</span></div><div className="stem-map" role="group" aria-label="Khám phá bốn nhóm STEM"><svg viewBox="0 0 600 330" aria-hidden="true"><circle cx="300" cy="165" r="125" /><circle cx="300" cy="165" r="82" /><path d="M300 165L125 75M300 165L475 75M300 165L125 255M300 165L475 255" /></svg><span className="stem-map-center"><Compass size={24} />STEM</span>{stemGroups.map(item => <button key={item.id} className={`stem-node stem-node-${item.id} ${active === item.id ? 'selected' : ''}`} aria-pressed={active === item.id} onClick={() => setActive(item.id)}><strong>{item.id}</strong><span>{item.name}</span></button>)}</div><div className="stem-map-detail" key={active}><p className="eyebrow">{selected.subtitle}</p><h2>{selected.id} <span>·</span> {selected.name}</h2><p>{selected.description}</p><div className="map-tags">{selected.tags.map(item => <span key={item}>{item}</span>)}</div><Link className="map-link" to={`/nganh-nghe?nhom=${active}`}>Khám phá {careerCount === null ? "các" : careerCount} nghề thuộc nhóm {selected.name}<ArrowRight size={17} /></Link></div></div>
    </section>
    <section className="compass-steps page-width"><div className="compass-step"><span>01</span><Fingerprint /><div><h2>Hiểu mình</h2><p>Sở thích là điểm khởi đầu.</p></div></div><div className="compass-step"><span>02</span><Atom /><div><h2>Hiểu nghề</h2><p>Tìm điều bạn muốn theo đuổi.</p></div></div><div className="compass-step"><span>03</span><ScanLine /><div><h2>Chọn đường</h2><p>Từ điểm số đến hướng đi.</p></div></div></section>
    <section className="page-width parent-home-card"><div><p className="eyebrow">DÀNH CHO CHA MẸ</p><h2>Đồng hành, để con tự tin chọn đường.</h2><p>Cùng con đọc kết quả khám phá, tìm hiểu tuyển sinh và chuẩn bị từng bước cho năm lớp 12.</p></div><Link className="action-primary" to="/cha-me">Cha mẹ đồng hành<ArrowRight size={18}/></Link></section>
    <section className="page-width home-discovery"><div className="section-heading"><div><p className="eyebrow"><Sparkles size={14} />ĐI THEO SỰ TÒ MÒ</p><h2>{personalized?'Gợi ý theo sở thích Holland.':'Nghề nổi bật để khám phá.'}</h2></div><Link className="text-link" to="/nganh-nghe">Khám phá tất cả<ArrowUpRight size={16} /></Link></div><div className="discovery-grid">{featured.map((item,index) => <Link className="discovery-card" key={item.id} to="/nganh-nghe"><div className={`discovery-art discovery-art-${index}`} aria-hidden="true">{index === 0 ? <Cpu /> : index === 1 ? <Atom /> : <Network />}<span>STEM</span></div><div className="discovery-card-copy"><p className="eyebrow">{personalized?'THEO KẾT QUẢ HOLLAND':'GÓC KHÁM PHÁ NGHỀ'}</p><h3>{item.nameVi}</h3><p>{item.description}</p>{personalized&&item.fit.score!==null&&<p>Tương đồng sở thích: {item.fit.score.toLocaleString('vi-VN')}/100</p>}<span className="card-link">Tìm hiểu nghề<ArrowUpRight size={17} /></span></div></Link>)}</div></section>
    <section className="page-width home-resources"><div className="section-heading"><div><p className="eyebrow">THÔNG TIN & CẢM HỨNG</p><h2>Chuẩn bị cho bước tiếp theo.</h2></div><Link className="text-link" to="/ban-tin">Xem góc cảm hứng<ArrowUpRight size={16} /></Link></div><div className="resource-grid">{resources.map(item => <article className="resource-card" key={item.label}><item.Icon size={30} strokeWidth={1.4} /><div><p className="eyebrow">{item.label}</p><h3>{item.title}</h3><p>{item.text}</p>{item.link.startsWith('/') ? <Link className="text-link" to={item.link}>{item.source}<ArrowUpRight size={16} /></Link> : <a className="text-link" href={item.link} target="_blank" rel="noopener noreferrer">{item.source}<ArrowUpRight size={16} /></a>}</div></article>)}</div></section>
    <section className="page-width compass-cta"><div><p className="eyebrow">MỘT CHÚT THỜI GIAN CHO CHÍNH MÌNH</p><h2>Chưa cần có mọi câu trả lời.<br />Chỉ cần bắt đầu.</h2></div><Link className="action-primary" to="/trac-nghiem">Mình cùng khám phá<ArrowRight size={18} /></Link></section>
  </main>;
}
