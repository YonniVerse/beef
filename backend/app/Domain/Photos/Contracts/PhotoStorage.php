<?php

declare(strict_types=1);

namespace App\Domain\Photos\Contracts;

use App\Domain\Photos\Exceptions\PhotoStorageUnavailable;

/** Toutes les méthodes lèvent PhotoStorageUnavailable tant que le service n'est pas configuré. */
interface PhotoStorage
{
    /** @return array{uploadUrl: string, fields: array<string, string>, expiresAt: string} */
    public function authorizeUpload(string $publicId): array;

    public function isGenuine(string $publicId, int $version, string $signature): bool;

    /** Adresse signée et temporaire : le fichier reste privé. */
    public function url(string $publicId, string $format): string;

    /** @throws PhotoStorageUnavailable */
    public function delete(string $publicId): void;
}
