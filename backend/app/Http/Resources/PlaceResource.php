<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Domain\Accounts\Models\User;
use App\Domain\Places\Contracts\PlacePhotoStorage;
use App\Domain\Places\Models\Place;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/** @mixin Place */
final class PlaceResource extends JsonResource
{
    /** @return array<string, mixed> */
    public function toArray(Request $request): array
    {
        $photo = $this->photoData();
        $reader = $request->user();

        return [
            'id' => $this->id,
            'name' => $this->name,
            'address' => $this->address,
            'type' => $this->type->value,
            'aliases' => $this->aliases,
            'latitude' => $this->latitude,
            'longitude' => $this->longitude,
            'phone' => $this->phone,
            'openingHours' => $this->opening_hours,
            'isClosed' => $this->is_closed,
            'photoUrl' => $photo['url'],
            'photoThumbnailUrl' => $photo['thumbnail'],
            'photoCredit' => $this->photo_credit,
            'isFromCommunity' => $this->is_from_community,
            'isVerified' => $this->is_verified,
            'isHidden' => $this->is_hidden,
            'isPending' => $this->is_pending,
            // L'auteur se reconnaît, sans que son identifiant sorte jamais.
            'isMine' => $reader instanceof User && $this->author_id === $reader->id,
        ];
    }

    /** @return array{url: string|null, thumbnail: string|null} */
    private function photoData(): array
    {
        if ($this->photo_public_id === null || $this->photo_version === null || $this->photo_format === null) {
            return ['url' => null, 'thumbnail' => null];
        }

        $storage = app(PlacePhotoStorage::class);

        return [
            'url' => $storage->placeUrl($this->photo_public_id, $this->photo_version, $this->photo_format),
            'thumbnail' => $storage->placeThumbnailUrl($this->photo_public_id, $this->photo_version, $this->photo_format),
        ];
    }
}
