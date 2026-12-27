<?php

declare(strict_types=1);

namespace App\Domain\Goals\Enums;

use Carbon\CarbonImmutable;

enum GoalPeriod: string
{
    case Month = 'month';
    case Year = 'year';

    private const TIMEZONE = 'Indian/Antananarivo';

    /** Début de la période en cours, à l'heure de la bande et non à celle du serveur. */
    public function startsAt(): CarbonImmutable
    {
        $now = CarbonImmutable::now(self::TIMEZONE);

        return $this === self::Month ? $now->startOfMonth() : $now->startOfYear();
    }

    /** Premier instant de la période suivante. */
    public function endsAt(): CarbonImmutable
    {
        return $this === self::Month ? $this->startsAt()->addMonth() : $this->startsAt()->addYear();
    }
}
