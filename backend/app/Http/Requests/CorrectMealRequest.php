<?php

declare(strict_types=1);

namespace App\Http\Requests;

use Carbon\CarbonImmutable;

final class CorrectMealRequest extends MealExtrasRequest
{
    /** @return array<string, list<string>> */
    public function rules(): array
    {
        return ['eatenAt' => ['sometimes', 'required', ...RecordMealRequest::EATEN_AT_RULES], ...self::EXTRAS_RULES];
    }

    public function eatenAt(): ?CarbonImmutable
    {
        return $this->has('eatenAt') ? CarbonImmutable::parse($this->string('eatenAt')->toString()) : null;
    }
}
