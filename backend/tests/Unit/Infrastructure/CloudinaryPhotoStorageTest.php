<?php

declare(strict_types=1);

use App\Domain\Photos\Exceptions\PhotoStorageUnavailable;
use App\Infrastructure\Cloudinary\CloudinaryPhotoStorage;
use Illuminate\Http\Client\ConnectionException;
use Illuminate\Support\Facades\Http;
use Tests\TestCase;

uses(TestCase::class);

beforeEach(function (): void {
    $this->storage = new CloudinaryPhotoStorage([
        'cloud_name' => 'demo', 'api_key' => 'key', 'api_secret' => 'secret',
    ]);
});

it('translates Cloudinary connection and timeout failures', function (string $message): void {
    Http::fake(fn () => throw new ConnectionException($message));

    expect(fn () => $this->storage->upload('beef/places/new', 'photo', 'jpg'))
        ->toThrow(PhotoStorageUnavailable::class);
})->with(['network failure', 'cURL error 28: Operation timed out']);
