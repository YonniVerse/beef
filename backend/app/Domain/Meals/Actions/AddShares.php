<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Data\DishChoice;
use App\Domain\Meals\Models\Meal;

/** Ajoute les plats d'une ouverture à un repas, neuf ou déjà ouvert par quelqu'un d'autre. */
final class AddShares
{
    public function __construct(
        private readonly PriceDishes $priceDishes,
        private readonly ReplaceDishes $replaceDishes,
        private readonly ShareDishes $shareDishes,
    ) {}

    /** @param array<string, list<DishChoice>> $shares plats par participant */
    public function handle(Meal $meal, User $author, array $shares): void
    {
        $accepted = [];
        foreach ($shares as $eaterId => $choices) {
            $dishes = $this->priceDishes->handle($meal, $eaterId, $choices);
            if ($dishes === [] || ! $meal->acceptsDishes($eaterId, $author->id)) {
                continue;
            }

            // Ce que la personne envoie elle-même remplace ce qu'un autre avait saisi pour elle ; le reste s'additionne.
            $isCorrection = $eaterId === $author->id && $meal->filledById($eaterId) !== $eaterId;
            $kept = $isCorrection ? [] : $meal->dishesOf($eaterId);
            $this->replaceDishes->handle($meal, $eaterId, [...$dishes, ...$kept], $author->id);
            $accepted[$eaterId] = $choices;
        }

        // Après toutes les parts : un plat partagé peut concerner une personne écrite plus loin.
        foreach ($accepted as $eaterId => $choices) {
            $this->shareDishes->handle($meal, $eaterId, $author->id, $choices, isOpen: true);
        }
    }
}
