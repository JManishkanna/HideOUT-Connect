const STORAGE_KEY = 'hideout-cupid-theme';
const DEFAULT_THEME = {
  background: '#111315',
  surface: '#202326',
  accent: '#783D4B',
  text: '#F0E9DF',
  muted: '#A19A91',
};

function isColor(value) {
  return typeof value === 'string' && /^#[0-9a-f]{6}$/i.test(value);
}

export function applyTheme(colors) {
  if (!colors || !Object.keys(DEFAULT_THEME).every((key) => isColor(colors[key]))) {
    throw new Error('This theme has an invalid color palette.');
  }
  const root = document.documentElement;
  root.style.setProperty('--cupid-background', colors.background);
  root.style.setProperty('--cupid-surface', colors.surface);
  root.style.setProperty('--burgundy', colors.accent);
  root.style.setProperty('--rose', colors.accent);
  root.style.setProperty('--ivory', colors.text);
  root.style.setProperty('--muted', colors.muted);
  localStorage.setItem(STORAGE_KEY, JSON.stringify(colors));
}

export function restoreTheme() {
  const stored = localStorage.getItem(STORAGE_KEY);
  if (!stored) return;
  try {
    applyTheme(JSON.parse(stored));
  } catch {
    localStorage.removeItem(STORAGE_KEY);
  }
}

export function resetTheme() {
  localStorage.removeItem(STORAGE_KEY);
  const root = document.documentElement;
  root.style.removeProperty('--cupid-background');
  root.style.removeProperty('--cupid-surface');
  root.style.setProperty('--burgundy', DEFAULT_THEME.accent);
  root.style.setProperty('--rose', '#C58C91');
  root.style.setProperty('--ivory', DEFAULT_THEME.text);
  root.style.setProperty('--muted', DEFAULT_THEME.muted);
}
