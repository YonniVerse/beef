<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Goals\Actions\ListGoals;
use App\Domain\Goals\Data\GoalProgress;
use App\Domain\Meals\Models\Meal;
use App\Domain\Notifications\Actions\NotifyMembers;
use App\Domain\Notifications\Data\CrewEvent;
use App\Domain\Notifications\Enums\NotificationType;
use Closure;

final class AnnounceMeal
{
    public function __construct(
        private readonly ListGoals $listGoals,
        private readonly NotifyMembers $notifyMembers,
    ) {}

    /**
     * L'avancée des objectifs n'est pas stockée : la comparer avant et après l'écriture dit lesquels viennent d'être atteints.
     *
     * @param  Closure(): Meal  $write
     */
    public function handle(User $author, string $crewId, Closure $write): Meal
    {
        $achievedBefore = $this->achievedGoalIds($author, $crewId);
        $meal = $write();

        /** @var list<string> $participantIds */
        $participantIds = $meal->participants()->pluck('users.id')->all();
        $this->notifyMembers->handle(
            new CrewEvent(NotificationType::MealToRate, $crewId, $meal->id, $author->id), $participantIds,
        );

        foreach (array_diff($this->achievedGoalIds($author, $crewId), $achievedBefore) as $goalId) {
            $this->notifyMembers->handle(new CrewEvent(NotificationType::GoalAchieved, $crewId, $goalId));
        }

        return $meal;
    }

    /** @return list<string> */
    private function achievedGoalIds(User $author, string $crewId): array
    {
        $achieved = array_filter(
            $this->listGoals->handle($author, $crewId), fn (GoalProgress $progress): bool => $progress->isAchieved(),
        );

        return array_values(array_map(fn (GoalProgress $progress): string => $progress->goal->id, $achieved));
    }
}
