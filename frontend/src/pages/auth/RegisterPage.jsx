import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { UserPlus } from 'lucide-react';
import { registerSchema } from '@/schemas/bankingSchemas';
import { authService } from '@/api/authService';
import { useUiStore } from '@/store/uiStore';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card';
export function RegisterPage() {
    const navigate = useNavigate();
    const addToast = useUiStore((s) => s.addToast);
    const [serverError, setServerError] = useState(null);
    const { register, handleSubmit, formState: { errors, isSubmitting }, } = useForm({
        resolver: zodResolver(registerSchema),
    });
    const onSubmit = async (values) => {
        setServerError(null);
        try {
            await authService.register(values);
            addToast({
                title: 'Account created',
                description: 'Please sign in with your new credentials.',
                variant: 'success',
            });
            navigate('/login');
        }
        catch (err) {
            const apiErr = err;
            setServerError(apiErr.message || 'Registration failed');
        }
    };
    return (<div className="flex min-h-screen items-center justify-center bg-background p-4">
      <Card className="w-full max-w-md">
        <CardHeader className="space-y-2 text-center">
          <div className="mx-auto flex h-10 w-10 items-center justify-center rounded-full bg-accent/15 text-accent">
            <UserPlus className="h-5 w-5"/>
          </div>
          <CardTitle className="text-2xl">Create your account</CardTitle>
          <CardDescription>Join BankMind-AI Intelligent Banking</CardDescription>
        </CardHeader>
        <CardContent>
          {serverError && (<div role="alert" className="mb-4 rounded-md border border-destructive/40 bg-destructive/10 p-3 text-xs text-destructive">
              {serverError}
            </div>)}

          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
            <div>
              <label htmlFor="name" className="mb-1.5 block text-sm font-medium">
                Full Name
              </label>
              <Input id="name" type="text" placeholder="Aarav Sharma" {...register('name')}/>
              {errors.name && (<p className="mt-1 text-xs text-destructive">{errors.name.message}</p>)}
            </div>

            <div>
              <label htmlFor="emailId" className="mb-1.5 block text-sm font-medium">
                Email Address
              </label>
              <Input id="emailId" type="email" placeholder="aarav@example.com" {...register('emailId')}/>
              {errors.emailId && (<p className="mt-1 text-xs text-destructive">{errors.emailId.message}</p>)}
            </div>

            <div>
              <label htmlFor="password" className="mb-1.5 block text-sm font-medium">
                Password
              </label>
              <Input id="password" type="password" placeholder="Minimum 6 characters" {...register('password')}/>
              {errors.password && (<p className="mt-1 text-xs text-destructive">{errors.password.message}</p>)}
            </div>

            <div>
              <label htmlFor="confirmPassword" className="mb-1.5 block text-sm font-medium">
                Confirm Password
              </label>
              <Input id="confirmPassword" type="password" placeholder="Re-enter your password" {...register('confirmPassword')}/>
              {errors.confirmPassword && (<p className="mt-1 text-xs text-destructive">{errors.confirmPassword.message}</p>)}
            </div>

            <Button type="submit" variant="accent" className="w-full" disabled={isSubmitting}>
              {isSubmitting ? 'Creating account...' : 'Create Account'}
            </Button>
          </form>

          <p className="mt-5 text-center text-sm text-muted-foreground">
            Already have an account?{' '}
            <Link to="/login" className="font-semibold text-primary hover:underline">
              Sign in
            </Link>
          </p>
        </CardContent>
      </Card>
    </div>);
}
