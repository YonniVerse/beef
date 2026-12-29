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
 * @property string|null $size_label taille choisie, figée au moment du repas
 * @property int|null $price prix payé, figé au moment du repas
 * @property int|null $taste
 * @property string|null $shared_id commun aux personnes qui ont mangé dans la même assiette
 */
#[Fillable(['meal_id', 'menu_item_id', 'user_id', 'size_label', 'price', 'taste'])]
final class MealDishEater extends Model
{
    public $incrementing = false;

    public $timestamps = false;

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['price' => 'integer', 'taste' => 'integer'];
    }
}
