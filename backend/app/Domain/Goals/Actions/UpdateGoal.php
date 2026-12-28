<?php

declare(strict_types=1);

namespace App\Domain\Goals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Goals\Exceptions\InvalidGoal;
use App\Domain\Goals\Models\Goal;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;

final class UpdateGoal
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindCrewGoal $findCrewGoal,
    ) {}

    /** @param array<string, mixed> $changes tout sauf le type, qui ne change pas */
    public function handle(User $user, string $goalId, array $changes): Goal
    {
        return DB::transaction(function () use ($user, $goalId, $changes): Goal {
            $crew = $this->lockCurrentCrew->handle($user);
            $goal = $this->findCrewGoal->handle($crew->id, $goalId)->fill($changes);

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
}
