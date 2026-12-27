<?php

declare(strict_types=1);

namespace App\Domain\Outings\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class OutingLimitReached extends DomainError
{
    public const CODE = 'outing_limit_reached';

    public const STATUS = 409;
}
