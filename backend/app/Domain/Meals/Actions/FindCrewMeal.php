<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Meals\Exceptions\MealNotFound;
use App\Domain\Meals\Models\Meal;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

final class FindCrewMeal
{
    /**
     * Le repas d'une autre bande est introuvable, comme un identifiant inconnu.
     * Celui d'une ouverture réunie à un autre repas mène au repas gardé : la file d'un téléphone continue de l'utiliser.
     */
    public function handle(string $crewId, string $mealId): Meal
    {
        if (! Str::isUuid($mealId)) {
            throw new MealNotFound;
        }

        return Meal::where('crew_id', $crewId)->where(fn ($query) => $query->whereKey($mealId)
            ->orWhereIn('id', DB::table('meal_aliases')->where('id', $mealId)->select('meal_id')))
            ->first() ?? throw new MealNotFound;
    }
}
