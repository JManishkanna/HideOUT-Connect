import { beforeEach, describe, expect, it } from 'vitest';
import { useAuthStore } from './auth.js';

describe('session state', () => {
  beforeEach(() => useAuthStore.getState().clearSession());

  it('keeps session details only after authentication and clears them on logout', () => {
    const session = {
      accessToken: 'access-token',
      user: { id: 'user-id', name: 'Alex' },
      couple: { id: 'couple-id', memberCount: 1 },
    };

    useAuthStore.getState().setSession(session);
    expect(useAuthStore.getState()).toMatchObject({ ...session, ready: true });

    useAuthStore.getState().clearSession();
    expect(useAuthStore.getState()).toMatchObject({
      accessToken: null,
      user: null,
      couple: null,
      ready: true,
    });
  });
});
