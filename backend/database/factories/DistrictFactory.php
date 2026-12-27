<?php

declare(strict_types=1);

namespace Database\Factories;

use App\Domain\Crews\Models\City;
use App\Domain\Places\Models\District;
use Illuminate\Database\Eloquent\Factories\Factory;

/** @extends Factory<District> */
final class DistrictFactory extends Factory
{
    protected $model = District::class;

    /** @return array<string, mixed> */
    public function definition(): array
    {
        return [
            'city_id' => fn (): string => City::where('slug', City::DEFAULT_SLUG)->sole()->id,
            'osm_id' => fake()->unique()->numerify('##########'),
            'name' => fake()->unique()->word(),
            'outline' => ['type' => 'Polygon', 'coordinates' => [[[0, 0], [1, 0], [1, 1], [0, 0]]]],
        ];
    }

    public function square(float $latitude, float $longitude, float $size): static
    {
        [$north, $east] = [$latitude + $size, $longitude + $size];

        return $this->state(['outline' => ['type' => 'Polygon', 'coordinates' => [[
            [$longitude, $latitude], [$east, $latitude], [$east, $north], [$longitude, $north], [$longitude, $latitude],
        ]]]]);
    }
}
