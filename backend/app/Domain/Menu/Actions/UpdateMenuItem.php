<?php

declare(strict_types=1);

namespace App\Domain\Menu\Actions;

use App\Domain\Menu\Exceptions\MenuItemNotFound;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

final class UpdateMenuItem
{
    public function __construct(private readonly CheckDishName $checkDishName) {}

    /** @param array<string, mixed> $changes retirer un plat se fait avec `is_retired` */
    public function handle(string $menuItemId, array $changes): MenuItem
    {
        $item = (Str::isUuid($menuItemId) ? MenuItem::find($menuItemId) : null) ?? throw new MenuItemNotFound;

        return DB::transaction(function () use ($item, $changes): MenuItem {
            Place::whereKey($item->place_id)->lockForUpdate()->sole();
            $item->fill($changes);

            if (! $item->is_retired) {
                $this->checkDishName->handle($item->place_id, $item->name, $item->id);
            }

            if ($item->isDirty('category')) {
                $item->is_counted = $item->category->isCountedByDefault();
            }

            // Garder l'ancien rang déplacerait toute la nouvelle section.
            if ($item->isDirty('section')) {
                $item->position = MenuItem::nextPosition($item->place_id);
            }

            $item->save();

            return $item;
        });
    }
}
