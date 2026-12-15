import { Navigate, Outlet, useSearchParams } from 'react-router-dom';
import { Loader2 } from 'lucide-react';
import { useAuth } from '@/contexts/AuthContext';
import { loginRedirectTarget } from '@/lib/login-redirect';

export function GuestRoute() {
  const auth = useAuth();
  const [params] = useSearchParams();

  if (auth === null) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-background">
        <Loader2 className="h-8 w-8 animate-spin text-primary" />
      </div>
    );
  }

  if (auth.isAuthenticated) {
    return <Navigate to={loginRedirectTarget(params.get('redirect'))} replace />;
  }

  return <Outlet />;
}
