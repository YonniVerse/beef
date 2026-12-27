<?php

declare(strict_types=1);

namespace App\Domain\Outings\Actions;

use App\Domain\Outings\Exceptions\OutingNotFound;
use App\Domain\Outings\Models\Outing;
use Illuminate\Support\Str;

final class FindCrewOuting
{
    /** Annulée ou d'une autre bande, une sortie est introuvable, comme un identifiant inconnu. */
    public function handle(string $crewId, string $outingId): Outing
    {
        $outing = Str::isUuid($outingId)
            ? Outing::where('crew_id', $crewId)->whereNull('cancelled_at')->find($outingId)
            : null;

        return $outing ?? throw new OutingNotFound;
    }
}
