import { ArrowUpRight } from 'lucide-react';

export function YouTubePlayer({ id, title }: { id: string; title: string }) {
  return <section className="news-video-player" aria-label={`Video: ${title}`}>
    <div className="news-video-frame">
      <iframe title={`Video: ${title}`} src={`https://www.youtube-nocookie.com/embed/${id}?playsinline=1`} allow="encrypted-media; fullscreen; picture-in-picture" allowFullScreen referrerPolicy="strict-origin-when-cross-origin"/>
    </div>
    <a className="text-link" href={`https://www.youtube.com/watch?v=${id}`} target="_blank" rel="noopener noreferrer">Mở trên YouTube<ArrowUpRight size={16}/></a>
  </section>;
}
