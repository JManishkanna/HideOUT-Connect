import { useEffect, useState } from 'react';
import { Link, Navigate, Route, Routes, useNavigate } from 'react-router-dom';
import { ArrowRight, Heart, LockKeyhole, LogOut, Menu, MessageCircle, Plus, ShieldCheck, Sparkles, X } from 'lucide-react';
import { AnimatePresence, motion } from 'framer-motion';
import api from './api.js';
import { useAuthStore } from './store/auth.js';
import CupidPage from './CupidPage.jsx';
import { restoreTheme } from './theme.js';
import ChatPage from './ChatPage.jsx';

function App() {
  const { accessToken, user, couple, ready, setSession, setReady, clearSession, setPresenceError } = useAuthStore();
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    restoreTheme();
    api.post('/auth/refresh')
      .then(({ data }) => setSession(data))
      .catch(() => setReady());
  }, [setReady, setSession]);

  useEffect(() => {
    if (!accessToken) return undefined;
    let sending = false;
    const heartbeat = () => {
      if (document.visibilityState === 'hidden' || sending) return;
      sending = true;
      api.post('/presence/heartbeat')
        .then(() => setPresenceError(null))
        .catch(() => setPresenceError('Your online status could not be refreshed. Check your connection.'))
        .finally(() => { sending = false; });
    };
    heartbeat();
    const timer = window.setInterval(heartbeat, 15000);
    document.addEventListener('visibilitychange', heartbeat);
    return () => {
      window.clearInterval(timer);
      document.removeEventListener('visibilitychange', heartbeat);
    };
  }, [accessToken, setPresenceError]);

  async function submitAuth(path, payload) {
    setBusy(true);
    setError('');
    try {
      const { data } = await api.post(path, payload);
      setSession(data);
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'We could not complete that request. Please try again.');
    } finally {
      setBusy(false);
    }
  }

  async function logout() {
    try {
      await api.post('/auth/logout');
    } finally {
      clearSession();
    }
  }

  if (!ready) return <div className="loading-screen"><span className="brand-mark"><Heart size={20} /></span><span>Opening your HideOUT…</span></div>;

  return (
    <Routes>
      <Route path="/" element={accessToken ? <Navigate to="/home" replace /> : <Landing />} />
      <Route path="/login" element={accessToken ? <Navigate to="/home" replace /> : <AuthPage mode="login" onSubmit={submitAuth} error={error} busy={busy} />} />
      <Route path="/register" element={accessToken ? <Navigate to="/home" replace /> : <AuthPage mode="register" onSubmit={submitAuth} error={error} busy={busy} />} />
      <Route path="/invite/:token" element={accessToken ? <Navigate to="/home" replace /> : <AuthPage mode="invite" onSubmit={submitAuth} error={error} busy={busy} />} />
      <Route path="/home" element={accessToken ? <Home user={user} couple={couple} onLogout={logout} /> : <Navigate to="/login" replace />} />
      <Route path="/cupid" element={accessToken ? <CupidPage /> : <Navigate to="/login" replace />} />
      <Route path="/chat" element={accessToken ? <ChatPage /> : <Navigate to="/login" replace />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

function Brand({ compact = false }) {
  return <Link className={`brand ${compact ? 'brand-compact' : ''}`} to="/"><span className="brand-mark"><Heart size={18} strokeWidth={1.7} /></span><span>hideout<span className="brand-light">-connect</span></span></Link>;
}

function Landing() {
  const [menuOpen, setMenuOpen] = useState(false);
  return (
    <main className="landing text-ivory">
      <header className="topbar"><Brand /><nav className="desktop-nav"><a href="#why">The idea</a><Link to="/login">Sign in</Link><Link className="button button-outline" to="/register">Create your space <ArrowRight size={15} /></Link></nav><button className="icon-button mobile-menu" onClick={() => setMenuOpen(!menuOpen)} aria-label={menuOpen ? 'Close menu' : 'Open menu'}>{menuOpen ? <X /> : <Menu />}</button></header>
      {menuOpen && <nav className="mobile-nav"><a href="#why" onClick={() => setMenuOpen(false)}>The idea</a><Link to="/login">Sign in</Link><Link to="/register">Create your space</Link></nav>}
      <section className="hero">
        <div className="hero-copy">
          <div className="eyebrow"><span className="eyebrow-line" /> A quieter kind of connection</div>
          <h1>Your world.<br /><em>Your person.</em><br />Your HideOUT.</h1>
          <p className="hero-description">A little place on the internet that belongs to two. Made for the everyday things that become your favorite memories.</p>
          <div className="hero-actions"><Link className="button button-primary" to="/register">Create your private space <ArrowRight size={16} /></Link><Link className="button button-text" to="/login">Already have an invitation? <span>Sign in</span></Link></div>
          <div className="privacy-note"><LockKeyhole size={14} /> Private by design. Just the two of you.</div>
        </div>
        <div className="hero-art" aria-label="A softly lit private place for two">
          <div className="art-halo" />
          <div className="art-window"><div className="window-light" /><div className="window-frame"><span /><span /></div></div>
          <div className="art-plant plant-left"><i /><i /><i /><b /></div><div className="art-plant plant-right"><i /><i /><i /><b /></div>
          <div className="art-caption"><span className="caption-dot" /> YOUR OWN LITTLE PLACE <span>01 / 02</span></div>
          <div className="art-note"><Heart size={15} fill="currentColor" /><span>Only you two, here.</span></div>
        </div>
      </section>
      <section className="manifesto" id="why"><div className="manifesto-label">A space for two</div><div className="manifesto-content"><h2>Not another feed.<br /><em>A place to come back to.</em></h2><p>Keep your conversations, small rituals, plans, and favorite moments close — gathered in a private space you build together, at your own pace.</p></div><div className="manifesto-mark"><Heart size={25} strokeWidth={1.3} /></div></section>
      <footer className="footer"><Brand compact /><span>Made for two, and only two.</span><span>© {new Date().getFullYear()} HideOUT-connect</span></footer>
    </main>
  );
}

function AuthPage({ mode, onSubmit, error, busy }) {
  const navigate = useNavigate();
  const isLogin = mode === 'login';
  const inviteToken = mode === 'invite' ? window.location.pathname.split('/').pop() : '';
  const [form, setForm] = useState({ name: '', email: '', password: '' });
  const [inviteInfo, setInviteInfo] = useState({ loading: mode === 'invite', valid: false, message: '' });
  const [localError, setLocalError] = useState('');

  useEffect(() => {
    if (mode !== 'invite') return;
    api.get(`/invitations/${encodeURIComponent(inviteToken)}/validate`)
      .then(({ data }) => setInviteInfo({ loading: false, valid: true, message: data.message || 'You have a place waiting in a private HideOUT.' }))
      .catch((requestError) => setInviteInfo({ loading: false, valid: false, message: requestError.response?.data?.message || 'This invitation is no longer available.' }));
  }, [inviteToken, mode]);

  async function handleSubmit(event) {
    event.preventDefault();
    setLocalError('');
    if (form.password.length < 12) {
      setLocalError('Choose a password with at least 12 characters.');
      return;
    }
    const payload = { name: form.name, email: form.email, password: form.password };
    if (mode === 'invite') payload.token = inviteToken;
    const path = isLogin ? '/auth/login' : mode === 'invite' ? '/invitations/accept' : '/auth/register';
    await onSubmit(path, payload);
    if (useAuthStore.getState().accessToken) navigate('/home');
  }

  return <main className="auth-page"><Link to="/" className="auth-back">← Back to HideOUT</Link><motion.section className="auth-panel" initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }}><Brand /><div className="auth-intro"><div className="eyebrow">{mode === 'invite' ? 'A place is waiting' : isLogin ? 'Welcome back' : 'Begin with the two of you'}</div><h1>{mode === 'invite' ? <>Come on <em>in.</em></> : isLogin ? <>Your HideOUT<br /><em>missed you.</em></> : <>Make a little<br /><em>room for two.</em></>}</h1><p>{mode === 'invite' ? inviteInfo.message : isLogin ? 'Sign in to return to your shared space.' : 'The first account creates your private space. Your person joins by invitation.'}</p></div>
    {mode === 'invite' && inviteInfo.loading ? <div className="form-message">Checking your invitation…</div> : mode === 'invite' && !inviteInfo.valid ? <div className="form-error">{inviteInfo.message}<div><Link to="/" className="text-link">Return home</Link></div></div> : <form className="auth-form" onSubmit={handleSubmit} noValidate>
      {!isLogin && <label>Your name<input autoComplete="name" required maxLength={80} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></label>}
      <label>Email address<input type="email" autoComplete="email" required maxLength={254} value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></label>
      <label>Password<input type="password" autoComplete={isLogin ? 'current-password' : 'new-password'} required minLength={12} value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} /><small>{isLogin ? ' ' : 'At least 12 characters.'}</small></label>
      {(localError || error) && <div className="form-error" role="alert">{localError || error}</div>}
      <button className="button button-primary form-submit" type="submit" disabled={busy}>{busy ? 'One moment…' : isLogin ? 'Sign in' : mode === 'invite' ? 'Join your HideOUT' : 'Create your space'} <ArrowRight size={16} /></button>
    </form>}
    <div className="auth-switch">{isLogin ? <>New here? <Link to="/register">Create your space</Link></> : <>Already have an account? <Link to="/login">Sign in</Link></>}</div><div className="auth-secure"><ShieldCheck size={14} /> Your space is private and invitation-only.</div>
  </motion.section></main>;
}

function Home({ user, couple, onLogout }) {
  const [invite, setInvite] = useState(null);
  const [inviteError, setInviteError] = useState('');
  const [loadingInvite, setLoadingInvite] = useState(false);
  async function createInvite() {
    setLoadingInvite(true);
    setInviteError('');
    try {
      const { data } = await api.post('/invitations');
      setInvite(data);
    } catch (requestError) {
      setInviteError(requestError.response?.data?.message || 'Could not create an invitation.');
    } finally {
      setLoadingInvite(false);
    }
  }
  async function copyInvite() {
    if (!invite?.url) return;
    try {
      await navigator.clipboard.writeText(invite.url);
      setInvite({ ...invite, copied: true });
    } catch {
      setInviteError('Clipboard access is unavailable. You can copy the invitation URL from the field.');
    }
  }
  return <main className="home-shell"><header className="home-topbar"><Brand compact /><nav className="home-nav"><Link to="/chat"><MessageCircle size={15} /> Chat</Link><Link to="/cupid"><Sparkles size={15} /> Cupid</Link></nav><div className="home-user"><span>{user?.name?.slice(0, 1).toUpperCase()}</span><strong>{user?.name}</strong><button className="icon-button" onClick={onLogout} aria-label="Sign out"><LogOut size={17} /></button></div></header>
    <section className="home-content"><div className="home-eyebrow"><Sparkles size={15} /> YOUR PRIVATE SPACE</div><h1>Welcome to your<br /><em>little somewhere.</em></h1><p className="home-welcome">This is the beginning of something that belongs to both of you.</p>
      <div className="space-card"><div className="space-icon"><Heart size={21} /></div><div className="space-details"><span className="space-kicker">YOUR HIDEOUT</span><h2>{couple?.name || 'A space for two'}</h2><p>{couple?.memberCount === 2 ? 'The two of you are together here.' : 'Your space is ready. Invite your person to make it yours.'}</p></div><div className="space-status"><span /> PRIVATE</div></div>
      {couple?.memberCount === 1 && <section className="invite-card"><div className="invite-copy"><div className="eyebrow"><span className="eyebrow-line" /> The next little step</div><h2>Invite your <em>person.</em></h2><p>Your invitation is private, can only be used once, and expires in seven days.</p>{invite && <div className="invite-url"><input aria-label="Invitation URL" readOnly value={invite.url} /><button className="button button-outline" onClick={copyInvite}>{invite.copied ? 'Copied' : 'Copy link'}</button></div>}{inviteError && <p className="form-error" role="alert">{inviteError}</p>}</div><button className="button button-primary" onClick={createInvite} disabled={loadingInvite}>{invite ? 'Create another invitation' : loadingInvite ? 'Preparing…' : 'Create invitation'} <Plus size={16} /></button></section>}
      {couple?.memberCount === 2 && <div className="together-card"><div className="together-heart"><Heart size={20} /></div><div><h2>Your HideOUT is yours now.</h2><p>A calm place for the little moments. More of your shared world is on its way.</p></div></div>}
      <Link to="/cupid" className="cupid-home-card"><span className="cupid-home-icon"><Sparkles size={18} /></span><span><strong>Need a little inspiration?</strong><small>Ask Cupid for game hints, chat drafts, or a theme made for you.</small></span><ArrowRight size={16} /></Link>
      <div className="home-footnote"><LockKeyhole size={14} /> Only the two invited members can access this space.</div>
    </section>
  </main>;
}

export default App;
