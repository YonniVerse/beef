<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Menu\Data\DishFields;
use App\Domain\Menu\Enums\DietTag;
use App\Domain\Menu\Enums\MenuCategory;
use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Support\Str;
use Illuminate\Validation\Rule;

final class UpdateMenuItemRequest extends FormRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return [
            'name' => ['sometimes', ...DishFields::NAME],
            'category' => ['sometimes', 'required', Rule::enum(MenuCategory::class)],
            'section' => ['nullable', 'string', 'max:80'],
            ...DishFields::rules(),
            'tags.*' => [Rule::enum(DietTag::class)],
            'isRetired' => ['sometimes', 'required', 'boolean:strict'],
        ];
    }

    /** @return array<string, mixed> les seuls champs envoyés, sous leur nom en base */
    public function changes(): array
    {
        $changes = $this->safe()->except('isRetired');

        if ($this->has('isRetired')) {
            $changes['is_retired'] = $this->boolean('isRetired');
        }

        if (isset($changes['sizes'])) {
            $changes['sizes'] = DishFields::sizes($changes['sizes']);
        }

        if (isset($changes['tags'])) {
            $changes['tags'] = array_values(array_unique($changes['tags']));
        }

        return $changes;
    }

    protected function prepareForValidation(): void
    {
        foreach (['name', 'section', 'note'] as $field) {
            $text = $this->input($field);

            if (is_string($text)) {
                $this->merge([$field => Str::squish($text)]);
            }
        }
    }
}
