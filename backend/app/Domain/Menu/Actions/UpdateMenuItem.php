<?php

declare(strict_types=1);

namespace App\Domain\Menu\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Community\Actions\RecordContribution;
use App\Domain\Community\Exceptions\AddingBlocked;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Menu\Exceptions\MenuItemNotFound;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

final class UpdateMenuItem
{
    public function __construct(
        private readonly CheckDishName $checkDishName,
        private readonly RecordContribution $recordContribution,
    ) {}

    /** @param array<string, mixed> $changes retirer un plat se fait avec `is_retired` */
    public function handle(string $menuItemId, array $changes, ?User $actor = null): MenuItem
    {
        if (($actor?->getAttributes()['is_adding_blocked'] ?? false) === true) {
            throw new AddingBlocked;
        }
        $crewId = $actor === null ? null : CrewMember::where('user_id', $actor->id)->value('crew_id');

        return $this->update($menuItemId, $changes, $actor?->id, is_string($crewId) ? $crewId : null, false);
    }

    /** @param array<string, mixed> $changes */
    public function handleAsAdmin(string $menuItemId, array $changes, ?User $actor = null): MenuItem
    {
        return $this->update($menuItemId, $changes, $actor?->id, null, true);
    }

    /** @param array<string, mixed> $changes */
    private function update(string $menuItemId, array $changes, ?string $authorId, ?string $crewId, bool $isAdmin): MenuItem
    {
        if (! Str::isUuid($menuItemId)) {
            throw new MenuItemNotFound;
        }

        return DB::transaction(function () use ($menuItemId, $changes, $authorId, $crewId, $isAdmin): MenuItem {
            $placeId = MenuItem::whereKey($menuItemId)->value('place_id');
            $place = is_string($placeId) ? Place::lockForUpdate()->find($placeId) : null;
            if ($place === null || (! $isAdmin && ! $this->isAccessible($place, $crewId))) {
                throw new MenuItemNotFound;
            }

            $item = MenuItem::whereKey($menuItemId)->lockForUpdate()->first() ?? throw new MenuItemNotFound;
            $before = $this->recordContribution->menuItemSnapshot($item);
            $oldPrices = array_map(fn (array $size): ?int => $size['price'], $item->sizes);
            $item->fill($changes);

            if (! $item->is_retired) {
                $this->checkDishName->handle($item->place_id, $item->name, $item->id);
            }

            if ($item->isDirty('category')) {
                $item->is_counted = $item->category->isCountedByDefault();
            }
            if ($item->isDirty('section')) {
                $item->position = MenuItem::nextPosition($item->place_id);
            }

            $newPrices = array_map(fn (array $size): ?int => $size['price'], $item->sizes);
            if ($newPrices !== $oldPrices) {
                $item->price_changed_at = now();
            }

            $item->save();
            $this->recordContribution->recordUpdate(
                $item, $authorId, $before, $this->recordContribution->menuItemSnapshot($item),
            );

            return $item;
        });
    }

    private function isAccessible(Place $place, ?string $crewId): bool
    {
        if (! $place->is_pending) {
            return true;
        }

        return Place::query()->accessibleToCrew($crewId)->whereKey($place->id)->exists();
    }
}
