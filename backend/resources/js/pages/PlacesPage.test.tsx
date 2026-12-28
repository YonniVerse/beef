import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, expect, it, vi } from 'vitest';
import { PhotoCropper } from '../components/admin/PhotoCropper';
import PlacesPage, { PlaceDialog } from './PlacesPage';

const mocks = vi.hoisted(() => ({ patch: vi.fn(), post: vi.fn(), transform: vi.fn() }));

vi.mock('@inertiajs/react', () => ({
    useForm: (initial: Record<string, string>) => ({
        data: initial,
        setData: vi.fn(),
        patch: mocks.patch,
        post: mocks.post,
        transform: mocks.transform,
        errors: {},
    }),
    Head: () => null,
    Link: ({ children, ...props }: { children: React.ReactNode; [key: string]: unknown }) => (
        <a {...props}>{children}</a>
    ),
    router: { patch: mocks.patch },
    usePage: () => ({ props: { flash: {} } }),
}));

const places = [
    {
        id: 'place-1',
        name: 'Su e Giù',
        type: 'restaurant',
        address: 'Place Kabary',
        latitude: -12.28,
        longitude: 49.29,
        menu_items_exists: true,
        aliases: ['Su e Giù'],
        phone: null,
        opening_hours: null,
        is_closed: false,
        photo_url: null,
        photo_thumbnail_url: null,
        photo_credit: null,
    },
    {
        id: 'place-2',
        name: 'Le Nord',
        type: 'cafe',
        address: null,
        latitude: -12.29,
        longitude: 49.3,
        menu_items_exists: false,
        aliases: [],
        phone: null,
        opening_hours: null,
        is_closed: false,
        photo_url: null,
        photo_thumbnail_url: null,
        photo_credit: null,
    },
];

beforeEach(() => vi.clearAllMocks());

it('cherche sans tenir compte des accents ni de la casse', () => {
    render(<PlacesPage places={places} />);

    fireEvent.change(screen.getByLabelText('Rechercher'), { target: { value: 'giu' } });

    expect(screen.getAllByText('Su e Giù')).toHaveLength(2);
    expect(screen.queryByText('Le Nord')).not.toBeInTheDocument();
});

it('présente les trois sections et la prise de photo', () => {
    render(<PlaceDialog place={places[0]} onClose={vi.fn()} />);

    expect(screen.getByRole('heading', { name: 'Infos' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Position' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Photo' })).toBeInTheDocument();
    expect(screen.getByLabelText('Photo du lieu')).toHaveAttribute('accept', 'image/jpeg,image/webp');
    expect(screen.getByLabelText('Photo du lieu')).not.toHaveAttribute('capture');
});

it('monte le formulaire avec les valeurs du lieu sélectionné', () => {
    render(<PlaceDialog place={places[0]} onClose={vi.fn()} />);

    expect(screen.getByLabelText('Nom')).toHaveValue('Su e Giù');
    expect(screen.getByLabelText('Type')).toHaveValue('restaurant');
    expect(screen.getByLabelText('Adresse')).toHaveValue('Place Kabary');
    expect(screen.getByLabelText('Latitude')).toHaveValue('-12.28');
    expect(screen.getByLabelText('Longitude')).toHaveValue('49.29');
});

it('envoie la modification multipart avec la méthode HTTP réelle', async () => {
    render(<PlaceDialog place={places[0]} onClose={vi.fn()} />);

    fireEvent.submit(screen.getByRole('button', { name: 'Enregistrer' }).closest('form') as HTMLFormElement);

    await waitFor(() => {
        expect(mocks.transform).toHaveBeenCalledOnce();
        expect(mocks.post).toHaveBeenCalledWith('/admin/places/place-1', {
            forceFormData: true,
            onSuccess: expect.any(Function),
        });
    });
});

it('déplace le cadrage au clavier sans sortir de la photo', () => {
    vi.stubGlobal('URL', { createObjectURL: () => 'blob:place', revokeObjectURL: vi.fn() });
    const onMove = vi.fn();
    render(
        <PhotoCropper
            file={new File([], 'a.jpg')}
            position={{ x: 0.5, y: 0 }}
            onMove={onMove}
            onUnreadable={vi.fn()}
        />,
    );

    fireEvent.keyDown(screen.getByRole('group'), { key: 'ArrowUp' });
    fireEvent.keyDown(screen.getByRole('group'), { key: 'ArrowRight', shiftKey: true });

    expect(onMove).toHaveBeenNthCalledWith(1, { x: 0.5, y: 0 });
    expect(onMove).toHaveBeenNthCalledWith(2, { x: 0.6, y: 0 });
    vi.unstubAllGlobals();
});
