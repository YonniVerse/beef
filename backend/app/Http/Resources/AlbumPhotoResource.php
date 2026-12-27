<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Domain\Photos\Contracts\PhotoStorage;
use App\Domain\Photos\Models\Photo;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;
use Illuminate\Support\Carbon;

/**
 * Photo lue avec le lieu et la date de son repas.
 *
 * @mixin Photo
 *
 * @property-read string $place_id
 * @property-read Carbon $eaten_at
 */
final class AlbumPhotoResource extends JsonResource
{
    /** @return array<string, mixed> */
    public function toArray(Request $request): array
    {
        $storage = app(PhotoStorage::class);

        return [
            'id' => $this->id,
            'mealId' => $this->meal_id,
            'placeId' => $this->place_id,
            'authorId' => $this->author_id,
            'eatenAt' => $this->eaten_at->toIso8601String(),
            'thumbnailUrl' => $storage->thumbnailUrl($this->public_id),
            ...$storage->temporaryUrl($this->public_id, $this->format),
        ];
    }
}
