import { useState, useRef, useEffect } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';

const NAV = [
  { to: '/', text: '首 页' },
  { to: '/resources', text: '资源中心' },
  { to: '/works', text: '作品展示' },
  { to: '/competition', text: '竞赛活动' },
  { to: '/ppt-designer', text: 'AI PPT 设计' },
];

export default function Header() {
  const { user, logout } = useAuth();
  const { toast } = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const [searchQ, setSearchQ] = useState('');
  const [showLogin, setShowLogin] = useState(false);
  const [showReg, setShowReg] = useState(false);
  const [showForgot, setShowForgot] = useState(false);

  const doLogout = () => { logout(); toast('ok', '已退出登录'); navigate('/'); };

  return (
    <>
      {/* ===== TOP BAR ===== */}
      <div className="bg-[#F0F1F5] border-b border-border h-9 leading-9 text-xs text-text-secondary flex justify-between px-4 md:px-10">
        <span>🏫 北京数字艺术与教育技术学院 · 教学资源平台</span>
        <span className="flex items-center gap-2 text-xs">
          {user ? (
            <>
              <span>👤 {user.nickname || user.username} ({user.role === 'ADMIN' ? '管理员' : user.role === 'TEACHER' ? '教师' : '学生'})</span>
              <button onClick={doLogout} className="text-red cursor-pointer bg-transparent border-none font-inherit text-xs hover:underline ml-3">退出登录</button>
            </>
          ) : (
            <span>欢迎访问教学资源平台</span>
          )}
        </span>
      </div>

      {/* ===== LOGO BAR ===== */}
      <div className="bg-white py-3 px-4 md:px-10 flex items-center justify-between border-b border-border flex-wrap gap-3">
        <Link to="/" className="flex items-center gap-3.5 no-underline">
          <div className="w-[46px] h-[46px] rounded-[10px] flex items-center justify-center text-[22px] text-white shadow-[0_3px_10px_rgba(26,86,165,0.25)]" style={{ background: 'linear-gradient(135deg, #1A56A5, #2B6EC9)' }}>📚</div>
          <div>
            <h1 className="text-xl font-bold text-primary tracking-[2px] leading-tight">教学资源平台</h1>
            <div className="text-[11px] text-text-light tracking-[1px] font-normal">TEACHING RESOURCE PLATFORM</div>
          </div>
        </Link>
        <div className="flex items-center gap-3">
          <div className="flex border-2 border-primary rounded overflow-hidden max-w-[380px]">
            <input
              type="text" value={searchQ} onChange={(e) => setSearchQ(e.target.value)}
              placeholder="搜索课程、课件、视频、文档…" className="flex-1 h-10 px-3.5 border-none outline-none text-sm"
              onKeyDown={(e) => { if (e.key === 'Enter' && searchQ.trim()) navigate(`/search?q=${encodeURIComponent(searchQ.trim())}`); }}
            />
            <button onClick={() => { if (searchQ.trim()) navigate(`/search?q=${encodeURIComponent(searchQ.trim())}`); }}
              className="w-[90px] bg-primary text-white border-none text-[15px] font-semibold cursor-pointer tracking-[1px] hover:bg-primary-dark">🔍 搜索</button>
          </div>
          <Link to="/upload" className="py-2.5 px-[22px] bg-red text-white rounded text-sm font-semibold flex items-center gap-1.5 hover:bg-[#A01020] transition-all whitespace-nowrap">📤 上传资源</Link>
        </div>
      </div>

      {/* ===== MAIN NAV ===== */}
      <nav className="bg-primary px-4 md:px-10 flex items-center justify-between shadow-[0_2px_6px_rgba(0,0,0,0.12)]">
        <div className="flex">
          {NAV.map((n) => {
            const active = n.to === '/' ? location.pathname === '/' : location.pathname.startsWith(n.to);
            return (
              <Link key={n.to} to={n.to}
                className={`block py-3.5 px-5 md:px-7 text-[15px] font-medium text-white/90 tracking-[1px] transition-all relative
                  hover:text-white hover:bg-white/[0.08] ${active ? 'text-white bg-white/[0.12] font-bold' : ''}`}
              >
                {n.text}
                {active && <span className="absolute bottom-0 left-1/2 -translate-x-1/2 w-[30px] h-[3px] bg-gold rounded-t-sm" />}
              </Link>
            );
          })}
        </div>
        <div className="flex gap-2.5 items-center">
          {user ? (
            <div className="relative group hidden md:block">
              <button className="py-2 px-4 bg-white/[0.12] text-white border border-white/20 rounded text-[13px] cursor-pointer flex items-center gap-1.5">
                👤 {user.nickname || user.username} ▼
              </button>
              <div className="absolute top-full right-0 bg-white border border-border rounded shadow-[0_6px_24px_rgba(0,0,0,0.12)] min-w-[140px] z-50 hidden group-hover:block">
                <Link to="/profile" className="block px-[18px] py-2.5 text-[13px] text-text hover:bg-primary-light hover:text-primary">个人主页</Link>
                {user.role === 'ADMIN' && <Link to="/admin/dashboard" className="block px-[18px] py-2.5 text-[13px] text-text hover:bg-primary-light hover:text-primary">管理后台</Link>}
                <button onClick={doLogout} className="w-full text-left px-[18px] py-2.5 text-[13px] text-red hover:bg-red-light border-none bg-transparent cursor-pointer">退出登录</button>
              </div>
            </div>
          ) : (
            <>
              <button onClick={() => setShowLogin(true)} className="py-[7px] px-5 rounded bg-white/[0.12] text-white border border-white/20 text-[13px] font-semibold cursor-pointer hover:bg-white/20">登 录</button>
              <button onClick={() => setShowReg(true)} className="py-[7px] px-5 rounded bg-red text-white text-[13px] font-semibold cursor-pointer hover:bg-[#A01020]">注 册</button>
            </>
          )}
        </div>
      </nav>

      {/* Auth modals */}
      {showLogin && <LoginModal onClose={() => setShowLogin(false)} onSwitchReg={() => { setShowLogin(false); setShowReg(true); }} onForgot={() => { setShowLogin(false); setShowForgot(true); }} />}
      {showReg && <RegisterModal onClose={() => setShowReg(false)} onSwitchLogin={() => { setShowReg(false); setShowLogin(true); }} />}
      {showForgot && <ForgotModal onClose={() => setShowForgot(false)} />}
    </>
  );
}

// ===== Login Modal =====
function LoginModal({ onClose, onSwitchReg, onForgot }: { onClose: () => void; onSwitchReg: () => void; onForgot: () => void }) {
  const { login } = useAuth();
  const { toast } = useToast();
  const [u, setU] = useState(''); const [p, setP] = useState(''); const [pwVis, setPwVis] = useState(false);
  const [loading, setLoading] = useState(false);
  const handle = async (e: React.FormEvent) => { e.preventDefault(); setLoading(true);
    try { await login(u.trim(), p); toast('ok', '登录成功！'); onClose(); } catch (err: any) { toast('err', err?.message || '登录失败'); } finally { setLoading(false); }
  };
  return (
    <div className="modal-overlay" onClick={(e) => { if (e.target === e.currentTarget) onClose(); }}>
      <div className="modal-dialog">
        <button className="modal-close" onClick={onClose}>✕</button>
        <h3>用户登录</h3>
        <form onSubmit={handle}>
          <div className="fld"><label>用户名</label><input value={u} onChange={(e) => setU(e.target.value)} placeholder="请输入用户名" /></div>
          <div className="fld pw-row relative">
            <label>密码</label>
            <input type={pwVis ? 'text' : 'password'} value={p} onChange={(e) => setP(e.target.value)} placeholder="请输入密码" />
            <button type="button" onClick={() => setPwVis(!pwVis)} className="absolute right-2 top-1/2 -translate-y-1/2 bg-transparent border-none cursor-pointer text-base text-text-light">{pwVis ? '🙈' : '👁'}</button>
          </div>
          <button type="submit" disabled={loading} className="btn btn-fill w-full h-11 mt-2">{loading ? '登录中...' : '登 录'}</button>
        </form>
        <div className="text-center mt-5 text-[13px] text-text-light">
          <a onClick={onForgot} className="text-primary font-semibold cursor-pointer hover:underline">忘记密码?</a>
          <span className="mx-2">|</span>
          <span>还没有账号？<a onClick={onSwitchReg} className="text-primary font-semibold cursor-pointer hover:underline">去注册</a></span>
        </div>
      </div>
    </div>
  );
}

// ===== Register Modal =====
function RegisterModal({ onClose, onSwitchLogin }: { onClose: () => void; onSwitchLogin: () => void }) {
  const { register } = useAuth(); const { toast } = useToast();
  const [f, setF] = useState({ username: '', password: '', confirmPw: '', nickname: '', email: '', role: 'STUDENT' });
  const [loading, setLoading] = useState(false);
  const [pwStr, setPwStr] = useState(0);
  const checkPw = (pw: string) => { let s = 0; if (pw.length >= 6) s++; if (pw.length >= 8) s++; if (/[A-Z]/.test(pw) && /[a-z]/.test(pw)) s++; if (/\d/.test(pw)) s++; setPwStr(s); };
  const handle = async (e: React.FormEvent) => { e.preventDefault();
    if (f.password !== f.confirmPw) { toast('err', '两次密码不一致'); return; }
    setLoading(true);
    try { await register(f); toast('ok', '注册成功！'); onClose(); } catch (err: any) { toast('err', err?.message || '注册失败'); } finally { setLoading(false); }
  };
  const cs = ['#C41230','#E6781B','#D4A017','#3C9D4E'];
  return (
    <div className="modal-overlay" onClick={(e) => { if (e.target === e.currentTarget) onClose(); }}>
      <div className="modal-dialog">
        <button className="modal-close" onClick={onClose}>✕</button>
        <h3>创建账号</h3>
        <form onSubmit={handle}>
          <div className="fld"><label>用户名 <span className="req">*</span></label><input value={f.username} onChange={(e) => setF({ ...f, username: e.target.value })} placeholder="请输入用户名" /></div>
          <div className="fld"><label>昵称</label><input value={f.nickname} onChange={(e) => setF({ ...f, nickname: e.target.value })} placeholder="请输入显示昵称" /></div>
          <div className="fld"><label>邮箱 <span className="req">*</span></label><input type="email" value={f.email} onChange={(e) => setF({ ...f, email: e.target.value })} placeholder="用于找回密码" /></div>
          <div className="fld"><label>角色</label><select value={f.role} onChange={(e) => setF({ ...f, role: e.target.value })}><option value="STUDENT">学生</option><option value="TEACHER">教师</option><option value="JUDGE">评委</option></select></div>
          <div className="fld pw-row relative">
            <label>密码 <span className="req">*</span></label>
            <input type="password" value={f.password} onChange={(e) => { setF({ ...f, password: e.target.value }); checkPw(e.target.value); }} placeholder="至少6位密码" />
          </div>
          <div className="flex gap-[3px] mt-1">{Array.from({ length: 4 }).map((_, i) => <div key={i} className="flex-1 h-[3px] rounded-sm" style={{ background: i < pwStr ? cs[pwStr - 1] : 'var(--border)' }} />)}</div>
          <div className="fld"><label>确认密码 <span className="req">*</span></label><input type="password" value={f.confirmPw} onChange={(e) => setF({ ...f, confirmPw: e.target.value })} placeholder="再次输入密码" /></div>
          <button type="submit" disabled={loading} className="btn btn-fill w-full h-11 mt-2">{loading ? '注册中...' : '注 册'}</button>
        </form>
        <div className="text-center mt-5 text-[13px] text-text-light">
          已有账号？<a onClick={onSwitchLogin} className="text-primary font-semibold cursor-pointer hover:underline">去登录</a>
        </div>
      </div>
    </div>
  );
}

// ===== Forgot Password Modal =====
function ForgotModal({ onClose }: { onClose: () => void }) {
  const { toast } = useToast();
  const [email, setEmail] = useState('');
  const [loading, setLoading] = useState(false);
  const handle = async (e: React.FormEvent) => { e.preventDefault(); setLoading(true);
    try { await authApi.forgotPassword(email.trim()); toast('ok', '重置邮件已发送'); onClose(); } catch (err: any) { toast('err', err?.message || '发送失败'); } finally { setLoading(false); }
  };
  return (
    <div className="modal-overlay" onClick={(e) => { if (e.target === e.currentTarget) onClose(); }}>
      <div className="modal-dialog">
        <button className="modal-close" onClick={onClose}>✕</button>
        <h3>找回密码</h3>
        <form onSubmit={handle}>
          <div className="fld"><label>注册邮箱</label><input type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="请输入注册时使用的邮箱" /></div>
          <button type="submit" disabled={loading} className="btn btn-fill w-full h-11 mt-2">{loading ? '发送中...' : '发送重置邮件'}</button>
        </form>
      </div>
    </div>
  );
}

import { authApi } from '@/services/auth';
