<?php

declare(strict_types=1);

namespace App\Domain\Goals\Actions;

use App\Domain\Goals\Exceptions\GoalNotFound;
use App\Domain\Goals\Models\Goal;
use Illuminate\Support\Str;

final class FindCrewGoal
{
    /** Retiré ou d'une autre bande, un objectif est introuvable, comme un identifiant inconnu. */
    public function handle(string $crewId, string $goalId): Goal
    {
        $goal = Str::isUuid($goalId)
            ? Goal::where('crew_id', $crewId)->whereNull('removed_at')->find($goalId)
            : null;

        return $goal ?? throw new GoalNotFound;
    }
}
