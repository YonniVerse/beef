<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Photos\Exceptions\PhotoStorageUnavailable;
use App\Domain\Places\Contracts\PlacePhotoStorage;
use App\Domain\Places\Models\Place;
use Illuminate\Http\UploadedFile;
use Illuminate\Support\Str;
use Illuminate\Testing\TestResponse;
use Tests\TestCase;

final class FakePlacePhotoStorage implements PlacePhotoStorage
{
    /** @var list<string> */
    public array $deleted = [];

    /** @var list<array{publicId: string, contents: string, format: string}> */
    public array $uploaded = [];

    public function __construct(
        private readonly bool $fails = false,
        private readonly bool $failsDelete = false,
        private readonly string $returnedFormat = 'jpg',
    ) {}

    public function upload(string $publicId, string $contents, string $format): array
    {
        if ($this->fails) {
            throw new PhotoStorageUnavailable;
        }

        $this->uploaded[] = compact('publicId', 'contents', 'format');

        return ['publicId' => $publicId, 'version' => 12, 'format' => $this->returnedFormat];
    }

    public function deletePlacePhoto(string $publicId): void
    {
        $this->deleted[] = $publicId;
        if ($this->failsDelete) {
            throw new PhotoStorageUnavailable;
        }
    }

    public function placeUrl(string $publicId, int $version, string $format): string
    {
        return "https://res.cloudinary.com/demo/image/upload/v$version/$publicId.$format";
    }

    public function placeThumbnailUrl(string $publicId, int $version, string $format): string
    {
        return "https://res.cloudinary.com/demo/image/upload/c_fill,w_480/v$version/$publicId.$format";
    }
}

function placeJpeg(): string
{
    return (string) base64_decode('/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAP//////////////////////////////////////////////////////////////////////////////////////2wBDAf//////////////////////////////////////////////////////////////////////////////////////wAARCAABAAEDASIAAhEBAxEB/8QAFQABAQAAAAAAAAAAAAAAAAAAAAX/xAAUEAEAAAAAAAAAAAAAAAAAAAAA/9oADAMBAAIQAxAAAAH/xAAUEAEAAAAAAAAAAAAAAAAAAAAA/9oACAEBAAEFAqf/xAAUEQEAAAAAAAAAAAAAAAAAAAAA/9oACAEDAQE/Aaf/xAAUEQEAAAAAAAAAAAAAAAAAAAAA/9oACAECAQE/Aaf/xAAUEAEAAAAAAAAAAAAAAAAAAAAA/9oACAEBAAY/Aqf/xAAUEAEAAAAAAAAAAAAAAAAAAAAA/9oACAEBAAE/IV//2gAMAwEAAgADAAAAEP/EABQRAQAAAAAAAAAAAAAAAAAAABD/2gAIAQMBAT8QH//EABQRAQAAAAAAAAAAAAAAAAAAABD/2gAIAQIBAT8QH//EABQQAQAAAAAAAAAAAAAAAAAAABD/2gAIAQEAAT8QH//Z', true);
}

function placePhoto(): UploadedFile
{
    return UploadedFile::fake()->createWithContent('place.jpg', placeJpeg());
}

function photoAdminSession(): User
{
    $admin = User::factory()->create(['email' => 'photo-admin@example.com']);
    config(['admin.emails' => [$admin->email]]);

    return $admin;
}

function photoCsrfRequest(TestCase $test, string $method, string $url, array $data = []): TestResponse
{
    $token = Str::random(40);

    return $test->withSession(['_token' => $token])->withHeaders([
        'X-CSRF-TOKEN' => $token,
        'Referer' => '/admin/places',
        'X-Inertia' => 'true',
        'X-Inertia-Version' => hash_file('xxh128', public_path('build/manifest.json')),
        'X-Requested-With' => 'XMLHttpRequest',
    ])->{$method}($url, $data);
}

beforeEach(function (): void {
    $this->storage = new FakePlacePhotoStorage;
    app()->instance(PlacePhotoStorage::class, $this->storage);
});

it('lets only the admin update place information', function (): void {
    $place = Place::factory()->create();

    $this->patchJson("/api/v1/places/$place->id", ['phone' => '0340000000'])->assertUnauthorized();
    photoCsrfRequest($this->actingAs(photoAdminSession(), 'web'), 'patch', "/admin/places/$place->id", [
        'phone' => '0340000000', 'openingHours' => '08:00-18:00', 'isClosed' => '1',
        'latitude' => $place->latitude, 'longitude' => $place->longitude,
    ])->assertRedirect();

    expect($place->fresh())->toMatchArray([
        'phone' => '0340000000', 'opening_hours' => '08:00-18:00', 'is_closed' => true,
    ]);
});

it('accepts a real jpeg, rejects svg and oversized files', function (): void {
    $place = Place::factory()->create();
    $admin = $this->actingAs(photoAdminSession(), 'web');

    photoCsrfRequest($admin, 'patch', "/admin/places/$place->id", [
        'photo' => placePhoto(),
    ])->assertRedirect();
    expect($place->fresh()->photo_public_id)->not->toBeNull();

    photoCsrfRequest($admin, 'patch', "/admin/places/$place->id", [
        'photo' => UploadedFile::fake()->createWithContent('place.svg', '<svg></svg>'),
    ])->assertSessionHasErrors('photo');
    photoCsrfRequest($admin, 'patch', "/admin/places/$place->id", [
        'photo' => UploadedFile::fake()->createWithContent('place.jpg', str_repeat(placeJpeg(), 100000)),
    ])->assertSessionHasErrors('photo');
});

it('replaces a place photo and removes the old cloud object', function (): void {
    $place = Place::factory()->create([
        'photo_public_id' => 'beef/places/old', 'photo_version' => 3, 'photo_format' => 'jpg',
    ]);

    photoCsrfRequest($this->actingAs(photoAdminSession(), 'web'), 'patch', "/admin/places/$place->id", [
        'photo' => placePhoto(), 'photoCredit' => 'A. Photo',
    ])->assertRedirect();

    expect($this->storage->deleted)->toBe(['beef/places/old'])
        ->and($place->fresh()->photo_public_id)->not->toBe('beef/places/old')
        ->and($place->fresh()->photo_credit)->toBe('A. Photo');
});

it('keeps the old photo when cloud storage fails', function (): void {
    $storage = new FakePlacePhotoStorage(true);
    app()->instance(PlacePhotoStorage::class, $storage);
    $place = Place::factory()->create([
        'photo_public_id' => 'beef/places/old', 'photo_version' => 3, 'photo_format' => 'jpg',
    ]);

    photoCsrfRequest($this->actingAs(photoAdminSession(), 'web'), 'patch', "/admin/places/$place->id", [
        'photo' => placePhoto(),
    ])->assertRedirect();

    expect($place->fresh()->photo_public_id)->toBe('beef/places/old')
        ->and($storage->deleted)->toBeEmpty();
});

it('removes a place photo without removing its menu', function (): void {
    $place = Place::factory()->create([
        'photo_public_id' => 'beef/places/old', 'photo_version' => 3, 'photo_format' => 'webp',
    ]);
    $item = MenuItem::factory()->create(['place_id' => $place->id]);

    photoCsrfRequest($this->actingAs(photoAdminSession(), 'web'), 'patch', "/admin/places/$place->id", [
        'removePhoto' => '1', 'isClosed' => '1',
    ])->assertRedirect();

    expect($place->fresh()->photo_public_id)->toBeNull()
        ->and($place->fresh()->is_closed)->toBeTrue()
        ->and(MenuItem::find($item->id))->not->toBeNull()
        ->and($this->storage->deleted)->toBe(['beef/places/old']);
});

it('saves the place information and keeps the form data when the photo fails', function (): void {
    app()->instance(PlacePhotoStorage::class, new FakePlacePhotoStorage(true));
    $place = Place::factory()->create();

    photoCsrfRequest($this->actingAs(photoAdminSession(), 'web'), 'patch', "/admin/places/$place->id", [
        'phone' => '0340000000', 'photo' => placePhoto(),
    ])->assertSessionHasErrors(['photo' => __('errors.place_photo_not_saved')]);

    expect($place->fresh()->phone)->toBe('0340000000');
});

it('keeps the new photo when removing the old cloud object fails', function (): void {
    app()->instance(PlacePhotoStorage::class, new FakePlacePhotoStorage(false, true));
    $place = Place::factory()->create([
        'photo_public_id' => 'beef/places/old', 'photo_version' => 3, 'photo_format' => 'jpg',
    ]);

    photoCsrfRequest($this->actingAs(photoAdminSession(), 'web'), 'patch', "/admin/places/$place->id", [
        'photo' => placePhoto(),
    ])->assertRedirect();

    expect($place->fresh()->photo_public_id)->not->toBe('beef/places/old');
});

it('refuses an image whose dimensions exceed 4000 pixels', function (): void {
    $place = Place::factory()->create();
    $large = placeJpeg();
    $offset = strpos($large, "\xFF\xC0");
    $large[$offset + 5] = "\x0F";
    $large[$offset + 6] = "\xA1";

    photoCsrfRequest($this->actingAs(photoAdminSession(), 'web'), 'patch', "/admin/places/$place->id", [
        'photo' => UploadedFile::fake()->createWithContent('place.jpg', $large),
    ])->assertSessionHasErrors('photo');
});
