<?php

declare(strict_types=1);

namespace Database\Factories;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use App\Domain\Meals\Models\Meal;
use App\Domain\Places\Models\Place;
use Illuminate\Database\Eloquent\Factories\Factory;

/** @extends Factory<Meal> */
final class MealFactory extends Factory
{
    protected $model = Meal::class;

    /** @return array<string, mixed> */
    public function definition(): array
    {
        return [
            'crew_id' => Crew::factory(),
            'place_id' => fn (): string => Place::whereNot('type', 'spot')->orderBy('id')->firstOrFail()->id,
            'author_id' => User::factory(),
            'eaten_at' => now()->subHour(),
            'mode' => 'on_site',
            'proof_type' => 'position',
            'is_whole_crew' => false,
            'member_ids' => [],
        ];
    }
}
