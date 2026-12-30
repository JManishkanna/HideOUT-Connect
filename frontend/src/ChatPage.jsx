import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, Heart, ImagePlus, Mic, MicOff, Send, Trash2 } from 'lucide-react';
import api from './api.js';
import { useAuthStore } from './store/auth.js';

const MESSAGE_POLL_MS = 4000;
const SETTINGS_POLL_MS = 5000;
const MEDIA_URL_REFRESH_MS = 50 * 60 * 1000;

export default function ChatPage() {
  const user = useAuthStore((state) => state.user);
  const presenceError = useAuthStore((state) => state.presenceError);
  const [members, setMembers] = useState([]);
  const [messages, setMessages] = useState([]);
  const [wallpaper, setWallpaper] = useState(null);
  const [text, setText] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [recording, setRecording] = useState(false);
  const [recordingSeconds, setRecordingSeconds] = useState(0);
  const [voiceBusy, setVoiceBusy] = useState(false);
  const [photoBusy, setPhotoBusy] = useState(false);
  const [wallpaperBusy, setWallpaperBusy] = useState(false);
  const endRef = useRef(null);
  const profileInputRef = useRef(null);
  const wallpaperInputRef = useRef(null);
  const recorderRef = useRef(null);
  const streamRef = useRef(null);
  const chunksRef = useRef([]);
  const recordingStartRef = useRef(0);
  const timerRef = useRef(null);
  const latestTimestampRef = useRef(null);

  const wallpaperStyle = useMemo(() => wallpaper?.url
    ? { backgroundImage: `linear-gradient(rgba(17,19,21,.78), rgba(17,19,21,.86)), url("${wallpaper.url}")` }
    : undefined, [wallpaper]);

  const loadMembers = useCallback(async () => {
    const [{ data: nextMembers }, { data: nextWallpaper }] = await Promise.all([
      api.get('/profile/members'),
      api.get('/chat/wallpaper'),
    ]);
    const now = Date.now();
    setMembers((current) => nextMembers.map((member) => {
      const previous = current.find((item) => item.id === member.id);
      const keepUrl = previous?.avatarAssetId === member.avatarAssetId && previous?.avatarUrl
        && now - (previous.mediaUrlReceivedAt || 0) < MEDIA_URL_REFRESH_MS;
      return {
        ...member,
        avatarUrl: keepUrl ? previous.avatarUrl : member.avatarUrl,
        mediaUrlReceivedAt: keepUrl ? previous.mediaUrlReceivedAt : now,
      };
    }));
    setWallpaper((previous) => {
      const keepUrl = previous?.id && previous.id === nextWallpaper.id && previous.url
        && now - (previous.mediaUrlReceivedAt || 0) < MEDIA_URL_REFRESH_MS;
      return { ...nextWallpaper, url: keepUrl ? previous.url : nextWallpaper.url,
        mediaUrlReceivedAt: keepUrl ? previous.mediaUrlReceivedAt : now };
    });
  }, []);

  const loadMessages = useCallback(async (after = null) => {
    const params = { limit: 100 };
    if (after) params.after = after;
    const { data } = await api.get('/chat/messages', { params });
    const latest = data.reduce((value, message) => !value || message.createdAt > value ? message.createdAt : value, latestTimestampRef.current);
    latestTimestampRef.current = latest;
    setMessages((current) => mergeMessages(current, data));
  }, []);

  useEffect(() => {
    let active = true;
    async function initialize() {
      try {
        await Promise.all([loadMembers(), loadMessages()]);
        if (active) setError('');
      } catch (requestError) {
        if (active) setError(requestError.response?.data?.message || 'Your private chat could not be opened.');
      } finally {
        if (active) setLoading(false);
      }
    }
    initialize();
    const messageTimer = window.setInterval(() => {
      loadMessages(latestTimestampRef.current).catch((requestError) => {
        setError(requestError.response?.data?.message || 'Chat updates are temporarily unavailable.');
      });
    }, MESSAGE_POLL_MS);
    const settingsTimer = window.setInterval(() => {
      loadMembers().catch((requestError) => {
        setError(requestError.response?.data?.message || 'Chat settings could not be refreshed.');
      });
    }, SETTINGS_POLL_MS);
    const mediaRefreshTimer = window.setInterval(() => {
      loadMessages().catch((requestError) => {
        setError(requestError.response?.data?.message || 'Voice notes could not be refreshed.');
      });
    }, MEDIA_URL_REFRESH_MS);
    return () => {
      active = false;
      window.clearInterval(messageTimer);
      window.clearInterval(settingsTimer);
      window.clearInterval(mediaRefreshTimer);
      clearInterval(timerRef.current);
      recorderRef.current?.stream?.getTracks().forEach((track) => track.stop());
      streamRef.current?.getTracks().forEach((track) => track.stop());
    };
  }, [loadMembers, loadMessages]);

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: 'smooth', block: 'end' });
  }, [messages.at(-1)?.id]);

  const ownMember = members.find((member) => member.id === user?.id);
  const partner = members.find((member) => member.id !== user?.id);

  async function sendText(event) {
    event.preventDefault();
    if (!text.trim()) return;
    setError('');
    try {
      const { data } = await api.post('/chat/messages', { text: text.trim() });
      latestTimestampRef.current = !latestTimestampRef.current || data.createdAt > latestTimestampRef.current
        ? data.createdAt : latestTimestampRef.current;
      setMessages((current) => mergeMessages(current, [data]));
      setText('');
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Your message could not be sent.');
    }
  }

  async function changePhoto(event) {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    setPhotoBusy(true);
    setError('');
    try {
      const body = new FormData();
      body.append('file', file);
      await api.put('/profile/me/photo', body);
      await loadMembers();
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Your profile photo could not be updated.');
    } finally {
      setPhotoBusy(false);
    }
  }

  async function changeWallpaper(event) {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    setWallpaperBusy(true);
    setError('');
    try {
      const body = new FormData();
      body.append('file', file);
      const { data } = await api.put('/chat/wallpaper', body);
      setWallpaper({ ...data, mediaUrlReceivedAt: Date.now() });
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'The shared wallpaper could not be updated.');
    } finally {
      setWallpaperBusy(false);
    }
  }

  async function removeWallpaper() {
    setWallpaperBusy(true);
    setError('');
    try {
      const { data } = await api.delete('/chat/wallpaper');
      setWallpaper(data);
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'The shared wallpaper could not be removed.');
    } finally {
      setWallpaperBusy(false);
    }
  }

  async function startRecording() {
    setError('');
    if (!navigator.mediaDevices?.getUserMedia || typeof MediaRecorder === 'undefined') {
      setError('Voice recording is not supported by this browser.');
      return;
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      streamRef.current = stream;
      const mimeType = ['audio/webm;codecs=opus', 'audio/webm', 'audio/mp4']
        .find((type) => MediaRecorder.isTypeSupported(type));
      const recorder = new MediaRecorder(stream, mimeType ? { mimeType } : undefined);
      recorderRef.current = recorder;
      chunksRef.current = [];
      recordingStartRef.current = Date.now();
      recorder.ondataavailable = (event) => {
        if (event.data.size) chunksRef.current.push(event.data);
      };
      recorder.onstop = () => {
        stream.getTracks().forEach((track) => track.stop());
        streamRef.current = null;
        const duration = Math.max(1, Math.min(180, Math.ceil((Date.now() - recordingStartRef.current) / 1000)));
        const blob = new Blob(chunksRef.current, { type: recorder.mimeType || 'audio/webm' });
        chunksRef.current = [];
        if (blob.size) uploadVoiceNote(blob, duration);
      };
      recorder.start();
      setRecording(true);
      setRecordingSeconds(0);
      timerRef.current = window.setInterval(() => {
        const seconds = Math.floor((Date.now() - recordingStartRef.current) / 1000);
        setRecordingSeconds(seconds);
        if (seconds >= 180) stopRecording();
      }, 500);
    } catch {
      setError('Microphone access was not granted. You can still send text messages.');
    }
  }

  function stopRecording() {
    if (recorderRef.current?.state === 'recording') {
      recorderRef.current.stop();
    }
    window.clearInterval(timerRef.current);
    timerRef.current = null;
    setRecording(false);
    setVoiceBusy(true);
  }

  async function uploadVoiceNote(blob, durationSeconds) {
    const extension = blob.type.includes('mp4') ? 'm4a' : blob.type.includes('ogg') ? 'ogg' : 'webm';
    const body = new FormData();
    body.append('file', new File([blob], `voice-note.${extension}`, { type: blob.type }));
    setError('');
    try {
      const { data } = await api.post('/chat/messages/voice', body, { params: { durationSeconds } });
      latestTimestampRef.current = !latestTimestampRef.current || data.createdAt > latestTimestampRef.current
        ? data.createdAt : latestTimestampRef.current;
      setMessages((current) => mergeMessages(current, [data]));
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Your voice note could not be sent.');
    } finally {
      setVoiceBusy(false);
    }
  }

  return <main className="chat-page">
    <header className="home-topbar"><Link className="brand brand-compact" to="/home"><span className="brand-mark"><Heart size={16} strokeWidth={1.7} /></span><span>hideout<span className="brand-light">-connect</span></span></Link><Link className="chat-back" to="/home"><ArrowLeft size={15} /> Your HideOUT</Link><div className="chat-settings"><input ref={profileInputRef} className="visually-hidden" type="file" accept="image/jpeg,image/png" onChange={changePhoto} /><input ref={wallpaperInputRef} className="visually-hidden" type="file" accept="image/jpeg,image/png" onChange={changeWallpaper} /><button className="button button-outline" onClick={() => profileInputRef.current?.click()} disabled={photoBusy}>{photoBusy ? 'Saving photo…' : 'Change my photo'}</button><button className="button button-outline" onClick={() => wallpaperInputRef.current?.click()} disabled={wallpaperBusy}>{wallpaperBusy ? 'Saving…' : 'Change wallpaper'}</button>{wallpaper?.id && <button className="icon-button" onClick={removeWallpaper} disabled={wallpaperBusy} aria-label="Remove shared wallpaper"><Trash2 size={16} /></button>}</div></header>
    <section className="chat-layout">
      <header className="chat-conversation-head"><div className="chat-member-faces">{members.map((member) => <MemberAvatar key={member.id} member={member} />)}</div><div><h1>Your conversation</h1><p>Private between the two of you · changes to the wallpaper are shared</p>{partner && <div className="chat-presence"><span className={`presence-dot ${partner.online ? 'online' : ''}`} />{formatPresence(partner)}</div>}</div></header>
      <section className="chat-messages" style={wallpaperStyle} aria-label="Conversation messages">
        {loading ? <div className="chat-state">Opening your conversation…</div> : messages.length === 0 ? <div className="chat-empty"><span>♡</span><h2>A little space for your words.</h2><p>Send the first message, or leave a voice note for your person.</p></div> : messages.map((message) => {
          const mine = message.senderId === user?.id;
          const member = members.find((item) => item.id === message.senderId);
          return <article className={`chat-message ${mine ? 'mine' : 'theirs'}`} key={message.id}>
            {!mine && <MemberAvatar member={member || { name: message.senderName, avatarUrl: message.senderAvatarUrl }} size="small" />}
            <div className="message-content"><span className="message-sender">{mine ? 'You' : message.senderName}</span><div className={`message-bubble ${mine ? 'mine' : ''}`}>{message.type === 'VOICE' ? <div className="voice-player"><Mic size={15} /><audio controls preload="none" src={message.voiceUrl}>Your browser cannot play this voice note.</audio><span>{formatDuration(message.voiceDurationSeconds)}</span></div> : <p>{message.body}</p>}</div><time dateTime={message.createdAt}>{formatTime(message.createdAt)}</time></div>
            {mine && <MemberAvatar member={ownMember || { name: user?.name, avatarUrl: message.senderAvatarUrl }} size="small" />}
          </article>;
        })}
        <div ref={endRef} />
      </section>
      {error && <div className="form-error chat-error" role="alert">{error}</div>}
      {presenceError && <div className="chat-presence-error" role="status">{presenceError}</div>}
      <form className="chat-composer" onSubmit={sendText}>
        <button type="button" className={`voice-record-button ${recording ? 'recording' : ''}`} onClick={recording ? stopRecording : startRecording} disabled={voiceBusy} aria-label={recording ? 'Stop recording voice note' : 'Record voice note'}>{recording ? <MicOff size={17} /> : <Mic size={17} />}</button>
        <div className="chat-input-wrap"><textarea value={text} onChange={(event) => setText(event.target.value)} maxLength={2000} rows={1} placeholder={recording ? `Recording voice note · ${formatDuration(recordingSeconds)} / 3:00` : 'Write a little something…'} disabled={recording || voiceBusy} aria-label="Message" onKeyDown={(event) => { if (event.key === 'Enter' && !event.shiftKey) { event.preventDefault(); event.currentTarget.form?.requestSubmit(); } }} /><span>{recording ? 'Press the microphone to finish and send' : voiceBusy ? 'Sending your voice note…' : 'Enter to send · Shift + Enter for a new line'}</span></div>
        <button className="send-message-button" type="submit" disabled={!text.trim() || recording || voiceBusy} aria-label="Send message"><Send size={17} /></button>
      </form>
      <div className="chat-footnote"><ImagePlus size={13} /> Your profile photos and wallpaper are visible only inside your shared HideOUT. Voice notes are private and stored securely.</div>
    </section>
  </main>;
}

function MemberAvatar({ member, size = 'normal' }) {
  const status = member?.online ? 'online' : member?.lastSeenAt ? formatPresence(member) : 'last seen unavailable';
  return <span className={`chat-avatar ${size}`} title={`${member?.name || 'HideOUT member'} · ${status}`} aria-label={`${member?.name || 'HideOUT member'}, ${status}`}>{member?.avatarUrl ? <img src={member.avatarUrl} alt="" /> : (member?.name?.slice(0, 1).toUpperCase() || '♡')}{member?.online && <i className="chat-avatar-online" aria-hidden="true" />}</span>;
}

function formatPresence(member) {
  if (member.online) return 'online';
  if (!member.lastSeenAt) return 'last seen unavailable';
  const date = new Date(member.lastSeenAt);
  if (Number.isNaN(date.getTime())) return 'last seen unavailable';
  const now = new Date();
  const time = new Intl.DateTimeFormat(undefined, { hour: 'numeric', minute: '2-digit' }).format(date);
  const day = new Intl.DateTimeFormat(undefined, { month: 'short', day: 'numeric' }).format(date);
  const today = date.toDateString() === now.toDateString();
  const yesterday = new Date(now.getFullYear(), now.getMonth(), now.getDate() - 1).toDateString() === date.toDateString();
  if (today) return `last seen today at ${time}`;
  if (yesterday) return `last seen yesterday at ${time}`;
  return `last seen ${day} at ${time}`;
}

function mergeMessages(current, incoming) {
  const now = Date.now();
  const previous = new Map(current.map((message) => [message.id, message]));
  return [...previous.values()]
    .map((message) => message)
    .filter((message) => !incoming.some((next) => next.id === message.id))
    .concat(incoming.map((message) => {
      const old = previous.get(message.id);
      const keepVoiceUrl = old?.voiceUrl && now - (old.mediaUrlReceivedAt || 0) < MEDIA_URL_REFRESH_MS;
      return {
        ...message,
        voiceUrl: keepVoiceUrl ? old.voiceUrl : message.voiceUrl,
        mediaUrlReceivedAt: keepVoiceUrl ? old.mediaUrlReceivedAt : now,
      };
    }))
    .sort((left, right) => left.createdAt.localeCompare(right.createdAt));
}

function formatDuration(seconds = 0) {
  const value = Number.isFinite(seconds) ? Math.max(0, seconds) : 0;
  return `${Math.floor(value / 60)}:${String(value % 60).padStart(2, '0')}`;
}

function formatTime(value) {
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? '' : new Intl.DateTimeFormat(undefined, { hour: 'numeric', minute: '2-digit' }).format(date);
}
