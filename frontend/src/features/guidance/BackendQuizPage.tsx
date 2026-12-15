import { useEffect, useRef, useState } from 'react';
import { ArrowLeft, ArrowRight, Check, Clock3, Fingerprint, Frown, Heart, Keyboard, Laugh, Lightbulb, LockKeyhole, Meh, Smile } from 'lucide-react';
import { guidance, errorMessage, setActiveResult, type QuizVersion, type QuizResult } from '@/services/guidance';
import { QuizResults } from './QuizResults';
import { useAuth } from '@/contexts/AuthContext';
import { Link } from 'react-router-dom';
import { createAttemptId } from '@/lib/attempt-id';

const choices = [
  { value: 1, label: 'Rất không đúng', Icon: Frown },
  { value: 2, label: 'Không đúng lắm', Icon: Meh },
  { value: 3, label: 'Mình còn phân vân', Icon: Smile },
  { value: 4, label: 'Khá đúng với mình', Icon: Laugh },
  { value: 5, label: 'Rất đúng với mình', Icon: Heart },
];
export function BackendQuizPage() {
  const auth = useAuth();
  const attemptId = useRef(createAttemptId());
  const [quizzes, setQuizzes] = useState<QuizVersion[]>([]);
  const [selectedId, setSelectedId] = useState('');
  const [answers, setAnswers] = useState<Record<number, number>>({});
  const [questionIndex, setQuestionIndex] = useState(0);
  const [started, setStarted] = useState(false);
  const [result, setResult] = useState<QuizResult | null>(null);
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [reload, setReload] = useState(0);
  const heading = useRef<HTMLHeadingElement>(null);
  const [elapsed, setElapsed] = useState(0);
  const timerTotal = useRef(0);
  const submitting = useRef(false);
  useEffect(() => {
    if (!started || result) return;
    const begin = Date.now();
    const interval = window.setInterval(() => setElapsed(timerTotal.current + Math.floor((Date.now() - begin) / 1000)), 1000);
    return () => { window.clearInterval(interval); timerTotal.current += Math.floor((Date.now() - begin) / 1000); };
  }, [started, result]);
  useEffect(() => {
    let live = true;
    guidance.quizzes().then(data => { if (live) { setQuizzes(data); setSelectedId(data.find(q => q.type === 'HOLLAND')?.id ?? data[0]?.id ?? ''); } })
      .catch(e => { if (live) setError(errorMessage(e)); }).finally(() => { if (live) setLoading(false); });
    return () => { live = false; };
  }, [reload]);
  const quiz = quizzes.find(q => q.id === selectedId);
  const question = quiz?.questions[questionIndex];
  const timeLeft = Math.max(0, Math.max(3, Math.ceil((quiz?.questions.length ?? 0) / 8)) * 60 - elapsed);
  const timeLabel = `${Math.floor(timeLeft / 60).toString().padStart(2,'0')}:${(timeLeft % 60).toString().padStart(2,'0')}`;
  useEffect(() => { if (started && !result) heading.current?.focus({ preventScroll: true }); }, [questionIndex, started, result]);
  useEffect(() => {
    if (!started || result || !question || busy) return;
    const id = question.id;
    function keyAnswer(event: KeyboardEvent) {
      if (event.ctrlKey || event.metaKey || event.altKey || event.isComposing || event.repeat) return;
      const target=event.target instanceof HTMLElement?event.target:null;
      if (target?.closest('input,textarea,select,[contenteditable="true"],[role="dialog"]')) return;
      if(event.key==='Enter') {
        if(target?.closest('a,button:not(.choice-card)'))return;
        // Enter on a focused, unselected choice keeps its normal selection action.
        if(target?.closest('.choice-card[aria-pressed="false"]'))return;
        event.preventDefault();
        if(answers[id]===undefined)return;
        if(quiz&&questionIndex<quiz.questions.length-1)setQuestionIndex(questionIndex+1);
        else if(quiz&&Object.keys(answers).length===quiz.questions.length)void submit();
        return;
      }
      if(!/^[1-5]$/.test(event.key))return;
      event.preventDefault(); setAnswers(old => ({ ...old, [id]: Number(event.key) }));heading.current?.focus({preventScroll:true});
    }
    document.addEventListener('keydown', keyAnswer);
    return () => document.removeEventListener('keydown', keyAnswer);
  }, [started, result, question, busy, answers, questionIndex, quiz]);
  function reset() { attemptId.current = createAttemptId(); timerTotal.current = 0; setElapsed(0); setAnswers({}); setQuestionIndex(0); setStarted(false); setResult(null); setError(''); }
  function retry() { setError(''); setLoading(true); setReload(v => v + 1); }
  async function submit() {
    if (!quiz || busy || submitting.current || Object.keys(answers).length!==quiz.questions.length) return;
    submitting.current=true;
    setBusy(true); setError('');
    try { const data = await guidance.submit(quiz.id, answers, attemptId.current); setResult(data); if (data.type === 'HOLLAND') setActiveResult(data.id); }
    catch (e) { setError(errorMessage(e)); } finally { submitting.current=false;setBusy(false); }
  }
  if (result) return <QuizResults result={result} onReset={reset} />;
  return <main className="quiz-page page-enter">
    {error && <div role="alert" className="notice notice-error mt-6"><span>{error}</span>{!quizzes.length && <button className="underline shrink-0" onClick={retry}>Thử lại</button>}</div>}
    {!started ? <>
      <header className="quiz-intro"><p className="eyebrow"><span className="status-dot" />KHÔNG GIAN KHÁM PHÁ BẢN THÂN</p><h1>Thấu hiểu chính mình.<br /><span>Khởi đầu mọi hướng đi.</span></h1><p>Không có đáp án đúng hay sai. Hãy chọn điều gần với bạn nhất, theo nhịp của riêng mình.</p></header>
      {loading && <div className="loading-panel" role="status"><span className="spinner" /><p>Đang chuẩn bị hành trình của bạn…</p></div>}
      {!loading && !error && !quizzes.length && <div className="empty-panel">Bộ câu hỏi đang được chuẩn bị. Bạn quay lại sau một chút nhé.</div>}
      <div className="quiz-type-grid" role="group" aria-label="Chọn bài khám phá">{quizzes.map(q => <button key={q.id} className={`quiz-type-card ${q.id === selectedId ? 'selected' : ''}`} aria-pressed={q.id === selectedId} onClick={() => { if (q.id !== selectedId) { reset(); setSelectedId(q.id); } }}>
        <span className="quiz-type-icon">{q.type === 'HOLLAND' ? <Fingerprint size={25} strokeWidth={1.4} /> : <Lightbulb size={25} strokeWidth={1.4} />}</span><span className="selection-check"><Check size={12} /></span>
        <h2>{q.title}</h2><p>{q.type === 'HOLLAND' ? 'Điều gì khiến bạn hứng thú? Tìm hiểu sáu nhóm sở thích và những ngành học có thể phù hợp.' : 'Bạn học và cảm nhận thế giới theo cách nào? Khám phá những khả năng khác nhau của mình.'}</p>
        <div className="quiz-meta"><span>{q.questions.length} câu hỏi</span><span><Clock3 size={12} />Khoảng {Math.max(3, Math.ceil(q.questions.length / 8))} phút</span></div>
      </button>)}</div>
      {quiz && <div className="quiz-start">{auth?.isAuthenticated ? <button className="action-primary" onClick={() => setStarted(true)}>{Object.keys(answers).length ? 'Tiếp tục khám phá' : 'Bắt đầu khám phá'}<ArrowRight size={17} /></button> : <Link className="action-primary" to="/login?redirect=%2Ftrac-nghiem">Đăng nhập để làm bài<ArrowRight size={17}/></Link>}<p className="micro-copy"><LockKeyhole size={12} />Mỗi lượt nộp bài được tự lưu vào tài khoản của em.</p></div>}
    </> : question && quiz && <section className="quiz-workspace">
      <div className="quiz-progress-top"><button className="subtle-link" onClick={() => setStarted(false)} disabled={busy}><ArrowLeft size={13} />{quiz.title}</button><span className="assessment-timer" title="Đồng hồ gợi ý; hết thời gian vẫn có thể tiếp tục, không tự nộp bài."><Clock3 size={15} />{timeLeft ? <>Gợi ý <strong>{timeLabel}</strong></> : 'Cứ tiếp tục theo nhịp của bạn'}</span><span><strong>{questionIndex + 1}</strong> / {quiz.questions.length}</span></div>
      <div className="quiz-progress" role="progressbar" aria-label="Tiến độ làm bài" aria-valuemin={0} aria-valuemax={quiz.questions.length} aria-valuenow={Object.keys(answers).length}><div style={{ width: `${Object.keys(answers).length / quiz.questions.length * 100}%` }} /></div>
      <div className="question-stage question-enter" key={question.id}><p className="eyebrow">{questionIndex < quiz.questions.length / 3 ? 'CỨ LÀ CHÍNH MÌNH NHÉ' : questionIndex < quiz.questions.length * 2 / 3 ? 'BẠN ĐANG HIỂU MÌNH HƠN MỘT CHÚT' : 'CHỈ CÒN MỘT VÀI BƯỚC NỮA THÔI'}</p>
        <h1 ref={heading} tabIndex={-1} className="question-heading">{question.text}</h1><p>Điều này giống bạn đến mức nào?</p>
        <div className="choice-grid" role="group" aria-label="Chọn mức độ phù hợp">{choices.map(({ value, label, Icon }) => <button key={value} className={`choice-card ${answers[question.id] === value ? 'selected' : ''}`} aria-pressed={answers[question.id] === value} aria-keyshortcuts={String(value)} disabled={busy} onClick={() => setAnswers(old => ({ ...old, [question.id]: value }))}>
          <span className="choice-shortcut" aria-hidden="true">0{value}</span><span className="choice-icon"><Icon size={31} strokeWidth={1.4} aria-hidden="true" /></span><span>{label}</span>{answers[question.id] === value && <i className="choice-selected-check" aria-hidden="true"><Check size={10} /></i>}
        </button>)}</div>
      </div>
      <div className="quiz-controls"><button className="action-secondary" disabled={busy || questionIndex === 0} onClick={() => setQuestionIndex(i => i - 1)}><ArrowLeft size={15} />Quay lại</button><p className="micro-copy"><Keyboard size={13} />Phím 1–5 để chọn · Enter để xác nhận / nộp bài</p>
        {questionIndex < quiz.questions.length - 1 ? <button className="action-primary" disabled={busy || answers[question.id] === undefined} onClick={() => setQuestionIndex(i => i + 1)}>Câu tiếp theo<ArrowRight size={16} /></button> : <button className="action-primary" disabled={busy || Object.keys(answers).length !== quiz.questions.length} onClick={submit}>{busy ? 'Đang ghép bức tranh…' : 'Khám phá kết quả'}<ArrowRight size={16} /></button>}
      </div><p className="quiz-reassurance"><Heart size={11} />Không cần nghĩ quá lâu. Cảm nhận đầu tiên của bạn cũng rất đáng tin.</p>
    </section>}
  </main>;
}
