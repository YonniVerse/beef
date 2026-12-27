<?php

declare(strict_types=1);

namespace App\Domain\Meals\Models;

use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Model;

/**
 * @property string $meal_id
 * @property string $menu_item_id
 * @property string|null $size_label taille choisie, figée au moment du repas
 * @property int|null $price prix payé, figé au moment du repas
 */
#[Fillable(['meal_id', 'menu_item_id', 'size_label', 'price'])]
final class MealDish extends Model
{
    public $incrementing = false;

    public $timestamps = false;

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['price' => 'integer'];
    }
}
