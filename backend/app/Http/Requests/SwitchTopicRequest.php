<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Notifications\Enums\NotificationTopic;
use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Validation\Rule;

final class SwitchTopicRequest extends FormRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return ['topic' => ['required', Rule::enum(NotificationTopic::class)], 'isEnabled' => ['required', 'boolean:strict']];
    }

    public function topic(): NotificationTopic
    {
        return NotificationTopic::from($this->string('topic')->toString());
    }
}
