<?php

declare(strict_types=1);

namespace App\Domain\Places\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class PlaceIsSpot extends DomainError
{
    public const CODE = 'place_is_spot';

    public const STATUS = 422;
}
