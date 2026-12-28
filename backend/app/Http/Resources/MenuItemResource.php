<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Domain\Menu\Models\MenuItem;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/** @mixin MenuItem */
final class MenuItemResource extends JsonResource
{
    /** @return array<string, mixed> */
    public function toArray(Request $request): array
    {
        return [
            'id' => $this->id,
            'placeId' => $this->place_id,
            'name' => $this->name,
            'category' => $this->category->value,
            'sizes' => $this->sizes,
            'ingredients' => $this->ingredients,
            'section' => $this->section,
            'position' => $this->position,
            'tags' => $this->tags,
            'note' => $this->note,
            'isCounted' => $this->is_counted,
            'isRetired' => $this->is_retired,
            'isFromCommunity' => $this->is_from_community,
            'priceChangedAt' => $this->price_changed_at?->toIso8601String(),
        ];
    }
}
