import { useState } from 'react';
import { FileText, Download, ExternalLink, X } from 'lucide-react';
import { api } from '@/lib/api';
import { errorMessage } from '@/services/guidance';
import type { PdfDocument } from '@/services/documents';
import './pdf-attachments.css';
function size(bytes:number){return bytes>=1024*1024?`${(bytes/1024/1024).toFixed(1)} MB`:`${Math.ceil(bytes/1024)} KB`;}
export function PdfDocuments({documents=[]}:{documents?:PdfDocument[]}){
 if(!documents.length)return null;
 return <section className="pdf-documents" aria-label="Tài liệu PDF"><h3><FileText size={18}/>Tài liệu PDF</h3>{documents.map(doc=><article key={doc.id}><div><strong>{doc.name}</strong><small>PDF · {size(doc.size)}</small></div><div className="pdf-actions"><a href={doc.url} target="_blank" rel="noopener noreferrer">Mở PDF<ExternalLink size={14}/></a><a href={`${doc.url}?download=true`} target="_blank" rel="noopener noreferrer">Tải xuống<Download size={14}/></a></div></article>)}</section>;
}
export function PdfUploader({documents=[],onChange,onBusy}:{documents?:PdfDocument[];onChange:(v:PdfDocument[])=>void;onBusy:(v:boolean)=>void}){
 const [busy,setBusy]=useState(false),[error,setError]=useState('');
 async function upload(files:File[]){
  if(!files.length)return;if(documents.length+files.length>10){setError('Tối đa 10 PDF mỗi nội dung.');return;}
  if(files.some(f=>!f.name.toLowerCase().endsWith('.pdf')||!f.size||f.size>10*1024*1024)){setError('Chỉ nhận PDF không rỗng, tối đa 10 MB mỗi file.');return;}
  setBusy(true);onBusy(true);setError('');const next=[...documents];
  try{for(const file of files){const data=new FormData();data.append('file',file);const result=await api.post<PdfDocument>('/api/admin/documents',data,{timeout:120000});next.push({...result.data,staged:true});}}
  catch(e){setError(errorMessage(e));}finally{onChange(next);setBusy(false);onBusy(false);}
 }
 async function remove(doc:PdfDocument){setBusy(true);onBusy(true);setError('');try{if(doc.staged)await api.delete(`/api/admin/documents/${doc.id}`);onChange(documents.filter(d=>d.id!==doc.id));}catch(e){setError(errorMessage(e));}finally{setBusy(false);onBusy(false);}}
 return <div className="pdf-uploader"><label className="form-field">Đính kèm tài liệu PDF<input type="file" accept=".pdf,application/pdf" multiple disabled={busy||documents.length>=10} onChange={e=>{const files=Array.from(e.target.files??[]);e.target.value='';void upload(files);}}/><small>Tối đa 10 file, mỗi file 10 MB. File chỉ công khai sau khi lưu nội dung ở chế độ công khai.</small></label>{busy&&<p role="status">Đang xử lý tài liệu…</p>}{error&&<p role="alert">{error}</p>}{documents.map(doc=><div className="pdf-uploaded" key={doc.id}><FileText size={18}/><a href={doc.url} target="_blank" rel="noopener noreferrer">{doc.name}<small>{size(doc.size)}</small></a><button type="button" aria-label={`Gỡ ${doc.name}`} disabled={busy} onClick={()=>void remove(doc)}><X size={17}/></button></div>)}</div>;
}
