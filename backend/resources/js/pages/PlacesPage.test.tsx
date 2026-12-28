import { fireEvent, render, screen } from '@testing-library/react';
import { beforeEach, expect, it, vi } from 'vitest';
import PlacesPage, { PlaceDialog } from './PlacesPage';

const mocks = vi.hoisted(() => ({ patch: vi.fn() }));

vi.mock('@inertiajs/react', () => ({
    useForm: (initial: Record<string, string>) => ({ data: initial, setData: vi.fn(), patch: mocks.patch }),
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
    },
    {
        id: 'place-2',
        name: 'Le Nord',
        type: 'cafe',
        address: null,
        latitude: -12.29,
        longitude: 49.3,
        menu_items_exists: false,
    },
];

beforeEach(() => vi.clearAllMocks());

it('cherche sans tenir compte des accents ni de la casse', () => {
    render(<PlacesPage places={places} />);

    fireEvent.change(screen.getByLabelText('Rechercher'), { target: { value: 'giu' } });

    expect(screen.getAllByText('Su e Giù')).toHaveLength(2);
    expect(screen.queryByText('Le Nord')).not.toBeInTheDocument();
});

it('monte le formulaire avec les valeurs du lieu sélectionné', () => {
    render(<PlaceDialog place={places[0]} onClose={vi.fn()} />);

    expect(screen.getByLabelText('Nom')).toHaveValue('Su e Giù');
    expect(screen.getByLabelText('Type')).toHaveValue('restaurant');
    expect(screen.getByLabelText('Adresse')).toHaveValue('Place Kabary');
    expect(screen.getByLabelText('Latitude')).toHaveValue('-12.28');
    expect(screen.getByLabelText('Longitude')).toHaveValue('49.29');
});
