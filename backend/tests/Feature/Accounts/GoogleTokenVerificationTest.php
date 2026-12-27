<?php

declare(strict_types=1);

use App\Domain\Accounts\Contracts\GoogleTokenVerifier;
use App\Domain\Accounts\Exceptions\GoogleUnavailable;
use App\Domain\Accounts\Exceptions\InvalidGoogleToken;
use Firebase\JWT\JWT;
use Illuminate\Support\Facades\Http;

function rsaKey(): OpenSSLAsymmetricKey
{
    static $key;

    return $key ??= openssl_pkey_new(['private_key_bits' => 2048]);
}

function publishGoogleKeys(): void
{
    $rsa = openssl_pkey_get_details(rsaKey())['rsa'];

    Http::fake(['www.googleapis.com/*' => Http::response(['keys' => [[
        'kty' => 'RSA', 'alg' => 'RS256', 'kid' => 'k1',
        'n' => JWT::urlsafeB64Encode($rsa['n']), 'e' => JWT::urlsafeB64Encode($rsa['e']),
    ]]])]);
}

/** @param array<string, mixed> $claims */
function idToken(array $claims = [], ?OpenSSLAsymmetricKey $key = null): string
{
    $claims += [
        'iss' => 'https://accounts.google.com', 'aud' => 'client-id', 'sub' => '42',
        'exp' => time() + 600, 'email' => 'soa@example.com', 'email_verified' => true,
    ];

    return JWT::encode(array_filter($claims, fn ($value): bool => $value !== null), $key ?? rsaKey(), 'RS256', 'k1');
}

beforeEach(function (): void {
    config(['services.google.client_id' => 'client-id']);
});

it('reads the identity of a genuine token', function (): void {
    publishGoogleKeys();

    $identity = app(GoogleTokenVerifier::class)->verify(idToken());

    expect($identity->googleId)->toBe('42')->and($identity->name)->toBe('soa')->and($identity->avatarUrl)->toBeNull();
});

it('rejects a token that fails one check', function (Closure $token): void {
    publishGoogleKeys();

    app(GoogleTokenVerifier::class)->verify($token());
})->throws(InvalidGoogleToken::class)->with([
    'forged signature' => [fn (): string => idToken(key: openssl_pkey_new(['private_key_bits' => 2048]))],
    'wrong issuer' => [fn (): string => idToken(['iss' => 'https://evil.example'])],
    'wrong audience' => [fn (): string => idToken(['aud' => 'another-app'])],
    'expired' => [fn (): string => idToken(['exp' => time() - 10])],
    'no expiry' => [fn (): string => idToken(['exp' => null])],
    'no subject' => [fn (): string => idToken(['sub' => null])],
    'unverified address' => [fn (): string => idToken(['email_verified' => false])],
    'not a token' => [fn (): string => 'garbage'],
]);

it('rejects every token while no client id is configured', function (): void {
    publishGoogleKeys();
    config(['services.google.client_id' => null]);

    app(GoogleTokenVerifier::class)->verify(idToken(['aud' => null]));
})->throws(InvalidGoogleToken::class);

it('tells apart a Google outage from a bad token', function (): void {
    Http::fake(['www.googleapis.com/*' => Http::response(status: 500)]);

    app(GoogleTokenVerifier::class)->verify(idToken());
})->throws(GoogleUnavailable::class);

it('does not cache an answer without usable keys', function (string $body): void {
    $rsa = openssl_pkey_get_details(rsaKey())['rsa'];
    Http::fake(['www.googleapis.com/*' => Http::sequence()->push($body)->push(['keys' => [[
        'kty' => 'RSA', 'kid' => 'k1',
        'n' => JWT::urlsafeB64Encode($rsa['n']), 'e' => JWT::urlsafeB64Encode($rsa['e']),
    ]]])]);
    $verifier = app(GoogleTokenVerifier::class);

    expect(fn () => $verifier->verify(idToken()))->toThrow(GoogleUnavailable::class)
        ->and($verifier->verify(idToken())->googleId)->toBe('42');
})->with([
    'not JSON' => ['<html></html>'],
    'no keys member' => ['{}'],
    'empty key list' => ['{"keys":[]}'],
    'keys not a list' => ['{"keys":"none"}'],
    'key not an object' => ['{"keys":["none"]}'],
    'key without type' => ['{"keys":[{"kid":"k1"}]}'],
    'unknown key type only' => ['{"keys":[{"kty":"XYZ"}]}'],
]);
