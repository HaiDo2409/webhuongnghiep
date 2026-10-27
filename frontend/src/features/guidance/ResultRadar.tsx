import { Radar, RadarChart, PolarGrid, PolarAngleAxis, PolarRadiusAxis, ResponsiveContainer, Tooltip } from 'recharts';
import type { QuizResult } from '@/services/guidance';
import { HOLLAND_LABELS, type HollandType } from '@/pages/trac-nghiem/data/questions';
import { MI_LABELS, type MIType } from '@/pages/trac-nghiem/data/mi-questions';
import './result-radar.css';

const shortNames: Record<string,string> = {
  R:'Thực tế', I:'Nghiên cứu', A:'Sáng tạo', S:'Kết nối', E:'Dẫn dắt', C:'Tổ chức',
  linguistic:'Ngôn ngữ', logical:'Logic', spatial:'Không gian', musical:'Âm nhạc',
  bodily:'Vận động', interpersonal:'Giao tiếp', intrapersonal:'Nội tâm', naturalist:'Tự nhiên',
};

export function ResultRadar({result}:{result:QuizResult}) {
  // Fixed axis order makes the shapes comparable across attempts.
  const codes=result.type==='HOLLAND'?['R','I','A','S','E','C']:Object.keys(MI_LABELS);
  const data=codes.map(code=>({code,axis:shortNames[code],name:HOLLAND_LABELS[code as HollandType]?.name??MI_LABELS[code as MIType]?.name??code,score:result.normalizedScores[code]??null}));
  return <>
    <div className="result-radar" role="img" aria-label={`Biểu đồ mạng nhện ${result.type==='HOLLAND'?'Holland':'Đa trí tuệ'}, thang điểm 0–100. Điểm chi tiết ở bên dưới.`}>
      <ResponsiveContainer width="100%" height="100%" minWidth={0}>
        <RadarChart data={data} outerRadius="64%" margin={{top:20,right:25,bottom:20,left:25}} accessibilityLayer={false}>
          <PolarGrid stroke="#d5e4ec"/>
          <PolarAngleAxis dataKey="axis" tick={{fill:'#476c83',fontSize:11}}/>
          <PolarRadiusAxis domain={[0,100]} ticks={[0,25,50,75,100]} angle={90} axisLine={false} tick={{fill:'#8398aa',fontSize:9}}/>
          <Radar name="Điểm chuẩn hóa" dataKey="score" stroke="#218e88" fill="#25ad9b" fillOpacity={0.2} strokeWidth={2} dot={{r:3}} isAnimationActive={false}/>
          <Tooltip content={({active,payload})=>{const d=payload?.[0]?.payload as typeof data[number]|undefined;return active&&d?<div className="result-radar-tooltip"><strong>{d.name}</strong><span>{d.score===null?'Chưa có dữ liệu':`${d.score.toFixed(1)}/100`}</span></div>:null;}}/>
        </RadarChart>
      </ResponsiveContainer>
    </div>
    <dl className="result-radar-values" aria-label="Điểm từng nhóm">{data.map(d=><div key={d.code}><dt>{d.axis}{result.type==='HOLLAND'&&` (${d.code})`}</dt><dd>{d.score===null?'Chưa có dữ liệu':`${d.score.toFixed(1)}/100`}</dd></div>)}</dl>
  </>;
}
