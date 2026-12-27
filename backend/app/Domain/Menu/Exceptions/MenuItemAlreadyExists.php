<?php

declare(strict_types=1);

namespace App\Domain\Menu\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class MenuItemAlreadyExists extends DomainError
{
    public const CODE = 'menu_item_already_exists';

    public function __construct(public readonly string $menuItemId)
    {
        parent::__construct();
    }

    public function context(): array
    {
        return ['menuItemId' => $this->menuItemId];
    }
}
