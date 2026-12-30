import { create } from 'zustand';

export const useAuthStore = create((set) => ({
  accessToken: null,
  user: null,
  couple: null,
  ready: false,
  setSession: ({ accessToken, user, couple }) => set({ accessToken, user, couple, ready: true }),
  clearSession: () => set({ accessToken: null, user: null, couple: null, ready: true }),
  setReady: () => set({ ready: true }),
}));
