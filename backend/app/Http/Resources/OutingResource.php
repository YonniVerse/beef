<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Domain\Outings\Models\Outing;
use App\Domain\Outings\Models\OutingAnswer;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/** @mixin Outing */
final class OutingResource extends JsonResource
{
    /** @return array<string, mixed> */
    public function toArray(Request $request): array
    {
        $this->resource->loadMissing('answers');

        return [
            'id' => $this->id,
            'authorId' => $this->author_id,
            'plannedAt' => $this->planned_at->toIso8601String(),
            'placeId' => $this->place_id,
            'mealId' => $this->meal_id,
            'answers' => $this->answers->map(fn (OutingAnswer $answer): array => [
                'userId' => $answer->user_id, 'answer' => $answer->answer->value,
            ])->all(),
        ];
    }
}
