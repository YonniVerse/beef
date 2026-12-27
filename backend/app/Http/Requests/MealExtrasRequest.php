<?php

declare(strict_types=1);

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

/** Attente, frais et endroit, communs à l'enregistrement et à la correction d'un repas. */
abstract class MealExtrasRequest extends FormRequest
{
    private const COLUMNS = [
        'waitMinutes' => 'wait_minutes', 'packagingFee' => 'packaging_fee', 'deliveryFee' => 'delivery_fee',
        'eatenAtPlaceId' => 'eaten_at_place_id',
    ];

    protected const EXTRAS_RULES = [
        'waitMinutes' => ['nullable', 'integer:strict', 'between:0,600'],
        'packagingFee' => ['nullable', 'integer:strict', 'between:0,100000000'],
        'deliveryFee' => ['nullable', 'integer:strict', 'between:0,100000000'],
        'eatenAtPlaceId' => ['bail', 'nullable', 'uuid', 'exists:places,id'],
    ];

    /** @return array<string, int|string|null> les seuls champs envoyés, sous leur nom en base */
    public function extras(): array
    {
        $extras = [];

        foreach (self::COLUMNS as $field => $column) {
            if ($this->has($field)) {
                /** @var int|string|null $value */
                $value = $this->validated($field);
                $extras[$column] = is_string($value) ? strtolower($value) : $value;
            }
        }

        return $extras;
    }
}
