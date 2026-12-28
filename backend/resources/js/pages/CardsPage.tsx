import { router, useForm } from '@inertiajs/react';
import { useEffect, useRef, useState } from 'react';
import { AdminLayout } from '../components/AdminLayout';
import { Button } from '../components/ui/Button';
import { Dialog } from '../components/ui/Dialog';
import type { MenuItem, Place, Preview } from '../types';

type CardsProps = {
    places?: Place[];
    menuItems?: MenuItem[];
    preview?: Preview;
    selectedPlaceId?: string;
};
const priceInputClassName = [
    'w-24 rounded border p-1 focus-visible:outline focus-visible:outline-2',
    'focus-visible:outline-red-700',
].join(' ');

export default function CardsPage({ places = [], menuItems = [], preview, selectedPlaceId }: CardsProps) {
    const form = useForm({ placeId: selectedPlaceId ?? '', text: '', file: null as File | null });
    const [currentPlaceId, setCurrentPlaceId] = useState(selectedPlaceId ?? '');
    const [confirm, setConfirm] = useState(false);

    useEffect(() => {
        if (selectedPlaceId !== undefined) {
            setCurrentPlaceId(selectedPlaceId);
            form.setData('placeId', selectedPlaceId);
        }
    }, [selectedPlaceId]);

    const selectPlace = (placeId: string) => {
        setCurrentPlaceId(placeId);
        form.setData('placeId', placeId);
        if (placeId) {
            router.get('/admin/cards', { placeId }, { preserveState: true, preserveScroll: true });
        }
    };

    const submit = (event: React.FormEvent) => {
        event.preventDefault();
        form.post('/admin/cards/preview', { forceFormData: true });
    };

    const currentItems = menuItems.filter((item) => item.place_id === currentPlaceId);

    return (
        <AdminLayout page="cards">
            <section className="grid items-start gap-6 *:min-w-0 lg:grid-cols-2">
                <form onSubmit={submit} className="grid gap-4 rounded-xl bg-white p-5 shadow-sm *:min-w-0">
                    <h2 className="text-lg font-semibold">Importer une carte</h2>
                    <label className="grid gap-1 text-sm font-medium">
                        <span>Lieu</span>
                        <select
                            value={form.data.placeId}
                            onChange={(event) => selectPlace(event.target.value)}
                            className="w-full min-w-0 rounded-lg border p-2.5"
                            required
                        >
                            <option value="">Choisir un lieu</option>
                            {places.map((place) => (
                                <option key={place.id} value={place.id}>
                                    {place.name}
                                </option>
                            ))}
                        </select>
                    </label>
                    <label className="grid gap-1 text-sm font-medium">
                        <span>Carte JSON</span>
                        <textarea
                            value={form.data.text}
                            onChange={(event) => form.setData('text', event.target.value)}
                            rows={8}
                            className="rounded-lg border p-3 font-mono text-sm"
                        />
                    </label>
                    <label className="grid gap-1 text-sm font-medium">
                        <span>Fichier JSON</span>
                        <input
                            type="file"
                            accept="application/json"
                            onChange={(event) => form.setData('file', event.target.files?.[0] ?? null)}
                            className="rounded-lg border p-2"
                        />
                    </label>
                    <Button type="submit" disabled={form.processing}>
                        Aperçu
                    </Button>
                </form>
                <CurrentCard items={currentItems} placeId={currentPlaceId} />
            </section>
            {preview && <PreviewCard preview={preview} confirm={confirm} setConfirm={setConfirm} />}
        </AdminLayout>
    );
}

export function CurrentCard({ items, placeId }: { items: MenuItem[]; placeId: string }) {
    const selectedItems = items.filter((item) => item.place_id === placeId);
    const sections = selectedItems.reduce<Record<string, MenuItem[]>>((grouped, item) => {
        const section = item.section ?? 'Sans section';
        grouped[section] = [...(grouped[section] ?? []), item];
        return grouped;
    }, {});

    return (
        <section className="rounded-xl bg-white p-5 shadow-sm">
            <h2 className="mb-4 text-lg font-semibold">Carte actuelle</h2>
            {!placeId && <p className="text-sm text-stone-700">Choisissez un lieu pour afficher sa carte.</p>}
            {placeId && Object.keys(sections).length === 0 && (
                <p className="text-sm text-stone-700">Ce lieu n’a encore aucun plat.</p>
            )}
            <div className="grid gap-5">
                {Object.entries(sections).map(([section, sectionItems]) => (
                    <div key={section}>
                        <h3 className="mb-2 font-semibold">{section}</h3>
                        <ul className="grid gap-3">
                            {sectionItems.map((item) => (
                                <li key={item.id} className="rounded-lg border border-stone-200 p-3">
                                    <p className="font-medium">{item.name}</p>
                                    <div className="mt-2 flex flex-wrap gap-3">
                                        {item.sizes.map((size, index) => (
                                            <PriceInput
                                                key={size.label ?? `size-${index}`}
                                                item={item}
                                                sizeIndex={index}
                                            />
                                        ))}
                                    </div>
                                </li>
                            ))}
                        </ul>
                    </div>
                ))}
            </div>
        </section>
    );
}

export function PriceInput({ item, sizeIndex }: { item: MenuItem; sizeIndex: number }) {
    const size = item.sizes[sizeIndex];
    const initialPrice = size.price?.toString() ?? '';
    const [price, setPrice] = useState(initialPrice);
    const savedPrice = useRef(initialPrice);

    const save = () => {
        if (price === savedPrice.current) {
            return;
        }

        const value = price === '' ? null : Number(price);
        const sizes = item.sizes.map((current, index) =>
            index === sizeIndex ? { ...current, price: value } : current,
        );
        router.patch(`/admin/menu-items/${item.id}`, { sizes } as never);
        savedPrice.current = price;
    };

    return (
        <label className="inline-flex min-w-0 items-center gap-1 text-sm">
            <span>{size.label ?? 'Prix'}</span>
            <input
                aria-label={`Prix ${item.name} ${size.label ?? ''}`}
                value={price}
                onChange={(event) => setPrice(event.target.value)}
                onBlur={save}
                inputMode="numeric"
                className={priceInputClassName}
            />
        </label>
    );
}

export function PreviewCard({
    preview,
    confirm,
    setConfirm,
}: {
    preview: Preview;
    confirm: boolean;
    setConfirm: (value: boolean) => void;
}) {
    return (
        <section className="mt-6 rounded-xl bg-white p-5 shadow-sm">
            <h2 className="text-lg font-semibold">Aperçu pour {preview.placeName}</h2>
            <p className="mt-1 text-sm text-stone-700">{preview.items.length} plats</p>
            <ul className="mt-4 grid gap-2 text-sm">
                {preview.changes?.added.map((name) => (
                    <li key={`added-${name}`}>Ajouté : {name}</li>
                ))}
                {preview.changes?.changed.map((change) => (
                    <li key={`changed-${change.name}`}>
                        Modifié : {change.name}, {formatSizes(change.old)} vers {formatSizes(change.new)}
                    </li>
                ))}
                {preview.changes?.retired.map((name) => (
                    <li key={`retired-${name}`}>Retiré : {name}</li>
                ))}
            </ul>
            <Button type="button" className="mt-4" onClick={() => setConfirm(true)}>
                Confirmer l’import
            </Button>
            <Dialog open={confirm} onClose={() => setConfirm(false)}>
                <h3 className="text-lg font-semibold">Confirmer la carte</h3>
                <p className="mt-2 text-sm text-stone-700">Les changements seront enregistrés.</p>
                <Button
                    type="button"
                    className="mt-4"
                    onClick={() =>
                        router.post('/admin/cards/import', {
                            placeId: preview.placeId,
                            card: preview.card,
                        })
                    }
                >
                    Confirmer
                </Button>
            </Dialog>
        </section>
    );
}

function formatSizes(value: unknown): string {
    if (!Array.isArray(value)) {
        return 'Prix non renseigné';
    }

    return value
        .map((size) => {
            if (!size || typeof size !== 'object') {
                return 'Prix non renseigné';
            }

            const price =
                'price' in size && typeof size.price === 'number'
                    ? `${new Intl.NumberFormat('fr-FR').format(size.price)} MGA`
                    : 'Prix non renseigné';
            const label = 'label' in size && typeof size.label === 'string' ? size.label : 'Prix';

            return `${label} : ${price}`;
        })
        .join(', ');
}
