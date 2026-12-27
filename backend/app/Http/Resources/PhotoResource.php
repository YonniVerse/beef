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
        return [
            'id' => $this->id,
            'authorId' => $this->author_id,
            'url' => app(PhotoStorage::class)->url($this->public_id, $this->format),
        ];
    }
}
