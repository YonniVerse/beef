<?php

declare(strict_types=1);

namespace App\Domain\Menu\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class MenuDailyLimitReached extends DomainError
{
    public const CODE = 'menu_daily_limit_reached';

    public const STATUS = 429;
}
