<?php

declare(strict_types=1);

namespace App\Http\Requests;

final class CreateOutingRequest extends OutingRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return [
            'id' => ['required', 'uuid:7'],
            'plannedAt' => ['required', ...self::DATE],
            'placeId' => ['bail', 'nullable', 'uuid', 'exists:places,id'],
        ];
    }
}
