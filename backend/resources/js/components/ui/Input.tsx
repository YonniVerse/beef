import type { InputHTMLAttributes } from 'react';

const inputClassName = [
    'rounded-lg border border-stone-300 bg-white p-2.5',
    'focus-visible:outline focus-visible:outline-2 focus-visible:outline-red-700',
].join(' ');

export function Field({ label, ...props }: InputHTMLAttributes<HTMLInputElement> & { label: string }) {
    return (
        <label className="grid gap-1 text-sm font-medium">
            <span>{label}</span>
            <input className={inputClassName} {...props} />
        </label>
    );
}
