import type { PdfDocument } from './documents';
import { api } from '@/lib/api';
import type { SkillNode, OfficialLink } from '@/pages/ky-nang/data/skills';
export type Lesson = {title:string;url:string;platform:string;free:boolean};
export type LearningItem = {documents?:PdfDocument[];id:string;slug?:string;kind:'GROUP'|'COURSE'|'PORTAL';parentId:string|null;name:string;description:string;category:string;url:string;resources:Lesson[];sortOrder:number;published:boolean;revision:number;deleted:boolean};
export const learningApi={public:()=>api.get<{skills:SkillNode[];portals:OfficialLink[]}>('/api/learning-resources').then(r=>r.data),list:()=>api.get<LearningItem[]>('/api/admin/learning-resources').then(r=>r.data)};
