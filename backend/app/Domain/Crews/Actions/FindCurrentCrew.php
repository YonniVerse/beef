<?php

declare(strict_types=1);

namespace App\Domain\Crews\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Exceptions\NoCrew;
use App\Domain\Crews\Models\Crew;

final class FindCurrentCrew
{
    public function handle(User $user): Crew
    {
        return Crew::whereRelation('members', 'user_id', $user->id)->first() ?? throw new NoCrew;
    }
}
