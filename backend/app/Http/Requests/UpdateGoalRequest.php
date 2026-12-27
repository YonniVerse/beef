<?php

declare(strict_types=1);

namespace App\Http\Requests;

final class UpdateGoalRequest extends GoalRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return $this->fieldRules();
    }
}
