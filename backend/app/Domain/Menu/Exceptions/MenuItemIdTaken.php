<?php

declare(strict_types=1);

namespace App\Domain\Menu\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class MenuItemIdTaken extends DomainError
{
    public const CODE = 'menu_item_id_taken';

    public const STATUS = 409;
}
