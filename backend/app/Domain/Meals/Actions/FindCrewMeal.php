<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Meals\Exceptions\MealNotFound;
use App\Domain\Meals\Models\Meal;
use Illuminate\Support\Str;

final class FindCrewMeal
{
    /** Le repas d'une autre bande est introuvable, comme un identifiant inconnu. */
    public function handle(string $crewId, string $mealId): Meal
    {
        $meal = Str::isUuid($mealId) ? Meal::where('crew_id', $crewId)->find($mealId) : null;

        return $meal ?? throw new MealNotFound;
    }
}
