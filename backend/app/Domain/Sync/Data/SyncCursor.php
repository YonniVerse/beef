<?php

declare(strict_types=1);

namespace App\Domain\Sync\Data;

use App\Domain\Sync\Exceptions\InvalidSyncCursor;
use Illuminate\Contracts\Encryption\DecryptException;
use Illuminate\Support\Facades\Crypt;
use JsonException;

/** Position d'un téléphone : chiffrée, il ne peut ni la lire ni la fabriquer. */
final readonly class SyncCursor
{
    /**
     * @param  string|null  $since  première transaction à revoir, nulle pour tout recevoir
     * @param  int|null  $sinceTime  début du passage précédent, pour les révélations par échéance
     * @param  string|null  $until  valeur que prendra `since` à la fin du passage en cours
     * @param  array<string, string>  $after  dernier identifiant envoyé par liste
     */
    public function __construct(
        public string $userId,
        public ?string $membershipId,
        public ?string $since = null,
        public ?int $sinceTime = null,
        public ?string $until = null,
        public ?int $startedAt = null,
        public array $after = [],
    ) {}

    public function encode(): string
    {
        return Crypt::encryptString(json_encode(get_object_vars($this), JSON_THROW_ON_ERROR));
    }

    public static function decode(string $encoded): self
    {
        try {
            /** @var array{userId: string, membershipId: ?string, since: ?string, sinceTime: ?int, until: ?string, startedAt: ?int, after: array<string, string>} $state */
            $state = json_decode(Crypt::decryptString($encoded), true, flags: JSON_THROW_ON_ERROR);
        } catch (DecryptException|JsonException) {
            throw new InvalidSyncCursor;
        }

        return new self(...$state);
    }
}
