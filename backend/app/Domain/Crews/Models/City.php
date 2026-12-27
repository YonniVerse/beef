<?php

declare(strict_types=1);

namespace App\Domain\Crews\Models;

use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Model;

/**
 * @property string $id
 * @property string $slug
 * @property string $name
 * @property float $latitude
 * @property float $longitude
 * @property float $radius_km
 */
final class City extends Model
{
    use HasUuids;

    public const DEFAULT_SLUG = 'diego-suarez';

    private const EARTH_RADIUS_KM = 6371;

    /** Distance à vol d'oiseau (haversine). */
    public function covers(float $latitude, float $longitude): bool
    {
        $halfChord = sin(deg2rad($latitude - $this->latitude) / 2) ** 2
            + cos(deg2rad($this->latitude)) * cos(deg2rad($latitude))
            * sin(deg2rad($longitude - $this->longitude) / 2) ** 2;

        return 2 * self::EARTH_RADIUS_KM * asin(min(1, sqrt($halfChord))) <= $this->radius_km;
    }

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['latitude' => 'float', 'longitude' => 'float', 'radius_km' => 'float'];
    }
}
