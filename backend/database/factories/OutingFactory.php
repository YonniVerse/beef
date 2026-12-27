<?php

declare(strict_types=1);

namespace Database\Factories;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use App\Domain\Outings\Models\Outing;
use Illuminate\Database\Eloquent\Factories\Factory;

/** @extends Factory<Outing> */
final class OutingFactory extends Factory
{
    protected $model = Outing::class;

    /** @return array<string, mixed> */
    public function definition(): array
    {
        return ['crew_id' => Crew::factory(), 'author_id' => User::factory(), 'planned_at' => now()->addDays(2)];
    }
}
