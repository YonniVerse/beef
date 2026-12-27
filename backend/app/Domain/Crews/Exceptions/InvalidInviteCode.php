<?php

declare(strict_types=1);

namespace App\Domain\Crews\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class InvalidInviteCode extends DomainError
{
    public const CODE = 'invalid_invite_code';

    public const STATUS = 404;
}
