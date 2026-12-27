<?php

declare(strict_types=1);

namespace Database\Factories;

use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use Illuminate\Database\Eloquent\Factories\Factory;

/** @extends Factory<MenuItem> */
final class MenuItemFactory extends Factory
{
    protected $model = MenuItem::class;

    /** @return array<string, mixed> */
    public function definition(): array
    {
        return [
            'place_id' => fn (): string => Place::whereNot('type', 'spot')->orderBy('id')->firstOrFail()->id,
            'name' => fake()->unique()->word(),
            'category' => 'main',
            'sizes' => [['label' => null, 'price' => 10000]],
        ];
    }
}
