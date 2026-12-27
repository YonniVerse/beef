<?php

declare(strict_types=1);

namespace App\Domain\Sync\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class InvalidSyncCursor extends DomainError
{
    public const CODE = 'invalid_cursor';

    public const STATUS = 422;
}
