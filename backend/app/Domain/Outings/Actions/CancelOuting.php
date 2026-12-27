<?php

declare(strict_types=1);

namespace App\Domain\Outings\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Outings\Exceptions\OutingClosed;
use App\Domain\Outings\Models\Outing;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

final class CancelOuting
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindCrewOuting $findCrewOuting,
        private readonly CheckOutingAuthor $checkOutingAuthor,
    ) {}

    public function handle(User $user, string $outingId): void
    {
        DB::transaction(function () use ($user, $outingId): void {
            $crew = $this->lockCurrentCrew->handle($user);

            if ($this->isAlreadyCancelled($crew->id, $outingId)) {
                return;
            }

            $outing = $this->findCrewOuting->handle($crew->id, $outingId);
            $this->checkOutingAuthor->handle($crew, $outing, $user);

            if ($outing->isClosed()) {
                throw new OutingClosed;
            }

            $outing->update(['cancelled_at' => now()]);
        });
    }

    private function isAlreadyCancelled(string $crewId, string $outingId): bool
    {
        return Str::isUuid($outingId)
            && Outing::whereKey($outingId)->where('crew_id', $crewId)->whereNotNull('cancelled_at')->exists();
    }
}
