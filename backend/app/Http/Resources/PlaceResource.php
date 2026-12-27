<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Domain\Places\Models\Place;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/** @mixin Place */
final class PlaceResource extends JsonResource
{
    /** @return array<string, mixed> */
    public function toArray(Request $request): array
    {
        return [
            'id' => $this->id,
            'name' => $this->name,
            'address' => $this->address,
            'type' => $this->type->value,
            'aliases' => $this->aliases,
            'latitude' => $this->latitude,
            'longitude' => $this->longitude,
        ];
    }
}
