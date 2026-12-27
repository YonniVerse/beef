<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use App\Domain\Crews\Models\City;
use App\Domain\Places\Exceptions\PlaceInUse;
use App\Domain\Places\Exceptions\PlaceOutOfCity;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;

final class UpdatePlace
{
    public function __construct(private readonly FindPlace $findPlace) {}

    /** @param array<string, mixed> $changes la position arrive entière ou pas du tout */
    public function handle(string $placeId, array $changes): Place
    {
        $id = $this->findPlace->handle($placeId)->id;

        return DB::transaction(function () use ($id, $changes): Place {
            $place = Place::lockForUpdate()->findOrFail($id)->fill($changes);

            if ($place->isDirty(['latitude', 'longitude'])
                && ! City::findOrFail($place->city_id)->covers($place->latitude, $place->longitude)) {
                throw new PlaceOutOfCity;
            }

            if ($place->isDirty('type') && ! $place->type->servesFood() && $this->isInUse($id)) {
                throw new PlaceInUse;
            }

            $place->save();

            return $place;
        });
    }

    private function isInUse(string $placeId): bool
    {
        return array_any(
            ['menu_items', 'favorites', 'meals'],
            fn (string $table): bool => DB::table($table)->where('place_id', $placeId)->exists(),
        ) || DB::table('goals')->where('place_id', $placeId)->whereNull('removed_at')->exists();
    }
}
