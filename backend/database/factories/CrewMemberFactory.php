<?php

declare(strict_types=1);

namespace Database\Factories;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use App\Domain\Crews\Models\CrewMember;
use Illuminate\Database\Eloquent\Factories\Factory;

/** @extends Factory<CrewMember> */
final class CrewMemberFactory extends Factory
{
    protected $model = CrewMember::class;

    /** @return array<string, mixed> */
    public function definition(): array
    {
        return ['crew_id' => Crew::factory(), 'user_id' => User::factory()];
    }
}
