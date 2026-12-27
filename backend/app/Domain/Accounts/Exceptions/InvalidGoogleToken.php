<?php

declare(strict_types=1);

namespace App\Domain\Accounts\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class InvalidGoogleToken extends DomainError
{
    public const CODE = 'invalid_google_token';

    public const STATUS = 401;
}
