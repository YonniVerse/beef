<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Domain\Sync\Data\SyncPage;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/** @property-read SyncPage $resource */
final class SyncResource extends JsonResource
{
    public static $wrap = null;

    /** @return array<string, mixed> */
    public function toArray(Request $request): array
    {
        $page = $this->resource;
        $page->meals->load(MealResource::RELATIONS);

        return [
            'reset' => $page->isReset,
            'hasMore' => $page->hasMore,
            'nextCursor' => $page->nextCursor->encode(),
            'crew' => $page->crew === null ? null : CrewResource::make($page->crew)->toArray($request),
            'places' => PlaceResource::collection($page->places),
            'menuItems' => MenuItemResource::collection($page->menuItems),
            'meals' => MealResource::collection($page->meals),
            'outings' => OutingResource::collection($page->outings),
            'orders' => OrderResource::collection($page->orders),
            'goals' => GoalResource::collection($page->goals),
            'favorites' => $page->favorites,
            'tastes' => $page->tastes,
            'notifications' => NotificationResource::collection($page->notifications),
            'deletions' => [
                'photoIds' => $page->deletedPhotoIds, 'outingIds' => $page->cancelledOutingIds,
                'mealIds' => $page->deletedMealIds, 'orderIds' => $page->deletedOrderIds,
            ],
        ];
    }
}
