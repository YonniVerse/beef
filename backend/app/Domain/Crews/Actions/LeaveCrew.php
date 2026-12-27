<?php

declare(strict_types=1);

namespace App\Domain\Crews\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;

final class LeaveCrew
{
    public function handle(User $user): void
    {
        // La bande reste, même vide : son histoire ne doit pas disparaître avec un départ.
        CrewMember::where('user_id', $user->id)->delete();
    }
}
