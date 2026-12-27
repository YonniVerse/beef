<?php

declare(strict_types=1);

namespace App\Infrastructure\Cloudinary;

use App\Domain\Photos\Contracts\PhotoStorage;
use App\Domain\Photos\Exceptions\PhotoStorageUnavailable;
use Illuminate\Http\Client\ConnectionException;
use Illuminate\Http\Client\RequestException;
use Illuminate\Support\Facades\Http;

final class CloudinaryPhotoStorage implements PhotoStorage
{
    private const API = 'https://api.cloudinary.com/v1_1/';

    private const DELIVERY_TYPE = 'authenticated';

    // Durée fixée par Cloudinary pour une signature d'envoi.
    private const UPLOAD_SECONDS = 3600;

    private const DOWNLOAD_SECONDS = 3600;

    /** @param array<mixed> $config */
    public function __construct(private readonly array $config) {}

    public function authorizeUpload(string $publicId): array
    {
        $timestamp = now()->timestamp;

        return [
            'uploadUrl' => $this->endpoint('upload'),
            'fields' => $this->signed([
                'allowed_formats' => 'jpg,webp',
                'overwrite' => 'false',
                'public_id' => $publicId,
                'timestamp' => (string) $timestamp,
                'type' => self::DELIVERY_TYPE,
            ]),
            'expiresAt' => now()->addSeconds(self::UPLOAD_SECONDS)->toIso8601String(),
        ];
    }

    public function isGenuine(string $publicId, int $version, string $signature): bool
    {
        return hash_equals($this->sign(['public_id' => $publicId, 'version' => (string) $version]), $signature);
    }

    public function url(string $publicId, string $format): string
    {
        return $this->endpoint('download').'?'.http_build_query($this->signed([
            'expires_at' => (string) now()->addSeconds(self::DOWNLOAD_SECONDS)->timestamp,
            'format' => $format,
            'public_id' => $publicId,
            'timestamp' => (string) now()->timestamp,
            'type' => self::DELIVERY_TYPE,
        ]));
    }

    public function delete(string $publicId): void
    {
        $fields = $this->signed([
            'invalidate' => 'true',
            'public_id' => $publicId,
            'timestamp' => (string) now()->timestamp,
            'type' => self::DELIVERY_TYPE,
        ]);

        try {
            $result = Http::timeout(10)->asForm()->post($this->endpoint('destroy'), $fields)->throw()->json('result');
        } catch (ConnectionException|RequestException) {
            throw new PhotoStorageUnavailable;
        }

        // « not found » : le fichier n'existe déjà plus, la suppression est acquise.
        if (! in_array($result, ['ok', 'not found'], true)) {
            throw new PhotoStorageUnavailable;
        }
    }

    private function endpoint(string $action): string
    {
        return self::API.$this->setting('cloud_name').'/image/'.$action;
    }

    /**
     * @param  array<string, string>  $parameters
     * @return array<string, string>
     */
    private function signed(array $parameters): array
    {
        return [...$parameters, 'api_key' => $this->setting('api_key'), 'signature' => $this->sign($parameters)];
    }

    /** @param array<string, string> $parameters */
    private function sign(array $parameters): string
    {
        ksort($parameters);
        $pairs = array_map(fn (string $name, string $value): string => "$name=$value", array_keys($parameters), $parameters);

        return sha1(implode('&', $pairs).$this->setting('api_secret'));
    }

    private function setting(string $name): string
    {
        $value = $this->config[$name] ?? null;

        return is_string($value) && $value !== '' ? $value : throw new PhotoStorageUnavailable;
    }
}
