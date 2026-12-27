<?php

declare(strict_types=1);

namespace App\Domain\Photos\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class PhotoLimitReached extends DomainError
{
    public const CODE = 'photo_limit_reached';

    public const STATUS = 409;
}
