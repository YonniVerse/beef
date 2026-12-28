<?php

declare(strict_types=1);

namespace App\Domain\Places\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class PlaceVerified extends DomainError
{
    public const CODE = 'place_verified';

    public const STATUS = 409;
}
