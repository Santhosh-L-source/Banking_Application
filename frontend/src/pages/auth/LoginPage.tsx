import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { Lock } from 'lucide-react';
import { loginSchema, type LoginFormValues } from '@/schemas/bankingSchemas';
import { authService } from '@/api/authService';
import { useAuthStore } from '@/store/authStore';
import { useUiStore } from '@/store/uiStore';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card';
import type { ApiError } from '@/api/client';

export function LoginPage() {
  const navigate = useNavigate();
  const { setAuth, sessionExpired } = useAuthStore();
  const addToast = useUiStore((s) => s.addToast);
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginFormValues>({
    resolver: zodResolver(loginSchema),
  });

  const onSubmit = async (values: LoginFormValues) => {
    setServerError(null);
    try {
      const res = await authService.login(values);
      if (!res.token) {
        setServerError('Authentication succeeded but no access token was returned.');
        return;
      }
      setAuth(res.token, {
        id: res.id,
        name: res.name,
        emailId: res.emailId,
        role: res.role,
      });
      addToast({ title: 'Welcome back', description: `Signed in as ${res.emailId}`, variant: 'success' });
      navigate('/dashboard', { replace: true });
    } catch (err) {
      const apiErr = err as ApiError;
      setServerError(apiErr.message || 'Invalid email or password');
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-background p-4">
      <Card className="w-full max-w-md">
        <CardHeader className="space-y-2 text-center">
          <div className="mx-auto flex h-10 w-10 items-center justify-center rounded-full bg-primary/10 text-primary">
            <Lock className="h-5 w-5" />
          </div>
          <CardTitle className="text-2xl">Sign in to BankMind-AI</CardTitle>
          <CardDescription>Your Money. Your Intelligence. Your Bank.</CardDescription>
        </CardHeader>
        <CardContent>
          {sessionExpired && (
            <div
              role="alert"
              className="mb-4 rounded-md border border-amber-500/40 bg-amber-500/10 p-3 text-xs text-amber-800 dark:text-amber-300"
            >
              Your session expired. Please sign in again to continue.
            </div>
          )}
          {serverError && (
            <div
              role="alert"
              className="mb-4 rounded-md border border-destructive/40 bg-destructive/10 p-3 text-xs text-destructive"
            >
              {serverError}
            </div>
          )}

          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
            <div>
              <label htmlFor="emailId" className="mb-1.5 block text-sm font-medium">
                Email Address
              </label>
              <Input
                id="emailId"
                type="email"
                placeholder="you@example.com"
                {...register('emailId')}
              />
              {errors.emailId && (
                <p className="mt-1 text-xs text-destructive">{errors.emailId.message}</p>
              )}
            </div>

            <div>
              <div className="mb-1.5 flex items-center justify-between">
                <label htmlFor="password" className="text-sm font-medium">
                  Password
                </label>
                <Link to="/forgot-password" className="text-xs text-primary hover:underline">
                  Forgot password?
                </Link>
              </div>
              <Input
                id="password"
                type="password"
                placeholder="••••••••"
                {...register('password')}
              />
              {errors.password && (
                <p className="mt-1 text-xs text-destructive">{errors.password.message}</p>
              )}
            </div>

            <Button type="submit" className="w-full" disabled={isSubmitting}>
              {isSubmitting ? 'Signing in...' : 'Sign In'}
            </Button>
          </form>

          <p className="mt-5 text-center text-sm text-muted-foreground">
            New to BankMind-AI?{' '}
            <Link to="/register" className="font-semibold text-primary hover:underline">
              Create an account
            </Link>
          </p>
        </CardContent>
      </Card>
    </div>
  );
}
