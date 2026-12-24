import { create } from 'zustand';

export interface ToastMessage {
  id: string;
  title: string;
  description?: string;
  variant?: 'default' | 'success' | 'error';
}

interface UiState {
  darkMode: boolean;
  sidebarCollapsed: boolean;
  mobileNavOpen: boolean;
  toasts: ToastMessage[];
  toggleDarkMode: () => void;
  setDarkMode: (dark: boolean) => void;
  toggleSidebar: () => void;
  setMobileNavOpen: (open: boolean) => void;
  addToast: (toast: Omit<ToastMessage, 'id'>) => void;
  removeToast: (id: string) => void;
}

const initialDark = (() => {
  try {
    return localStorage.getItem('bankmind_theme') === 'dark';
  } catch {
    return false;
  }
})();

if (typeof document !== 'undefined') {
  document.documentElement.classList.toggle('dark', initialDark);
}

export const useUiStore = create<UiState>((set) => ({
  darkMode: initialDark,
  sidebarCollapsed: false,
  mobileNavOpen: false,
  toasts: [],

  toggleDarkMode: () =>
    set((state) => {
      const next = !state.darkMode;
      document.documentElement.classList.toggle('dark', next);
      try {
        localStorage.setItem('bankmind_theme', next ? 'dark' : 'light');
      } catch {
        // Ignore storage errors
      }
      return { darkMode: next };
    }),

  setDarkMode: (dark) => {
    document.documentElement.classList.toggle('dark', dark);
    try {
      localStorage.setItem('bankmind_theme', dark ? 'dark' : 'light');
    } catch {
      // Ignore storage errors
    }
    set({ darkMode: dark });
  },

  toggleSidebar: () => set((state) => ({ sidebarCollapsed: !state.sidebarCollapsed })),
  setMobileNavOpen: (open) => set({ mobileNavOpen: open }),

  addToast: (toast) => {
    const id = `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`;
    set((state) => ({ toasts: [...state.toasts, { ...toast, id }] }));
    setTimeout(() => {
      set((state) => ({ toasts: state.toasts.filter((t) => t.id !== id) }));
    }, 4500);
  },

  removeToast: (id) =>
    set((state) => ({ toasts: state.toasts.filter((t) => t.id !== id) })),
}));
