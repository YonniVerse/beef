<?php

declare(strict_types=1);

namespace App\Domain\Sync\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Goals\Actions\ListGoals;
use App\Domain\Goals\Data\GoalProgress;
use App\Domain\Places\Actions\ListFavorites;
use App\Domain\Shared\Exceptions\InvalidCursor;
use App\Domain\Sync\Data\SyncCursor;
use App\Domain\Sync\Data\SyncPage;
use App\Domain\Tastes\Actions\ListTastes;
use Illuminate\Database\Eloquent\Collection;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Support\Facades\DB;

final class PullChanges
{
    private const PER_PAGE = [
        'places' => 50, 'menuItems' => 100, 'meals' => 20, 'outings' => 50, 'orders' => 50, 'photos' => 200, 'cancelledOutings' => 200,
        'deletedMeals' => 200, 'deletedOrders' => 200, 'notifications' => 100,
    ];

    public function __construct(
        private readonly ReadChanges $read,
        private readonly ListGoals $listGoals,
        private readonly ListFavorites $listFavorites,
        private readonly ListTastes $listTastes,
    ) {}

    public function handle(User $user, ?string $encoded): SyncPage
    {
        $given = $encoded === null ? null : SyncCursor::decode($encoded);

        if ($given !== null && $given->userId !== $user->id) {
            throw new InvalidCursor;
        }

        $membership = CrewMember::where('user_id', $user->id)->first();
        // Chaque adhésion a son identifiant : partir puis revenir se voit aussi.
        $isReset = $given !== null && $given->membershipId !== $membership?->id;
        $cursor = $given === null || $isReset ? new SyncCursor($user->id, $membership?->id) : $given;

        $crew = $membership?->crew()->first();
        $goals = $crew === null ? [] : $this->listGoals->handle($user, $crew->id);

        return $this->page($this->startPass($cursor), $crew, $goals, $isReset);
    }

    private function startPass(SyncCursor $cursor): SyncCursor
    {
        if ($cursor->until !== null) {
            return $cursor;
        }

        // Toute écriture invisible à cet instant porte un numéro au moins égal à `xmin` : relevé avant les lectures.
        $snapshot = DB::selectOne('select pg_snapshot_xmin(s)::text as xmin, pg_snapshot_xmax(s)::text as xmax
            from pg_current_snapshot() as s');

        // Un curseur en avance sur la base vient d'avant une restauration.
        if ($cursor->since !== null && (int) $cursor->since > (int) $snapshot->xmax) {
            throw new InvalidCursor;
        }

        return new SyncCursor(
            $cursor->userId, $cursor->membershipId, $cursor->since, $cursor->sinceTime,
            until: $snapshot->xmin, startedAt: (int) now()->timestamp,
        );
    }

    /** @param list<GoalProgress> $goals */
    private function page(SyncCursor $cursor, ?Crew $crew, array $goals, bool $isReset): SyncPage
    {
        // Une ligne de plus que la page : elle dit s'il en reste.
        $limits = array_map(fn (int $size): int => $size + 1, self::PER_PAGE);
        $found = [
            'places' => $this->read->places($cursor, $limits['places'], $crew?->id),
            'menuItems' => $this->read->menuItems($cursor, $limits['menuItems'], $crew?->id),
            'meals' => $this->read->meals($cursor, $crew, $limits['meals']),
            'outings' => $this->read->outings($cursor, $crew, $limits['outings']),
            'orders' => $this->read->orders($cursor, $crew, $limits['orders']),
            'notifications' => $this->read->notifications($cursor, $crew, $limits['notifications']),
            'photos' => $this->read->deletedIds('photos', $cursor, $crew, $limits['photos']),
            'cancelledOutings' => $this->read->cancelledOutingIds($cursor, $crew, $limits['cancelledOutings']),
            'deletedMeals' => $this->read->deletedIds('deletedMeals', $cursor, $crew, $limits['deletedMeals']),
            'deletedOrders' => $this->read->deletedIds('deletedOrders', $cursor, $crew, $limits['deletedOrders']),
        ];
        $hasMore = array_any($found, fn (array|Collection $rows, string $list): bool => count($rows) > self::PER_PAGE[$list]);

        return new SyncPage(
            $isReset, $hasMore, $this->next($cursor, $this->lastIds($found), $hasMore), $crew,
            places: $found['places']->take(self::PER_PAGE['places']),
            menuItems: $found['menuItems']->take(self::PER_PAGE['menuItems']),
            meals: $found['meals']->take(self::PER_PAGE['meals']),
            outings: $found['outings']->take(self::PER_PAGE['outings']),
            orders: $found['orders']->take(self::PER_PAGE['orders']),
            goals: $goals,
            favorites: $this->listFavorites->handle($cursor->userId, $crew?->id),
            tastes: $this->listTastes->handle($cursor->userId, $crew?->id),
            notifications: $found['notifications']->take(self::PER_PAGE['notifications']),
            deletedPhotoIds: array_slice($found['photos'], 0, self::PER_PAGE['photos']),
            cancelledOutingIds: array_slice($found['cancelledOutings'], 0, self::PER_PAGE['cancelledOutings']),
            deletedMealIds: array_slice($found['deletedMeals'], 0, self::PER_PAGE['deletedMeals']),
            deletedOrderIds: array_slice($found['deletedOrders'], 0, self::PER_PAGE['deletedOrders']),
        );
    }

    /**
     * @param  array<string, list<string>|Collection<int, covariant Model>>  $found
     * @return array<string, string> dernier identifiant envoyé de chaque liste non vide
     */
    private function lastIds(array $found): array
    {
        $lastIds = [];

        foreach ($found as $list => $rows) {
            $ids = $rows instanceof Collection ? $rows->modelKeys() : $rows;
            $sent = array_slice($ids, 0, self::PER_PAGE[$list]);

            if ($sent !== []) {
                $lastIds[$list] = (string) end($sent);
            }
        }

        return $lastIds;
    }

    /** @param array<string, string> $sent */
    private function next(SyncCursor $cursor, array $sent, bool $hasMore): SyncCursor
    {
        if (! $hasMore) {
            return new SyncCursor($cursor->userId, $cursor->membershipId, $cursor->until, $cursor->startedAt);
        }

        return new SyncCursor(
            $cursor->userId, $cursor->membershipId, $cursor->since, $cursor->sinceTime,
            $cursor->until, $cursor->startedAt, [...$cursor->after, ...$sent],
        );
    }
}
