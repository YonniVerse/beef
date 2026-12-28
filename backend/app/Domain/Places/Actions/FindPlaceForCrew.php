<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use App\Domain\Places\Exceptions\PlaceNotFound;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Str;

/** Un lieu en attente disparaît pour toute autre bande que celle de son auteur. */
final class FindPlaceForCrew
{
    public function handle(string $placeId, ?string $crewId): Place
    {
        $place = Str::isUuid($placeId)
            ? Place::query()->accessibleToCrew($crewId)->find($placeId)
            : null;

        return $place ?? throw new PlaceNotFound;
    }
}
