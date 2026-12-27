<?php

declare(strict_types=1);

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

/** Attente et frais, communs à l'enregistrement et à la correction d'un repas. */
abstract class MealExtrasRequest extends FormRequest
{
    private const COLUMNS = ['waitMinutes' => 'wait_minutes', 'packagingFee' => 'packaging_fee', 'deliveryFee' => 'delivery_fee'];

    protected const EXTRAS_RULES = [
        'waitMinutes' => ['nullable', 'integer:strict', 'between:0,600'],
        'packagingFee' => ['nullable', 'integer:strict', 'between:0,100000000'],
        'deliveryFee' => ['nullable', 'integer:strict', 'between:0,100000000'],
    ];

    /** @return array<string, int|null> les seuls champs envoyés, sous leur nom en base */
    public function extras(): array
    {
        $extras = [];

        foreach (self::COLUMNS as $field => $column) {
            if ($this->has($field)) {
                /** @var int|null $value */
                $value = $this->validated($field);
                $extras[$column] = $value;
            }
        }

        return $extras;
    }
}
