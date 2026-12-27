<?php

declare(strict_types=1);

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Support\Str;

abstract class PlaceRequest extends FormRequest
{
    protected const ALIASES_RULES = [
        'aliases' => ['sometimes', 'list', 'max:5'],
        'aliases.*' => ['required', 'string', 'max:80', 'distinct:ignore_case'],
    ];

    protected function prepareForValidation(): void
    {
        $name = $this->input('name');
        $aliases = $this->input('aliases');

        if (is_string($name)) {
            $this->merge(['name' => Str::squish($name)]);
        }

        if (is_array($aliases)) {
            $this->merge(['aliases' => array_map(fn (mixed $alias): mixed => is_string($alias) ? Str::squish($alias) : $alias, $aliases)]);
        }
    }
}
