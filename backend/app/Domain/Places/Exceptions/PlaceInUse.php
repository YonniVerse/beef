<?php

declare(strict_types=1);

namespace App\Domain\Places\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class PlaceInUse extends DomainError
{
    public const CODE = 'place_in_use';
}
