<?php

declare(strict_types=1);

namespace Database\Factories;

use App\Domain\Crews\Models\Crew;
use App\Domain\Goals\Models\Goal;
use Illuminate\Database\Eloquent\Factories\Factory;

/** @extends Factory<Goal> */
final class GoalFactory extends Factory
{
    protected $model = Goal::class;

    /** @return array<string, mixed> */
    public function definition(): array
    {
        return ['crew_id' => Crew::factory(), 'type' => 'outing_count', 'target' => 2, 'period' => 'month'];
    }

    public function placeCard(string $placeId): self
    {
        return $this->state(['type' => 'place_card', 'target' => null, 'period' => null, 'place_id' => $placeId]);
    }
}
