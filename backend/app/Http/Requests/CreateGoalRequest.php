<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Goals\Enums\GoalType;
use Illuminate\Validation\Rule;

final class CreateGoalRequest extends GoalRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return ['id' => ['required', 'uuid:7'], 'type' => ['required', Rule::enum(GoalType::class)], ...$this->fieldRules()];
    }
}
