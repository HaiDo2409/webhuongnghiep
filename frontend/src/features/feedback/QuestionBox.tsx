import { useEffect, useLayoutEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, MessageCircle, Send, ShieldCheck, RefreshCw, Plus, X, Trash2 } from 'lucide-react';
import { useAuth } from '@/contexts/AuthContext';
import { api } from '@/lib/api';
import { useBackend } from '@/lib/runtime';
import { errorMessage } from '@/services/guidance';
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from '@/components/ui/dropdown-menu';
import './questions.css';

const topics = ['Tìm hiểu ngành/nghề','Chọn ngành phù hợp bản thân','Chọn trường','Thông tin tuyển sinh (điểm chuẩn, tổ hợp, phương thức)','Tư vấn nguyện vọng','Học phí, học bổng','Định hướng học tập (chọn môn, chứng chỉ)','Việc làm, sự nghiệp','Du học','Tâm lý, áp lực lựa chọn','Hỏi về dịch vụ của web','Khác'];

type Message = { seq:number; id:string; sender_role:'USER'|'ADMIN'; body:string; legacy_subject?:string; created_at:string };
type Conversation = { status:'NEW'|'IN_PROGRESS'|'RESOLVED'; revision:number; last_seq:number; unread_count:number };
const statusLabels = {NEW:'Mới',IN_PROGRESS:'Đang xử lý',RESOLVED:'Đã xử lý'};
type Thread = { id:string; display_name:string; body:string; created_at:string; sender_role:'USER'|'ADMIN' } & Conversation;
type History = { messages:Message[]; hasMore:boolean; history?:History; conversation?:Conversation };
function messageContent(body:string) {
  const match=/^Chủ đề: ([^\n]+)\n\n([\s\S]*)$/.exec(body);
  return match&&topics.includes(match[1])?{topic:match[1],body:match[2]}:{topic:'',body};
}
function mergeMessages(old:Message[], next:Message[]) { return [...new Map([...old,...next].map(m=>[m.seq,m])).values()].sort((a,b)=>a.seq-b.seq); }
function messageRequestId() {
  if (typeof crypto.randomUUID === 'function') return crypto.randomUUID();
  const bytes=crypto.getRandomValues(new Uint8Array(16));bytes[6]=(bytes[6]&15)|64;bytes[8]=(bytes[8]&63)|128;
  const hex=Array.from(bytes,b=>b.toString(16).padStart(2,'0')).join('');
  return `${hex.slice(0,8)}-${hex.slice(8,12)}-${hex.slice(12,16)}-${hex.slice(16,20)}-${hex.slice(20)}`;
}
function time(value:string) { return new Date(value).toLocaleString('vi-VN',{day:'2-digit',month:'2-digit',hour:'2-digit',minute:'2-digit'}); }

function ChatPane({admin,owner,name,onBack,draft,onDraft,onSent,active}:{active:boolean;admin:boolean;owner:string;name:string;onBack:()=>void;draft:string;onDraft:(v:string)=>void;onSent:()=>void}) {
  const [topic,setTopic]=useState('');
  const topicPrefix=topic?`Chủ đề: ${topic}\n\n`:'';
  const path=admin?`/api/admin/chat/${owner}/messages`:'/api/me/chat/messages';
  const [messages,setMessages]=useState<Message[]>([]),[more,setMore]=useState(false),[loading,setLoading]=useState(true),[older,setOlder]=useState(false),[sending,setSending]=useState(false),[error,setError]=useState(''),[retry,setRetry]=useState(0);
  const [conversation,setConversation]=useState<Conversation|null>(null),[statusBusy,setStatusBusy]=useState(false),[readTick,setReadTick]=useState(0);
  const readThrough=useRef(0),readBusy=useRef(false),changed=useRef(onSent);
  useEffect(()=>{changed.current=onSent;},[onSent]);
  const latest=useRef(0), scroll=useRef<HTMLDivElement>(null), bottom=useRef(true), previousHeight=useRef<number|null>(null), requestId=useRef<string|null>(null);
  useEffect(()=>{
    if(!active)return;
    const controller=new AbortController();let fetching=false;
    async function load(){
      if(fetching||document.hidden)return;fetching=true;
      try {
        const r=await api.get<History>(path,{params:latest.current?{after:latest.current}:{},signal:controller.signal});
        if(controller.signal.aborted)return;
        const history=r.data.history??r.data;
        if(r.data.conversation)setConversation(old=>!old||r.data.conversation!.revision>=old.revision?r.data.conversation!:old);
        if(!latest.current)setMore(history.hasMore);
        latest.current=Math.max(latest.current,...history.messages.map(m=>m.seq));
        setMessages(old=>mergeMessages(old,history.messages));setLoading(false);setError('');
      }catch(e){if(!controller.signal.aborted){setError(errorMessage(e));setLoading(false);}}finally{fetching=false;}
    }
    void load();const timer=window.setInterval(()=>void load(),5000);
    const visible=()=>{if(!document.hidden)void load();};document.addEventListener('visibilitychange',visible);
    return()=>{controller.abort();clearInterval(timer);document.removeEventListener('visibilitychange',visible);};
  },[path,retry,active]);
  useLayoutEffect(()=>{
    const el=scroll.current;if(!el)return;
    if(previousHeight.current!==null){el.scrollTop+=el.scrollHeight-previousHeight.current;previousHeight.current=null;}
    else if(bottom.current)el.scrollTop=el.scrollHeight;
  },[messages]);
  useEffect(()=>{
    if(!active||!admin||loading||document.hidden||!bottom.current||!messages.length||readBusy.current)return;
    const through=messages[messages.length-1].seq;if(through<=readThrough.current)return;
    readBusy.current=true;
    api.post<Conversation>(`/api/admin/chat/${owner}/read`,{throughSeq:through}).then(r=>{readThrough.current=Math.max(readThrough.current,through);setConversation(old=>!old||r.data.revision>=old.revision?r.data:old);changed.current();}).catch(e=>setError(errorMessage(e))).finally(()=>{readBusy.current=false;});
  },[admin,owner,messages,loading,readTick,active]);
  async function changeStatus(status:Conversation['status']) {
    if(!conversation||statusBusy)return;setStatusBusy(true);setError('');
    try{const r=await api.post<Conversation>(`/api/admin/chat/${owner}/status`,{status,revision:conversation.revision,throughSeq:latest.current});setConversation(r.data);onSent();}
    catch(e){setError(errorMessage(e));setRetry(v=>v+1);}finally{setStatusBusy(false);}
  }
  async function loadOlder(){
    if(!messages.length)return;setOlder(true);
    try{const r=await api.get<History>(path,{params:{before:messages[0].seq}});const history=r.data.history??r.data;previousHeight.current=scroll.current?.scrollHeight??null;setMessages(old=>mergeMessages(old,history.messages));setMore(history.hasMore);}
    catch(e){setError(errorMessage(e));}finally{setOlder(false);}
  }
  async function send(){
    if(sending||!draft.trim())return;if((topicPrefix+draft.trim()).length>4000){setError('Tin nhắn gồm chủ đề tối đa 4000 ký tự. Hãy rút ngắn nội dung.');return;}setSending(true);setError('');
    requestId.current??=messageRequestId();
    try{const r=await api.post<Message>(path,{body:topicPrefix+draft.trim(),requestId:requestId.current});bottom.current=true;setMessages(old=>mergeMessages(old,[r.data]));onDraft('');setTopic('');requestId.current=null;onSent();}
    catch(e){setError(errorMessage(e));}finally{setSending(false);}
  }
  return <section className="chat-pane" aria-label={`Trò chuyện với ${name}`}>
    <header className="chat-header">{admin&&<button type="button" className="chat-back" onClick={onBack} aria-label="Về danh sách hội thoại"><ArrowLeft size={20}/></button>}<span className="chat-avatar">{admin?name.slice(0,1).toUpperCase():<ShieldCheck size={24}/>}</span><div><h2>{name}</h2><p>{admin?'Hội thoại riêng':'Hỗ trợ từ quản trị viên'}</p></div>{admin&&conversation&&<label className="chat-status-control">Trạng thái xử lý<select aria-label="Trạng thái xử lý" disabled={statusBusy||!conversation.revision} value={conversation.status} onChange={e=>void changeStatus(e.target.value as Conversation['status'])}>{Object.entries(statusLabels).map(([value,label])=><option key={value} value={value}>{label}</option>)}</select></label>}</header>
    <div className="chat-privacy">Chỉ bạn và admin xem được cuộc trò chuyện. Không gửi mật khẩu.</div>
    <div className="chat-messages" ref={scroll} onScroll={()=>{const el=scroll.current;if(el){const near=el.scrollHeight-el.scrollTop-el.clientHeight<80;if(near&&!bottom.current)setReadTick(v=>v+1);bottom.current=near;}}} role="log" aria-label="Tin nhắn" aria-live="polite" aria-relevant="additions">
      {more&&<button type="button" className="chat-older" disabled={older} onClick={()=>void loadOlder()}>{older?'Đang tải…':'Xem tin nhắn trước'}</button>}
      {loading?<p className="chat-empty" role="status">Đang tải tin nhắn…</p>:!messages.length&&<div className="chat-empty"><MessageCircle size={36}/><h3>Bắt đầu cuộc trò chuyện</h3><p>{admin?'Gửi lời nhắn cho người dùng.':'Bạn cần hỗ trợ điều gì? Hãy nhắn cho admin.'}</p></div>}
      {messages.map(m=>{const mine=m.sender_role===(admin?'ADMIN':'USER');const content=messageContent(m.body);return <div key={m.id} className={`chat-row ${mine?'is-mine':''}`}><div className="chat-bubble">{!mine&&<strong className="chat-sender">{m.sender_role==='ADMIN'?'Admin':name}</strong>}{m.legacy_subject&&<strong className="chat-legacy-subject">{m.legacy_subject}</strong>}<>{content.topic&&<strong className="chat-message-topic">{content.topic}</strong>}<p>{content.body}</p></><time dateTime={m.created_at}>{time(m.created_at)}</time></div></div>;})}
    </div>
    {error&&<div className="chat-error" role="alert">{error}<button type="button" onClick={()=>setRetry(v=>v+1)} aria-label="Tải lại tin nhắn"><RefreshCw size={16}/></button></div>}
    <form className="chat-composer" onSubmit={e=>{e.preventDefault();void send();}}>
      {!admin && <DropdownMenu><DropdownMenuTrigger asChild><button type="button" className="chat-topic-trigger" aria-label="Chọn chủ đề tin nhắn" disabled={sending}><Plus size={23}/></button></DropdownMenuTrigger><DropdownMenuContent side="top" align="start" className="chat-topic-menu">{topics.map(value=><DropdownMenuItem key={value} onSelect={()=>{setTopic(value);requestId.current=null;}}>{value}</DropdownMenuItem>)}</DropdownMenuContent></DropdownMenu>}
      {!admin&&topic&&<div className="chat-selected-topic"><span>{topic}</span><button type="button" disabled={sending} aria-label="Bỏ chủ đề" onClick={()=>{setTopic('');requestId.current=null;}}><X size={16}/></button></div>}
      <textarea aria-label="Tin nhắn" placeholder="Nhập tin nhắn…" maxLength={4000-topicPrefix.length} rows={2} value={draft} disabled={sending} onChange={e=>{requestId.current=null;onDraft(e.target.value);}} onKeyDown={e=>{if(e.key==='Enter'&&!e.shiftKey&&!e.nativeEvent.isComposing){e.preventDefault();void send();}}}/><button type="submit" disabled={sending||loading||!draft.trim()} aria-label={sending?'Đang gửi tin nhắn':'Gửi tin nhắn'}><Send size={20}/></button><small>Enter để gửi · Shift + Enter để xuống dòng</small></form>
  </section>;
}
export function QuestionBox({admin=false,active=true}:{admin?:boolean;active?:boolean}) {
  const auth=useAuth();const signedIn=!!auth?.isAuthenticated;
  const [hiding,setHiding]=useState<string|null>(null);
  const [summary,setSummary]=useState({unread_count:0,new_count:0,in_progress_count:0,resolved_count:0});
  const [threads,setThreads]=useState<Thread[]>([]),[selected,setSelected]=useState<Thread|null>(null),[page,setPage]=useState(0),[q,setQ]=useState(''),[status,setStatus]=useState('ALL'),[error,setError]=useState(''),[refresh,setRefresh]=useState(0),[drafts,setDrafts]=useState<Record<string,string>>({});
  useEffect(()=>{
    if(!active||!admin||!signedIn||!useBackend)return;
    const controller=new AbortController();let fetching=false;
    async function load(){if(fetching||document.hidden)return;fetching=true;try{const [r,counts]=await Promise.all([api.get<Thread[]>('/api/admin/chat/conversations',{params:{page,q,status},signal:controller.signal}),api.get<typeof summary>('/api/admin/chat/summary',{signal:controller.signal})]);if(!controller.signal.aborted){setThreads(r.data);setSummary(counts.data);setError('');}}catch(e){if(!controller.signal.aborted)setError(errorMessage(e));}finally{fetching=false;}}
    const timer=window.setTimeout(()=>void load(),200),poll=window.setInterval(()=>void load(),7000);
    const visible=()=>{if(!document.hidden)void load();};document.addEventListener('visibilitychange',visible);
    return()=>{controller.abort();clearTimeout(timer);clearInterval(poll);document.removeEventListener('visibilitychange',visible);};
  },[admin,signedIn,page,q,status,refresh,active]);
  async function hideThread(thread:Thread) {
    if(hiding)return;
    setHiding(thread.id);setError('');
    try {
      await api.post(`/api/admin/chat/${thread.id}/hide`,{throughSeq:thread.last_seq});
      setThreads(old=>old.filter(t=>t.id!==thread.id));
      if(selected?.id===thread.id)setSelected(null);
      setPage(0);setRefresh(v=>v+1);
    }catch(e){setError(errorMessage(e));setRefresh(v=>v+1);}
    finally{setHiding(null);}
  }
  if(!useBackend)return <p className="chat-empty">Chat sẽ khả dụng khi kết nối với máy chủ.</p>;
  if(!auth)return <p className="chat-empty">Đang kiểm tra đăng nhập…</p>;
  if(!signedIn)return <div className="chat-empty"><MessageCircle size={40}/><p>Đăng nhập để trò chuyện riêng với admin.</p><Link className="action-primary" to="/login?redirect=%2Fhoi-dap">Đăng nhập</Link></div>;
  const owner=admin?selected?.id:'me';
  return <div className={`chat-shell ${admin?'is-admin':''} ${selected?'has-selected':''}`}>
    {admin&&<aside className="chat-sidebar"><header><h2>Hội thoại <span className="chat-unread-total" aria-label={`${summary.unread_count} tin chưa đọc`}>{summary.unread_count}</span></h2><p>{summary.new_count} mới · {summary.in_progress_count} đang xử lý · {summary.resolved_count} đã xử lý</p></header><input aria-label="Tìm người nhắn" placeholder="Tìm theo tên…" value={q} onChange={e=>{setQ(e.target.value);setPage(0);}} maxLength={100}/><select aria-label="Lọc hội thoại" value={status} onChange={e=>{setStatus(e.target.value);setPage(0);}}><option value="ALL">Tất cả hội thoại</option><option value="UNREAD">Tin chưa đọc</option><option value="NEW">Mới</option><option value="IN_PROGRESS">Đang xử lý</option><option value="RESOLVED">Đã xử lý</option></select>{error&&<p role="alert">{error}</p>}<div className="chat-threads">{threads.slice(0,20).map(t=><div className="chat-thread-row" key={t.id}><button type="button" className={`chat-thread ${selected?.id===t.id?'is-selected':''}`} onClick={()=>setSelected(t)}><span className="chat-avatar">{t.display_name.slice(0,1).toUpperCase()}</span><span><strong>{t.display_name}</strong><small>{t.sender_role==='ADMIN'?'Admin: ':''}{messageContent(t.body).topic?`${messageContent(t.body).topic}: ${messageContent(t.body).body}`:t.body}</small><time>{time(t.created_at)}</time><span className={`chat-workflow is-${t.status.toLowerCase()}`}>{statusLabels[t.status]}</span></span>{t.unread_count>0&&<span className="chat-unread" aria-label={`${t.unread_count} tin chưa đọc`}>{t.unread_count>99?'99+':t.unread_count}</span>}</button><button type="button" className="chat-hide-button" title="Ẩn cuộc trò chuyện — sẽ hiện lại khi có tin nhắn mới từ người dùng" aria-label={`Ẩn cuộc trò chuyện với ${t.display_name}`} disabled={!!hiding} onClick={()=>void hideThread(t)}><Trash2 size={17}/></button></div>)}</div><div className="chat-list-pages"><button type="button" disabled={!page} onClick={()=>setPage(v=>v-1)}>Trước</button><span>{page+1}</span><button type="button" disabled={threads.length<=20} onClick={()=>setPage(v=>v+1)}>Sau</button></div></aside>}
    {owner?<ChatPane key={owner} active={active} admin={admin} owner={owner} name={admin?selected!.display_name:'Admin'} onBack={()=>setSelected(null)} draft={drafts[owner]??''} onDraft={v=>setDrafts(old=>({...old,[owner]:v}))} onSent={()=>setRefresh(v=>v+1)}/>:<div className="chat-placeholder"><MessageCircle size={48}/><h2>Hộp chat với người dùng</h2><p>Chọn một hội thoại để đọc và trả lời.</p></div>}
  </div>;
}
