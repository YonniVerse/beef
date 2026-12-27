<?php

declare(strict_types=1);

namespace App\Domain\Crews\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Data\InviteCode;
use App\Domain\Crews\Exceptions\AlreadyInCrew;
use App\Domain\Crews\Exceptions\InvalidInviteCode;
use App\Domain\Crews\Models\Crew;
use App\Domain\Crews\Models\CrewMember;
use Illuminate\Support\Facades\DB;

final class JoinCrew
{
    public function handle(User $user, string $typedCode): Crew
    {
        return DB::transaction(function () use ($user, $typedCode): Crew {
            // Le verrou empêche d'entrer avec un code en cours de renouvellement.
            $crew = Crew::where('invite_code', InviteCode::normalize($typedCode))->lockForUpdate()->first()
                ?? throw new InvalidInviteCode;

            $membership = CrewMember::createOrFirst(['user_id' => $user->id], ['crew_id' => $crew->id]);

            return $membership->crew_id === $crew->id ? $crew : throw new AlreadyInCrew;
        });
    }
}
