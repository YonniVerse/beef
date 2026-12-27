<?php

declare(strict_types=1);

namespace App\Domain\Menu\Data;

use App\Domain\Menu\Rules\DistinctSizes;
use Illuminate\Support\Str;

/** Limites communes à la saisie d'un plat et à l'import d'une carte. */
final class DishFields
{
    public const NAME = ['required', 'string', 'max:80'];

    public const SIZE_LABEL = ['nullable', 'string', 'max:40'];

    /** @return array<string, list<mixed>> règles d'un plat, sous un préfixe comme `items.*.` */
    public static function rules(string $prefix = '', string $sizes = 'sizes'): array
    {
        return [
            $prefix.$sizes => ['array', 'list', 'min:1', 'max:10', new DistinctSizes],
            "$prefix$sizes.*.label" => self::SIZE_LABEL,
            "$prefix$sizes.*.price" => ['present', 'nullable', 'integer:strict', 'between:0,100000000'],
            $prefix.'ingredients' => ['nullable', 'string', 'max:500'],
            $prefix.'note' => ['nullable', 'string', 'max:160'],
            $prefix.'tags' => ['array', 'list', 'max:10'],
        ];
    }

    /**
     * @param  list<array{label?: ?string, price: ?int}>  $sizes
     * @return list<array{label: ?string, price: ?int}>
     */
    public static function sizes(array $sizes): array
    {
        return array_map(fn (array $size): array => [
            'label' => self::text($size['label'] ?? null),
            'price' => $size['price'],
        ], $sizes);
    }

    public static function text(?string $text): ?string
    {
        $squished = Str::squish((string) $text);

        return $squished === '' ? null : $squished;
    }
}
