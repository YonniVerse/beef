<?php

declare(strict_types=1);

namespace App\Domain\Outings\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Meals\Actions\FindCrewMeal;
use App\Domain\Outings\Exceptions\MealAlreadyLinked;
use App\Domain\Outings\Exceptions\OutingClosed;
use App\Domain\Outings\Models\Outing;
use Illuminate\Support\Facades\DB;

/** Séparé de l'enregistrement du repas : une sortie annulée entre-temps ne doit pas faire perdre le repas. */
final class LinkOutingMeal
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindCrewOuting $findCrewOuting,
        private readonly FindCrewMeal $findCrewMeal,
    ) {}

    public function handle(User $user, string $outingId, string $mealId): Outing
    {
        return DB::transaction(function () use ($user, $outingId, $mealId): Outing {
            $crewId = $this->lockCurrentCrew->handle($user)->id;
            $outing = $this->findCrewOuting->handle($crewId, $outingId);
            $meal = $this->findCrewMeal->handle($crewId, $mealId);

            if ($outing->meal_id === $meal->id) {
                return $outing;
            }

            if ($outing->isClosed()) {
                throw new OutingClosed;
            }

            if (Outing::where('meal_id', $meal->id)->exists()) {
                throw new MealAlreadyLinked;
            }

            $outing->update(['meal_id' => $meal->id]);

            return $outing;
        });
    }
}
