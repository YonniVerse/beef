import { Link, router } from '@inertiajs/react';
import { useRef, useState } from 'react';
import { AdminLayout } from '../components/AdminLayout';
import { ContributionActions } from '../components/admin/ContributionActions';
import { ContributionChanges, ContributionSubject, formatDate } from '../components/admin/ContributionDetails';
import { Button } from '../components/ui/Button';
import { Dialog } from '../components/ui/Dialog';
import { Table } from '../components/ui/Table';
import type { Contribution, ContributionPage } from '../types';

const filters = [
    ['all', 'Tout'],
    ['pending', 'En attente'],
    ['places', 'Lieux'],
    ['menu_items', 'Plats'],
] as const;

type Confirmation = { action: 'hide' | 'block'; contribution: Contribution };

export default function CommunityPage({
    filter = 'all',
    contributions,
}: {
    filter?: string;
    contributions?: ContributionPage | null;
}) {
    const [busy, setBusy] = useState(false);
    const busyRef = useRef(false);
    const [confirmation, setConfirmation] = useState<Confirmation | null>(null);
    const rows = contributions?.data ?? [];
    const currentPage = contributions?.current_page ?? 1;
    const lastPage = contributions?.last_page ?? 1;
    const total = contributions?.total ?? 0;

    const act = (url: string) => {
        if (busyRef.current) return;
        busyRef.current = true;
        setBusy(true);
        router.post(
            url,
            {},
            {
                preserveScroll: true,
                onFinish: () => {
                    busyRef.current = false;
                    setBusy(false);
                },
            },
        );
    };

    const ask = (action: 'hide' | 'block', contribution: Contribution) => {
        if (!busyRef.current) setConfirmation({ action, contribution });
    };

    const confirm = () => {
        if (!confirmation || busyRef.current) return;
        const { action, contribution } = confirmation;
        setConfirmation(null);
        if (action === 'hide' && contribution.place) {
            act(`/admin/community/places/${contribution.place.id}/hide`);
        }
        if (action === 'block' && contribution.author) {
            act(`/admin/community/accounts/${contribution.author.id}/block`);
        }
    };

    return (
        <AdminLayout page="community">
            <section className="min-w-0 rounded-xl bg-white p-4 shadow-sm sm:p-5">
                <div className="mb-4 flex flex-wrap items-center gap-2">
                    {filters.map(([value, label]) => (
                        <Link
                            key={value}
                            href={value === 'all' ? '/admin/community' : `/admin/community?filter=${value}`}
                            className={`rounded-lg px-3 py-2 text-sm ${
                                filter === value ? 'bg-stone-900 text-white' : 'border border-stone-200 text-stone-700'
                            }`}
                        >
                            {label}
                        </Link>
                    ))}
                    <p className="ml-auto text-sm text-stone-600">
                        {total} contribution{total > 1 ? 's' : ''}
                    </p>
                </div>
                {rows.length === 0 ? (
                    <p className="text-sm text-stone-600">Aucune contribution pour ce filtre.</p>
                ) : (
                    <>
                        <DesktopRows rows={rows} busy={busy} act={act} ask={ask} />
                        <MobileRows rows={rows} busy={busy} act={act} ask={ask} />
                    </>
                )}
                {lastPage > 1 && (
                    <nav className="mt-4 flex flex-wrap items-center justify-between gap-2" aria-label="Pagination">
                        <PageLink filter={filter} page={currentPage - 1} disabled={currentPage <= 1}>
                            Précédent
                        </PageLink>
                        <span className="text-sm text-stone-700">
                            Page {currentPage} sur {lastPage}
                        </span>
                        <PageLink filter={filter} page={currentPage + 1} disabled={currentPage >= lastPage}>
                            Suivant
                        </PageLink>
                    </nav>
                )}
            </section>
            <Dialog open={confirmation !== null} onClose={() => setConfirmation(null)}>
                <h2 className="text-lg font-semibold">
                    {confirmation?.action === 'hide' ? 'Masquer ce lieu ?' : 'Bloquer les ajouts ?'}
                </h2>
                <p className="mt-2 break-words text-sm text-stone-700">
                    {confirmation?.action === 'hide'
                        ? `${confirmation.contribution.subjectName} disparaîtra de la carte. Les repas déjà enregistrés restent lisibles.`
                        : `Les prochains lieux de ${confirmation?.contribution.authorLabel ?? 'ce compte'} seront acceptés en attente.`}
                </p>
                <Button type="button" className="mt-4 bg-red-700 hover:bg-red-800" disabled={busy} onClick={confirm}>
                    Confirmer
                </Button>
            </Dialog>
        </AdminLayout>
    );
}

type RowProps = {
    rows: Contribution[];
    busy: boolean;
    act: (url: string) => void;
    ask: (action: 'hide' | 'block', contribution: Contribution) => void;
};

function DesktopRows({ rows, busy, act, ask }: RowProps) {
    return (
        <div className="hidden md:block">
            <Table>
                <thead>
                    <tr>
                        <th className="p-3">Quoi</th>
                        <th className="p-3">Avant et après</th>
                        <th className="p-3">Par qui</th>
                        <th className="p-3">Quand</th>
                        <th className="p-3">Actions</th>
                    </tr>
                </thead>
                <tbody>
                    {rows.map((contribution) => (
                        <tr key={contribution.id} className="border-t align-top">
                            <td className="p-3">
                                <ContributionSubject contribution={contribution} />
                            </td>
                            <td className="max-w-md p-3">
                                <ContributionChanges contribution={contribution} />
                            </td>
                            <td className="p-3">{contribution.authorLabel}</td>
                            <td className="p-3 whitespace-nowrap">{formatDate(contribution.createdAt)}</td>
                            <td className="p-3">
                                <ContributionActions contribution={contribution} busy={busy} act={act} ask={ask} />
                            </td>
                        </tr>
                    ))}
                </tbody>
            </Table>
        </div>
    );
}

function MobileRows({ rows, busy, act, ask }: RowProps) {
    return (
        <ul className="grid min-w-0 gap-3 md:hidden">
            {rows.map((contribution) => (
                <li key={contribution.id} className="min-w-0 rounded-lg border border-stone-200 p-4">
                    <ContributionSubject contribution={contribution} />
                    <p className="mt-2 break-words text-sm text-stone-700">
                        Par {contribution.authorLabel} le {formatDate(contribution.createdAt)}
                    </p>
                    <div className="mt-3 min-w-0">
                        <ContributionChanges contribution={contribution} />
                    </div>
                    <div className="mt-3">
                        <ContributionActions contribution={contribution} busy={busy} act={act} ask={ask} />
                    </div>
                </li>
            ))}
        </ul>
    );
}

function PageLink({
    filter,
    page,
    disabled,
    children,
}: {
    filter: string;
    page: number;
    disabled: boolean;
    children: string;
}) {
    if (disabled) {
        return <span className="rounded-lg border border-stone-200 px-3 py-2 text-sm text-stone-400">{children}</span>;
    }
    const query = new URLSearchParams({ page: String(page) });
    if (filter !== 'all') query.set('filter', filter);
    return (
        <Link
            href={`/admin/community?${query.toString()}`}
            className="rounded-lg border border-stone-200 px-3 py-2 text-sm"
        >
            {children}
        </Link>
    );
}
