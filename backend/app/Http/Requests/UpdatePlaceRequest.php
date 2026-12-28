<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Places\Enums\PlaceType;
use Illuminate\Validation\Rule;

final class UpdatePlaceRequest extends PlaceRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return [
            'name' => ['sometimes', 'required', 'string', 'max:80'],
            'address' => ['sometimes', 'nullable', 'string', 'max:160'],
            'type' => ['sometimes', 'required', Rule::enum(PlaceType::class)],
            ...self::ALIASES_RULES,
            'latitude' => ['required_with:longitude', 'numeric', 'between:-90,90'],
            'longitude' => ['required_with:latitude', 'numeric', 'between:-180,180'],
            'phone' => ['prohibited'],
            'openingHours' => ['prohibited'],
            'isClosed' => ['prohibited'],
            'photo' => ['prohibited'],
            'photoCredit' => ['prohibited'],
            'removePhoto' => ['prohibited'],
        ];
    }
}
