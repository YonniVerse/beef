<?php

declare(strict_types=1);

namespace App\Domain\Sync\Actions;

use App\Domain\Crews\Models\Crew;
use App\Domain\Meals\Models\Meal;
use App\Domain\Places\Models\Place;
use App\Domain\Sync\Data\SyncCursor;
use Carbon\CarbonImmutable;
use Illuminate\Database\Eloquent\Builder;
use Illuminate\Database\Eloquent\Collection;
use Illuminate\Support\Facades\DB;

/** Une page de chaque liste, à partir de la position du curseur. */
final class ReadChanges
{
    // Marge sur l'heure du passage précédent : un doublon ne coûte rien, un oubli si.
    private const MARGIN_SECONDS = 300;

    /** @return Collection<int, Place> */
    public function places(SyncCursor $cursor, int $limit): Collection
    {
        return Place::query()
            ->when($cursor->since, fn (Builder $query, string $since) => $query->whereRaw('sync_xid >= ?::xid8', [$since]))
            ->when($cursor->after['places'] ?? null, fn (Builder $query, string $id) => $query->where('id', '>', $id))
            ->orderBy('id')->limit($limit)->get();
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

    /** @return list<string> */
    public function deletedPhotoIds(SyncCursor $cursor, ?Crew $crew, int $limit): array
    {
        // Un premier passage part d'un téléphone vide : rien à effacer.
        if ($cursor->since === null) {
            return [];
        }

        /** @var list<string> */
        return DB::table('photo_deletions')->where('crew_id', $crew?->id)
            ->whereRaw('sync_xid >= ?::xid8', [$cursor->since])
            ->when($cursor->after['photos'] ?? null, fn ($query, string $id) => $query->where('photo_id', '>', $id))
            ->orderBy('photo_id')->limit($limit)->pluck('photo_id')->all();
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
