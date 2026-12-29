import { test, expect } from '@playwright/test';

test('sign-in page renders its accessible fields', async ({ page }) => {
  await page.goto('/login');
  await expect(page.getByRole('heading', { name: /sign in to bankmind/i })).toBeVisible();
  await expect(page.getByLabel(/email address/i)).toBeVisible();
  await expect(page.getByLabel(/^password$/i)).toBeVisible();
});

test('registration form shows client-side validation for an empty submission', async ({ page }) => {
  await page.goto('/register');
  await page.getByRole('button', { name: /create account|register|sign up/i }).click();
  await expect(page.getByText(/full name must be at least 2 characters/i)).toBeVisible();
  await expect(page.getByText(/enter a valid email address/i)).toBeVisible();
});

test('protected assistant route sends an anonymous visitor to sign in', async ({ page }) => {
  await page.goto('/assistant');
  await expect(page).toHaveURL(/\/login/);
  await expect(page.getByRole('heading', { name: /sign in to bankmind/i })).toBeVisible();
});
