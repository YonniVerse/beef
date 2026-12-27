<?php

declare(strict_types=1);

namespace App\Infrastructure\Firebase;

use SensitiveParameter;

/** Compte de service Firebase, lu dans une variable d'environnement en base64. */
final readonly class ServiceAccount
{
    private function __construct(
        public string $projectId,
        public string $clientEmail,
        #[SensitiveParameter] public string $privateKey,
    ) {}

    public static function decode(#[SensitiveParameter] ?string $encoded): ?self
    {
        $json = json_decode((string) base64_decode((string) $encoded, true), true);
        $fields = is_array($json) ? [$json['project_id'] ?? null, $json['client_email'] ?? null, $json['private_key'] ?? null] : [];
        $given = array_values(array_filter($fields, fn (mixed $field): bool => is_string($field) && $field !== ''));

        return count($given) === 3 ? new self(...$given) : null;
    }
}
