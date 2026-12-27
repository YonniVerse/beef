<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Domain\Accounts\Data\Profile;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/** @property-read Profile $resource */
final class ProfileResource extends JsonResource
{
    /** @return array<string, mixed> */
    public function toArray(Request $request): array
    {
        return [
            ...UserResource::make($this->resource->user)->toArray($request),
            'mealCount' => $this->resource->mealCount,
            'dishCount' => $this->resource->dishCount,
            'photoCount' => $this->resource->photoCount,
            'mutedTopics' => $this->resource->mutedTopics,
        ];
    }
}
