import { useForm } from '@inertiajs/react';
import { useState, type FormEvent } from 'react';
import { preparePlacePhoto, type CropPosition } from '../placePhoto';
import { Button } from '../ui/Button';
import { Dialog } from '../ui/Dialog';
import { Field } from '../ui/Input';
import type { Place } from '../../types';
import { PhotoCropper } from './PhotoCropper';

const fileInputClassName = [
    'w-full min-w-0 cursor-pointer text-sm font-normal file:mr-3 file:min-h-11 file:cursor-pointer',
    'file:rounded-lg file:border file:border-stone-300 file:bg-white file:px-4 file:font-semibold',
].join(' ');
const unreadablePhoto = 'La photo est illisible.';

const placeTypes = [
    ['restaurant', 'Restaurant'],
    ['fast_food', 'Restauration rapide'],
    ['cafe', 'Café'],
    ['bar', 'Bar'],
    ['street_food', 'Cuisine de rue'],
    ['spot', 'Endroit'],
] as const;

type PlaceForm = {
    name: string;
    aliases: string;
    type: string;
    address: string;
    phone: string;
    openingHours: string;
    latitude: string;
    longitude: string;
    isClosed: boolean;
    photo: File | null;
    photoCredit: string;
    removePhoto: boolean;
};

export function PlaceDialog({ place, onClose }: { place: Place; onClose: () => void }) {
    const form = useForm<PlaceForm>({
        name: place.name,
        aliases: place.aliases.join('\n'),
        type: place.type,
        address: place.address ?? '',
        phone: place.phone ?? '',
        openingHours: place.opening_hours ?? '',
        latitude: String(place.latitude),
        longitude: String(place.longitude),
        isClosed: place.is_closed,
        photo: null,
        photoCredit: place.photo_credit ?? '',
        removePhoto: false,
    });
    const [crop, setCrop] = useState<CropPosition>({ x: 0.5, y: 0.5 });
    const [photoError, setPhotoError] = useState<string | null>(null);

    const submit = async (event: FormEvent) => {
        event.preventDefault();
        try {
            const photo = form.data.photo ? await preparePlacePhoto(form.data.photo, crop) : null;
            form.transform((data) => ({
                ...data,
                _method: 'patch',
                aliases: data.aliases
                    .split('\n')
                    .map((alias) => alias.trim())
                    .filter(Boolean),
                photo,
                isClosed: data.isClosed ? '1' : '0',
                removePhoto: data.removePhoto ? '1' : '0',
            }));
            form.post('/admin/places/' + place.id, { forceFormData: true, onSuccess: onClose });
        } catch (error: unknown) {
            setPhotoError(error instanceof Error ? error.message : unreadablePhoto);
        }
    };

    return (
        <Dialog open={true} onClose={onClose}>
            <form onSubmit={submit} className="grid grid-cols-[minmax(0,1fr)] gap-4">
                <section className="grid gap-3">
                    <h2 className="text-lg font-semibold">Infos</h2>
                    <Field
                        label="Nom"
                        value={form.data.name}
                        onChange={(event) => form.setData('name', event.target.value)}
                    />
                    <label className="grid gap-1 text-sm font-medium">
                        <span>Alias, un par ligne</span>
                        <textarea
                            value={form.data.aliases}
                            onChange={(event) => form.setData('aliases', event.target.value)}
                            className="rounded-lg border border-stone-300 p-2.5"
                            rows={3}
                        />
                    </label>
                    <label className="grid gap-1 text-sm font-medium">
                        <span>Type</span>
                        <select
                            aria-label="Type"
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
                        label="Téléphone"
                        value={form.data.phone}
                        onChange={(event) => form.setData('phone', event.target.value)}
                    />
                    <label className="grid gap-1 text-sm font-medium">
                        <span>Horaires</span>
                        <textarea
                            value={form.data.openingHours}
                            onChange={(event) => form.setData('openingHours', event.target.value)}
                            rows={4}
                            className="rounded-lg border border-stone-300 p-2.5"
                        />
                    </label>
                    <label className="flex items-center gap-2 text-sm">
                        <input
                            type="checkbox"
                            checked={form.data.isClosed}
                            onChange={(event) => form.setData('isClosed', event.target.checked)}
                            className="h-5 w-5"
                        />
                        Lieu fermé
                    </label>
                </section>
                <section className="grid gap-3">
                    <h2 className="text-lg font-semibold">Position</h2>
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
                </section>
                <section className="grid gap-3">
                    <h2 className="text-lg font-semibold">Photo</h2>
                    {form.data.photo ? (
                        <PhotoCropper
                            file={form.data.photo}
                            position={crop}
                            onMove={setCrop}
                            onUnreadable={() => setPhotoError(unreadablePhoto)}
                        />
                    ) : (
                        place.photo_thumbnail_url && (
                            <img
                                src={place.photo_thumbnail_url}
                                alt="Photo actuelle du lieu"
                                className="aspect-video w-full rounded-lg object-cover"
                            />
                        )
                    )}
                    <label className="grid gap-1 text-sm font-medium">
                        <span>Photo du lieu</span>
                        <input
                            type="file"
                            accept="image/jpeg,image/webp"
                            className={fileInputClassName}
                            onChange={(event) => {
                                setPhotoError(null);
                                setCrop({ x: 0.5, y: 0.5 });
                                form.setData((data) => ({
                                    ...data,
                                    photo: event.target.files?.[0] ?? null,
                                    removePhoto: false,
                                }));
                            }}
                        />
                    </label>
                    {(photoError || form.errors.photo) && (
                        <p role="alert" className="text-sm text-red-700">
                            {photoError ?? form.errors.photo}
                        </p>
                    )}
                    <Field
                        label="Crédit photo (facultatif)"
                        value={form.data.photoCredit}
                        onChange={(event) => form.setData('photoCredit', event.target.value)}
                    />
                    <p className="text-sm text-stone-600">
                        Choisis une photo dont tu as les droits et indique son crédit si nécessaire.
                    </p>
                    {place.photo_url && !form.data.photo && (
                        <label className="flex items-center gap-2 text-sm">
                            <input
                                type="checkbox"
                                checked={form.data.removePhoto}
                                onChange={(event) => form.setData('removePhoto', event.target.checked)}
                                className="h-5 w-5"
                            />
                            Supprimer la photo
                        </label>
                    )}
                </section>
                {Object.entries(form.errors)
                    .filter(([field]) => field !== 'photo')
                    .map(([field, message]) => (
                        <p key={field} role="alert" className="text-sm text-red-700">
                            {message}
                        </p>
                    ))}
                <Button type="submit" disabled={form.processing}>
                    {form.processing ? 'Enregistrement...' : 'Enregistrer'}
                </Button>
            </form>
        </Dialog>
    );
}
