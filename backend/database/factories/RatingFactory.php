<?php

declare(strict_types=1);

namespace Database\Factories;

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Models\Meal;
use App\Domain\Ratings\Models\Rating;
use Illuminate\Database\Eloquent\Factories\Factory;

/** @extends Factory<Rating> */
final class RatingFactory extends Factory
{
    protected $model = Rating::class;

    /** @return array<string, mixed> */
    public function definition(): array
    {
        return [
            'meal_id' => Meal::factory(),
            'user_id' => User::factory(),
            'taste' => 3, 'quantity' => 3, 'price' => 3, 'ambiance' => 3, 'welcome' => 3,
        ];
    }
}
