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
    case Spot = 'spot';

    /** Dans un endroit, on mange ce qu'on a commandé ailleurs : ni carte, ni favori, ni repas commandé chez lui. */
    public function servesFood(): bool
    {
        return $this !== self::Spot;
    }
}
