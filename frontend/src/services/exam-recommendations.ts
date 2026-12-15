import { api } from '@/lib/api';
import type { Program } from './guidance';
export type Exam = 'HSA' | 'TSA';
export type ExamBand = 'ABOVE' | 'NEAR' | 'BELOW';
export type ExamSort = 'SCORE' | 'HOLLAND' | 'BALANCED';
export interface ExamItem { program: Program; cutoff: number; difference: number; band: ExamBand; compatibility: number | null }
export interface ExamResponse { exam: Exam; referenceYear: number; scale: number; score: number; items: ExamItem[]; total: number; offset: number; hasMore: boolean; referenceYearAvailable: boolean }
export interface ExamRequest { exam: Exam; score: number; referenceYear: number; query: string; band: ExamBand | null; sort: ExamSort; quizResultId: string | null; offset: number; limit: number }
export const examRecommendations = (request: ExamRequest, signal: AbortSignal) => api.post<ExamResponse>('/api/admissions/exam-recommendations', request, { signal }).then(r => r.data);
