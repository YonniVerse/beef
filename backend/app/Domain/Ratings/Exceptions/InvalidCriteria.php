<?php

declare(strict_types=1);

namespace App\Domain\Ratings\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class InvalidCriteria extends DomainError
{
    public const CODE = 'invalid_criteria';

    public const STATUS = 422;
}
