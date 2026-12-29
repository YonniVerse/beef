<?php

declare(strict_types=1);

namespace App\Domain\Community\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class AddingBlocked extends DomainError
{
    public const CODE = 'adding_blocked';

    public const STATUS = 403;
}
