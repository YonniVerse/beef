<?php

declare(strict_types=1);

namespace App\Domain\Menu\Enums;

enum DietTag: string
{
    case NoPork = 'no_pork';
    case Vegetarian = 'vegetarian';

    /** Nom écrit dans un fichier de carte. */
    public function cardLabel(): string
    {
        return match ($this) {
            self::NoPork => 'sans porc',
            self::Vegetarian => 'végétarien',
        };
    }

    /** @return array<string, string> valeur enregistrée, par nom écrit dans un fichier de carte */
    public static function byCardLabel(): array
    {
        return array_column(array_map(
            fn (self $tag): array => ['label' => $tag->cardLabel(), 'value' => $tag->value],
            self::cases(),
        ), 'value', 'label');
    }
}
