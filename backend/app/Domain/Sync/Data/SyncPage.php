<?php

declare(strict_types=1);

namespace App\Domain\Sync\Data;

use App\Domain\Crews\Models\Crew;
use App\Domain\Meals\Models\Meal;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use Illuminate\Database\Eloquent\Collection;

final readonly class SyncPage
{
    /**
     * @param  Collection<int, Place>  $places
     * @param  Collection<int, MenuItem>  $menuItems
     * @param  Collection<int, Meal>  $meals
     * @param  list<string>  $deletedPhotoIds
     */
    public function __construct(
        public bool $isReset,
        public bool $hasMore,
        public SyncCursor $nextCursor,
        public ?Crew $crew,
        public Collection $places,
        public Collection $menuItems,
        public Collection $meals,
        public array $deletedPhotoIds,
    ) {}
}
