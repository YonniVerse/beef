<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Domain\Orders\Models\Order;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/** @mixin Order */
final class OrderResource extends JsonResource
{
    /** @return array<string, mixed> */
    public function toArray(Request $request): array
    {
        return [
            'id' => $this->id, 'authorId' => $this->author_id, 'placeId' => $this->place_id,
            'mode' => $this->mode->value,
            'startedAt' => $this->started_at->toIso8601String(),
            'stoppedAt' => $this->stopped_at?->toIso8601String(), 'isStopped' => $this->is_stopped,
            'mealId' => $this->meal_id,
        ];
    }
}
