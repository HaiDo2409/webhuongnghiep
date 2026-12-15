export type RuleMethod='THPT'|'APTITUDE'|'THINKING';
export const ruleMethodNames:Record<RuleMethod,string>={THPT:'Điểm thi THPT',APTITUDE:'Đánh giá năng lực',THINKING:'Đánh giá tư duy'};
export interface ScoreField {key:string;label:string;min:number;max:number}
export interface ScoreCase {name:string;values:Record<string,number>;expected:number}
export interface RuleDefinition {schoolId:string;method:RuleMethod;year:number;name:string;scope:string;sourceUrl:string;notes:string;scale:number;precision:number;fields:ScoreField[];formula:string;testCases:ScoreCase[]}
export interface AdmissionRule {id:string;revision:number;status:'DRAFT'|'PUBLISHED'|'ARCHIVED';schoolName:string;definition:RuleDefinition}
export interface CustomScore {rule:AdmissionRule;result:{score:number;scale:number;formula:string;values:Record<string,number>}}
