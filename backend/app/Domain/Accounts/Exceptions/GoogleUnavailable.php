<?php

declare(strict_types=1);

namespace App\Domain\Accounts\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class GoogleUnavailable extends DomainError
{
    public const CODE = 'google_unavailable';

    public const STATUS = 503;
}
