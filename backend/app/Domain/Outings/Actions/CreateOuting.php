<?php

declare(strict_types=1);

namespace App\Domain\Outings\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Crews\Exceptions\CrewNotReady;
use App\Domain\Notifications\Actions\NotifyMembers;
use App\Domain\Notifications\Data\CrewEvent;
use App\Domain\Notifications\Enums\NotificationType;
use App\Domain\Outings\Enums\Answer;
use App\Domain\Outings\Models\Outing;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;

final class CreateOuting
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindCrewOuting $findCrewOuting,
        private readonly CheckUpcomingLimit $checkUpcomingLimit,
        private readonly NotifyMembers $notifyMembers,
    ) {}

    /** @param array<string, mixed> $details `planned_at` et, au choix, `place_id` */
    public function handle(User $author, string $outingId, array $details): Outing
    {
        return DB::transaction(function () use ($author, $outingId, $details): Outing {
            $crew = $this->lockCurrentCrew->handle($author);

            // Un rejeu rend la sortie telle quelle, sans la ressusciter si elle est annulée.
            if (Outing::whereKey($outingId)->exists()) {
                return $this->findCrewOuting->handle($crew->id, $outingId);
            }

            if (! $crew->isReady()) {
                throw new CrewNotReady;
            }

            if (isset($details['place_id']) && is_string($details['place_id'])) {
                Place::lockAccessible($details['place_id'], $crew->id);
            }
            $outing = new Outing([...$details, 'id' => $outingId, 'crew_id' => $crew->id, 'author_id' => $author->id]);
            $this->checkUpcomingLimit->handle($outing);
            $outing->save();
            // Qui propose vient, sauf s'il répond autre chose ensuite.
            $outing->answers()->create(['user_id' => $author->id, 'answer' => Answer::Present]);
            $this->notifyMembers->handle(new CrewEvent(NotificationType::OutingProposed, $crew->id, $outing->id, $author->id));

            return $outing;
        });
    }
}
