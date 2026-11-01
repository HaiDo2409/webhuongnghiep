import { Link } from 'react-router-dom';
import { ArrowUpRight } from 'lucide-react';
import { QuestionBox } from './QuestionBox';
export function QuestionsPage({admin=false}:{admin?:boolean}) {
  return <main className="page-width chat-page"><header className="chat-page-heading"><div><p className="eyebrow">HỎI ĐÁP</p><h1>{admin?'Tin nhắn':'Chat với admin'}</h1></div>{admin&&<Link className="text-link" to="/admin">Về quản trị<ArrowUpRight size={16}/></Link>}</header><QuestionBox admin={admin}/></main>;
}
