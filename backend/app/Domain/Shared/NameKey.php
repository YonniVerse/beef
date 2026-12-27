<?php

declare(strict_types=1);

namespace App\Domain\Shared;

use Illuminate\Support\Str;

final class NameKey
{
    /** Deux noms de même clé ne diffèrent que par la casse, les accents ou les espaces. */
    public static function of(string $name): string
    {
        return Str::lower(Str::ascii(Str::squish($name)));
    }
}
