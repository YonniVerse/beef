<?php

declare(strict_types=1);

namespace Database\Factories;

use App\Domain\Accounts\Models\User;
use Illuminate\Database\Eloquent\Factories\Factory;

/** @extends Factory<User> */
final class UserFactory extends Factory
{
    protected $model = User::class;

    /** @return array<string, mixed> */
    public function definition(): array
    {
        return [
            'google_id' => fake()->unique()->numerify('####################'),
            'name' => fake()->firstName(),
            'email' => fake()->unique()->safeEmail(),
            'avatar_url' => null,
        ];
    }
}
