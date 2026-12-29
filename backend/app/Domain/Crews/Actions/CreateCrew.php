<?php

declare(strict_types=1);

namespace App\Domain\Crews\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Data\InviteCode;
use App\Domain\Crews\Exceptions\AlreadyInCrew;
use App\Domain\Crews\Exceptions\CrewIdTaken;
use App\Domain\Crews\Models\City;
use App\Domain\Crews\Models\Crew;
use App\Domain\Crews\Models\CrewMember;
use Illuminate\Database\UniqueConstraintViolationException;
use Illuminate\Support\Facades\DB;

final class CreateCrew
{
    public function handle(User $user, string $crewId, string $name): Crew
    {
        try {
            return DB::transaction(fn (): Crew => $this->create($user, $crewId, $name));
        } catch (UniqueConstraintViolationException $exception) {
            return $this->resolveConflict($user, $crewId, $exception);
        }
    }

    private function create(User $user, string $crewId, string $name): Crew
    {
        $crew = Crew::create([
            'id' => $crewId,
            'city_id' => City::where('slug', City::DEFAULT_SLUG)->sole()->id,
            'creator_id' => $user->id,
            'name' => $name,
            'invite_code' => InviteCode::generate(),
        ]);
        CrewMember::create(['crew_id' => $crew->id, 'user_id' => $user->id]);

        return $crew;
    }

    // Arrive après l'échec : une requête rejouée ou simultanée a pu écrire en premier.
    private function resolveConflict(User $user, string $crewId, UniqueConstraintViolationException $exception): Crew
    {
        $membership = CrewMember::where('user_id', $user->id)->first();

        if ($membership !== null) {
            return $membership->crew_id === $crewId ? Crew::findOrFail($crewId) : throw new AlreadyInCrew;
        }

        throw Crew::whereKey($crewId)->exists() ? new CrewIdTaken : $exception;
    }
}
