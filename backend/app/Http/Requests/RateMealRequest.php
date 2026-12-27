<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Ratings\Models\Rating;
use Illuminate\Foundation\Http\FormRequest;

final class RateMealRequest extends FormRequest
{
    /** @return array<string, list<string>> */
    public function rules(): array
    {
        // Les critères attendus dépendent du repas : c'est le domaine qui tranche.
        return [
            ...array_fill_keys(Rating::CRITERIA, ['nullable', 'integer:strict', 'between:1,5']),
            'comment' => ['nullable', 'string', 'max:1000'],
            'tastes' => ['present', 'array', 'max:100'],
            'tastes.*.menuItemId' => ['required', 'uuid', 'distinct:ignore_case'],
            'tastes.*.score' => ['required', 'integer:strict', 'between:1,5'],
        ];
    }
}
