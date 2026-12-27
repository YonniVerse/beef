<?php

declare(strict_types=1);

namespace App\Domain\Outings\Actions;

use App\Domain\Outings\Exceptions\OutingLimitReached;
use App\Domain\Outings\Models\Outing;

final class CheckUpcomingLimit
{
    /** Une date passée est acceptée : une sortie saisie hors ligne peut arriver après son heure. */
    public function handle(Outing $outing): void
    {
        if ($outing->planned_at->isPast()) {
            return;
        }

        $others = Outing::where('crew_id', $outing->crew_id)->whereKeyNot($outing->id)
            ->whereNull(['cancelled_at', 'meal_id'])->where('planned_at', '>=', now())->count();

        if ($others >= Outing::MAXIMUM_UPCOMING) {
            throw new OutingLimitReached;
        }
    }
}
