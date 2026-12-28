<?php

declare(strict_types=1);

namespace App\Infrastructure\Cloudinary;

use App\Domain\Photos\Contracts\PhotoStorage;
use App\Domain\Photos\Exceptions\PhotoStorageUnavailable;
use App\Domain\Places\Contracts\PlacePhotoStorage;
use Illuminate\Http\Client\ConnectionException;
use Illuminate\Http\Client\Pool;
use Illuminate\Http\Client\Response;
use Illuminate\Support\Facades\Http;

final class CloudinaryPhotoStorage implements PhotoStorage, PlacePhotoStorage
{
    private const API = 'https://api.cloudinary.com/v1_1/';

    private const DELIVERY = 'https://res.cloudinary.com/';

    private const DELIVERY_TYPE = 'authenticated';

    // Durée fixée par Cloudinary pour une signature d'envoi.
    private const UPLOAD_SECONDS = 3600;

    private const DOWNLOAD_SECONDS = 3600;

    private const DELETE_CONCURRENCY = 10;

    // Réduit l'image avant son stockage : Cloudinary ne sait pas refuser un envoi signé trop lourd.
    // `q_95` : le téléphone a déjà compressé, une seconde perte se verrait.
    private const UPLOAD_TRANSFORMATION = 'c_limit,h_2048,q_95,w_2048';

    private const SQUARE_TRANSFORMATION = 'c_fill,g_center,h_512,q_95,w_512';

    // L'album, la révélation et les fiches l'affichent sur presque toute la largeur d'un téléphone.
    private const THUMBNAIL_TRANSFORMATION = 'c_limit,q_auto,w_960';

    /** @param array<mixed> $config */
    public function __construct(private readonly array $config) {}

    public function authorizeUpload(string $publicId): array
    {
        return $this->authorize($publicId, self::UPLOAD_TRANSFORMATION);
    }

    public function authorizeSquareUpload(string $publicId): array
    {
        return $this->authorize($publicId, self::SQUARE_TRANSFORMATION);
    }

    public function isGenuine(string $publicId, int $version, string $signature): bool
    {
        return hash_equals($this->sign(['public_id' => $publicId, 'version' => (string) $version]), $signature);
    }

    public function temporaryUrl(string $publicId, string $format): array
    {
        $expiresAt = now()->addSeconds(self::DOWNLOAD_SECONDS);
        $url = $this->endpoint('download').'?'.http_build_query($this->signed([
            'expires_at' => (string) $expiresAt->timestamp,
            'format' => $format,
            'public_id' => $publicId,
            'timestamp' => (string) now()->timestamp,
            'type' => self::DELIVERY_TYPE,
        ]));

        return ['url' => $url, 'expiresAt' => $expiresAt->toIso8601String()];
    }

    public function thumbnailUrl(string $publicId): string
    {
        $file = $publicId.'.webp';
        $digest = base64_encode(sha1(self::THUMBNAIL_TRANSFORMATION.'/'.$file.$this->setting('api_secret'), true));
        $signature = substr(strtr($digest, '+/', '-_'), 0, 8);

        // Comme dans le SDK : `v1` accompagne un identifiant à barres obliques et n'entre pas dans la signature.
        return self::DELIVERY.$this->setting('cloud_name').'/image/'.self::DELIVERY_TYPE
            ."/s--$signature--/".self::THUMBNAIL_TRANSFORMATION."/v1/$file";
    }

    public function delete(array $publicIds): void
    {
        try {
            $responses = Http::pool(fn (Pool $pool): array => array_map(
                fn (string $publicId) => $pool->timeout(10)->asForm()->post($this->endpoint('destroy'), $this->signed([
                    'invalidate' => 'true',
                    'public_id' => $publicId,
                    'timestamp' => (string) now()->timestamp,
                    'type' => self::DELIVERY_TYPE,
                ])),
                $publicIds,
            ), self::DELETE_CONCURRENCY);
        } catch (ConnectionException) {
            throw new PhotoStorageUnavailable;
        }

        foreach ($responses as $response) {
            $result = $response instanceof Response && $response->successful() ? $response->json('result') : null;

            // « not found » : le fichier n'existe déjà plus, la suppression est acquise.
            if (! in_array($result, ['ok', 'not found'], true)) {
                throw new PhotoStorageUnavailable;
            }
        }
    }

    public function upload(string $publicId, string $contents, string $format): array
    {
        $parameters = [
            'allowed_formats' => $format,
            'overwrite' => 'false',
            'public_id' => $publicId,
            'timestamp' => (string) now()->timestamp,
            'type' => 'upload',
        ];
        try {
            $response = Http::timeout(10)->asMultipart()
                ->attach('file', $contents, "place.$format")
                ->post($this->endpoint('upload'), $this->signed($parameters));
        } catch (ConnectionException) {
            throw new PhotoStorageUnavailable;
        }

        $version = $response->json('version');
        $returnedId = $response->json('public_id');
        $returnedFormat = $response->json('format');
        if (! $response->successful() || ! is_int($version) || ! is_string($returnedId) || ! is_string($returnedFormat)) {
            throw new PhotoStorageUnavailable;
        }

        return ['publicId' => $returnedId, 'version' => $version, 'format' => $returnedFormat];
    }

    public function deletePlacePhoto(string $publicId): void
    {
        try {
            $response = Http::timeout(10)->asForm()->post($this->endpoint('destroy'), $this->signed([
                'invalidate' => 'true',
                'public_id' => $publicId,
                'timestamp' => (string) now()->timestamp,
                'type' => 'upload',
            ]));
        } catch (ConnectionException) {
            throw new PhotoStorageUnavailable;
        }

        if (! $response->successful() || ! in_array($response->json('result'), ['ok', 'not found'], true)) {
            throw new PhotoStorageUnavailable;
        }
    }

    public function placeUrl(string $publicId, int $version, string $format): string
    {
        return $this->deliveryUrl('', $publicId, $version, $format);
    }

    public function placeThumbnailUrl(string $publicId, int $version, string $format): string
    {
        return $this->deliveryUrl('c_fill,ar_16:9,q_auto,w_960', $publicId, $version, $format);
    }

    /** @return array{uploadUrl: string, fields: array<string, string>, expiresAt: string} */
    private function authorize(string $publicId, string $transformation): array
    {
        $timestamp = now()->timestamp;

        return [
            'uploadUrl' => $this->endpoint('upload'),
            'fields' => $this->signed([
                'allowed_formats' => 'jpg,webp',
                'overwrite' => 'false',
                'public_id' => $publicId,
                'timestamp' => (string) $timestamp,
                'transformation' => $transformation,
                'type' => self::DELIVERY_TYPE,
            ]),
            'expiresAt' => now()->addSeconds(self::UPLOAD_SECONDS)->toIso8601String(),
        ];
    }

    private function endpoint(string $action): string
    {
        return self::API.$this->setting('cloud_name').'/image/'.$action;
    }

    private function deliveryUrl(string $transformation, string $publicId, int $version, string $format): string
    {
        $prefix = self::DELIVERY.$this->setting('cloud_name').'/image/upload/';
        $path = ($transformation === '' ? '' : "$transformation/")."v$version/$publicId.$format";

        return $prefix.$path;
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
