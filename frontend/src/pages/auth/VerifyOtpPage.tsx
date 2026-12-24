import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { KeyRound } from 'lucide-react';
import { otpSchema, type OtpFormValues } from '@/schemas/bankingSchemas';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card';

/**
 * Auth Service verifies OTP directly inside POST /api/reset-password.
 * This step collects and validates the OTP format before proceeding to ResetPasswordPage.
 */
export function VerifyOtpPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const initialEmail = (location.state as { emailId?: string } | null)?.emailId || '';

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<OtpFormValues>({
    resolver: zodResolver(otpSchema),
    defaultValues: { emailId: initialEmail, otp: '' },
  });

  const onSubmit = (values: OtpFormValues) => {
    navigate('/reset-password', { state: values });
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-background p-4">
      <Card className="w-full max-w-md">
        <CardHeader className="space-y-2 text-center">
          <div className="mx-auto flex h-10 w-10 items-center justify-center rounded-full bg-primary/10 text-primary">
            <KeyRound className="h-5 w-5" />
          </div>
          <CardTitle className="text-2xl">Verify OTP</CardTitle>
          <CardDescription>Enter the verification code sent to your email</CardDescription>
        </CardHeader>
        <CardContent>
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
                One-Time Password (OTP)
              </label>
              <Input id="otp" type="text" placeholder="Enter OTP" {...register('otp')} />
              {errors.otp && (
                <p className="mt-1 text-xs text-destructive">{errors.otp.message}</p>
              )}
            </div>
            <Button type="submit" className="w-full">
              Continue to Reset Password
            </Button>
          </form>

          <p className="mt-5 text-center text-sm text-muted-foreground">
            <Link to="/forgot-password" className="font-semibold text-primary hover:underline">
              Resend OTP
            </Link>
          </p>
        </CardContent>
      </Card>
    </div>
  );
}
