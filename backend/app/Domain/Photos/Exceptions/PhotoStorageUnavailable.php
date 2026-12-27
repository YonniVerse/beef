<?php

declare(strict_types=1);

namespace App\Domain\Photos\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class PhotoStorageUnavailable extends DomainError
{
    public const CODE = 'photos_unavailable';

    public const STATUS = 503;
}
