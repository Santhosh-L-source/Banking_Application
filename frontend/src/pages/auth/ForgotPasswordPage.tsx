import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { Mail } from 'lucide-react';
import { forgotPasswordSchema, type ForgotPasswordFormValues } from '@/schemas/bankingSchemas';
import { authService } from '@/api/authService';
import { useUiStore } from '@/store/uiStore';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card';
import type { ApiError } from '@/api/client';

export function ForgotPasswordPage() {
  const navigate = useNavigate();
  const addToast = useUiStore((s) => s.addToast);
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<ForgotPasswordFormValues>({
    resolver: zodResolver(forgotPasswordSchema),
  });

  const onSubmit = async (values: ForgotPasswordFormValues) => {
    setServerError(null);
    try {
      await authService.forgotPassword(values);
      addToast({
        title: 'OTP Sent',
        description: `Check ${values.emailId} for your verification code.`,
        variant: 'success',
      });
      navigate('/verify-otp', { state: { emailId: values.emailId } });
    } catch (err) {
      const apiErr = err as ApiError;
      setServerError(apiErr.message || 'Unable to send OTP');
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-background p-4">
      <Card className="w-full max-w-md">
        <CardHeader className="space-y-2 text-center">
          <div className="mx-auto flex h-10 w-10 items-center justify-center rounded-full bg-primary/10 text-primary">
            <Mail className="h-5 w-5" />
          </div>
          <CardTitle className="text-2xl">Forgot Password</CardTitle>
          <CardDescription>Enter your registered email to receive an OTP</CardDescription>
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
              <Input id="emailId" type="email" placeholder="you@example.com" {...register('emailId')} />
              {errors.emailId && (
                <p className="mt-1 text-xs text-destructive">{errors.emailId.message}</p>
              )}
            </div>
            <Button type="submit" className="w-full" disabled={isSubmitting}>
              {isSubmitting ? 'Sending OTP...' : 'Send OTP'}
            </Button>
          </form>

          <p className="mt-5 text-center text-sm text-muted-foreground">
            Remember your password?{' '}
            <Link to="/login" className="font-semibold text-primary hover:underline">
              Back to Sign In
            </Link>
          </p>
        </CardContent>
      </Card>
    </div>
  );
}
