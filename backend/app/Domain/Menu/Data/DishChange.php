<?php

declare(strict_types=1);

namespace App\Domain\Menu\Data;

use App\Domain\Menu\Models\MenuItem;

final readonly class DishChange
{
    /** @param array<string, mixed> $before anciennes valeurs des seuls champs changés, sous leur nom en base */
    public function __construct(public MenuItem $item, public array $before) {}

    public function isOnlyMoved(): bool
    {
        return array_keys($this->before) === ['position'];
    }
}
