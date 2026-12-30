import { create } from 'zustand';

export const useAuthStore = create((set) => ({
  accessToken: null,
  user: null,
  couple: null,
  presenceError: null,
  ready: false,
  setSession: ({ accessToken, user, couple }) => set({ accessToken, user, couple, presenceError: null, ready: true }),
  clearSession: () => set({ accessToken: null, user: null, couple: null, presenceError: null, ready: true }),
  setPresenceError: (presenceError) => set({ presenceError }),
  setReady: () => set({ ready: true }),
}));
