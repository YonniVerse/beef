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
            'price' => $this->price,
            'ingredients' => $this->ingredients,
            'isRetired' => $this->is_retired,
        ];
    }
}
