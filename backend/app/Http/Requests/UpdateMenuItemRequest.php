<?php

declare(strict_types=1);

namespace App\Http\Requests;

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
            'name' => ['sometimes', 'required', 'string', 'max:80'],
            'category' => ['sometimes', 'required', Rule::enum(MenuCategory::class)],
            'price' => ['sometimes', 'nullable', 'integer:strict', 'between:0,100000000'],
            'ingredients' => ['sometimes', 'nullable', 'string', 'max:500'],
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

        return $changes;
    }

    protected function prepareForValidation(): void
    {
        $name = $this->input('name');

        if (is_string($name)) {
            $this->merge(['name' => Str::squish($name)]);
        }
    }
}
