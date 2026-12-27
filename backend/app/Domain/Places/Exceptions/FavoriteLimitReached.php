<?php

declare(strict_types=1);

namespace App\Domain\Places\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class FavoriteLimitReached extends DomainError
{
    public const CODE = 'favorite_limit_reached';

    public const STATUS = 409;
}
