<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Places\Enums\PlaceType;
use Illuminate\Validation\Rule;

final class AddPlaceRequest extends PlaceRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return [
            'id' => ['required', 'uuid:7'],
            'name' => ['required', 'string', 'max:80'],
            'address' => ['nullable', 'string', 'max:160'],
            'type' => ['required', Rule::enum(PlaceType::class)],
            ...self::ALIASES_RULES,
            'latitude' => ['required', 'numeric', 'between:-90,90'],
            'longitude' => ['required', 'numeric', 'between:-180,180'],
        ];
    }

    /** @return array{id: string, name: string, address: ?string, type: string, aliases: list<string>, latitude: float, longitude: float} */
    public function place(): array
    {
        /** @var list<string> $aliases */
        $aliases = $this->validated('aliases', []);

        return [
            'id' => $this->string('id')->lower()->toString(),
            'name' => $this->string('name')->toString(),
            'address' => $this->filled('address') ? $this->string('address')->toString() : null,
            'type' => $this->string('type')->toString(),
            'aliases' => $aliases,
            'latitude' => $this->float('latitude'),
            'longitude' => $this->float('longitude'),
        ];
    }
}
