<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Domain\Goals\Data\GoalProgress;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/** @property-read GoalProgress $resource */
final class GoalResource extends JsonResource
{
    /** @return array<string, mixed> */
    public function toArray(Request $request): array
    {
        $goal = $this->resource->goal;

        return [
            'id' => $goal->id,
            'type' => $goal->type->value,
            'period' => $goal->period?->value,
            'isWholeCrewRequired' => $goal->is_whole_crew_required,
            'placeId' => $goal->place_id,
            'count' => $this->resource->count,
            'total' => $this->resource->total,
            'isAchieved' => $this->resource->isAchieved(),
            // Hors ligne, le téléphone sait ainsi que le compte affiché est celui d'une période finie.
            'periodEndsAt' => $goal->period?->endsAt()->utc()->toIso8601String(),
        ];
    }
}
