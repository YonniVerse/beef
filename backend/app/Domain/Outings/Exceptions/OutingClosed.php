<?php

declare(strict_types=1);

namespace App\Domain\Outings\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class OutingClosed extends DomainError
{
    public const CODE = 'outing_closed';

    public const STATUS = 409;
}
