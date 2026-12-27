<?php

declare(strict_types=1);

namespace App\Domain\Shared;

final class Distance
{
    private const EARTH_RADIUS_KM = 6371;

    /** Distance à vol d'oiseau (haversine). */
    public static function kilometres(float $fromLatitude, float $fromLongitude, float $toLatitude, float $toLongitude): float
    {
        $halfChord = sin(deg2rad($toLatitude - $fromLatitude) / 2) ** 2
            + cos(deg2rad($fromLatitude)) * cos(deg2rad($toLatitude))
            * sin(deg2rad($toLongitude - $fromLongitude) / 2) ** 2;

        return 2 * self::EARTH_RADIUS_KM * asin(min(1, sqrt($halfChord)));
    }
}
