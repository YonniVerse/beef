<?php

declare(strict_types=1);

namespace App\Domain\Meals\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class InvalidProof extends DomainError
{
    public const CODE = 'invalid_proof';

    public const STATUS = 422;
}
