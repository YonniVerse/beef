<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Models\Meal;
use Carbon\CarbonImmutable;

final class CorrectMeal
{
    public function __construct(private readonly ChangeMeal $changeMeal) {}

    /** @param array<string, int|string|null> $extras seulement les champs à changer, nul pour effacer */
    public function handle(User $user, string $mealId, array $extras, ?CarbonImmutable $eatenAt): Meal
    {
        return $this->changeMeal->handle($user, $mealId, function (Meal $meal) use ($user, $extras, $eatenAt): void {
            $meal->checkParticipant($user->id);
            $meal->mode->checkExtras($extras);
            if ($eatenAt !== null) {
                Meal::checkTime($eatenAt);
                $meal->fill(['eaten_at' => $eatenAt->utc()]);
            }

            $meal->update($extras);
        });
    }
}
