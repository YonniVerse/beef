<?php

declare(strict_types=1);

namespace App\Domain\Crews\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class CrewNotReady extends DomainError
{
    public const CODE = 'crew_not_ready';

    public const STATUS = 409;
}
