<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Outings\Enums\Answer;
use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Validation\Rule;

final class AnswerOutingRequest extends FormRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return ['answer' => ['required', Rule::enum(Answer::class)]];
    }

    public function answer(): Answer
    {
        return Answer::from($this->string('answer')->toString());
    }
}
