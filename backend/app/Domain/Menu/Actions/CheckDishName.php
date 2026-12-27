<?php

declare(strict_types=1);

namespace App\Domain\Menu\Actions;

use App\Domain\Menu\Exceptions\MenuItemAlreadyExists;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Shared\NameKey;

final class CheckDishName
{
    /** Un nom n'apparaît qu'une fois parmi les plats non retirés d'un lieu. */
    public function handle(string $placeId, string $name, ?string $ownId = null): void
    {
        $other = MenuItem::where('place_id', $placeId)->where('name_key', NameKey::of($name))
            ->where('is_retired', false)
            ->when($ownId, fn ($query, string $id) => $query->whereKeyNot($id))
            ->first();

        if ($other !== null) {
            throw new MenuItemAlreadyExists($other->id);
        }
    }
}
