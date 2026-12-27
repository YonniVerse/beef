<?php

declare(strict_types=1);

namespace App\Domain\Places\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class PlaceOutOfCity extends DomainError
{
    public const CODE = 'place_out_of_city';

    public const STATUS = 422;
}
