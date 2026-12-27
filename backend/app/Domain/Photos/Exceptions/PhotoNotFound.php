<?php

declare(strict_types=1);

namespace App\Domain\Photos\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class PhotoNotFound extends DomainError
{
    public const CODE = 'photo_not_found';

    public const STATUS = 404;
}
