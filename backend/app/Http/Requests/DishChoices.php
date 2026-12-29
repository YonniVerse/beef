<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Meals\Data\DishChoice;
use App\Domain\Menu\Data\DishFields;

/** Plats d'une personne, à l'ouverture d'un repas comme dans sa part. Les doublons sont refusés par le domaine. */
final class DishChoices
{
    /** @return array<string, list<mixed>> */
    public static function rules(string $prefix = ''): array
    {
        return [
            $prefix.'dishes' => ['array', 'list', 'max:100'],
            $prefix.'dishes.*.menuItemId' => ['required', 'uuid'],
            $prefix.'dishes.*.sizeLabel' => DishFields::SIZE_LABEL,
            $prefix.'dishes.*.sharedWith' => ['nullable', 'array', 'list', 'max:50'],
            $prefix.'dishes.*.sharedWith.*' => ['required', 'uuid'],
            $prefix.'dishes.*.price' => ['nullable', 'integer:strict', 'between:0,100000000'],
        ];
    }

    /**
     * @param  list<array{menuItemId: string, sizeLabel?: ?string, price?: ?int, sharedWith?: ?list<string>}>  $dishes
     * @return list<DishChoice>
     */
    public static function from(array $dishes): array
    {
        return array_map(fn (array $dish): DishChoice => new DishChoice(
            strtolower($dish['menuItemId']), DishFields::text($dish['sizeLabel'] ?? null), $dish['price'] ?? null,
            isset($dish['sharedWith']) ? array_map(strtolower(...), $dish['sharedWith']) : null,
        ), $dishes);
    }
}
