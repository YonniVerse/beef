<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\City;
use App\Domain\Places\Exceptions\PlaceAlreadyExists;
use App\Domain\Places\Exceptions\PlaceOutOfCity;
use App\Domain\Places\Models\Place;
use App\Domain\Shared\Distance;
use App\Domain\Shared\NameKey;

final class AddPlace
{
    private const DUPLICATE_RADIUS_KM = 0.05;

    // Un peu plus large que le rayon : réduit les lieux à comparer.
    private const SEARCH_DEGREES = 0.001;

    /** @param array{id: string, name: string, address: ?string, type: string, latitude: float, longitude: float} $input */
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
        $key = NameKey::of($name);
        $duplicate = Place::query()
            ->whereBetween('latitude', [$latitude - self::SEARCH_DEGREES, $latitude + self::SEARCH_DEGREES])
            ->whereBetween('longitude', [$longitude - self::SEARCH_DEGREES, $longitude + self::SEARCH_DEGREES])
            ->orderBy('id')->get()
            ->first(fn (Place $place): bool => NameKey::of($place->name) === $key
                && Distance::kilometres($latitude, $longitude, $place->latitude, $place->longitude) < self::DUPLICATE_RADIUS_KM);

        if ($duplicate !== null) {
            throw new PlaceAlreadyExists($duplicate->id);
        }
    }
}
