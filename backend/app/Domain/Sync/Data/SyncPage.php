<?php

declare(strict_types=1);

namespace App\Domain\Sync\Data;

use App\Domain\Crews\Models\Crew;
use App\Domain\Goals\Data\GoalProgress;
use App\Domain\Meals\Models\Meal;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Notifications\Models\Notification;
use App\Domain\Orders\Models\Order;
use App\Domain\Outings\Models\Outing;
use App\Domain\Places\Models\Place;
use Illuminate\Database\Eloquent\Collection;

final readonly class SyncPage
{
    /**
     * @param  Collection<int, Place>  $places
     * @param  Collection<int, MenuItem>  $menuItems
     * @param  Collection<int, Meal>  $meals
     * @param  Collection<int, Outing>  $outings
     * @param  Collection<int, Order>  $orders
     * @param  list<GoalProgress>  $goals  tous les objectifs actifs, changés ou non
     * @param  list<array{userId: string, placeIds: list<string>}>  $favorites  tous ceux de la bande, changés ou non
     * @param  list<array{userId: string, answers: list<array{family: string, answer: string}>}>  $tastes  tous ceux de la bande, changés ou non
     * @param  Collection<int, Notification>  $notifications  celles du lecteur, dans cette bande
     * @param  list<string>  $deletedPhotoIds
     * @param  list<string>  $cancelledOutingIds
     * @param  list<string>  $deletedMealIds
     * @param  list<string>  $deletedOrderIds
     */
    public function __construct(
        public bool $isReset,
        public bool $hasMore,
        public SyncCursor $nextCursor,
        public ?Crew $crew,
        public Collection $places,
        public Collection $menuItems,
        public Collection $meals,
        public Collection $outings,
        public Collection $orders,
        public array $goals,
        public array $favorites,
        public array $tastes,
        public Collection $notifications,
        public array $deletedPhotoIds,
        public array $cancelledOutingIds,
        public array $deletedMealIds,
        public array $deletedOrderIds,
    ) {}
}
