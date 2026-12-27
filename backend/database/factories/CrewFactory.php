<?php

declare(strict_types=1);

namespace Database\Factories;

use App\Domain\Crews\Data\InviteCode;
use App\Domain\Crews\Models\City;
use App\Domain\Crews\Models\Crew;
use Illuminate\Database\Eloquent\Factories\Factory;

/** @extends Factory<Crew> */
final class CrewFactory extends Factory
{
    protected $model = Crew::class;

    /** @return array<string, mixed> */
    public function definition(): array
    {
        return [
            'city_id' => fn (): string => City::where('slug', City::DEFAULT_SLUG)->sole()->id,
            'name' => fake()->words(2, true),
            'invite_code' => InviteCode::generate(),
        ];
    }
}
