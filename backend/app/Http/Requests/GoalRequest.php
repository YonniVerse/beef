<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Goals\Enums\GoalPeriod;
use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Validation\Rule;

abstract class GoalRequest extends FormRequest
{
    private const COLUMNS = [
        'type' => 'type', 'target' => 'target', 'period' => 'period',
        'isWholeCrewRequired' => 'is_whole_crew_required', 'placeId' => 'place_id',
    ];

    /** @return array<string, mixed> les seuls champs envoyés, sous leur nom en base */
    public function details(): array
    {
        $details = [];

        foreach ($this->safe()->only(array_keys(self::COLUMNS)) as $field => $value) {
            $details[self::COLUMNS[$field]] = $field === 'placeId' ? strtolower((string) $value) : $value;
        }

        return $details;
    }

    /** @return array<string, list<mixed>> champs propres à un type : le domaine vérifie qu'ils vont ensemble */
    protected function fieldRules(): array
    {
        return [
            'target' => ['sometimes', 'required', 'integer:strict', 'between:1,366'],
            'period' => ['sometimes', 'required', Rule::enum(GoalPeriod::class)],
            'isWholeCrewRequired' => ['sometimes', 'required', 'boolean:strict'],
            'placeId' => ['sometimes', 'bail', 'required', 'uuid', 'exists:places,id'],
        ];
    }
}
