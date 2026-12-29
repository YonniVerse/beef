<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Meals\Models\Meal;
use App\Domain\Meals\Models\MealDishEater;

/** Écrit la part d'une personne, sans juger qui en a le droit. Un plat gardé conserve sa note de goût. */
final class ReplaceDishes
{
    /** @param array<string, array{size_label: string|null, price: int|null}> $dishes par plat */
    public function handle(Meal $meal, string $userId, array $dishes, ?string $filledById): void
    {
        $meal->eatings()->where('user_id', $userId)->whereNotIn('menu_item_id', array_keys($dishes))->delete();
        $before = $meal->dishesOf($userId);
        $rows = [];
        foreach ($dishes as $menuItemId => $dish) {
            $rows[] = ['meal_id' => $meal->id, 'menu_item_id' => $menuItemId, 'user_id' => $userId, ...$dish];
        }
        // Une autre taille n'est plus la même assiette.
        $resized = array_filter($dishes, fn (array $dish, string $id): bool => isset($before[$id])
            && $before[$id]['size_label'] !== $dish['size_label'], ARRAY_FILTER_USE_BOTH);
        $meal->eatings()->where('user_id', $userId)->whereIn('menu_item_id', array_keys($resized))->update(['shared_id' => null]);
        MealDishEater::upsert($rows, ['meal_id', 'menu_item_id', 'user_id'], ['size_label', 'price']);

        $meal->markFilled($userId, $filledById);
    }
}
