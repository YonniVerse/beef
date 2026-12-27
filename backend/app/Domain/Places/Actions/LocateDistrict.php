<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use App\Domain\Places\Models\District;

// Gardé pour la seule migration 0008, fusionnée donc non modifiable.
final class LocateDistrict
{
    public function handle(string $cityId, float $latitude, float $longitude): ?District
    {
        // Sur une limite commune, le premier par nom l'emporte.
        return District::where('city_id', $cityId)->orderBy('name')->get()
            ->first(fn (District $district): bool => $district->area()->contains($latitude, $longitude));
    }
}
