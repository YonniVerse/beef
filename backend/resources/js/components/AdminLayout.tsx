import { Head, Link, router, usePage } from '@inertiajs/react';
import type { ReactNode } from 'react';
import { Button } from './ui/Button';
import type { AdminProps } from '../types';

const pages = {
    cards: 'Cartes',
    places: 'Lieux',
    community: 'Communauté',
    accounts: 'Comptes',
    crews: 'Groupes',
};
const navigationClassName = [
    'shrink-0 rounded-lg px-3 py-2 text-sm focus-visible:outline',
    'focus-visible:outline-2 focus-visible:outline-red-700',
].join(' ');

export function AdminLayout({ page, children }: { page: string; children: ReactNode }) {
    const { props } = usePage<AdminProps>();
    const title = pages[page as keyof typeof pages] ?? 'Admin';
    const pendingCount = props.pendingCount ?? 0;

    return (
        <>
            <Head title={`${title} | Beef`} />
            <div className="mx-auto flex min-h-screen max-w-6xl min-w-0 flex-col gap-6 p-4 sm:p-8">
                <header className="flex min-w-0 flex-wrap items-center justify-between gap-4">
                    <div className="min-w-0">
                        <p className="text-sm font-semibold uppercase tracking-wide text-red-700">Beef</p>
                        <h1 className="truncate text-3xl font-bold">{title}</h1>
                    </div>
                    <Button type="button" onClick={() => router.post('/admin/logout')}>
                        Déconnexion
                    </Button>
                </header>
                <nav
                    className="flex max-w-full gap-2 overflow-x-auto border-b border-stone-200 pb-3"
                    aria-label="Navigation admin"
                >
                    {Object.entries(pages).map(([key, label]) => (
                        <Link
                            key={key}
                            href={`/admin/${key}`}
                            className={`${navigationClassName} ${
                                page === key ? 'bg-stone-900 text-white' : 'text-stone-700 hover:bg-stone-100'
                            }`}
                        >
                            {key === 'community' ? `${label} (${pendingCount})` : label}
                        </Link>
                    ))}
                </nav>
                {props.flash?.success && (
                    <p className="rounded-lg bg-green-50 p-3 text-sm text-green-900" role="status">
                        {props.flash.success}
                    </p>
                )}
                {props.flash?.error && (
                    <p className="rounded-lg bg-red-50 p-3 text-sm text-red-900" role="alert">
                        {props.flash.error}
                    </p>
                )}
                {props.errors &&
                    Object.values(props.errors).map((error) => (
                        <p key={error} className="rounded-lg bg-red-50 p-3 text-sm text-red-900" role="alert">
                            {error}
                        </p>
                    ))}
                {children}
            </div>
        </>
    );
}
