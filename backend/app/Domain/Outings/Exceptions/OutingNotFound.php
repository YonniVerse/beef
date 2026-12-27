<?php

declare(strict_types=1);

namespace App\Domain\Outings\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class OutingNotFound extends DomainError
{
    public const CODE = 'outing_not_found';

    public const STATUS = 404;
}
