import { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, ArrowRight, Check, Gamepad2, Heart, MessageCircle, Palette, Sparkles } from 'lucide-react';
import { motion } from 'framer-motion';
import api from './api.js';
import { applyTheme, resetTheme } from './theme.js';

const MODES = [
  { id: 'GAME', label: 'Game help', icon: Gamepad2, description: 'Ask for a hint, strategy, or rules clarification.' },
  { id: 'CHAT', label: 'Chat draft', icon: MessageCircle, description: 'Find a thoughtful way to say what you mean.' },
  { id: 'THEME', label: 'Create a theme', icon: Palette, description: 'Describe a mood and get a custom color palette.' },
];

export default function CupidPage() {
  const [mode, setMode] = useState('GAME');
  const [prompt, setPrompt] = useState('');
  const [reply, setReply] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const [applied, setApplied] = useState(false);
  const selectedMode = MODES.find((item) => item.id === mode);

  function chooseMode(nextMode) {
    setMode(nextMode);
    setReply(null);
    setError('');
    setApplied(false);
  }

  async function askCupid(event) {
    event.preventDefault();
    setBusy(true);
    setError('');
    setReply(null);
    setApplied(false);
    try {
      const { data } = await api.post('/cupid/assist', { category: mode, prompt: prompt.trim() });
      setReply(data);
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Cupid could not answer just now. Please try again.');
    } finally {
      setBusy(false);
    }
  }

  function useTheme() {
    try {
      applyTheme(reply.theme.colors);
      setApplied(true);
      setError('');
    } catch (themeError) {
      setError(themeError.message);
    }
  }

  return <main className="cupid-page">
    <header className="home-topbar"><BrandLink /><Link className="cupid-back" to="/home"><ArrowLeft size={15} /> Back to your HideOUT</Link></header>
    <section className="cupid-content">
      <div className="home-eyebrow"><Sparkles size={15} /> YOUR CREATIVE COMPANION</div>
      <div className="cupid-heading"><h1>Meet <em>Cupid.</em></h1><p>A little help with your next move, your next message, or a fresh look for your space.</p></div>
      <div className="cupid-modes" role="tablist" aria-label="Choose how Cupid can help">
        {MODES.map(({ id, label, icon: Icon }) => <button key={id} type="button" className={`cupid-mode ${mode === id ? 'selected' : ''}`} role="tab" aria-selected={mode === id} onClick={() => chooseMode(id)}><Icon size={17} /><span>{label}</span></button>)}
      </div>
      <form className="cupid-form" onSubmit={askCupid}>
        <label htmlFor="cupid-prompt">{selectedMode.description}</label>
        <textarea id="cupid-prompt" value={prompt} onChange={(event) => setPrompt(event.target.value)} maxLength={4000} required placeholder={mode === 'GAME' ? 'Tell Cupid which game you are playing and what you would like a hint about…' : mode === 'CHAT' ? 'Write what you want to say or explain the tone you are going for…' : 'Describe the colors, feeling, or place you want your theme to bring to mind…'} />
        <div className="cupid-form-footer"><span>{prompt.length}/4000</span><button className="button button-primary" type="submit" disabled={busy || !prompt.trim()}>{busy ? 'Cupid is thinking…' : 'Ask Cupid'} <ArrowRight size={15} /></button></div>
      </form>
      <p className="cupid-privacy"><Heart size={14} /> Cupid only receives the text you submit here. It cannot see your chat or game, and it never sends a message for you. Your prompt is sent to the configured AI provider and is not stored by HideOUT.</p>
      {error && <div className="form-error cupid-error" role="alert">{error}</div>}
      {reply && <motion.section className="cupid-reply" initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }} aria-live="polite">
        <div className="cupid-reply-label"><Sparkles size={14} /> A note from Cupid</div>
        <p>{reply.reply}</p>
        {reply.theme && <div className="theme-result"><div className="theme-result-heading"><div><h2>{reply.theme.name}</h2><p>{reply.theme.description}</p></div><div className="theme-swatches">{Object.entries(reply.theme.colors).map(([name, color]) => <span key={name} title={`${name}: ${color}`} style={{ backgroundColor: color }} />)}</div></div><button className="button button-outline" onClick={useTheme}>{applied ? <><Check size={15} /> Theme applied</> : 'Use this theme'}</button>{applied && <button className="button button-text theme-reset" onClick={() => { resetTheme(); setApplied(false); }}>Return to Midnight Sanctuary</button>}</div>}
      </motion.section>}
    </section>
  </main>;
}

function BrandLink() {
  return <Link className="brand brand-compact" to="/home"><span className="brand-mark"><Heart size={16} strokeWidth={1.7} /></span><span>hideout<span className="brand-light">-connect</span></span></Link>;
}
