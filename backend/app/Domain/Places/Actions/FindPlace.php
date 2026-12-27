<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use App\Domain\Places\Exceptions\PlaceNotFound;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Str;

final class FindPlace
{
    public function handle(string $placeId): Place
    {
        $place = Str::isUuid($placeId) ? Place::find($placeId) : null;

        return $place ?? throw new PlaceNotFound;
    }
}
