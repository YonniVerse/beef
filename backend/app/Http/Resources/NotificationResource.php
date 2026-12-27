<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Domain\Notifications\Models\Notification;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/** @mixin Notification */
final class NotificationResource extends JsonResource
{
    /** @return array<string, mixed> */
    public function toArray(Request $request): array
    {
        return [
            'id' => $this->id,
            'type' => $this->type->value,
            'subjectId' => $this->subject_id,
            'actorId' => $this->actor_id,
            'occurredAt' => $this->occurred_at->toIso8601String(),
            'isRead' => $this->read_at !== null,
        ];
    }
}
