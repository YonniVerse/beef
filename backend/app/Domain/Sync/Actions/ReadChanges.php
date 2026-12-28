<?php

declare(strict_types=1);

namespace App\Domain\Sync\Actions;

use App\Domain\Crews\Models\Crew;
use App\Domain\Meals\Models\Meal;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Notifications\Models\Notification;
use App\Domain\Orders\Models\Order;
use App\Domain\Outings\Models\Outing;
use App\Domain\Places\Models\Place;
use App\Domain\Sync\Data\SyncCursor;
use Carbon\CarbonImmutable;
use Illuminate\Database\Eloquent\Builder;
use Illuminate\Database\Eloquent\Collection;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Support\Facades\DB;

/** Une page de chaque liste, à partir de la position du curseur. */
final class ReadChanges
{
    // Marge sur l'heure du passage précédent : un doublon ne coûte rien, un oubli si.
    private const MARGIN_SECONDS = 300;

    private const DELETIONS = [
        'photos' => ['photo_deletions', 'photo_id'], 'deletedMeals' => ['meal_deletions', 'meal_id'],
        'deletedOrders' => ['order_deletions', 'order_id'],
    ];

    /** @return Collection<int, Place> */
    public function places(SyncCursor $cursor, int $limit, ?string $crewId): Collection
    {
        return $this->changed(Place::query()->accessibleToCrew($crewId), $cursor, 'places')->limit($limit)->get();
    }

    /** @return Collection<int, MenuItem> */
    public function menuItems(SyncCursor $cursor, int $limit, ?string $crewId): Collection
    {
        $placeIds = Place::query()->accessibleToCrew($crewId)->select('id');

        return $this->changed(MenuItem::query()->whereIn('place_id', $placeIds), $cursor, 'menuItems')->limit($limit)->get();
    }

    /** @return Collection<int, Meal> */
    public function meals(SyncCursor $cursor, ?Crew $crew, int $limit): Collection
    {
        return Meal::query()->where('crew_id', $crew?->id)
            ->when($cursor->since, fn (Builder $query, string $since) => $query->where(
                fn (Builder $changed) => $changed->whereRaw('sync_xid >= ?::xid8', [$since])
                    // Une révélation par échéance n'écrit rien : elle se déduit de l'heure.
                    ->orWhereBetween('created_at', $this->revealedSince((int) $cursor->sinceTime)),
            ))
            ->when($cursor->after['meals'] ?? null, fn (Builder $query, string $id) => $query->where('id', '>', $id))
            ->orderBy('id')->limit($limit)->get();
    }

    /** @return Collection<int, Outing> */
    public function outings(SyncCursor $cursor, ?Crew $crew, int $limit): Collection
    {
        return $this->changed(Outing::query(), $cursor, 'outings')->where('crew_id', $crew?->id)
            ->whereNull('cancelled_at')->with('answers')->limit($limit)->get();
    }

    /** @return Collection<int, Order> */
    public function orders(SyncCursor $cursor, ?Crew $crew, int $limit): Collection
    {
        return $this->changed(Order::query(), $cursor, 'orders')->where('crew_id', $crew?->id)
            ->when($cursor->since === null, fn (Builder $query): Builder => $query->whereNull('meal_id'))
            ->limit($limit)->get();
    }

    /** @return Collection<int, Notification> */
    public function notifications(SyncCursor $cursor, ?Crew $crew, int $limit): Collection
    {
        return $this->changed(Notification::query(), $cursor, 'notifications')
            ->where('user_id', $cursor->userId)->where('crew_id', $crew?->id)
            ->where('occurred_at', '>=', Notification::oldestKept())->limit($limit)->get();
    }

    /** @return list<string> */
    public function cancelledOutingIds(SyncCursor $cursor, ?Crew $crew, int $limit): array
    {
        if ($cursor->since === null) {
            return [];
        }

        /** @var list<string> */
        return $this->changed(Outing::query(), $cursor, 'cancelledOutings')->where('crew_id', $crew?->id)
            ->whereNotNull('cancelled_at')->limit($limit)->pluck('id')->all();
    }

    /**
     * @param  key-of<self::DELETIONS>  $list
     * @return list<string>
     */
    public function deletedIds(string $list, SyncCursor $cursor, ?Crew $crew, int $limit): array
    {
        // Un premier passage part d'un téléphone vide : rien à effacer.
        if ($cursor->since === null) {
            return [];
        }
        [$table, $column] = self::DELETIONS[$list];

        /** @var list<string> */
        return DB::table($table)->where('crew_id', $crew?->id)
            ->whereRaw('sync_xid >= ?::xid8', [$cursor->since])
            ->when($cursor->after[$list] ?? null, fn ($query, string $id) => $query->where($column, '>', $id))
            ->orderBy($column)->limit($limit)->pluck($column)->all();
    }

    /**
     * @template TModel of Model
     *
     * @param  Builder<TModel>  $query
     * @return Builder<TModel>
     */
    private function changed(Builder $query, SyncCursor $cursor, string $list): Builder
    {
        return $query
            ->when($cursor->since, fn (Builder $query, string $since) => $query->whereRaw('sync_xid >= ?::xid8', [$since]))
            ->when($cursor->after[$list] ?? null, fn (Builder $query, string $id) => $query->where('id', '>', $id))
            ->orderBy('id');
    }

    /** @return array{CarbonImmutable, CarbonImmutable} dates de réception des repas échus depuis ce passage */
    private function revealedSince(int $sinceTime): array
    {
        return [
            CarbonImmutable::createFromTimestampUTC($sinceTime - self::MARGIN_SECONDS)->subHours(Meal::SEALED_HOURS),
            CarbonImmutable::now()->subHours(Meal::SEALED_HOURS),
        ];
    }
}
