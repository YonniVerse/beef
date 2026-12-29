<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Tastes\Enums\TasteAnswer;
use App\Domain\Tastes\Enums\TasteFamily;
use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Validation\Rule;

final class ReplaceTastesRequest extends FormRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return [
            'answers' => ['present', 'array', 'list', 'max:'.count(TasteFamily::cases())],
            'answers.*' => ['array'],
            'answers.*.family' => ['required', 'string', 'distinct', Rule::enum(TasteFamily::class)],
            'answers.*.answer' => ['required', 'string', Rule::enum(TasteAnswer::class)],
        ];
    }

    /** @return list<array{family: string, answer: string}> */
    public function answers(): array
    {
        /** @var list<array{family: string, answer: string}> */
        return $this->validated('answers');
    }
}
