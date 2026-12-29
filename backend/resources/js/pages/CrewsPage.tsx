import { AdminLayout } from '../components/AdminLayout';
import { Table } from '../components/ui/Table';
import type { Crew } from '../types';

export default function CrewsPage({ crews = [] }: { crews?: Crew[] }) {
    return (
        <AdminLayout page="crews">
            <div className="hidden md:block">
                <Table>
                    <thead>
                        <tr>
                            <th className="p-3">Groupe</th>
                            <th className="p-3">Membres</th>
                        </tr>
                    </thead>
                    <tbody>
                        {crews.map((crew) => (
                            <tr key={crew.id} className="border-t">
                                <td className="p-3">{crew.name}</td>
                                <td className="p-3">{crew.members_count}</td>
                            </tr>
                        ))}
                    </tbody>
                </Table>
            </div>
            <ul className="grid gap-3 md:hidden">
                {crews.map((crew) => (
                    <li key={crew.id} className="rounded-lg border border-stone-200 bg-white p-4">
                        <h2 className="font-semibold">{crew.name}</h2>
                        <p className="mt-1 text-sm text-stone-700">{crew.members_count} membres</p>
                    </li>
                ))}
            </ul>
            {crews.length === 0 && <p className="text-sm text-stone-700">Aucun groupe enregistré.</p>}
        </AdminLayout>
    );
}
