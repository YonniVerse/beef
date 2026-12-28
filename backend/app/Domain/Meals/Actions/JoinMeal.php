<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Exceptions\MealRevealed;
use App\Domain\Meals\Models\Meal;

/** « J'y étais » : une personne oubliée s'ajoute elle-même. */
final class JoinMeal
{
    public function __construct(private readonly ChangeMeal $changeMeal) {}

    public function handle(User $user, string $mealId): Meal
    {
        return $this->changeMeal->handle($user, $mealId, function (Meal $meal) use ($user): void {
            if ($meal->participants->contains($user->id)) {
                return;
            }
            if ($meal->isRevealed()) {
                throw new MealRevealed;
            }

            $meal->participants()->attach($user->id);
            $meal->refreshWholeCrew();
        });
    }
}
