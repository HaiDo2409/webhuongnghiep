import { useEffect,useState } from 'react';
import { Link,useParams } from 'react-router-dom';
import { newsApi,type NewsPost } from '@/services/news';
import { errorMessage } from '@/services/guidance';
import { NewsContent } from './NewsContent';
import './news.css';
export function NewsDetailPage(){
  const {id}=useParams();const [post,setPost]=useState<NewsPost|null>(null),[error,setError]=useState('');
  useEffect(()=>{let live=true;setPost(null);setError('');if(id)newsApi.detail(id).then(p=>{if(live)setPost(p);}).catch(e=>{if(live)setError(errorMessage(e));});return()=>{live=false;};},[id]);
  return <main className="page-width news-detail-page page-enter"><Link className="text-link" to="/ban-tin">← Tất cả bản tin</Link>{error?<p role="alert" className="notice notice-error">{error}</p>:post?<NewsContent post={post}/>:<p role="status">Đang tải bài viết…</p>}</main>;
}
