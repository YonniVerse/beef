<?php

declare(strict_types=1);

namespace App\Infrastructure\Firebase;

use App\Domain\Notifications\Contracts\PushSender;
use App\Domain\Notifications\Data\PushMessage;
use Firebase\JWT\JWT;
use Illuminate\Contracts\Encryption\DecryptException;
use Illuminate\Http\Client\Pool;
use Illuminate\Http\Client\Response;
use Illuminate\Support\Facades\Cache;
use Illuminate\Support\Facades\Crypt;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\Log;
use Throwable;

/** API HTTP v1 de Firebase Cloud Messaging. Sans compte de service valable, rien ne part. */
final class FirebasePushSender implements PushSender
{
    private const ACCESS_URL = 'https://oauth2.googleapis.com/token';

    private const SCOPE = 'https://www.googleapis.com/auth/firebase.messaging';

    private const CACHE_KEY = 'firebase.access';

    private const TIMEOUT_SECONDS = 5;

    private const CONCURRENCY = 20;

    // Un accès sur le point d'expirer serait refusé en route.
    private const EXPIRY_MARGIN_SECONDS = 60;

    public function __construct(private readonly ?ServiceAccount $account) {}

    public function send(array $messages): array
    {
        $access = $this->account === null ? null : $this->access($this->account);

        if ($this->account === null || $access === null) {
            return [];
        }

        $url = 'https://fcm.googleapis.com/v1/projects/'.rawurlencode($this->account->projectId).'/messages:send';
        $responses = Http::pool(fn (Pool $pool): array => array_map(
            fn (PushMessage $message) => $pool->withToken($access)->timeout(self::TIMEOUT_SECONDS)->post($url, $this->body($message)),
            $messages,
        ), self::CONCURRENCY);

        return $this->unknownInstallations($messages, $responses);
    }

    /** @return array<string, mixed> */
    private function body(PushMessage $message): array
    {
        return ['message' => [
            'fid' => $message->installationId,
            'data' => ['type' => $message->type->value, 'notificationId' => $message->notificationId],
            // Sans priorité haute, un téléphone en veille reçoit le message bien plus tard.
            'android' => ['priority' => 'HIGH'],
        ]];
    }

    private function access(ServiceAccount $account): ?string
    {
        $cached = Cache::get(self::CACHE_KEY);

        if (is_string($cached)) {
            try {
                return Crypt::decryptString($cached);
            } catch (DecryptException) {
                Cache::forget(self::CACHE_KEY);
            }
        }

        try {
            $answer = Http::timeout(self::TIMEOUT_SECONDS)->asForm()->post(self::ACCESS_URL, [
                'grant_type' => 'urn:ietf:params:oauth:grant-type:jwt-bearer',
                'assertion' => $this->assertion($account),
            ])->throw();
        } catch (Throwable $failure) {
            // Clé illisible, réseau ou refus : le message d'origine pourrait citer la clé, seul son type est gardé.
            Log::warning('Accès à Firebase impossible.', ['cause' => $failure::class]);

            return null;
        }

        $access = $answer->json('access_token');

        if (! is_string($access)) {
            return null;
        }

        Cache::put(self::CACHE_KEY, Crypt::encryptString($access), (int) $answer->json('expires_in') - self::EXPIRY_MARGIN_SECONDS);

        return $access;
    }

    private function assertion(ServiceAccount $account): string
    {
        $now = (int) now()->timestamp;

        return JWT::encode([
            'iss' => $account->clientEmail, 'scope' => self::SCOPE, 'aud' => self::ACCESS_URL,
            'iat' => $now, 'exp' => $now + 3600,
        ], $account->privateKey, 'RS256');
    }

    /**
     * @param  list<PushMessage>  $messages
     * @param  array<array-key, Response|Throwable>  $responses  dans l'ordre des messages
     * @return list<string>
     */
    private function unknownInstallations(array $messages, array $responses): array
    {
        $unknown = [];

        foreach ($responses as $index => $response) {
            $status = $response instanceof Response ? $response->status() : null;

            if ($response instanceof Response && in_array('UNREGISTERED', (array) $response->json('error.details.*.errorCode'), true)) {
                $unknown[] = $messages[$index]->installationId;
            } elseif ($status !== 200) {
                Log::warning('Envoi push refusé.', ['status' => $status]);
            }

            if ($status === 401) {
                Cache::forget(self::CACHE_KEY);
            }
        }

        return $unknown;
    }
}
