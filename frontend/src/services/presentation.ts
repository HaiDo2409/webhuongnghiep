import type { Program } from './guidance';
export const scoreText=(value:number)=>value.toLocaleString('vi-VN',{minimumFractionDigits:2,maximumFractionDigits:2});
export function programName(value:string) { return value.replace(/^\s*\(\d+\)\s*/, '').replace(/\s+/g,' ').trim().replaceAll('An Ninh Mạng','An ninh mạng').replaceAll('Công Nghệ Thông Tin','Công nghệ thông tin'); }
export function publicProgramCode(program:Program) {
  const reference=program.admissionDetails?.majorCodeReference;
  if(reference?.code===program.majorCode||/^7\d{6}$/.test(program.majorCode))return `Mã ngành ${program.majorCode}`;
  const code=program.admissionDetails?.programCode;
  return code&&!/^FILE-/i.test(code)?`Mã xét tuyển ${code}`:'';
}
export function sourceUrl(value:string|null|undefined) {
  try {const url=new URL(value??'');return ['https:','http:'].includes(url.protocol)?url.href:null;}catch{return null;}
}
export function cutoffYearLabel(year:number,targetYear:number) {
  return `Điểm chuẩn ${year}${year===targetYear-1?' (năm trước, tham khảo)':' (tham khảo)'}`;
}
