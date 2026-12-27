<?php

declare(strict_types=1);

namespace App\Domain\Ratings\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class RatingLocked extends DomainError
{
    public const CODE = 'rating_locked';

    public const STATUS = 409;
}
