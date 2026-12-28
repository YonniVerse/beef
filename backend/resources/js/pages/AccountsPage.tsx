import { router } from '@inertiajs/react';
import { useState } from 'react';
import { AdminLayout } from '../components/AdminLayout';
import { Button } from '../components/ui/Button';
import { Dialog } from '../components/ui/Dialog';
import { Table } from '../components/ui/Table';
import type { Account } from '../types';

export default function AccountsPage({ accounts = [] }: { accounts?: Account[] }) {
    const [selected, setSelected] = useState<Account | null>(null);
    const disconnect = () => {
        if (selected) {
            router.delete(`/admin/accounts/${selected.id}/devices`, { onSuccess: () => setSelected(null) });
        }
    };

    return (
        <AdminLayout page="accounts">
            <div className="hidden md:block">
                <Table>
                    <thead>
                        <tr>
                            <th className="p-3">Nom</th>
                            <th className="p-3">Adresse</th>
                            <th className="p-3">Action</th>
                        </tr>
                    </thead>
                    <tbody>
                        {accounts.map((account) => (
                            <tr key={account.id} className="border-t">
                                <td className="p-3">{account.name}</td>
                                <td className="p-3">{account.email}</td>
                                <td className="p-3">
                                    <Button type="button" onClick={() => setSelected(account)}>
                                        Déconnecter les téléphones
                                    </Button>
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </Table>
            </div>
            <ul className="grid gap-3 md:hidden">
                {accounts.map((account) => (
                    <li key={account.id} className="rounded-lg border border-stone-200 bg-white p-4">
                        <h2 className="font-semibold">{account.name}</h2>
                        <p className="mt-1 break-words text-sm text-stone-700">{account.email}</p>
                        <Button type="button" className="mt-3" onClick={() => setSelected(account)}>
                            Déconnecter les téléphones
                        </Button>
                    </li>
                ))}
            </ul>
            <Dialog open={selected !== null} onClose={() => setSelected(null)}>
                <h2 className="text-lg font-semibold">Déconnecter {selected?.name}</h2>
                <p className="mt-2 text-sm text-stone-700">Les sessions de l’application seront révoquées.</p>
                <Button type="button" className="mt-4 bg-red-700 hover:bg-red-800" onClick={disconnect}>
                    Confirmer
                </Button>
            </Dialog>
        </AdminLayout>
    );
}
