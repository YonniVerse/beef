<?php

declare(strict_types=1);

namespace Database\Factories;

use App\Domain\Meals\Models\Dish;
use App\Domain\Meals\Models\Meal;
use Illuminate\Database\Eloquent\Factories\Factory;

/** @extends Factory<Dish> */
final class DishFactory extends Factory
{
    protected $model = Dish::class;

    /** @return array<string, mixed> */
    public function definition(): array
    {
        return ['meal_id' => Meal::factory(), 'name' => fake()->word(), 'price' => fake()->numberBetween(1000, 50000)];
    }
}
