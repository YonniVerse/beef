<?php

declare(strict_types=1);

namespace Database\Factories;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use App\Domain\Orders\Models\Order;
use App\Domain\Places\Models\Place;
use Illuminate\Database\Eloquent\Factories\Factory;

/** @extends Factory<Order> */
final class OrderFactory extends Factory
{
    protected $model = Order::class;

    /** @return array<string, mixed> */
    public function definition(): array
    {
        return [
            'crew_id' => Crew::factory(), 'place_id' => Place::factory(), 'author_id' => User::factory(),
            'id' => $this->faker->uuid(),
            'mode' => 'takeaway', 'is_stopped' => false,
            'started_at' => now()->subMinutes(10),
        ];
    }
}
