<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Domain\Photos\Contracts\PhotoStorage;
use App\Domain\Photos\Models\Photo;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/** @mixin Photo */
final class PhotoResource extends JsonResource
{
    /** @return array<string, mixed> */
    public function toArray(Request $request): array
    {
        $storage = app(PhotoStorage::class);

        return [
            'id' => $this->id,
            'authorId' => $this->author_id,
            'thumbnailUrl' => $storage->thumbnailUrl($this->public_id),
            'url' => $storage->temporaryUrl($this->public_id, $this->format)['url'],
        ];
    }
}
