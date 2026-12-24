import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { profileSchema, type ProfileFormValues } from '@/schemas/bankingSchemas';
import { authService } from '@/api/authService';
import { useAuthStore } from '@/store/authStore';
import { useUiStore } from '@/store/uiStore';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import type { ApiError } from '@/api/client';

export function SettingsPage() {
  const navigate = useNavigate();
  const { user, updateUser, logout } = useAuthStore();
  const { darkMode, setDarkMode, addToast } = useUiStore();
  const [emailAlerts, setEmailAlerts] = useState(true);
  const [fraudAlerts, setFraudAlerts] = useState(true);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<ProfileFormValues>({
    resolver: zodResolver(profileSchema),
    defaultValues: {
      name: user?.name || '',
      emailId: user?.emailId || '',
    },
  });

  const onSaveProfile = async (values: ProfileFormValues) => {
    if (!user) return;
    try {
      const updated = await authService.updateProfile(user.id, values);
      updateUser(updated);
      addToast({ title: 'Profile updated', variant: 'success' });
    } catch (err) {
      const apiErr = err as ApiError;
      addToast({ title: 'Update failed', description: apiErr.message, variant: 'error' });
    }
  };

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Profile & Settings</h1>
        <p className="text-sm text-muted-foreground">
          Manage personal details, theme, notifications, and security.
        </p>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Personal Information</CardTitle>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSubmit(onSaveProfile)} className="space-y-4">
            <div>
              <label htmlFor="name" className="mb-1.5 block text-sm font-medium">
                Full Name
              </label>
              <Input id="name" {...register('name')} />
              {errors.name && (
                <p className="mt-1 text-xs text-destructive">{errors.name.message}</p>
              )}
            </div>
            <div>
              <label htmlFor="emailId" className="mb-1.5 block text-sm font-medium">
                Email Address
              </label>
              <Input id="emailId" type="email" {...register('emailId')} />
              {errors.emailId && (
                <p className="mt-1 text-xs text-destructive">{errors.emailId.message}</p>
              )}
            </div>
            <Button type="submit" variant="accent" disabled={isSubmitting}>
              {isSubmitting ? 'Saving...' : 'Save Changes'}
            </Button>
          </form>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Appearance & Notifications</CardTitle>
        </CardHeader>
        <CardContent className="space-y-3 text-sm">
          <label className="flex items-center justify-between">
            <span>Dark Mode</span>
            <input
              type="checkbox"
              checked={darkMode}
              onChange={(e) => setDarkMode(e.target.checked)}
            />
          </label>
          <label className="flex items-center justify-between">
            <span>Transaction Email Alerts</span>
            <input
              type="checkbox"
              checked={emailAlerts}
              onChange={(e) => setEmailAlerts(e.target.checked)}
            />
          </label>
          <label className="flex items-center justify-between">
            <span>Fraud Risk Notifications</span>
            <input
              type="checkbox"
              checked={fraudAlerts}
              onChange={(e) => setFraudAlerts(e.target.checked)}
            />
          </label>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Security</CardTitle>
        </CardHeader>
        <CardContent className="flex flex-wrap gap-3">
          <Link to="/forgot-password">
            <Button variant="outline">Change Password via OTP</Button>
          </Link>
          <Button
            variant="destructive"
            onClick={() => {
              logout();
              navigate('/login');
            }}
          >
            Sign Out
          </Button>
        </CardContent>
      </Card>
    </div>
  );
}
