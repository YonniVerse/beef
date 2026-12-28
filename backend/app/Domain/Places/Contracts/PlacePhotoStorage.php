<?php

declare(strict_types=1);

namespace App\Domain\Places\Contracts;

use App\Domain\Photos\Exceptions\PhotoStorageUnavailable;

interface PlacePhotoStorage
{
    /** @return array{publicId: string, version: int, format: string} */
    public function upload(string $publicId, string $contents, string $format): array;

    /** @throws PhotoStorageUnavailable */
    public function deletePlacePhoto(string $publicId): void;

    public function placeUrl(string $publicId, int $version, string $format): string;

    public function placeThumbnailUrl(string $publicId, int $version, string $format): string;
}
