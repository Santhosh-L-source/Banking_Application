import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { ShieldCheck } from 'lucide-react';
import { resetPasswordSchema, type ResetPasswordFormValues } from '@/schemas/bankingSchemas';
import { authService } from '@/api/authService';
import { useUiStore } from '@/store/uiStore';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card';
import type { ApiError } from '@/api/client';

export function ResetPasswordPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const addToast = useUiStore((s) => s.addToast);
  const state = (location.state as { emailId?: string; otp?: string } | null) || {};
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<ResetPasswordFormValues>({
    resolver: zodResolver(resetPasswordSchema),
    defaultValues: {
      emailId: state.emailId || '',
      otp: state.otp || '',
      newPassword: '',
      confirmNewPassword: '',
    },
  });

  const onSubmit = async (values: ResetPasswordFormValues) => {
    setServerError(null);
    try {
      await authService.resetPassword(values);
      addToast({
        title: 'Password updated',
        description: 'You can now sign in with your new password.',
        variant: 'success',
      });
      navigate('/login');
    } catch (err) {
      const apiErr = err as ApiError;
      setServerError(apiErr.message || 'Password reset failed');
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-background p-4">
      <Card className="w-full max-w-md">
        <CardHeader className="space-y-2 text-center">
          <div className="mx-auto flex h-10 w-10 items-center justify-center rounded-full bg-accent/15 text-accent">
            <ShieldCheck className="h-5 w-5" />
          </div>
          <CardTitle className="text-2xl">Reset Password</CardTitle>
          <CardDescription>Choose a strong new password</CardDescription>
        </CardHeader>
        <CardContent>
          {serverError && (
            <div role="alert" className="mb-4 rounded-md border border-destructive/40 bg-destructive/10 p-3 text-xs text-destructive">
              {serverError}
            </div>
          )}

          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
            <div>
              <label htmlFor="emailId" className="mb-1.5 block text-sm font-medium">
                Email Address
              </label>
              <Input id="emailId" type="email" {...register('emailId')} />
              {errors.emailId && (
                <p className="mt-1 text-xs text-destructive">{errors.emailId.message}</p>
              )}
            </div>
            <div>
              <label htmlFor="otp" className="mb-1.5 block text-sm font-medium">
                OTP
              </label>
              <Input id="otp" type="text" {...register('otp')} />
              {errors.otp && (
                <p className="mt-1 text-xs text-destructive">{errors.otp.message}</p>
              )}
            </div>
            <div>
              <label htmlFor="newPassword" className="mb-1.5 block text-sm font-medium">
                New Password
              </label>
              <Input id="newPassword" type="password" {...register('newPassword')} />
              {errors.newPassword && (
                <p className="mt-1 text-xs text-destructive">{errors.newPassword.message}</p>
              )}
            </div>
            <div>
              <label htmlFor="confirmNewPassword" className="mb-1.5 block text-sm font-medium">
                Confirm New Password
              </label>
              <Input id="confirmNewPassword" type="password" {...register('confirmNewPassword')} />
              {errors.confirmNewPassword && (
                <p className="mt-1 text-xs text-destructive">{errors.confirmNewPassword.message}</p>
              )}
            </div>
            <Button type="submit" variant="accent" className="w-full" disabled={isSubmitting}>
              {isSubmitting ? 'Updating...' : 'Reset Password'}
            </Button>
          </form>

          <p className="mt-5 text-center text-sm text-muted-foreground">
            <Link to="/login" className="font-semibold text-primary hover:underline">
              Back to Sign In
            </Link>
          </p>
        </CardContent>
      </Card>
    </div>
  );
}
