<?php

declare(strict_types=1);

namespace App\Http\Requests;

final class CorrectMealRequest extends MealExtrasRequest
{
    /** @return array<string, list<string>> */
    public function rules(): array
    {
        return self::EXTRAS_RULES;
    }
}
