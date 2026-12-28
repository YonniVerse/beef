<?php

declare(strict_types=1);

namespace App\Domain\Goals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Goals\Data\GoalProgress;
use App\Domain\Notifications\Actions\NotifyMembers;
use App\Domain\Notifications\Data\CrewEvent;
use App\Domain\Notifications\Enums\NotificationType;
use Closure;

final class AnnounceGoals
{
    public function __construct(
        private readonly ListGoals $listGoals,
        private readonly NotifyMembers $notifyMembers,
    ) {}

    /**
     * L'avancée des objectifs n'est pas stockée : la comparer avant et après l'écriture dit lesquels viennent d'être atteints.
     *
     * @template TResult
     *
     * @param  Closure(): TResult  $write
     * @return TResult
     */
    public function handle(User $author, string $crewId, Closure $write): mixed
    {
        $achievedBefore = $this->achievedGoalIds($author, $crewId);
        $result = $write();

        foreach (array_diff($this->achievedGoalIds($author, $crewId), $achievedBefore) as $goalId) {
            $this->notifyMembers->handle(new CrewEvent(NotificationType::GoalAchieved, $crewId, $goalId));
        }

        return $result;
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
