<?php

declare(strict_types=1);

namespace App\Domain\Meals\Models;

use Database\Factories\DishFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;

/**
 * @property string $id
 * @property string $meal_id
 * @property string $name
 * @property int $price
 */
#[Fillable(['meal_id', 'name', 'price'])]
#[UseFactory(DishFactory::class)]
final class Dish extends Model
{
    /** @use HasFactory<DishFactory> */
    use HasFactory, HasUuids;

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['price' => 'integer'];
    }
}
