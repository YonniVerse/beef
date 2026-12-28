<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use App\Domain\Places\Models\Place;
use App\Domain\Shared\Distance;

final class FindNamedPlaceNearby
{
    // Un peu plus de 100 m, le plus grand rayon demandé : réduit les lieux à comparer.
    private const SEARCH_DEGREES = 0.001;

    /** Un autre nom du lieu compte aussi. */
    public function handle(string $name, float $latitude, float $longitude, float $radiusKm): ?Place
    {
        return Place::query()
            ->where('is_hidden', false)
            ->where('is_pending', false)
            ->whereBetween('latitude', [$latitude - self::SEARCH_DEGREES, $latitude + self::SEARCH_DEGREES])
            ->whereBetween('longitude', [$longitude - self::SEARCH_DEGREES, $longitude + self::SEARCH_DEGREES])
            ->orderBy('id')->get()
            ->first(fn (Place $place): bool => $place->isNamed($name)
                && Distance::kilometres($latitude, $longitude, $place->latitude, $place->longitude) < $radiusKm);
    }
}
