<?php

declare(strict_types=1);

namespace App\Domain\Menu\Enums;

enum MenuCategory: string
{
    case Pizza = 'pizza';
    case Main = 'main';
    case Starter = 'starter';
    case Dessert = 'dessert';
    case Drink = 'drink';
    case Other = 'other';

    /** Une boisson ou un supplément se note, mais ne fait pas avancer la carte. */
    public function isCountedByDefault(): bool
    {
        return ! in_array($this, [self::Drink, self::Other], true);
    }
}
