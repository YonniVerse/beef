<?php

declare(strict_types=1);

namespace App\Domain\Tastes\Enums;

/** Familles d'aliments, les mêmes que dans l'application. */
enum TasteFamily: string
{
    case Cheese = 'cheese';
    case Pork = 'pork';
    case Beef = 'beef';
    case Chicken = 'chicken';
    case Fish = 'fish';
    case Seafood = 'seafood';
    case Spicy = 'spicy';
    case Mushroom = 'mushroom';
    case Vegetables = 'vegetables';
    case Sweet = 'sweet';
    case Fried = 'fried';
    case Pizza = 'pizza';
    case Burger = 'burger';
    case Rice = 'rice';
    case Noodles = 'noodles';
}
