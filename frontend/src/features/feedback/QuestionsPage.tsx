import { Navigate } from 'react-router-dom';

// Keep old bookmarks and login redirects working without a separate chat page.
export function QuestionsPage({admin=false}:{admin?:boolean}) {
  return <Navigate replace to={admin?'/admin?tab=questions&chat=hoi-dap':'/?chat=hoi-dap'}/>;
}
