<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Data\DishChoice;
use App\Domain\Meals\Exceptions\InvalidDishes;
use App\Domain\Meals\Exceptions\MealRevealed;
use App\Domain\Meals\Exceptions\ShareRated;
use App\Domain\Meals\Models\Meal;

final class FillShare
{
    public function __construct(
        private readonly ChangeMeal $changeMeal,
        private readonly PriceDishes $priceDishes,
        private readonly ReplaceDishes $replaceDishes,
        private readonly ShareDishes $shareDishes,
    ) {}

    /** @param list<DishChoice> $choices plats de `$eaterId`, qui peut être quelqu'un d'autre ; vide pour effacer sa propre part */
    public function handle(User $user, string $mealId, string $eaterId, array $choices): Meal
    {
        return $this->changeMeal->handle($user, $mealId, function (Meal $meal) use ($user, $eaterId, $choices): void {
            $meal->checkParticipant($user->id);
            $meal->checkParticipant($eaterId);
            // Pas une erreur : la version de la personne l'emporte, même si l'envoi fait pour elle arrive après.
            if ($eaterId !== $user->id && $meal->filledById($eaterId) === $eaterId) {
                return;
            }

            if ($choices === []) {
                $this->clear($meal, $eaterId, $user);

                return;
            }

            $dishes = $this->priceDishes->handle($meal, $eaterId, $choices);
            ksort($dishes);
            $isOpen = $meal->acceptsDishes($eaterId, $user->id);
            if ($dishes === $meal->dishesOf($eaterId)) {
                $meal->markFilled($eaterId, $user->id);
            } elseif ($isOpen) {
                $this->replaceDishes->handle($meal, $eaterId, $dishes, $user->id);
            } else {
                throw new MealRevealed;
            }
            $this->shareDishes->handle($meal, $eaterId, $user->id, $choices, $isOpen);
        });
    }

    /** Remet sa propre part à « rien de saisi » : la personne peut alors dire qu'elle n'y était pas. */
    private function clear(Meal $meal, string $eaterId, User $user): void
    {
        if ($eaterId !== $user->id) {
            throw new InvalidDishes;
        }
        if ($meal->filledById($eaterId) === null) {
            return;
        }
        if ($meal->ratings->contains('user_id', $eaterId)) {
            throw new ShareRated;
        }
        if ($meal->isRevealed()) {
            throw new MealRevealed;
        }

        $this->replaceDishes->handle($meal, $eaterId, [], null);
    }
}
