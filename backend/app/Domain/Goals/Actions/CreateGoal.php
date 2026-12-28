<?php

declare(strict_types=1);

namespace App\Domain\Goals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Crews\Exceptions\CrewNotReady;
use App\Domain\Crews\Models\Crew;
use App\Domain\Goals\Exceptions\GoalLimitReached;
use App\Domain\Goals\Exceptions\InvalidGoal;
use App\Domain\Goals\Models\Goal;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;

final class CreateGoal
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindCrewGoal $findCrewGoal,
    ) {}

    /** @param array<string, mixed> $details champs de l'objectif, sous leur nom en base */
    public function handle(User $user, string $goalId, array $details): Goal
    {
        return DB::transaction(function () use ($user, $goalId, $details): Goal {
            $crew = $this->lockCurrentCrew->handle($user);

            // Un rejeu rend l'objectif tel quel, sans le ressusciter s'il est retiré.
            if (Goal::whereKey($goalId)->exists()) {
                return $this->findCrewGoal->handle($crew->id, $goalId);
            }

            $this->checkRoom($crew);
            $goal = new Goal([...$details, 'id' => $goalId, 'crew_id' => $crew->id]);

            if (! $goal->isConsistent()) {
                throw new InvalidGoal;
            }

            if ($goal->place_id !== null) {
                Place::lockEateryForCrew($goal->place_id, $crew->id);
            }

            $goal->save();

            return $goal;
        });
    }

    private function checkRoom(Crew $crew): void
    {
        if (! $crew->isReady()) {
            throw new CrewNotReady;
        }

        if (Goal::where('crew_id', $crew->id)->whereNull('removed_at')->count() >= Goal::MAXIMUM_ACTIVE) {
            throw new GoalLimitReached;
        }
    }
}
