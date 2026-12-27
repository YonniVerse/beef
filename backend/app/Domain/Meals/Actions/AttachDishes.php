<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Meals\Data\NewMeal;
use App\Domain\Meals\Exceptions\InvalidDishes;
use App\Domain\Meals\Models\Meal;
use App\Domain\Menu\Models\MenuItem;
use Illuminate\Database\Eloquent\Collection;

final class AttachDishes
{
    public function handle(Meal $meal, NewMeal $input): void
    {
        $card = $this->card($input);

        foreach ($input->dishes as $dish) {
            $item = $card->find($dish['menuItemId']) ?? throw new InvalidDishes;
            // Une taille inconnue reste acceptée : la carte a pu changer depuis la saisie hors ligne.
            $size = $item->findSize($dish['sizeLabel']);
            $meal->dishes()->create([
                'menu_item_id' => $item->id,
                'size_label' => $dish['sizeLabel'] ?? $size['label'] ?? null,
                'price' => $dish['price'] ?? $size['price'] ?? null,
            ]);
            $meal->eatings()->createMany(array_map(
                fn (string $userId): array => ['menu_item_id' => $item->id, 'user_id' => $userId],
                $dish['eaterIds'],
            ));
        }
    }

    /**
     * Un plat retiré reste accepté : le repas a pu être saisi hors ligne avant le retrait.
     *
     * @return Collection<int, MenuItem>
     */
    private function card(NewMeal $input): Collection
    {
        $eaterIds = array_unique(array_merge(...array_column($input->dishes, 'eaterIds')));

        // Chaque participant a mangé au moins un plat, et personne d'autre.
        if (array_diff($input->participantIds, $eaterIds) !== [] || array_diff($eaterIds, $input->participantIds) !== []) {
            throw new InvalidDishes;
        }

        return MenuItem::where('place_id', $input->placeId)
            ->whereKey(array_column($input->dishes, 'menuItemId'))->get();
    }
}
