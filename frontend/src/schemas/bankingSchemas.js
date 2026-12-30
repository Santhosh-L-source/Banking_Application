import { z } from 'zod';
export const loginSchema = z.object({
    emailId: z.string().trim().email('Enter a valid email address'),
    password: z.string().min(4, 'Password must be at least 4 characters'),
});
export const registerSchema = z
    .object({
    name: z.string().trim().min(2, 'Full name must be at least 2 characters'),
    emailId: z.string().trim().email('Enter a valid email address'),
    password: z.string().min(6, 'Password must be at least 6 characters'),
    confirmPassword: z.string().min(6, 'Confirm your password'),
})
    .refine((data) => data.password === data.confirmPassword, {
    message: 'Passwords do not match',
    path: ['confirmPassword'],
});
export const forgotPasswordSchema = z.object({
    emailId: z.string().trim().email('Enter a valid email address'),
});
export const otpSchema = z.object({
    emailId: z.string().trim().email('Enter a valid email address'),
    otp: z.string().trim().min(4, 'Enter the OTP sent to your email').max(10),
});
export const resetPasswordSchema = z
    .object({
    emailId: z.string().trim().email('Enter a valid email address'),
    otp: z.string().trim().min(4, 'OTP is required'),
    newPassword: z.string().min(6, 'New password must be at least 6 characters'),
    confirmNewPassword: z.string().min(6, 'Confirm your new password'),
})
    .refine((data) => data.newPassword === data.confirmNewPassword, {
    message: 'Passwords do not match',
    path: ['confirmNewPassword'],
});
export const createAccountSchema = z.object({
    accountType: z.enum(['SAVINGS', 'CURRENT']),
});
export const transferDetailsSchema = z.object({
    fromAccountId: z.coerce.number().int().positive('Select a source account'),
    toAccountNumber: z.string().trim().min(4, 'Enter a valid beneficiary account number'),
    beneficiaryName: z.string().trim().min(2, 'Enter beneficiary name'),
    amount: z.coerce
        .number()
        .positive('Amount must be greater than ₹0')
        .max(10000000, 'Amount exceeds single transfer limit'),
    description: z.string().trim().max(140, 'Description must be 140 characters or less').optional(),
});
export const profileSchema = z.object({
    name: z.string().trim().min(2, 'Name must be at least 2 characters'),
    emailId: z.string().trim().email('Enter a valid email address'),
});
