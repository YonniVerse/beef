<?php

declare(strict_types=1);

namespace App\Domain\Outings\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Notifications\Actions\NotifyMembers;
use App\Domain\Notifications\Data\CrewEvent;
use App\Domain\Notifications\Enums\NotificationType;
use App\Domain\Outings\Models\Outing;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

final class CancelOuting
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindEditableOuting $findEditableOuting,
        private readonly NotifyMembers $notifyMembers,
    ) {}

    public function handle(User $user, string $outingId): void
    {
        DB::transaction(function () use ($user, $outingId): void {
            $crew = $this->lockCurrentCrew->handle($user);

            if ($this->isAlreadyCancelled($crew->id, $outingId)) {
                return;
            }

            $this->findEditableOuting->handle($crew, $outingId, $user)->update(['cancelled_at' => now()]);
            $this->notifyMembers->handle(new CrewEvent(NotificationType::OutingCancelled, $crew->id, $outingId, $user->id));
        });
    }

    private function isAlreadyCancelled(string $crewId, string $outingId): bool
    {
        return Str::isUuid($outingId)
            && Outing::whereKey($outingId)->where('crew_id', $crewId)->whereNotNull('cancelled_at')->exists();
    }
}
