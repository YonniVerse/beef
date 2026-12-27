<?php

declare(strict_types=1);

namespace App\Domain\Crews\Models;

use App\Domain\Shared\Distance;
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

    public function covers(float $latitude, float $longitude): bool
    {
        return Distance::kilometres($this->latitude, $this->longitude, $latitude, $longitude) <= $this->radius_km;
    }

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['latitude' => 'float', 'longitude' => 'float', 'radius_km' => 'float'];
    }
}
