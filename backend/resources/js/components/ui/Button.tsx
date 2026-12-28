import type { ButtonHTMLAttributes } from 'react';

const buttonClassName = [
    'rounded-lg bg-stone-900 px-4 py-2 text-sm font-semibold text-white',
    'hover:bg-stone-700 focus-visible:outline focus-visible:outline-2',
    'focus-visible:outline-offset-2 focus-visible:outline-red-700 disabled:opacity-50',
].join(' ');

export function Button({ className = '', ...props }: ButtonHTMLAttributes<HTMLButtonElement>) {
    return <button className={`${buttonClassName} ${className}`} {...props} />;
}
