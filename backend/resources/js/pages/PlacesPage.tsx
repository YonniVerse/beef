import { useMemo, useState } from 'react';
import { AdminLayout } from '../components/AdminLayout';
import { PlaceDialog } from '../components/admin/PlaceDialog';
import { Button } from '../components/ui/Button';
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
const searchInputClassName =
    'rounded-lg border p-2.5 focus-visible:outline focus-visible:outline-2 focus-visible:outline-red-700';

export default function PlacesPage({ places = [] }: { places?: Place[] }) {
    const [query, setQuery] = useState('');
    const [onlyEmpty, setOnlyEmpty] = useState(false);
    const [onlyWithoutPhoto, setOnlyWithoutPhoto] = useState(false);
    const [selected, setSelected] = useState<Place | null>(null);
    const visible = useMemo(() => {
        const normalizedQuery = normalizeSearchText(query);

        return places.filter(
            (place) =>
                normalizeSearchText(place.name).includes(normalizedQuery) &&
                (!onlyEmpty || !place.menu_items_exists) &&
                (!onlyWithoutPhoto || !place.photo_url),
        );
    }, [places, query, onlyEmpty, onlyWithoutPhoto]);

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
                    <label className="flex items-end gap-2 pb-2 text-sm">
                        <input
                            type="checkbox"
                            checked={onlyWithoutPhoto}
                            onChange={(event) => setOnlyWithoutPhoto(event.target.checked)}
                            className="h-5 w-5"
                        />
                        Sans photo
                    </label>
                </div>
                <div className="hidden md:block">
                    <Table>
                        <thead>
                            <tr>
                                <th className="p-3">Nom</th>
                                <th className="p-3">Type</th>
                                <th className="p-3">Adresse</th>
                                <th className="p-3">Photo</th>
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
                                        {place.photo_thumbnail_url ? (
                                            <img
                                                src={place.photo_thumbnail_url}
                                                alt=""
                                                className="h-10 w-16 rounded object-cover"
                                            />
                                        ) : (
                                            'Sans photo'
                                        )}
                                    </td>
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
                            {place.photo_thumbnail_url && (
                                <img
                                    src={place.photo_thumbnail_url}
                                    alt=""
                                    className="mb-3 aspect-video w-full rounded object-cover"
                                />
                            )}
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

export { PlaceDialog } from '../components/admin/PlaceDialog';

function normalizeSearchText(value: string): string {
    return value
        .normalize('NFD')
        .replace(/\p{Diacritic}/gu, '')
        .toLocaleLowerCase('fr-FR');
}

function placeTypeLabel(type: string): string {
    return placeTypes.find(([value]) => value === type)?.[1] ?? type;
}
