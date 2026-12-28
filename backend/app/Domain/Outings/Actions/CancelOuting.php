<?php

declare(strict_types=1);

namespace App\Domain\Outings\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Crews\Models\Crew;
use App\Domain\Notifications\Actions\NotifyMembers;
use App\Domain\Notifications\Data\CrewEvent;
use App\Domain\Notifications\Enums\NotificationType;
use App\Domain\Outings\Exceptions\NotOutingAuthor;
use App\Domain\Outings\Models\Outing;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

final class CancelOuting
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindOpenOuting $findOpenOuting,
        private readonly NotifyMembers $notifyMembers,
    ) {}

    public function handle(User $user, string $outingId): void
    {
        DB::transaction(function () use ($user, $outingId): void {
            $crew = $this->lockCurrentCrew->handle($user);

            if ($this->isAlreadyCancelled($crew->id, $outingId)) {
                return;
            }

            $outing = $this->findOpenOuting->handle($crew->id, $outingId);
            $this->checkAuthor($crew, $outing, $user);
            $outing->update(['cancelled_at' => now()]);
            $this->notifyMembers->handle(new CrewEvent(NotificationType::OutingCancelled, $crew->id, $outingId, $user->id));
        });
    }

    /** Sans son auteur dans la bande, une sortie appartient à tous : sinon personne ne pourrait plus l'annuler. */
    private function checkAuthor(Crew $crew, Outing $outing, User $user): void
    {
        $isAuthorHere = $crew->members()->where('user_id', $outing->author_id)->exists();
        if ($isAuthorHere && $outing->author_id !== $user->id) {
            throw new NotOutingAuthor;
        }
    }

    private function isAlreadyCancelled(string $crewId, string $outingId): bool
    {
        return Str::isUuid($outingId)
            && Outing::whereKey($outingId)->where('crew_id', $crewId)->whereNotNull('cancelled_at')->exists();
    }
}
