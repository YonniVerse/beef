<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Photos\Models\Photo;
use Illuminate\Support\Facades\Http;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    config(['services.cloudinary' => ['cloud_name' => 'demo', 'api_key' => 'key', 'api_secret' => 'secret']]);
    Http::preventStrayRequests();
    [$this->user, $this->mate, $this->watcher, $this->stranger] = User::factory()->count(4)->create()->all();
    $this->crew = crewOf($this->user, $this->mate, $this->watcher);
    crewOf($this->stranger);
    $this->meal = mealOf($this->crew, [$this->user, $this->mate]);
    $this->url = "/api/v1/meals/{$this->meal->id}/photos";
    Sanctum::actingAs($this->user);
});

/** @return array<string, int|string> ce que Cloudinary renvoie au téléphone après un envoi */
function uploaded(string $publicId): array
{
    return ['publicId' => $publicId, 'version' => 17, 'format' => 'jpg', 'signature' => sha1("public_id=$publicId&version=17secret")];
}

function signedPublicId(string $url): string
{
    return test()->postJson("$url/signature")->json('data.fields.public_id');
}

it('signs a private upload of an image chosen by the server', function (): void {
    $this->freezeSecond();

    $response = $this->postJson("{$this->url}/signature")->assertOk()
        ->assertJsonPath('data.uploadUrl', 'https://api.cloudinary.com/v1_1/demo/image/upload');

    assertMatchesContract($response, 'post', '/meals/{meal}/photos/signature');
    $fields = $response->json('data.fields');
    $toSign = "allowed_formats=jpg,webp&overwrite=false&public_id={$fields['public_id']}&timestamp=".now()->timestamp
        .'&transformation=c_limit,h_2048,q_95,w_2048&type=authenticated';
    expect($fields['signature'])->toBe(sha1($toSign.'secret'))
        ->and($fields['public_id'])->toStartWith("beef/meals/{$this->meal->id}/{$this->user->id}/")
        ->and($response->getContent())->not->toContain('secret');
});

it('records a proven upload once and gives an expiring address', function (): void {
    $this->freezeSecond();
    $body = uploaded(signedPublicId($this->url));

    $first = $this->postJson($this->url, $body)->assertCreated();
    $this->postJson($this->url, $body)->assertOk()->assertJsonPath('data.id', $first->json('data.id'));

    assertMatchesContract($first, 'post', '/meals/{meal}/photos');
    parse_str((string) parse_url($first->json('data.url'), PHP_URL_QUERY), $query);
    $toSign = "expires_at={$query['expires_at']}&format=jpg&public_id={$body['publicId']}&timestamp={$query['timestamp']}&type=authenticated";
    expect($query['signature'])->toBe(sha1($toSign.'secret'))
        ->and((int) $query['expires_at'])->toBe(now()->addHour()->timestamp)
        ->and(Photo::count())->toBe(1);
    $this->getJson("/api/v1/meals/{$this->meal->id}")->assertJsonCount(1, 'data.photos');
});

it('gives a light thumbnail whose signature locks the size', function (): void {
    $photo = Photo::factory()->create([
        'meal_id' => $this->meal->id, 'author_id' => $this->user->id, 'public_id' => 'beef/meals/test/photo',
    ]);

    $response = $this->getJson("/api/v1/meals/{$this->meal->id}")->assertJsonPath('data.photos.0.id', $photo->id);

    assertMatchesContract($response, 'get', '/meals/{meal}');
    $digest = base64_encode(sha1('c_limit,q_auto,w_960/beef/meals/test/photo.webpsecret', true));
    $signature = substr(strtr($digest, '+/', '-_'), 0, 8);
    expect($response->json('data.photos.0.thumbnailUrl'))
        ->toBe("https://res.cloudinary.com/demo/image/authenticated/s--$signature--/c_limit,q_auto,w_960/v1/beef/meals/test/photo.webp");
});

it('does not believe the phone', function (Closure $change): void {
    $body = uploaded(signedPublicId($this->url));

    $response = $this->postJson($this->url, $change($body))->assertUnprocessable()->assertJsonPath('code', 'invalid_photo_proof');

    assertMatchesContract($response, 'post', '/meals/{meal}/photos');
    expect(Photo::count())->toBe(0);
})->with([
    'forged signature' => [fn (array $body): array => [...$body, 'signature' => str_repeat('a', 40)]],
    'other version' => [fn (array $body): array => [...$body, 'version' => 18]],
    'proof of an upload made for another meal' => [fn (array $body): array => uploaded('beef/meals/other/photo')],
]);

it('stops at 20 photos', function (): void {
    Photo::factory()->count(20)->create(['meal_id' => $this->meal->id, 'author_id' => $this->mate->id]);
    $publicId = "beef/meals/{$this->meal->id}/{$this->user->id}/extra";

    $this->postJson("{$this->url}/signature")->assertConflict()->assertJsonPath('code', 'photo_limit_reached');
    $response = $this->postJson($this->url, uploaded($publicId))->assertConflict();

    assertMatchesContract($response, 'post', '/meals/{meal}/photos');
});

it('lets only participants of my crew add photos', function (): void {
    Sanctum::actingAs($this->watcher);
    $this->postJson("{$this->url}/signature")->assertForbidden()->assertJsonPath('code', 'not_a_participant');

    Sanctum::actingAs($this->stranger);
    $response = $this->postJson("{$this->url}/signature")->assertNotFound();
    assertMatchesContract($response, 'post', '/meals/{meal}/photos/signature');
    $this->postJson($this->url, uploaded('x'))->assertNotFound();
});

it('lets only the author delete, then removes the file', function (): void {
    Http::fake(['api.cloudinary.com/*' => Http::response(['result' => 'ok'])]);
    $photo = Photo::factory()->create(['meal_id' => $this->meal->id, 'author_id' => $this->user->id]);
    Sanctum::actingAs($this->mate);
    $this->deleteJson("/api/v1/photos/{$photo->id}")->assertForbidden()->assertJsonPath('code', 'not_photo_author');
    Sanctum::actingAs($this->stranger);
    $this->deleteJson("/api/v1/photos/{$photo->id}")->assertNotFound();
    Http::assertNothingSent();

    Sanctum::actingAs($this->user);
    $response = $this->deleteJson("/api/v1/photos/{$photo->id}")->assertNoContent();
    $this->deleteJson("/api/v1/photos/{$photo->id}")->assertNoContent();

    assertMatchesContract($response, 'delete', '/photos/{photo}');
    Http::assertSentCount(1);
    Http::assertSent(fn ($request): bool => $request['public_id'] === $photo->public_id && $request['type'] === 'authenticated');
    expect(Photo::count())->toBe(0);
});

it('keeps the photo when Cloudinary fails', function (): void {
    Http::fake(['api.cloudinary.com/*' => Http::response(status: 500)]);
    $photo = Photo::factory()->create(['meal_id' => $this->meal->id, 'author_id' => $this->user->id]);

    $response = $this->deleteJson("/api/v1/photos/{$photo->id}")->assertServiceUnavailable();

    assertMatchesContract($response, 'delete', '/photos/{photo}');
    expect(Photo::count())->toBe(1);
});

it('does not bring a deleted photo back when its declaration is replayed', function (): void {
    Http::fake(['api.cloudinary.com/*' => Http::response(['result' => 'ok'])]);
    $body = uploaded(signedPublicId($this->url));
    $id = $this->postJson($this->url, $body)->json('data.id');
    $this->deleteJson("/api/v1/photos/$id")->assertNoContent();

    $response = $this->postJson($this->url, $body)->assertNotFound()->assertJsonPath('code', 'photo_not_found');

    assertMatchesContract($response, 'post', '/meals/{meal}/photos');
    expect(Photo::count())->toBe(0);
});
