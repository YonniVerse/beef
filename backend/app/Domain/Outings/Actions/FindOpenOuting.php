<?php

declare(strict_types=1);

namespace App\Domain\Outings\Actions;

use App\Domain\Outings\Exceptions\OutingClosed;
use App\Domain\Outings\Models\Outing;

final class FindOpenOuting
{
    public function __construct(private readonly FindCrewOuting $findCrewOuting) {}

    public function handle(string $crewId, string $outingId): Outing
    {
        $outing = $this->findCrewOuting->handle($crewId, $outingId);

        return $outing->isClosed() ? throw new OutingClosed : $outing;
    }
}
