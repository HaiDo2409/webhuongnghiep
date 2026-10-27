import { api } from '@/lib/api';
export interface StatisticsFilter {q:string;educationLevel:string;grade:string;type:'ALL'|'HOLLAND'|'MI';mode:'LATEST'|'ALL';from:string;to:string}
export interface StudentStatisticsRow {id:string;displayName:string;username:string;educationLevel:string;grade:string;active:boolean;attempts:number;hollandAttempts:number;miAttempts:number;lastAttemptAt:string|null}
export interface StatisticsDimension {code:string;average:number;observations:number;topCount:number;topPercent:number}
export interface StudentOverview {students:number;completedStudents:number;notCompletedStudents:number;attempts:number;hollandAttempts:number;miAttempts:number;samples:number;hollandSamples:number;miSamples:number;mode:'LATEST'|'ALL';holland:StatisticsDimension[];mi:StatisticsDimension[]}
export interface StatisticsPage<T>{items:T[];total:number;page:number;size:number}
export interface StudentAttempt {id:string;quizVersionId:string;type:'HOLLAND'|'MI';version:number;title:string;createdAt:string;scores:Record<string,number>;normalizedScores:Record<string,number>;topCodes:string[]}
export interface StudentDetail {student:StudentStatisticsRow;history:StatisticsPage<StudentAttempt>}
function params(filter:StatisticsFilter){return {...filter,from:filter.from||undefined,to:filter.to||undefined};}
export const studentStatistics={
  options:()=>api.get<{educationLevels:string[];grades:string[]}>('/api/admin/student-statistics/options').then(r=>r.data),
  overview:(filter:StatisticsFilter)=>api.get<StudentOverview>('/api/admin/student-statistics/overview',{params:params(filter)}).then(r=>r.data),
  students:(filter:StatisticsFilter,page:number)=>api.get<StatisticsPage<StudentStatisticsRow>>('/api/admin/student-statistics/students',{params:{...params(filter),page,size:20}}).then(r=>r.data),
  detail:(id:string,filter:StatisticsFilter,page:number)=>api.get<StudentDetail>(`/api/admin/student-statistics/students/${id}`,{params:{type:filter.type,from:filter.from||undefined,to:filter.to||undefined,page,size:20}}).then(r=>r.data),
};
