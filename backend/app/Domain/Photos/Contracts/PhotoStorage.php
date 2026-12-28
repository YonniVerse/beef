<?php

declare(strict_types=1);

namespace App\Domain\Photos\Contracts;

use App\Domain\Photos\Exceptions\PhotoStorageUnavailable;

/** Toutes les méthodes lèvent PhotoStorageUnavailable tant que le service n'est pas configuré. */
interface PhotoStorage
{
    /** @return array{uploadUrl: string, fields: array<string, string>, expiresAt: string} */
    public function authorizeUpload(string $publicId): array;

    /**
     * L'image est recadrée au centre en un carré prêt pour une pastille.
     *
     * @return array{uploadUrl: string, fields: array<string, string>, expiresAt: string}
     */
    public function authorizeSquareUpload(string $publicId): array;

    public function isGenuine(string $publicId, int $version, string $signature): bool;

    /**
     * Adresse signée et temporaire : le fichier reste privé.
     *
     * @return array{url: string, expiresAt: string}
     */
    public function temporaryUrl(string $publicId, string $format): array;

    /** Adresse signée mais sans expiration : le téléphone peut garder l'image en cache. */
    public function thumbnailUrl(string $publicId): string;

    /**
     * Un fichier déjà absent compte comme supprimé : un nouvel essai termine le travail.
     *
     * @param  list<string>  $publicIds
     *
     * @throws PhotoStorageUnavailable
     */
    public function delete(array $publicIds): void;
}
