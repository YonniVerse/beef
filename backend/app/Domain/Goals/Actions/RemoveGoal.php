<?php

declare(strict_types=1);

namespace App\Domain\Goals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Goals\Exceptions\GoalNotFound;
use App\Domain\Goals\Models\Goal;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

final class RemoveGoal
{
    public function __construct(private readonly LockCurrentCrew $lockCurrentCrew) {}

    public function handle(User $user, string $goalId): void
    {
        DB::transaction(function () use ($user, $goalId): void {
            $crewId = $this->lockCurrentCrew->handle($user)->id;
            $goal = Str::isUuid($goalId) ? Goal::where('crew_id', $crewId)->find($goalId) : null;

            if ($goal === null) {
                throw new GoalNotFound;
            }

            // Déjà retiré : la date d'origine reste.
            $goal->update(['removed_at' => $goal->removed_at ?? now()]);
        });
    }
}
