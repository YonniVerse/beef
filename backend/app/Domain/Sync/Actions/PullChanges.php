<?php

declare(strict_types=1);

namespace App\Domain\Sync\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Sync\Data\SyncCursor;
use App\Domain\Sync\Data\SyncPage;
use App\Domain\Sync\Exceptions\InvalidSyncCursor;
use Illuminate\Support\Facades\DB;

final class PullChanges
{
    private const PLACES_PER_PAGE = 50;

    private const MENU_ITEMS_PER_PAGE = 100;

    private const MEALS_PER_PAGE = 20;

    private const DELETIONS_PER_PAGE = 200;

    public function __construct(private readonly ReadChanges $read) {}

    public function handle(User $user, ?string $encoded): SyncPage
    {
        $given = $encoded === null ? null : SyncCursor::decode($encoded);

        if ($given !== null && $given->userId !== $user->id) {
            throw new InvalidSyncCursor;
        }

        $membership = CrewMember::where('user_id', $user->id)->first();
        // Chaque adhésion a son identifiant : partir puis revenir se voit aussi.
        $isReset = $given !== null && $given->membershipId !== $membership?->id;
        $cursor = $given === null || $isReset ? new SyncCursor($user->id, $membership?->id) : $given;

        return $this->page($this->startPass($cursor), $membership?->crew()->first(), $isReset);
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
            throw new InvalidSyncCursor;
        }

        return new SyncCursor(
            $cursor->userId, $cursor->membershipId, $cursor->since, $cursor->sinceTime,
            until: $snapshot->xmin, startedAt: (int) now()->timestamp,
        );
    }

    private function page(SyncCursor $cursor, ?Crew $crew, bool $isReset): SyncPage
    {
        // Une ligne de plus que la page : elle dit s'il en reste.
        $places = $this->read->places($cursor, self::PLACES_PER_PAGE + 1);
        $items = $this->read->menuItems($cursor, self::MENU_ITEMS_PER_PAGE + 1);
        $meals = $this->read->meals($cursor, $crew, self::MEALS_PER_PAGE + 1);
        $photoIds = $this->read->deletedPhotoIds($cursor, $crew, self::DELETIONS_PER_PAGE + 1);
        $hasMore = $places->count() > self::PLACES_PER_PAGE || $items->count() > self::MENU_ITEMS_PER_PAGE
            || $meals->count() > self::MEALS_PER_PAGE || count($photoIds) > self::DELETIONS_PER_PAGE;

        $places = $places->take(self::PLACES_PER_PAGE);
        $items = $items->take(self::MENU_ITEMS_PER_PAGE);
        $meals = $meals->take(self::MEALS_PER_PAGE);
        $photoIds = array_slice($photoIds, 0, self::DELETIONS_PER_PAGE);
        $sent = array_filter([
            'places' => $places->last()?->id,
            'menuItems' => $items->last()?->id,
            'meals' => $meals->last()?->id,
            'photos' => end($photoIds) ?: null,
        ]);
        $next = $this->next($cursor, $sent, $hasMore);

        return new SyncPage($isReset, $hasMore, $next, $crew, $places, $items, $meals, $photoIds);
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
