import type { PdfDocument } from './documents';
import { api } from '@/lib/api';
export const NEWS_CATEGORIES = { ADMISSIONS: 'Tuyển sinh', SCHOLARSHIP: 'Học bổng', CAREER: 'Nghề nghiệp', EXPERIENCE: 'Kinh nghiệm chọn ngành', EVENT: 'Sự kiện' };
export interface NewsPost {
  documents?:PdfDocument[];
  id: string; revision: number; title: string; summary: string; body?: string;
  category: keyof typeof NEWS_CATEGORIES; kind: 'ARTICLE' | 'VIDEO' | 'DOCUMENT'; status: 'DRAFT' | 'PUBLISHED' | 'ARCHIVED';
  original: boolean; sourceName: string; sourceUrl: string; imageUrl: string; videoUrl?: string; videoMode?: 'EMBED' | 'LINK'; featured: boolean;
  admissionYear?: number; publishedAt?: string; deadline?: string; updatedAt?: string;
  schools?: {id:string;code:string;name:string}[]; tags?: {id:string;code:string;name:string}[];
  programs?: {id:string;major:string;year:number;school_code:string}[];
}
export interface NewsPage {items:NewsPost[];total:number;page:number;size:number}
export interface NewsOptions {schools:{id:string;code:string;name:string}[];tags:{id:string;code:string;name:string}[];years:{year:number}[];programs?:{id:string;major:string;year:number;school_id:string;school_code:string}[]}
export const newsApi = {
  list: (params: Record<string,string|number|undefined>) => api.get<NewsPage>('/api/news',{params}).then(r=>r.data),
  detail: (id:string) => api.get<NewsPost>(`/api/news/${id}`).then(r=>r.data),
  options: () => api.get<NewsOptions>('/api/news/options').then(r=>r.data),
  highlights: () => api.get<{featured:NewsPost[];deadlines:NewsPost[];videos:NewsPost[]}>('/api/news/highlights').then(r=>r.data),
};
