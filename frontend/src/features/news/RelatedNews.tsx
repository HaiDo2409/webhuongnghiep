import { useEffect,useState } from 'react';
import { Link } from 'react-router-dom';
import { newsApi,type NewsPost } from '@/services/news';
export function RelatedNews({careerId,schoolId,programId}:{careerId?:string;schoolId?:string;programId?:string}){
  const [posts,setPosts]=useState<NewsPost[]>([]);
  useEffect(()=>{let live=true;setPosts([]);newsApi.list({careerId,schoolId,programId,size:3}).then(p=>{if(live)setPosts(p.items);}).catch(()=>{});return()=>{live=false;};},[careerId,schoolId,programId]);
  if(!posts.length)return null;
  return <section className="related-news"><h3 className="font-semibold">Bản tin liên quan</h3>{posts.map(p=><Link className="linked-program" key={p.id} to={`/ban-tin/${p.id}`}>{p.title}<small>{p.sourceName}</small></Link>)}</section>;
}
