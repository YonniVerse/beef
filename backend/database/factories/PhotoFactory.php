<?php

declare(strict_types=1);

namespace Database\Factories;

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Models\Meal;
use App\Domain\Photos\Models\Photo;
use Illuminate\Database\Eloquent\Factories\Factory;

/** @extends Factory<Photo> */
final class PhotoFactory extends Factory
{
    protected $model = Photo::class;

    /** @return array<string, mixed> */
    public function definition(): array
    {
        return [
            'meal_id' => Meal::factory(),
            'author_id' => User::factory(),
            'public_id' => 'beef/meals/test/'.fake()->unique()->uuid(),
            'version' => 1,
            'format' => 'jpg',
        ];
    }
}
