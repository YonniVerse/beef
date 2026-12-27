<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\City;
use App\Domain\Places\Exceptions\PlaceOutOfCity;
use App\Domain\Places\Models\Place;

final class AddPlace
{
    public function __construct(private readonly LocateDistrict $locateDistrict) {}

    /** @param array{id: string, name: string, type: string, latitude: float, longitude: float} $input */
    public function handle(User $author, array $input): Place
    {
        // Un rejeu rend le lieu tel qu'il a été créé.
        $existing = Place::find($input['id']);

        if ($existing !== null) {
            return $existing;
        }

        $city = City::where('slug', City::DEFAULT_SLUG)->sole();

        if (! $city->covers($input['latitude'], $input['longitude'])) {
            throw new PlaceOutOfCity;
        }

        $district = $this->locateDistrict->handle($city->id, $input['latitude'], $input['longitude']);

        return Place::createOrFirst(['id' => $input['id']], [
            ...$input,
            'city_id' => $city->id,
            'district_id' => $district?->id,
            'author_id' => $author->id,
        ]);
    }
}
