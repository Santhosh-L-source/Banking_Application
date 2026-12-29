import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { LoginPage } from '@/pages/auth/LoginPage';
import { RegisterPage } from '@/pages/auth/RegisterPage';
import { ProtectedRoute } from '@/components/ProtectedRoute';
import { useAuthStore } from '@/store/authStore';
describe('Authentication & Routing', () => {
    it('validates login form inputs', async () => {
        const user = userEvent.setup();
        render(<MemoryRouter>
        <LoginPage />
      </MemoryRouter>);
        await user.click(screen.getByRole('button', { name: /sign in/i }));
        expect(await screen.findByText(/enter a valid email address/i)).toBeInTheDocument();
        expect(screen.getByText(/password must be at least 4 characters/i)).toBeInTheDocument();
    });
    it('validates registration form inputs', async () => {
        const user = userEvent.setup();
        render(<MemoryRouter>
        <RegisterPage />
      </MemoryRouter>);
        await user.click(screen.getByRole('button', { name: /create account/i }));
        expect(await screen.findByText(/full name must be at least 2 characters/i)).toBeInTheDocument();
        expect(screen.getByText(/enter a valid email address/i)).toBeInTheDocument();
        expect(screen.getByText(/password must be at least 6 characters/i)).toBeInTheDocument();
    });
    it('redirects unauthenticated users from protected routes to /login', () => {
        useAuthStore.getState().logout();
        render(<MemoryRouter initialEntries={['/dashboard']}>
        <Routes>
          <Route path="/login" element={<div>Login Screen</div>}/>
          <Route element={<ProtectedRoute />}>
            <Route path="/dashboard" element={<div>Dashboard Screen</div>}/>
          </Route>
        </Routes>
      </MemoryRouter>);
        expect(screen.getByText('Login Screen')).toBeInTheDocument();
        expect(screen.queryByText('Dashboard Screen')).not.toBeInTheDocument();
    });
});
