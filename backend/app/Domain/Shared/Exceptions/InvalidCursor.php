<?php

declare(strict_types=1);

namespace App\Domain\Shared\Exceptions;

final class InvalidCursor extends DomainError
{
    public const CODE = 'invalid_cursor';

    public const STATUS = 422;
}
