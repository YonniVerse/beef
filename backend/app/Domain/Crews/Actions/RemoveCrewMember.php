<?php

declare(strict_types=1);

namespace App\Domain\Crews\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Exceptions\CannotRemoveSelf;
use App\Domain\Crews\Exceptions\CrewMemberNotFound;
use App\Domain\Crews\Exceptions\NotCrewCreator;
use App\Domain\Crews\Models\CrewMember;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

final class RemoveCrewMember
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly LeaveCrew $leaveCrew,
    ) {}

    public function handle(User $creator, string $memberId): void
    {
        DB::transaction(function () use ($creator, $memberId): void {
            $crew = $this->lockCurrentCrew->handle($creator);
            if ($crew->creator_id !== $creator->id) {
                throw new NotCrewCreator;
            }
            if ($memberId === $creator->id) {
                throw new CannotRemoveSelf;
            }
            if (! Str::isUuid($memberId)) {
                throw new CrewMemberNotFound;
            }

            $member = User::find($memberId);
            if ($member === null) {
                throw new CrewMemberNotFound;
            }

            $membership = CrewMember::where('user_id', $member->id)->first();
            if ($membership === null) {
                return;
            }
            if ($membership->crew_id !== $crew->id) {
                throw new CrewMemberNotFound;
            }

            $this->leaveCrew->handle($member);
        });
    }
}
