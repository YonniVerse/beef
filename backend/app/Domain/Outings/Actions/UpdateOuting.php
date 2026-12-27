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

final class UpdateOuting
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindEditableOuting $findEditableOuting,
        private readonly CheckUpcomingLimit $checkUpcomingLimit,
        private readonly NotifyMembers $notifyMembers,
    ) {}

    /** @param array<string, mixed> $changes `planned_at` ou `place_id` */
    public function handle(User $user, string $outingId, array $changes): Outing
    {
        return DB::transaction(function () use ($user, $outingId, $changes): Outing {
            $crew = $this->lockCurrentCrew->handle($user);
            $outing = $this->findEditableOuting->handle($crew, $outingId, $user);
            $this->checkUpcomingLimit->handle($outing->fill($changes));
            $outing->save();

            if ($outing->wasChanged(['planned_at', 'place_id'])) {
                $this->notifyMembers->handle(new CrewEvent(NotificationType::OutingChanged, $crew->id, $outing->id, $user->id));
            }

            return $outing;
        });
    }
}
