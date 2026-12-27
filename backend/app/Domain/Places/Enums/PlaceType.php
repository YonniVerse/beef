<?php

declare(strict_types=1);

namespace App\Domain\Places\Enums;

enum PlaceType: string
{
    case Restaurant = 'restaurant';
    case FastFood = 'fast_food';
    case Cafe = 'cafe';
    case Bar = 'bar';
    case StreetFood = 'street_food';
}
