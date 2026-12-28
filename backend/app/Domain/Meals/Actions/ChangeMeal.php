<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Goals\Actions\AnnounceGoals;
use App\Domain\Meals\Models\Meal;
use App\Domain\Notifications\Actions\NotifyMembers;
use App\Domain\Notifications\Data\CrewEvent;
use App\Domain\Notifications\Enums\NotificationType;
use Closure;
use Illuminate\Support\Facades\DB;

/** Passage obligé de toute écriture sur un repas : une part ou une présence peut révéler les notes ou atteindre un objectif. */
final class ChangeMeal
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindCrewMeal $findCrewMeal,
        private readonly AnnounceGoals $announceGoals,
        private readonly NotifyMembers $notifyMembers,
    ) {}

    /** @param Closure(Meal): void $change */
    public function handle(User $user, string $mealId, Closure $change): Meal
    {
        return DB::transaction(function () use ($user, $mealId, $change): Meal {
            // Les écritures d'une bande passent une à une : rien ne change pendant la révélation.
            $crew = $this->lockCurrentCrew->handle($user);
            $meal = $this->findCrewMeal->handle($crew->id, $mealId);
            $wasRevealed = $meal->isRevealed();

            $this->announceGoals->handle($user, $crew->id, fn () => $change($meal));

            $meal->unsetRelations();
            if (! $wasRevealed && $meal->isRevealed()) {
                $this->announceReveal($meal, $user);
            }

            return $meal;
        });
    }

    private function announceReveal(Meal $meal, User $lastActor): void
    {
        $this->notifyMembers->handle(
            new CrewEvent(NotificationType::RatingsRevealed, $meal->crew_id, $meal->id, $lastActor->id), $meal->participantIds(),
        );
    }
}
