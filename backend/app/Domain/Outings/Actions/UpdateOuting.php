<?php

declare(strict_types=1);

namespace App\Domain\Outings\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Outings\Exceptions\OutingClosed;
use App\Domain\Outings\Models\Outing;
use Illuminate\Support\Facades\DB;

final class UpdateOuting
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindCrewOuting $findCrewOuting,
        private readonly CheckOutingAuthor $checkOutingAuthor,
        private readonly CheckUpcomingLimit $checkUpcomingLimit,
    ) {}

    /** @param array<string, mixed> $changes `planned_at` ou `place_id` */
    public function handle(User $user, string $outingId, array $changes): Outing
    {
        return DB::transaction(function () use ($user, $outingId, $changes): Outing {
            $crew = $this->lockCurrentCrew->handle($user);
            $outing = $this->findCrewOuting->handle($crew->id, $outingId);
            $this->checkOutingAuthor->handle($crew, $outing, $user);

            if ($outing->isClosed()) {
                throw new OutingClosed;
            }

            $this->checkUpcomingLimit->handle($outing->fill($changes));
            $outing->save();

            return $outing;
        });
    }
}
