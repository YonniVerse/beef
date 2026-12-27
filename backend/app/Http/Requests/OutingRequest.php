<?php

declare(strict_types=1);

namespace App\Http\Requests;

use Carbon\CarbonImmutable;
use Illuminate\Foundation\Http\FormRequest;

abstract class OutingRequest extends FormRequest
{
    protected const DATE = [RecordMealRequest::DATE_FORMATS, 'after_or_equal:2000-01-01', 'before:2100-01-01'];

    /** @return array<string, mixed> les seuls champs envoyés, sous leur nom en base */
    public function details(): array
    {
        $details = [];

        if ($this->has('plannedAt')) {
            $details['planned_at'] = CarbonImmutable::parse($this->string('plannedAt')->toString())->utc();
        }

        if ($this->has('placeId')) {
            $details['place_id'] = $this->filled('placeId') ? $this->string('placeId')->lower()->toString() : null;
        }

        return $details;
    }
}
