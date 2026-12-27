<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\FindCurrentCrew;
use App\Domain\Meals\Exceptions\NotParticipant;
use App\Domain\Meals\Models\Meal;

final class CorrectMeal
{
    public function __construct(
        private readonly FindCurrentCrew $findCurrentCrew,
        private readonly FindCrewMeal $findCrewMeal,
    ) {}

    /** @param array<string, int|string|null> $extras seulement les champs à changer, nul pour effacer */
    public function handle(User $user, string $mealId, array $extras): Meal
    {
        $meal = $this->findCrewMeal->handle($this->findCurrentCrew->handle($user)->id, $mealId);

        if (! $meal->participants->contains($user->id)) {
            throw new NotParticipant;
        }

        $meal->mode->checkExtras($extras);
        $meal->update($extras);

        return $meal;
    }
}
