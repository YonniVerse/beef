<?php

declare(strict_types=1);

namespace App\Infrastructure\Google;

use App\Domain\Accounts\Contracts\GoogleTokenVerifier;
use App\Domain\Accounts\Data\GoogleIdentity;
use App\Domain\Accounts\Exceptions\GoogleUnavailable;
use App\Domain\Accounts\Exceptions\InvalidGoogleToken;
use Firebase\JWT\JWK;
use Firebase\JWT\JWT;
use Firebase\JWT\Key;
use Illuminate\Http\Client\ConnectionException;
use Illuminate\Http\Client\RequestException;
use Illuminate\Support\Facades\Cache;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Str;
use stdClass;
use Throwable;
use UnexpectedValueException;

final class JwtGoogleTokenVerifier implements GoogleTokenVerifier
{
    private const KEYS_URL = 'https://www.googleapis.com/oauth2/v3/certs';

    private const ISSUERS = ['accounts.google.com', 'https://accounts.google.com'];

    public function __construct(private readonly ?string $clientId) {}

    public function verify(string $idToken): GoogleIdentity
    {
        $keys = $this->parse($this->keySet());

        try {
            $claims = JWT::decode($idToken, $keys);
        } catch (UnexpectedValueException|\DomainException|\InvalidArgumentException) {
            throw new InvalidGoogleToken;
        }

        return $this->identityFrom($claims);
    }

    /** @return array<mixed> */
    private function keySet(): array
    {
        // Une exception dans la fermeture empêche la mise en cache d'une réponse inexploitable.
        return Cache::remember('google.keys', now()->addHour(), function (): array {
            $keySet = $this->download();
            $this->parse($keySet);

            return $keySet;
        });
    }

    /** @return array<mixed> */
    private function download(): array
    {
        try {
            return (array) Http::timeout(5)->get(self::KEYS_URL)->throw()->json();
        } catch (ConnectionException|RequestException) {
            throw new GoogleUnavailable;
        }
    }

    /**
     * @param  array<mixed>  $keySet
     * @return array<string, Key>
     */
    private function parse(array $keySet): array
    {
        try {
            return JWK::parseKeySet($keySet, 'RS256');
        } catch (Throwable) {
            // Donnée externe : la bibliothèque échoue de plusieurs façons, erreurs de type comprises.
            throw new GoogleUnavailable;
        }
    }

    private function identityFrom(stdClass $claims): GoogleIdentity
    {
        // La bibliothèque ne refuse un jeton périmé que si l'échéance est présente.
        $isTrusted = $this->clientId !== null && $this->clientId !== ''
            && ($claims->aud ?? null) === $this->clientId
            && in_array($claims->iss ?? null, self::ISSUERS, true)
            && isset($claims->exp, $claims->sub, $claims->email)
            && ($claims->email_verified ?? false) === true;

        if (! $isTrusted) {
            throw new InvalidGoogleToken;
        }

        return new GoogleIdentity(
            googleId: (string) $claims->sub,
            email: (string) $claims->email,
            name: Str::limit((string) ($claims->name ?? Str::before($claims->email, '@')), 100, ''),
            avatarUrl: isset($claims->picture) ? (string) $claims->picture : null,
            isEmailVerified: true,
        );
    }
}
