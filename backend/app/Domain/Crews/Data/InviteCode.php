<?php

declare(strict_types=1);

namespace App\Domain\Crews\Data;

use Random\Randomizer;

final class InviteCode
{
    // Sans 0, O, 1, I ni L, qu'on confond en recopiant.
    private const ALPHABET = 'ABCDEFGHJKMNPQRSTUVWXYZ23456789';

    private const LENGTH = 8;

    public static function generate(): string
    {
        return (new Randomizer)->getBytesFromString(self::ALPHABET, self::LENGTH);
    }

    public static function normalize(string $typed): string
    {
        return strtoupper((string) preg_replace('/[\s-]+/', '', $typed));
    }
}
