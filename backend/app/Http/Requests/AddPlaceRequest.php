<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Places\Enums\PlaceType;
use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Support\Str;
use Illuminate\Validation\Rule;

final class AddPlaceRequest extends FormRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return [
            'id' => ['required', 'uuid:7'],
            'name' => ['required', 'string', 'max:80'],
            'address' => ['nullable', 'string', 'max:160'],
            'type' => ['required', Rule::enum(PlaceType::class)],
            'latitude' => ['required', 'numeric', 'between:-90,90'],
            'longitude' => ['required', 'numeric', 'between:-180,180'],
        ];
    }

    /** @return array{id: string, name: string, address: ?string, type: string, latitude: float, longitude: float} */
    public function place(): array
    {
        return [
            'id' => $this->string('id')->lower()->toString(),
            'name' => $this->string('name')->toString(),
            'address' => $this->filled('address') ? $this->string('address')->toString() : null,
            'type' => $this->string('type')->toString(),
            'latitude' => $this->float('latitude'),
            'longitude' => $this->float('longitude'),
        ];
    }

    protected function prepareForValidation(): void
    {
        $name = $this->input('name');

        if (is_string($name)) {
            $this->merge(['name' => Str::squish($name)]);
        }
    }
}
