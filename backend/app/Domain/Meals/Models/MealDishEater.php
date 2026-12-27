<?php

declare(strict_types=1);

namespace App\Domain\Meals\Models;

use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Model;

/**
 * Qui a mangé quoi. Le goût est secret comme la note à laquelle il appartient.
 *
 * @property string $meal_id
 * @property string $menu_item_id
 * @property string $user_id
 * @property int|null $taste
 */
#[Fillable(['meal_id', 'menu_item_id', 'user_id', 'taste'])]
final class MealDishEater extends Model
{
    public $incrementing = false;

    public $timestamps = false;

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['taste' => 'integer'];
    }
}
