<?php

declare(strict_types=1);

namespace App\Domain\Goals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Goals\Data\GoalProgress;
use App\Domain\Goals\Models\Goal;

final class ListGoals
{
    public function __construct(private readonly MeasureGoals $measureGoals) {}

    /** @return list<GoalProgress> les objectifs actifs de la bande du lecteur */
    public function handle(User $reader, string $crewId): array
    {
        return $this->measureGoals->handle(
            $reader, Goal::where('crew_id', $crewId)->whereNull('removed_at')->orderBy('id')->get(),
        );
    }
}
