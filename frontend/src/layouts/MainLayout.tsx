import { Dialog as DialogPrimitive } from 'radix-ui';
import { QuestionBox } from '@/features/feedback/QuestionBox';
import { DataNotice } from '@/components/DataNotice';
import { useEffect, useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useSearchParams } from 'react-router-dom';
import { Bot, MessageCircle, ArrowUpRight, Compass, Heart, Menu, X, UserRound, LogOut, LayoutDashboard, ShieldCheck, KeyRound } from 'lucide-react';
import { useAuth } from '@/contexts/AuthContext';
import { useBackend } from '@/lib/runtime';
import { SITE_NAME } from '@/lib/brand';
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuSeparator, DropdownMenuTrigger } from '@/components/ui/dropdown-menu';
import './design.css';
import './compass.css';
import './journey.css';

const links = [
  { to: '/', label: 'Trang chủ' },
  { to: '/nganh-nghe', label: 'Ngành nghề' },
  { to: '/truong', label: 'Trường' },
  { to: '/trac-nghiem', label: 'Trắc nghiệm' },
  { to: '/xet-tuyen', label: 'Tra điểm' },
  { to: '/ban-tin', label: 'Bản tin' },
  { to: '/cha-me', label: 'Cha mẹ' },
];
export function MainLayout() {
  const auth = useAuth();
  const location = useLocation();
  const [searchParams, setSearchParams] = useSearchParams();
  const chatRequested = searchParams.get('chat') === 'hoi-dap';
  const [mobileOpen, setMobileOpen] = useState(false);
  const isAdmin = !!auth?.isAuthenticated && auth.user.roles.includes('ADMIN');
  const [chatOpen, setChatOpen] = useState(false);
  const [chatVisited, setChatVisited] = useState(false);
  const [supportOpen, setSupportOpen] = useState(false);
  const [chatbotNotice, setChatbotNotice] = useState(false);
  const chatVisible = chatOpen || chatRequested;
  function changeChatOpen(open:boolean) {
    setChatVisited(true);
    setChatOpen(open);
    if (chatRequested) {
      const next = new URLSearchParams(searchParams);
      next.delete('chat');
      setSearchParams(next, { replace: true });
    }
  }
  const isQuiz = location.pathname === '/trac-nghiem';
  useEffect(() => {
    const anchor = location.hash ? document.getElementById(location.hash.slice(1)) : null;
    if (anchor) anchor.scrollIntoView({ behavior: 'instant', block: 'start' });
    else window.scrollTo({ top: 0, behavior: 'instant' });
  }, [location.pathname, location.hash]);
  return <div className="site-shell">
    <a className="skip-link" href="#main-content">Đến nội dung chính</a>
    <header className="site-header">
      <div className="site-nav">
        <Link to="/" className="brand" aria-label={`${SITE_NAME} — Trang chủ`} onClick={() => setMobileOpen(false)}><span className="brand-symbol"><Compass size={25} strokeWidth={1.6} /></span><span className="brand-name">{SITE_NAME}<small>CHUYÊN BIÊN HÒA</small></span></Link>
        <nav className="desktop-nav" aria-label="Điều hướng chính">{links.map(link => <NavLink end={link.to === '/'} key={link.to} to={link.to} className={({ isActive }) => isActive ? 'nav-link is-active' : 'nav-link'}>{link.label}</NavLink>)}</nav>
        <div className="nav-actions">
          <Link className="icon-button saved-link" to="/yeu-thich" aria-label="Danh sách đã lưu"><Heart size={19} strokeWidth={1.6} /></Link>
          {auth?.isAuthenticated ? <DropdownMenu><DropdownMenuTrigger asChild><button className="account-button" aria-label="Mở menu tài khoản"><UserRound size={17} /><span>{auth.user.displayName || 'Tài khoản'}</span></button></DropdownMenuTrigger><DropdownMenuContent align="end" className="account-menu">
            <DropdownMenuItem asChild><Link to="/dashboard"><LayoutDashboard size={16} />Hồ sơ</Link></DropdownMenuItem>
            <DropdownMenuItem asChild><Link to="/ket-qua">Kết quả của em</Link></DropdownMenuItem>
            {auth.user.roles.some(r => ['ADMIN', 'TEACHER'].includes(r)) && <DropdownMenuItem asChild><Link to="/giao-vien">Lớp học & kết quả</Link></DropdownMenuItem>}
            {(auth.user.permissions & 1n) === 1n && <DropdownMenuItem asChild><Link to="/admin"><ShieldCheck size={16} />Quản trị nội dung</Link></DropdownMenuItem>}
            {useBackend && <DropdownMenuItem asChild><Link to="/tai-khoan/doi-mat-khau"><KeyRound size={16} />Đổi mật khẩu</Link></DropdownMenuItem>}
            <DropdownMenuSeparator /><DropdownMenuItem onSelect={() => { void auth.logout(); }}><LogOut size={16} />Đăng xuất</DropdownMenuItem>
          </DropdownMenuContent></DropdownMenu> : <Link className="nav-login" to="/login">Đăng nhập<ArrowUpRight size={15} /></Link>}
          <button className="icon-button mobile-menu-button" aria-label={mobileOpen ? 'Đóng menu' : 'Mở menu'} aria-expanded={mobileOpen} aria-controls="mobile-navigation" onClick={() => setMobileOpen(v => !v)}>{mobileOpen ? <X size={22} /> : <Menu size={22} />}</button>
        </div>
      </div>
      {mobileOpen && <nav className="mobile-navigation" id="mobile-navigation" aria-label="Điều hướng trên điện thoại">{links.map(link => <NavLink key={link.to} to={link.to} onClick={() => setMobileOpen(false)}>{link.label}<ArrowUpRight size={16} /></NavLink>)}<Link to="/yeu-thich" onClick={() => setMobileOpen(false)}>Danh sách đã lưu<Heart size={16} /></Link></nav>}
    </header>
    {!useBackend && <div className="demo-notice">Bạn đang khám phá bản demo với dữ liệu tham khảo.</div>}
    <div className="support-launcher">
      {chatbotNotice && <div className="support-notice" role="status"><Bot size={20}/><span>Chatbot<br/><strong>Đang phát triển</strong></span><button type="button" aria-label="Đóng thông báo Chatbot" onClick={()=>setChatbotNotice(false)}><X size={18}/></button></div>}
      <DropdownMenu open={supportOpen} onOpenChange={setSupportOpen}>
        <DropdownMenuTrigger asChild><button type="button" className="support-toggle" aria-label="Mở hỗ trợ: Hỏi đáp và Chatbot">{supportOpen?<X size={24}/>:<MessageCircle size={25}/>}</button></DropdownMenuTrigger>
        <DropdownMenuContent side="top" align="end" sideOffset={12} className="support-options">
          <DropdownMenuItem onSelect={()=>{setChatVisited(true);setChatOpen(true);setChatbotNotice(false);}}><span className="support-option-icon"><MessageCircle size={22}/></span>Hỏi đáp</DropdownMenuItem>
          <DropdownMenuItem onSelect={()=>setChatbotNotice(true)}><span className="support-option-icon"><Bot size={22}/></span>Chatbot</DropdownMenuItem>
        </DropdownMenuContent>
      </DropdownMenu>
    </div>
    <DialogPrimitive.Root open={chatVisible} onOpenChange={changeChatOpen} modal={false}>
      {(chatVisited||chatRequested)&&<DialogPrimitive.Portal forceMount><DialogPrimitive.Content forceMount className="support-chat-window" aria-describedby={undefined} onInteractOutside={e=>e.preventDefault()}>
        <header className="support-chat-heading"><DialogPrimitive.Title>Hỏi đáp</DialogPrimitive.Title><DialogPrimitive.Close aria-label="Thu gọn hộp chat"><X size={20}/></DialogPrimitive.Close></header>
        <QuestionBox key={auth?.isAuthenticated?auth.user.id:'guest'} admin={isAdmin} active={chatVisible}/>
      </DialogPrimitive.Content></DialogPrimitive.Portal>}
    </DialogPrimitive.Root>
    <div id="main-content" className="site-content"><Outlet /></div>
    {!isQuiz && <footer className="site-footer"><div className="footer-inner"><div><Link className="footer-brand" to="/">Một chút hiểu mình.<br /><span>Nhiều hơn một hướng đi.</span></Link><p>Đồng hành cùng học sinh THPT Chuyên Biên Hòa.</p></div><nav aria-label="Liên kết cuối trang"><Link to="/cha-me">Cha mẹ đồng hành<ArrowUpRight size={15}/></Link><Link to="/ket-qua">Kết quả của em<ArrowUpRight size={15}/></Link><Link to="/du-lieu-ca-nhan">Dữ liệu cá nhân<ArrowUpRight size={15}/></Link><Link to="/trac-nghiem">Khám phá bản thân<ArrowUpRight size={15} /></Link><Link to="/truong">Tìm ngành & trường<ArrowUpRight size={15} /></Link><Link to="/yeu-thich">Những điều đã lưu<ArrowUpRight size={15} /></Link></nav></div><div className="footer-data-notice"><DataNotice/></div><div className="footer-bottom"><span>© {new Date().getFullYear()} {SITE_NAME} · Chuyên Biên Hòa</span><span>Từng bước nhỏ, đến tương lai của bạn.</span></div></footer>}
  </div>;
}
