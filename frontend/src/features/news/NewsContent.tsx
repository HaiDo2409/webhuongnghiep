import { PdfDocuments } from '@/components/PdfAttachments';
import { youtubeId, videoLink } from './youtube';
import { YouTubePlayer } from './YouTubePlayer';
import { Link } from 'react-router-dom';
import { ArrowUpRight, BookOpen, Play } from 'lucide-react';
import { NEWS_CATEGORIES, type NewsPost } from '@/services/news';
export function formatNewsDate(value?:string) {return value?new Date(value).toLocaleDateString('vi-VN'):'';}
export function Deadline({value}:{value?:string}) {
  if(!value)return null; const remaining=new Date(value).getTime()-Date.now();
  return <span className={`news-deadline ${remaining<0?'is-expired':remaining<7*86400000?'is-soon':''}`}>{remaining<0?'Đã hết hạn':remaining<7*86400000?'Sắp hết hạn':'Hạn đăng ký'} · {new Date(value).toLocaleString('vi-VN',{dateStyle:'short',timeStyle:'short'})}</span>;
}
export function NewsCard({post,featured=false}:{post:NewsPost;featured?:boolean}) {
  return <article className={`news-card ${featured?'news-featured':''}`}>
    <Link to={`/ban-tin/${post.id}`} className="news-card-image" aria-label={`Đọc ${post.title}`}>
      {post.imageUrl?<img src={post.imageUrl} alt="" loading="lazy" onError={e=>{e.currentTarget.style.display='none';}}/>:<BookOpen size={featured?48:30} strokeWidth={1.3}/>}
      {(post.kind==='VIDEO'||!!post.videoUrl)&&<span className="news-video-mark"><Play size={20} fill="currentColor"/>Video</span>}
      {post.kind==='DOCUMENT'&&<span className="news-video-mark">PDF</span>}
    </Link>
    <div className="news-card-copy"><div className="news-meta"><span>{NEWS_CATEGORIES[post.category]}</span>{post.admissionYear&&<span>{post.admissionYear}</span>}{featured&&<span>Nổi bật</span>}</div>
      <h2><Link to={`/ban-tin/${post.id}`}>{post.title}</Link></h2><p>{post.summary}</p><Deadline value={post.deadline}/>
      <small>{post.sourceName} · {formatNewsDate(post.publishedAt)}</small><Link className="text-link" to={`/ban-tin/${post.id}`}>Tìm hiểu thêm<ArrowUpRight size={15}/></Link>
    </div>
  </article>;
}
export function NewsContent({post,preview=false}:{post:NewsPost;preview?:boolean}) {
  const videoUrl=videoLink(post.videoUrl || (post.kind==='VIDEO'?post.sourceUrl:undefined))??undefined;
  const linkedVideo=post.videoMode==='LINK'&&!!videoUrl;
  const videoId=linkedVideo?null:youtubeId(videoUrl);
  const sameVideoSource=!!videoUrl&&(post.sourceUrl===videoUrl||!!youtubeId(videoUrl)&&youtubeId(videoUrl)===youtubeId(post.sourceUrl));
  return <article className="news-article">
    <div className="news-meta"><span>{NEWS_CATEGORIES[post.category]}</span><span>{post.kind==='VIDEO'?'Video':post.kind==='DOCUMENT'?'Tài liệu PDF':'Bài viết'}</span>{preview&&<span>Bản xem trước · Chưa lưu thay đổi</span>}</div>
    <h1>{post.title}</h1><p className="news-article-summary">{post.summary}</p>
    <p className="news-byline">{post.original?'Biên soạn':'Nguồn'}: {post.sourceName} {post.publishedAt&&<>· Đăng trên website: {formatNewsDate(post.publishedAt)}</>}</p>
    <Deadline value={post.deadline}/>
    {videoId?<YouTubePlayer key={videoId} id={videoId} title={post.title}/>:post.imageUrl&&<img className="news-article-image" src={post.imageUrl} alt="" onError={e=>{e.currentTarget.style.display='none';}}/>}
    {linkedVideo&&<a className="action-primary" href={videoUrl} target="_blank" rel="noopener noreferrer">Xem video<ArrowUpRight size={16}/></a>}
    <PdfDocuments documents={post.documents}/>
    {post.body&&<div className="news-body">{post.body}</div>}
    {post.sourceUrl&&(!(linkedVideo||videoId)||!sameVideoSource)&&<a className="action-primary" href={post.sourceUrl} target="_blank" rel="noopener noreferrer">{post.kind==='VIDEO'?'Xem video tại nguồn':post.original?'Tài liệu tham khảo':'Đọc bài gốc tại nguồn'}<ArrowUpRight size={16}/></a>}
    {!post.original&&<p className="news-source-note">Nội dung giới thiệu do website tổng hợp. Hãy đối chiếu bài gốc và các cập nhật mới nhất của đơn vị phát hành.</p>}
    {!!post.schools?.length&&<section><h2>Trường liên quan</h2><div className="news-link-list">{post.schools.map(s=><Link key={s.id} to={`/truong?truong=${encodeURIComponent(s.code)}`}>{s.name}<ArrowUpRight size={15}/></Link>)}</div></section>}
    {!!post.programs?.length&&<section><h2>Khám phá chương trình đào tạo</h2><div className="news-link-list">{post.programs.map(p=><Link key={p.id} to={`/xet-tuyen?nganh=${encodeURIComponent(p.major)}&chuongtrinh=${p.id}`}>{p.major} · {p.school_code} · {p.year}<ArrowUpRight size={15}/></Link>)}</div></section>}
    {!!post.tags?.length&&<section><h2>Chủ đề định hướng</h2><div className="skill-tags">{post.tags.map(t=><Link key={t.id} to={`/ban-tin?tag=${t.id}`}>{t.name}</Link>)}</div><Link className="text-link" to={`/nganh-nghe?tag=${post.tags[0].id}`}>Khám phá nghề cùng chủ đề<ArrowUpRight size={15}/></Link></section>}
  </article>;
}
