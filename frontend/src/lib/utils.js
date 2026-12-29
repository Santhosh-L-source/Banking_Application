import { clsx } from 'clsx';
import { twMerge } from 'tailwind-merge';
export function cn(...inputs) {
    return twMerge(clsx(inputs));
}
export function formatINR(amount) {
    const safe = typeof amount === 'number' && Number.isFinite(amount) ? amount : 0;
    return new Intl.NumberFormat('en-IN', {
        style: 'currency',
        currency: 'INR',
        maximumFractionDigits: 2,
    }).format(safe);
}
export function maskAccountNumber(accountNumber) {
    if (!accountNumber)
        return '•••• ••••';
    const cleaned = accountNumber.replace(/\s+/g, '');
    if (cleaned.length <= 4)
        return `•••• ${cleaned}`;
    return `•••• •••• ${cleaned.slice(-4)}`;
}
export function formatDateTime(iso) {
    if (!iso)
        return '—';
    const date = new Date(iso);
    if (Number.isNaN(date.getTime()))
        return iso;
    return new Intl.DateTimeFormat('en-IN', {
        dateStyle: 'medium',
        timeStyle: 'short',
    }).format(date);
}
