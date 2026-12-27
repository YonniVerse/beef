<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\City;
use App\Domain\Places\Exceptions\PlaceAlreadyExists;
use App\Domain\Places\Exceptions\PlaceOutOfCity;
use App\Domain\Places\Models\Place;

final class AddPlace
{
    private const DUPLICATE_RADIUS_KM = 0.05;

    public function __construct(private readonly FindNamedPlaceNearby $findNamedPlaceNearby) {}

    /** @param array{id: string, name: string, address: ?string, type: string, aliases: list<string>, latitude: float, longitude: float} $input */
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

        $this->refuseDuplicate($input['name'], $input['latitude'], $input['longitude']);

        return Place::createOrFirst(['id' => $input['id']], [...$input, 'city_id' => $city->id, 'author_id' => $author->id]);
    }

    private function refuseDuplicate(string $name, float $latitude, float $longitude): void
    {
        $duplicate = $this->findNamedPlaceNearby->handle($name, $latitude, $longitude, self::DUPLICATE_RADIUS_KM);

        if ($duplicate !== null) {
            throw new PlaceAlreadyExists($duplicate->id);
        }
    }
}
