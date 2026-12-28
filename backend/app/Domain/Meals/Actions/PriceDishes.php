<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Meals\Data\DishChoice;
use App\Domain\Meals\Exceptions\InvalidDishes;
use App\Domain\Meals\Models\Meal;
use App\Domain\Menu\Models\MenuItem;

final class PriceDishes
{
    /**
     * Complète les choix d'une personne avec la carte du lieu. Un plat retiré reste accepté : le repas a pu être saisi hors ligne avant le retrait.
     *
     * @param  list<DishChoice>  $choices
     * @return array<string, array{size_label: string|null, price: int|null}> par plat
     */
    public function handle(Meal $meal, string $userId, array $choices): array
    {
        $ids = array_column($choices, 'menuItemId');
        $card = MenuItem::where('place_id', $meal->place_id)->whereKey($ids)->get()->keyBy('id');
        if ($card->count() !== count($ids)) {
            throw new InvalidDishes;
        }

        $kept = $meal->dishesOf($userId);
        $dishes = [];
        foreach ($choices as $choice) {
            $dishes[$choice->menuItemId] = $this->price($card[$choice->menuItemId], $choice, $kept[$choice->menuItemId] ?? null);
        }

        return $dishes;
    }

    /**
     * @param  array{size_label: string|null, price: int|null}|null  $kept
     * @return array{size_label: string|null, price: int|null}
     */
    private function price(MenuItem $item, DishChoice $choice, ?array $kept): array
    {
        // Le prix est figé au premier envoi : un rejeu ne suit pas la carte.
        if ($kept !== null && $choice->price === null && in_array($choice->sizeLabel, [null, $kept['size_label']], true)) {
            return $kept;
        }

        // Une taille inconnue reste acceptée : la carte a pu changer depuis la saisie hors ligne.
        $size = $item->findSize($choice->sizeLabel);

        return [
            'size_label' => $choice->sizeLabel ?? $size['label'] ?? null,
            'price' => $choice->price ?? $size['price'] ?? null,
        ];
    }
}
