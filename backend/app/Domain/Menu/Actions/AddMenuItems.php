<?php

declare(strict_types=1);

namespace App\Domain\Menu\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Community\Actions\RecordContribution;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Menu\Enums\MenuCategory;
use App\Domain\Menu\Exceptions\MenuItemIdTaken;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Exceptions\PlaceNotFound;
use App\Domain\Places\Models\Place;
use Illuminate\Database\Eloquent\Collection;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

final class AddMenuItems
{
    public function __construct(
        private readonly CheckDishName $checkDishName,
        private readonly RecordContribution $recordContribution,
    ) {}

    /**
     * Tout ou rien. Un identifiant déjà connu est rendu tel quel.
     *
     * @param  list<array<string, mixed>&array{id: string, name: string, category: string}>  $items
     * @return Collection<int, MenuItem>
     */
    public function handle(User $author, string $placeId, array $items): Collection
    {
        $crewId = CrewMember::where('user_id', $author->id)->value('crew_id');
        $visibleCrewId = is_string($crewId) ? $crewId : null;

        return DB::transaction(function () use ($author, $placeId, $items, $visibleCrewId): Collection {
            $found = Str::isUuid($placeId)
                ? Place::query()->accessibleToCrew($visibleCrewId)->lockForUpdate()->find($placeId)
                : null;
            $place = $found ?? throw new PlaceNotFound;
            // Les ajouts à une même carte passent un par un : le contrôle du nom reste vrai.
            $place->checkServesFood();

            return new Collection(array_map(
                fn (array $item): MenuItem => $this->add($author, $place->id, $item), $items,
            ));
        });
    }

    /** @param array<string, mixed>&array{id: string, name: string, category: string} $item */
    private function add(User $author, string $placeId, array $item): MenuItem
    {
        $existing = MenuItem::find($item['id']);

        if ($existing !== null) {
            return $existing->place_id === $placeId ? $existing : throw new MenuItemIdTaken;
        }

        $this->checkDishName->handle($placeId, $item['name']);

        $created = MenuItem::create([
            ...$item,
            'place_id' => $placeId,
            'author_id' => $author->id,
            'position' => MenuItem::nextPosition($placeId),
            'is_counted' => MenuCategory::from($item['category'])->isCountedByDefault(),
            'is_from_community' => true,
        ]);
        $this->recordContribution->recordCreation(
            $created, $author->id, $this->recordContribution->menuItemSnapshot($created),
        );

        return $created;
    }
}
