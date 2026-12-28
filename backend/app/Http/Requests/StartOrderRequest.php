<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Orders\Enums\OrderMode;
use Carbon\CarbonImmutable;
use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Validation\Rule;

final class StartOrderRequest extends FormRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return [
            'id' => ['required', 'uuid:7'], 'placeId' => ['required', 'uuid', 'exists:places,id'],
            'mode' => ['required', Rule::enum(OrderMode::class)],
            'startedAt' => ['required', RecordMealRequest::DATE_FORMATS, 'after_or_equal:2000-01-01'],
        ];
    }

    /** @return array{id: string, placeId: string, mode: OrderMode, startedAt: CarbonImmutable} */
    public function details(): array
    {
        return [
            'id' => $this->string('id')->lower()->toString(), 'placeId' => $this->string('placeId')->lower()->toString(),
            'mode' => OrderMode::from($this->string('mode')->toString()),
            'startedAt' => CarbonImmutable::parse($this->string('startedAt')->toString()),
        ];
    }
}
