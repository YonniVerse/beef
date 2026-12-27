<?php

declare(strict_types=1);

namespace App\Domain\Photos\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class InvalidPhotoProof extends DomainError
{
    public const CODE = 'invalid_photo_proof';

    public const STATUS = 422;
}
