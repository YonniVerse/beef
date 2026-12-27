<?php

declare(strict_types=1);

namespace App\Domain\Crews\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Data\InviteCode;
use App\Domain\Crews\Models\Crew;

final class RenewInviteCode
{
    public function __construct(private readonly FindCurrentCrew $findCurrentCrew) {}

    public function handle(User $user): Crew
    {
        $crew = $this->findCurrentCrew->handle($user);
        $crew->update(['invite_code' => InviteCode::generate()]);

        return $crew;
    }
}
