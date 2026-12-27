<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use App\Domain\Crews\Models\City;
use App\Domain\Places\Exceptions\PlaceOutOfCity;
use App\Domain\Places\Models\Place;

final class UpdatePlace
{
    public function __construct(private readonly FindPlace $findPlace) {}

    /** @param array<string, mixed> $changes la position arrive entière ou pas du tout */
    public function handle(string $placeId, array $changes): Place
    {
        $place = $this->findPlace->handle($placeId);
        $place->fill($changes);

        if ($place->isDirty(['latitude', 'longitude'])
            && ! City::findOrFail($place->city_id)->covers($place->latitude, $place->longitude)) {
            throw new PlaceOutOfCity;
        }

        $place->save();

        return $place;
    }
}
