<?php

declare(strict_types=1);

namespace App\Domain\Menu\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class MenuItemNotFound extends DomainError
{
    public const CODE = 'menu_item_not_found';

    public const STATUS = 404;
}
