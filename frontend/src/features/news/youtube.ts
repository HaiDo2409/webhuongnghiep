export function youtubeId(value?: string): string | null {
  if (!value || value.length > 2000) return null;
  try {
    const url = new URL(value.trim());
    if (url.protocol !== 'https:' || url.username || url.password || url.port) return null;
    const host = url.hostname.toLowerCase();
    let id: string | null = null;
    if (['youtu.be', 'www.youtu.be'].includes(host)) id = url.pathname.slice(1);
    else if (['youtube.com', 'www.youtube.com', 'm.youtube.com', 'youtube-nocookie.com', 'www.youtube-nocookie.com'].includes(host)) {
      if (url.pathname === '/watch' && !host.includes('nocookie')) {
        if (url.searchParams.getAll('v').length !== 1) return null;
        id = url.searchParams.get('v');
      } else if (url.pathname.startsWith('/embed/')) id = url.pathname.slice(7);
      else if (url.pathname.startsWith('/shorts/') && !host.includes('nocookie')) id = url.pathname.slice(8);
    }
    return id && /^[A-Za-z0-9_-]{11}$/.test(id) ? id : null;
  } catch { return null; }
}

export function videoLink(value?: string): string | null {
  if (!value || value.length > 2000) return null;
  try {
    const url = new URL(value.trim());
    return ['http:', 'https:'].includes(url.protocol) && url.hostname && !url.username && !url.password ? url.href : null;
  } catch { return null; }
}
