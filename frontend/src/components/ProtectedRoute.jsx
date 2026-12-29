import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuthStore } from '@/store/authStore';
export function ProtectedRoute({ requiredRole } = {}) { const token = useAuthStore(s => s.token); const user = useAuthStore(s => s.user); const location = useLocation(); if (!token)
    return <Navigate to="/login" state={{ from: location }} replace/>; if (requiredRole && user?.role?.toUpperCase() !== requiredRole)
    return <Navigate to="/dashboard" replace/>; return <Outlet />; }
