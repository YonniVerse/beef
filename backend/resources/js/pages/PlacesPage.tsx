import { useForm } from '@inertiajs/react';
import { useMemo, useState } from 'react';
import { AdminLayout } from '../components/AdminLayout';
import { Button } from '../components/ui/Button';
import { Dialog } from '../components/ui/Dialog';
import { Field } from '../components/ui/Input';
import { Table } from '../components/ui/Table';
import type { Place } from '../types';

const placeTypes = [
    ['restaurant', 'Restaurant'],
    ['fast_food', 'Restauration rapide'],
    ['cafe', 'Café'],
    ['bar', 'Bar'],
    ['street_food', 'Cuisine de rue'],
    ['spot', 'Endroit'],
] as const;
const searchInputClassName = [
    'rounded-lg border p-2.5 focus-visible:outline focus-visible:outline-2',
    'focus-visible:outline-red-700',
].join(' ');

export default function PlacesPage({ places = [] }: { places?: Place[] }) {
    const [query, setQuery] = useState('');
    const [onlyEmpty, setOnlyEmpty] = useState(false);
    const [selected, setSelected] = useState<Place | null>(null);
    const visible = useMemo(() => {
        const normalizedQuery = normalizeSearchText(query);

        return places.filter(
            (place) =>
                normalizeSearchText(place.name).includes(normalizedQuery) && (!onlyEmpty || !place.menu_items_exists),
        );
    }, [places, query, onlyEmpty]);

    return (
        <AdminLayout page="places">
            <section className="rounded-xl bg-white p-5 shadow-sm">
                <div className="mb-4 flex flex-wrap gap-3">
                    <label className="grid min-w-0 flex-1 gap-1 text-sm font-medium">
                        <span>Rechercher</span>
                        <input
                            value={query}
                            onChange={(event) => setQuery(event.target.value)}
                            className={searchInputClassName}
                        />
                    </label>
                    <label className="flex items-end gap-2 pb-2 text-sm">
                        <input
                            type="checkbox"
                            checked={onlyEmpty}
                            onChange={(event) => setOnlyEmpty(event.target.checked)}
                            className="h-5 w-5"
                        />
                        Sans carte
                    </label>
                </div>
                <div className="hidden md:block">
                    <Table>
                        <thead>
                            <tr>
                                <th className="p-3">Nom</th>
                                <th className="p-3">Type</th>
                                <th className="p-3">Adresse</th>
                                <th className="p-3">Action</th>
                            </tr>
                        </thead>
                        <tbody>
                            {visible.map((place) => (
                                <tr key={place.id} className="border-t">
                                    <td className="p-3">{place.name}</td>
                                    <td className="p-3">{placeTypeLabel(place.type)}</td>
                                    <td className="p-3">{place.address ?? 'Sans adresse'}</td>
                                    <td className="p-3">
                                        <Button type="button" onClick={() => setSelected(place)}>
                                            Modifier
                                        </Button>
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </Table>
                </div>
                <ul className="grid gap-3 md:hidden">
                    {visible.map((place) => (
                        <li key={place.id} className="rounded-lg border border-stone-200 p-4">
                            <h2 className="font-semibold">{place.name}</h2>
                            <p className="mt-1 text-sm text-stone-700">{placeTypeLabel(place.type)}</p>
                            <p className="mt-1 text-sm text-stone-700">{place.address ?? 'Sans adresse'}</p>
                            <Button type="button" className="mt-3" onClick={() => setSelected(place)}>
                                Modifier
                            </Button>
                        </li>
                    ))}
                </ul>
            </section>
            {selected && <PlaceDialog place={selected} onClose={() => setSelected(null)} />}
        </AdminLayout>
    );
}

export function PlaceDialog({ place, onClose }: { place: Place; onClose: () => void }) {
    const form = useForm({
        name: place.name,
        type: place.type,
        address: place.address ?? '',
        latitude: String(place.latitude),
        longitude: String(place.longitude),
    });

    return (
        <Dialog open={true} onClose={onClose}>
            <form
                onSubmit={(event) => {
                    event.preventDefault();
                    form.patch(`/admin/places/${place.id}`, { onSuccess: onClose });
                }}
                className="grid gap-3"
            >
                <Field
                    label="Nom"
                    value={form.data.name}
                    onChange={(event) => form.setData('name', event.target.value)}
                />
                <label className="grid gap-1 text-sm font-medium">
                    <span>Type</span>
                    <select
                        value={form.data.type}
                        onChange={(event) => form.setData('type', event.target.value)}
                        className="rounded-lg border border-stone-300 bg-white p-2.5"
                    >
                        {placeTypes.map(([value, label]) => (
                            <option key={value} value={value}>
                                {label}
                            </option>
                        ))}
                    </select>
                </label>
                <Field
                    label="Adresse"
                    value={form.data.address}
                    onChange={(event) => form.setData('address', event.target.value)}
                />
                <Field
                    label="Latitude"
                    value={form.data.latitude}
                    onChange={(event) => form.setData('latitude', event.target.value)}
                />
                <Field
                    label="Longitude"
                    value={form.data.longitude}
                    onChange={(event) => form.setData('longitude', event.target.value)}
                />
                <Button type="submit">Enregistrer</Button>
            </form>
        </Dialog>
    );
}

function normalizeSearchText(value: string): string {
    return value
        .normalize('NFD')
        .replace(/\p{Diacritic}/gu, '')
        .toLocaleLowerCase('fr-FR');
}

function placeTypeLabel(type: string): string {
    return placeTypes.find(([value]) => value === type)?.[1] ?? type;
}
