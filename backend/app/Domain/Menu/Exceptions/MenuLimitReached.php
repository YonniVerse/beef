<?php

declare(strict_types=1);

namespace App\Domain\Menu\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class MenuLimitReached extends DomainError
{
    public const CODE = 'menu_limit_reached';

    public const STATUS = 409;
}
