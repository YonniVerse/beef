<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Menu\Data\DishFields;
use App\Domain\Menu\Enums\DietTag;
use App\Domain\Menu\Enums\MenuCategory;
use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Support\Str;
use Illuminate\Validation\Rule;

final class AddMenuItemsRequest extends FormRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return [
            'items' => ['required', 'array', 'list', 'max:100'],
            'items.*.id' => ['required', 'uuid:7', 'distinct:ignore_case'],
            'items.*.name' => DishFields::NAME,
            'items.*.category' => ['required', Rule::enum(MenuCategory::class)],
            'items.*.section' => ['nullable', 'string', 'max:80'],
            ...DishFields::rules('items.*.'),
            'items.*.tags.*' => [Rule::enum(DietTag::class)],
        ];
    }

    /** @return list<array<string, mixed>&array{id: string, name: string, category: string}> */
    public function items(): array
    {
        /** @var list<array{id: string, name: string, category: string, sizes?: list<array{label?: ?string, price: ?int}>, ingredients?: ?string, section?: ?string, tags?: list<string>, note?: ?string}> $items */
        $items = $this->validated('items');

        return array_map(fn (array $item): array => [
            'id' => strtolower($item['id']),
            'name' => Str::squish($item['name']),
            'category' => $item['category'],
            'sizes' => DishFields::sizes($item['sizes'] ?? [['price' => null]]),
            'ingredients' => $item['ingredients'] ?? null,
            'section' => DishFields::text($item['section'] ?? null),
            'tags' => array_values(array_unique($item['tags'] ?? [])),
            'note' => DishFields::text($item['note'] ?? null),
        ], $items);
    }
}
