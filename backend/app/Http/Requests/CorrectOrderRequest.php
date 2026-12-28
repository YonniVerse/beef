<?php

declare(strict_types=1);

namespace App\Http\Requests;

use Carbon\CarbonImmutable;
use Illuminate\Foundation\Http\FormRequest;

final class CorrectOrderRequest extends FormRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return [
            'startedAt' => ['sometimes', 'required', RecordMealRequest::DATE_FORMATS, 'after_or_equal:2000-01-01'],
            'stoppedAt' => ['sometimes', 'nullable', RecordMealRequest::DATE_FORMATS, 'after_or_equal:2000-01-01'],
        ];
    }

    /** @return array{startedAt?: CarbonImmutable, stoppedAt?: CarbonImmutable|null} */
    public function changes(): array
    {
        $changes = [];
        if ($this->has('startedAt')) {
            $changes['startedAt'] = CarbonImmutable::parse($this->string('startedAt')->toString());
        }
        if ($this->has('stoppedAt')) {
            $changes['stoppedAt'] = $this->input('stoppedAt') === null
                ? null : CarbonImmutable::parse($this->string('stoppedAt')->toString());
        }

        return $changes;
    }
}
