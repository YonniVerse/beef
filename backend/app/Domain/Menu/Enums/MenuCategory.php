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
}
