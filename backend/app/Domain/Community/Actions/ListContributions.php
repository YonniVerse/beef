<?php

declare(strict_types=1);

namespace App\Domain\Community\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Community\Models\Contribution;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use Illuminate\Database\Eloquent\Builder;
use Illuminate\Pagination\LengthAwarePaginator;
use Illuminate\Support\Collection;

/** Prépare la page admin sans jamais exposer d'adresse électronique. */
final class ListContributions
{
    public const PAGE_SIZE = 50;

    public const FILTERS = ['all', 'pending', 'places', 'menu_items'];

    /** @return LengthAwarePaginator<int, array<string, mixed>> */
    public function handle(string $filter, int $page): LengthAwarePaginator
    {
        $query = Contribution::query()->orderByDesc('created_at')->orderByDesc('id');
        $this->applyFilter($query, $filter);
        $paginator = $query->paginate(self::PAGE_SIZE, ['*'], 'page', $page);
        $rows = $paginator->getCollection();

        $places = $this->placesOf($rows);
        $items = MenuItem::whereIn('id', $rows->where('subject_type', 'menu_item')->pluck('subject_id')->unique())->get()->keyBy('id');
        $authors = User::whereIn('id', $rows->pluck('author_id')->filter()->unique())->get(['id', 'name', 'is_adding_blocked'])->keyBy('id');
        /** @var LengthAwarePaginator<int, array<string, mixed>> $presented */
        $presented = $paginator->through(fn (Contribution $contribution): array => $this->present($contribution, $places, $items, $authors));

        return $presented;
    }

    /** @param Builder<Contribution> $query */
    private function applyFilter(Builder $query, string $filter): void
    {
        if ($filter === 'places') {
            $query->where('subject_type', 'place');
        } elseif ($filter === 'menu_items') {
            $query->where('subject_type', 'menu_item');
        } elseif ($filter === 'pending') {
            $query->where('subject_type', 'place')
                ->whereIn('subject_id', Place::query()->where('is_pending', true)->select('id'));
        }
    }

    /**
     * @param  Collection<string, Place>  $places
     * @param  Collection<string, MenuItem>  $items
     * @param  Collection<string, User>  $authors
     * @return array<string, mixed>
     */
    private function present(Contribution $contribution, Collection $places, Collection $items, Collection $authors): array
    {
        $place = $contribution->subject_type === 'place' ? $places->get($contribution->subject_id) : null;
        $item = $contribution->subject_type === 'menu_item' ? $items->get($contribution->subject_id) : null;
        $itemPlace = $item === null ? null : $places->get($item->place_id);
        $author = $contribution->author_id === null ? null : $authors->get($contribution->author_id);

        return [
            'id' => $contribution->id,
            'kind' => $contribution->kind,
            'subjectType' => $contribution->subject_type,
            'subjectId' => $contribution->subject_id,
            'subjectName' => $place->name ?? $item->name ?? 'Inconnu',
            'before' => $contribution->before,
            'after' => $contribution->after,
            'createdAt' => $contribution->created_at->toIso8601String(),
            'cancelledAt' => $contribution->cancelled_at?->toIso8601String(),
            'author' => $author === null ? null : [
                'id' => $author->id, 'name' => $author->name, 'isBlocked' => $author->is_adding_blocked,
            ],
            'authorLabel' => $author->name ?? ($contribution->kind === 'import' ? 'Import' : 'Ancien membre'),
            'place' => $place === null ? null : [
                'id' => $place->id, 'name' => $place->name, 'isPending' => $place->is_pending,
                'isHidden' => $place->is_hidden, 'isVerified' => $place->is_verified,
            ],
            'menuItem' => $item === null ? null : [
                'id' => $item->id, 'name' => $item->name, 'isRetired' => $item->is_retired,
                'placeName' => $itemPlace?->name,
            ],
        ];
    }

    /**
     * @param  Collection<int, Contribution>  $rows
     * @return Collection<string, Place>
     */
    private function placesOf(Collection $rows): Collection
    {
        $direct = $rows->where('subject_type', 'place')->pluck('subject_id');
        $itemPlaces = MenuItem::whereIn('id', $rows->where('subject_type', 'menu_item')->pluck('subject_id')->unique())
            ->pluck('place_id');

        return Place::whereIn('id', $direct->merge($itemPlaces)->unique())->get()->keyBy('id');
    }
}
