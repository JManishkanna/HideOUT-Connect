import { beforeEach, describe, expect, it, vi } from 'vitest';
import { applyTheme, resetTheme, restoreTheme } from './theme.js';

const palette = {
  background: '#18202a',
  surface: '#26303c',
  accent: '#a65b65',
  text: '#f5eee2',
  muted: '#b3aaa0',
};

function installBrowserMocks() {
  const properties = new Map();
  const storage = new Map();
  globalThis.document = {
    documentElement: {
      style: {
        setProperty: vi.fn((name, value) => properties.set(name, value)),
        removeProperty: vi.fn((name) => properties.delete(name)),
      },
    },
  };
  globalThis.localStorage = {
    getItem: vi.fn((key) => storage.get(key) ?? null),
    setItem: vi.fn((key, value) => storage.set(key, value)),
    removeItem: vi.fn((key) => storage.delete(key)),
  };
  return { properties, storage };
}

describe('Cupid theme application', () => {
  beforeEach(() => installBrowserMocks());

  it('applies and persists a validated palette', () => {
    const { properties, storage } = installBrowserMocks();

    applyTheme(palette);

    expect(properties.get('--cupid-background')).toBe(palette.background);
    expect(properties.get('--burgundy')).toBe(palette.accent);
    expect(JSON.parse(storage.get('hideout-cupid-theme'))).toEqual(palette);
  });

  it('rejects invalid colors instead of applying CSS values', () => {
    expect(() => applyTheme({ ...palette, accent: 'url(javascript:alert(1))' })).toThrow();
    expect(localStorage.setItem).not.toHaveBeenCalled();
  });

  it('restores a saved theme and removes variables when reset', () => {
    const { properties } = installBrowserMocks();
    localStorage.setItem('hideout-cupid-theme', JSON.stringify(palette));

    restoreTheme();
    expect(properties.get('--cupid-surface')).toBe(palette.surface);

    resetTheme();
    expect(properties.has('--cupid-background')).toBe(false);
    expect(localStorage.getItem('hideout-cupid-theme')).toBeNull();
  });
});
