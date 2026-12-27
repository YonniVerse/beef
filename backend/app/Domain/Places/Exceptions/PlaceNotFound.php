<?php

declare(strict_types=1);

namespace App\Domain\Places\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class PlaceNotFound extends DomainError
{
    public const CODE = 'place_not_found';

    public const STATUS = 404;
}
