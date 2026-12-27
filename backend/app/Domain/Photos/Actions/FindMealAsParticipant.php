<?php

declare(strict_types=1);

namespace App\Domain\Photos\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\FindCurrentCrew;
use App\Domain\Meals\Actions\FindCrewMeal;
use App\Domain\Meals\Exceptions\NotParticipant;
use App\Domain\Meals\Models\Meal;

final class FindMealAsParticipant
{
    public function __construct(
        private readonly FindCurrentCrew $findCurrentCrew,
        private readonly FindCrewMeal $findCrewMeal,
    ) {}

    public function handle(User $user, string $mealId): Meal
    {
        $meal = $this->findCrewMeal->handle($this->findCurrentCrew->handle($user)->id, $mealId);

        return $meal->participants()->whereKey($user->id)->exists() ? $meal : throw new NotParticipant;
    }
}
