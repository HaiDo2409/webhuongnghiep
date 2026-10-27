import { ROUTES } from '@/lib/routes';

export function loginRedirectTarget(requested: string | null): string {
  if (!requested?.startsWith('/') || requested.startsWith('//') || /[\\\s]/.test(requested)) {
    return ROUTES.DASHBOARD;
  }
  const pathname = requested.split(/[?#]/, 1)[0];
  return pathname.startsWith('/login') ? ROUTES.DASHBOARD : requested;
}
