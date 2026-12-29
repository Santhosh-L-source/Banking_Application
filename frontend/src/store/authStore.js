import { create } from 'zustand';
const TOKEN_STORAGE_KEY = 'bankmind_access_token';
const USER_STORAGE_KEY = 'bankmind_user_profile';
function readStoredUser() {
    try {
        const raw = sessionStorage.getItem(USER_STORAGE_KEY);
        return raw ? JSON.parse(raw) : null;
    }
    catch {
        return null;
    }
}
export const useAuthStore = create((set) => ({
    token: sessionStorage.getItem(TOKEN_STORAGE_KEY),
    user: readStoredUser(),
    sessionExpired: false,
    setAuth: (token, user) => {
        sessionStorage.setItem(TOKEN_STORAGE_KEY, token);
        sessionStorage.setItem(USER_STORAGE_KEY, JSON.stringify(user));
        set({ token, user, sessionExpired: false });
    },
    updateUser: (user) => {
        sessionStorage.setItem(USER_STORAGE_KEY, JSON.stringify(user));
        set({ user });
    },
    markSessionExpired: () => {
        sessionStorage.removeItem(TOKEN_STORAGE_KEY);
        sessionStorage.removeItem(USER_STORAGE_KEY);
        set({ token: null, user: null, sessionExpired: true });
    },
    logout: () => {
        sessionStorage.removeItem(TOKEN_STORAGE_KEY);
        sessionStorage.removeItem(USER_STORAGE_KEY);
        set({ token: null, user: null, sessionExpired: false });
    },
}));
