<?php

declare(strict_types=1);

namespace App\Http\Requests;

final class UpdateOutingRequest extends OutingRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return [
            'plannedAt' => ['sometimes', 'required', ...self::DATE],
            'placeId' => ['sometimes', 'bail', 'nullable', 'uuid', 'exists:places,id'],
        ];
    }
}
