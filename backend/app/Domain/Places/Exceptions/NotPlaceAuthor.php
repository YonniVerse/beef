<?php

declare(strict_types=1);

namespace App\Domain\Places\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class NotPlaceAuthor extends DomainError
{
    public const CODE = 'not_place_author';

    public const STATUS = 403;
}
