<?php

declare(strict_types=1);

namespace App\Http\Requests;

use Carbon\CarbonImmutable;
use Illuminate\Foundation\Http\FormRequest;

final class StopOrderRequest extends FormRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return ['stoppedAt' => ['present', 'nullable', RecordMealRequest::DATE_FORMATS, 'after_or_equal:2000-01-01']];
    }

    public function stoppedAt(): ?CarbonImmutable
    {
        return $this->input('stoppedAt') === null ? null : CarbonImmutable::parse($this->string('stoppedAt')->toString());
    }
}
