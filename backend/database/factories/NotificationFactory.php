<?php

declare(strict_types=1);

namespace Database\Factories;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use App\Domain\Notifications\Models\Notification;
use Illuminate\Database\Eloquent\Factories\Factory;
use Illuminate\Support\Str;

/** @extends Factory<Notification> */
final class NotificationFactory extends Factory
{
    protected $model = Notification::class;

    /** @return array<string, mixed> */
    public function definition(): array
    {
        return [
            'user_id' => User::factory(), 'crew_id' => Crew::factory(), 'type' => 'outing_proposed',
            'subject_id' => (string) Str::uuid7(), 'actor_id' => null, 'occurred_at' => now(),
        ];
    }
}
