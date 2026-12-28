import { fireEvent, render, screen } from '@testing-library/react';
import { beforeEach, expect, it, vi } from 'vitest';
import CardsPage, { CurrentCard, PreviewCard, PriceInput } from './CardsPage';

const mocks = vi.hoisted(() => ({
    patch: vi.fn(),
    post: vi.fn(),
    get: vi.fn(),
}));

vi.mock('@inertiajs/react', () => ({
    router: mocks,
    useForm: vi.fn(),
    Head: () => null,
    Link: ({ children, ...props }: { children: React.ReactNode; [key: string]: unknown }) => (
        <a {...props}>{children}</a>
    ),
    usePage: () => ({ props: { flash: {} } }),
}));

const item = {
    id: 'item-1',
    place_id: 'place-1',
    name: 'Pizza complète',
    category: 'pizza',
    sizes: [
        { label: 'Petite', price: 12000 },
        { label: 'Moyenne', price: 18000 },
        { label: 'Grande', price: 24000 },
    ],
    section: 'Pizzas',
    is_retired: false,
};

beforeEach(() => vi.clearAllMocks());

it('envoie toutes les tailles quand un seul prix change', () => {
    render(<PriceInput item={item} sizeIndex={1} />);

    fireEvent.change(screen.getByLabelText('Prix Pizza complète Moyenne'), { target: { value: '19000' } });
    fireEvent.blur(screen.getByLabelText('Prix Pizza complète Moyenne'));

    expect(mocks.patch).toHaveBeenCalledWith('/admin/menu-items/item-1', {
        sizes: [
            { label: 'Petite', price: 12000 },
            { label: 'Moyenne', price: 19000 },
            { label: 'Grande', price: 24000 },
        ],
    });
});

it('ne sauvegarde pas un prix inchangé', () => {
    render(<PriceInput item={item} sizeIndex={1} />);

    fireEvent.blur(screen.getByLabelText('Prix Pizza complète Moyenne'));

    expect(mocks.patch).not.toHaveBeenCalled();
});

it('n affiche que la carte du lieu sélectionné, rangée par section', () => {
    render(
        <CurrentCard
            items={[item, { ...item, id: 'item-2', place_id: 'place-2', name: 'Autre plat' }]}
            placeId="place-1"
        />,
    );

    expect(screen.getByText('Pizzas')).toBeInTheDocument();
    expect(screen.getByText('Pizza complète')).toBeInTheDocument();
    expect(screen.queryByText('Autre plat')).not.toBeInTheDocument();
});

it('affiche les anciens et nouveaux prix sans JSON', () => {
    render(
        <PreviewCard
            preview={{
                placeName: 'Su e Giù',
                placeId: 'place-1',
                card: '{}',
                items: [],
                changes: {
                    added: [],
                    changed: [
                        {
                            name: 'Pizza complète',
                            old: [{ label: 'Grande', price: 24000 }],
                            new: [{ label: 'Grande', price: 25000 }],
                        },
                    ],
                    retired: [],
                },
            }}
            confirm={false}
            setConfirm={vi.fn()}
        />,
    );

    expect(screen.getByText(/Grande : 24 000 MGA/)).toBeInTheDocument();
    expect(screen.getByText(/Grande : 25 000 MGA/)).toBeInTheDocument();
    expect(screen.queryByText(/\[\{/)).not.toBeInTheDocument();
});
