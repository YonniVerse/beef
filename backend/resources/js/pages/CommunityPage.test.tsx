import { fireEvent, render, screen } from '@testing-library/react';
import { beforeEach, expect, it, vi } from 'vitest';
import CommunityPage from './CommunityPage';
import type { Contribution } from '../types';

const mocks = vi.hoisted(() => ({ post: vi.fn() }));

vi.mock('@inertiajs/react', () => ({
    Head: () => null,
    Link: ({ children, ...props }: { children: React.ReactNode; [key: string]: unknown }) => (
        <a {...props}>{children}</a>
    ),
    router: { post: mocks.post },
    usePage: () => ({ props: { flash: {}, pendingCount: 3 } }),
}));

const contribution: Contribution = {
    id: 'contribution-1',
    kind: 'update',
    subjectType: 'place',
    subjectId: 'place-1',
    subjectName: 'Chez Lala',
    before: { name: 'Chez Lala' },
    after: { name: 'Chez Lala bis' },
    createdAt: '2026-12-28T10:00:00+00:00',
    cancelledAt: null,
    author: { id: 'user-1', name: 'Auteur Public', isBlocked: false },
    authorLabel: 'Auteur Public',
    place: { id: 'place-1', name: 'Chez Lala', isPending: true, isHidden: false, isVerified: false },
    menuItem: null,
};

const page = {
    data: [contribution],
    current_page: 1,
    last_page: 1,
    total: 1,
    per_page: 50,
};

beforeEach(() => vi.clearAllMocks());

it('montre quoi, avant et après, par qui, les actions et le compteur en attente', () => {
    render(<CommunityPage filter="all" contributions={page} />);

    expect(screen.getByRole('link', { name: 'Communauté (3)' })).toBeInTheDocument();
    expect(screen.getAllByText('Chez Lala').length).toBeGreaterThan(0);
    expect(screen.getAllByText('Nom :').length).toBe(4);
    expect(screen.getAllByText('Avant').length).toBe(2);
    expect(screen.getAllByText('Après').length).toBe(2);
    expect(screen.getAllByText('Auteur Public').length).toBeGreaterThan(0);
    expect(screen.getAllByRole('button', { name: 'Accepter' }).length).toBeGreaterThan(0);
    expect(screen.getAllByRole('button', { name: 'Masquer' }).length).toBeGreaterThan(0);
});

it('demande confirmation avant de masquer un lieu', () => {
    render(<CommunityPage filter="all" contributions={page} />);

    fireEvent.click(screen.getAllByRole('button', { name: 'Masquer' })[0]);

    expect(mocks.post).not.toHaveBeenCalled();
    expect(screen.getByRole('heading', { name: 'Masquer ce lieu ?' })).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Confirmer' }));

    expect(mocks.post).toHaveBeenCalledOnce();
    expect(mocks.post.mock.calls[0][0]).toBe('/admin/community/places/place-1/hide');
});

it('demande confirmation avant de bloquer les ajouts', () => {
    render(<CommunityPage filter="all" contributions={page} />);

    fireEvent.click(screen.getAllByRole('button', { name: 'Bloquer les ajouts' })[0]);

    expect(mocks.post).not.toHaveBeenCalled();
    expect(screen.getByRole('heading', { name: 'Bloquer les ajouts ?' })).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Confirmer' }));

    expect(mocks.post).toHaveBeenCalledOnce();
    expect(mocks.post.mock.calls[0][0]).toBe('/admin/community/accounts/user-1/block');
});

it("n'envoie qu'une fois en cas de double clic", () => {
    render(<CommunityPage filter="all" contributions={page} />);
    const buttons = screen.getAllByRole('button', { name: 'Accepter' });

    fireEvent.click(buttons[0]);
    fireEvent.click(buttons[0]);
    fireEvent.click(screen.getAllByRole('button', { name: 'Annuler ce changement' })[0]);

    expect(mocks.post).toHaveBeenCalledOnce();
    expect(buttons[0]).toBeDisabled();
});

it('écrit les prix lisiblement et tait les champs vides d’un ajout', () => {
    const added = {
        name: 'Mine sao',
        sizes: [{ label: 'Grand', price: 12000 }],
        note: null,
        is_retired: false,
        position: 4,
    };
    render(
        <CommunityPage
            contributions={{ ...page, data: [{ ...contribution, kind: 'create', before: null, after: added }] }}
        />,
    );

    expect(screen.getAllByText(/Grand : 12\s000 Ar/u).length).toBeGreaterThan(0);
    expect(screen.queryByText('Remarque :')).not.toBeInTheDocument();
    expect(screen.queryByText(/position/u)).not.toBeInTheDocument();
});
