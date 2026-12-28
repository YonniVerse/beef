<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Community\Actions\RecordContribution;
use App\Domain\Crews\Models\City;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Places\Exceptions\NotPlaceAuthor;
use App\Domain\Places\Exceptions\PlaceInUse;
use App\Domain\Places\Exceptions\PlaceNotFound;
use App\Domain\Places\Exceptions\PlaceOutOfCity;
use App\Domain\Places\Exceptions\PlaceVerified;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

final class UpdatePlace
{
    public function __construct(private readonly RecordContribution $recordContribution) {}

    /** @param array<string, mixed> $changes la position arrive entière ou pas du tout */
    public function handle(User $actor, string $placeId, array $changes): Place
    {
        $crewId = CrewMember::where('user_id', $actor->id)->value('crew_id');
        $visibleCrewId = is_string($crewId) ? $crewId : null;

        return DB::transaction(function () use ($actor, $placeId, $changes, $visibleCrewId): Place {
            $place = $this->lockedPlace($placeId, $visibleCrewId)
                ?? throw new PlaceNotFound;

            if ($place->author_id !== $actor->id) {
                throw new NotPlaceAuthor;
            }
            if ($place->is_verified) {
                throw new PlaceVerified;
            }

            return $this->apply($place, $changes, $actor->id);
        });
    }

    /** @param array<string, mixed> $changes */
    public function handleAsAdmin(string $placeId, array $changes, ?User $actor = null): Place
    {
        return DB::transaction(function () use ($placeId, $changes, $actor): Place {
            $place = $this->lockedPlace($placeId, null, true) ?? throw new PlaceNotFound;

            return $this->apply($place, $changes, $actor?->id);
        });
    }

    /** @param array<string, mixed> $changes */
    public function apply(Place $place, array $changes, ?string $authorId): Place
    {
        $before = $this->recordContribution->placeSnapshot($place);
        $place->fill($changes);

        if ($place->isDirty(['latitude', 'longitude'])
            && ! City::findOrFail($place->city_id)->covers($place->latitude, $place->longitude)) {
            throw new PlaceOutOfCity;
        }

        if ($place->isDirty('type') && ! $place->type->servesFood() && $this->isInUse($place->id)) {
            throw new PlaceInUse;
        }

        $place->save();
        if ($place->wasChanged('is_pending')) {
            // Les autres bandes ont déjà dépassé ces plats dans leur synchronisation : sans cela, le lieu arriverait sans carte.
            $place->menuItems()->touch();
        }
        $this->recordContribution->recordUpdate(
            $place, $authorId, $before, $this->recordContribution->placeSnapshot($place),
        );

        return $place;
    }

    private function lockedPlace(string $placeId, ?string $crewId, bool $forAdmin = false): ?Place
    {
        if (! Str::isUuid($placeId)) {
            return null;
        }

        $query = $forAdmin ? Place::query() : Place::query()->accessibleToCrew($crewId);

        return $query->whereKey($placeId)->lockForUpdate()->first();
    }

    private function isInUse(string $placeId): bool
    {
        return array_any(
            ['menu_items', 'favorites', 'meals'],
            fn (string $table): bool => DB::table($table)->where('place_id', $placeId)->exists(),
        ) || DB::table('goals')->where('place_id', $placeId)->whereNull('removed_at')->exists();
    }
}
