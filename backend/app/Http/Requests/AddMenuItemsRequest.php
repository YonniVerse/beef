<?php

declare(strict_types=1);

namespace App\Http\Requests;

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
            'items.*.name' => ['required', 'string', 'max:80'],
            'items.*.category' => ['required', Rule::enum(MenuCategory::class)],
            'items.*.price' => ['nullable', 'integer:strict', 'between:0,100000000'],
            'items.*.ingredients' => ['nullable', 'string', 'max:500'],
        ];
    }

    /** @return list<array{id: string, name: string, category: string, price: ?int, ingredients: ?string}> */
    public function items(): array
    {
        /** @var list<array{id: string, name: string, category: string, price?: ?int, ingredients?: ?string}> $items */
        $items = $this->validated('items');

        return array_map(fn (array $item): array => [
            'id' => strtolower($item['id']),
            'name' => Str::squish($item['name']),
            'category' => $item['category'],
            'price' => $item['price'] ?? null,
            'ingredients' => $item['ingredients'] ?? null,
        ], $items);
    }
}
