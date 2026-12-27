<?php

declare(strict_types=1);

namespace Database\Factories;

use App\Domain\Crews\Models\City;
use App\Domain\Places\Models\Place;
use Illuminate\Database\Eloquent\Factories\Factory;

/** @extends Factory<Place> */
final class PlaceFactory extends Factory
{
    protected $model = Place::class;

    /** @return array<string, mixed> */
    public function definition(): array
    {
        return [
            'city_id' => fn (): string => City::where('slug', City::DEFAULT_SLUG)->sole()->id,
            'name' => fake()->company(),
            'type' => 'restaurant',
            'latitude' => -12.27,
            'longitude' => 49.29,
        ];
    }
}
