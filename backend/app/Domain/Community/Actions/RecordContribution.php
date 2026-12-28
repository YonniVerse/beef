<?php

declare(strict_types=1);

namespace App\Domain\Community\Actions;

use App\Domain\Community\Models\Contribution;
use App\Domain\Menu\Data\DishChange;
use App\Domain\Menu\Data\MenuChanges;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;

/** Écrit une ligne d'historique dans la transaction du changement. */
final class RecordContribution
{
    public function __construct(private readonly ContributionSnapshots $snapshots) {}

    /** @param array<string, mixed> $after */
    public function recordCreation(Place|MenuItem $subject, ?string $authorId, array $after): void
    {
        $this->create($subject, $authorId, 'create', null, $after);
    }

    /**
     * @param  array<string, mixed>  $before
     * @param  array<string, mixed>  $after
     */
    public function recordUpdate(Place|MenuItem $subject, ?string $authorId, array $before, array $after): void
    {
        [$changedBefore, $changedAfter] = $this->snapshots->diff($before, $after);

        if ($changedBefore !== []) {
            $this->create($subject, $authorId, 'update', $changedBefore, $changedAfter);
        }
    }

    public function recordImport(string $placeId, ?string $authorId, MenuChanges $changes): void
    {
        if ($changes->added === [] && $changes->changed === [] && $changes->retired === []) {
            return;
        }

        Contribution::create([
            'subject_type' => 'place',
            'subject_id' => $placeId,
            'author_id' => $authorId,
            'kind' => 'import',
            'before' => $this->importBefore($changes),
            'after' => $this->importAfter($changes),
        ]);
    }

    /** @return array<string, mixed> */
    public function placeSnapshot(Place $place): array
    {
        return $this->snapshots->place($place);
    }

    /** @return array<string, mixed> */
    public function menuItemSnapshot(MenuItem $item): array
    {
        return $this->snapshots->menuItem($item);
    }

    /**
     * @param  array<string, mixed>|null  $before
     * @param  array<string, mixed>  $after
     */
    private function create(Place|MenuItem $subject, ?string $authorId, string $kind, ?array $before, array $after): void
    {
        Contribution::create([
            'subject_type' => $subject instanceof Place ? 'place' : 'menu_item',
            'subject_id' => $subject->id,
            'author_id' => $authorId,
            'kind' => $kind,
            'before' => $before,
            'after' => $after,
        ]);
    }

    /** @return array<string, mixed> */
    private function importBefore(MenuChanges $changes): array
    {
        return [
            'changed' => array_map(fn (DishChange $change): array => [
                'id' => $change->item->id,
                'name' => $change->item->name,
                'values' => $this->snapshots->normalizeFields($change->before),
            ], $changes->changed),
            'retired' => array_map(fn (MenuItem $item): array => [
                'id' => $item->id, 'name' => $item->name,
            ], $changes->retired),
        ];
    }

    /** @return array<string, mixed> */
    private function importAfter(MenuChanges $changes): array
    {
        return [
            'added' => array_map(fn (MenuItem $item): array => [
                'id' => $item->id, 'name' => $item->name,
            ], $changes->added),
            'changed' => array_map(function (DishChange $change): array {
                $beforeFields = $this->snapshots->normalizeFields($change->before);
                $after = $this->snapshots->menuItem($change->item);

                return [
                    'id' => $change->item->id,
                    'name' => $change->item->name,
                    'values' => array_intersect_key($after, $beforeFields),
                ];
            }, $changes->changed),
            'retired' => array_map(fn (MenuItem $item): array => [
                'id' => $item->id, 'name' => $item->name,
            ], $changes->retired),
        ];
    }
}
