<?php

declare(strict_types=1);

use App\Domain\Accounts\Contracts\GoogleTokenVerifier;
use App\Domain\Accounts\Data\GoogleIdentity;
use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use Illuminate\Database\QueryException;
use Illuminate\Http\Client\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Http;
use Laravel\Sanctum\Sanctum;

const PROFILE_PHOTO = '/api/v1/profile/photo';

beforeEach(function (): void {
    config(['services.cloudinary' => ['cloud_name' => 'demo', 'api_key' => 'key', 'api_secret' => 'secret']]);
    Http::preventStrayRequests();
    [$this->user, $this->mate, $this->stranger] = User::factory()->count(3)
        ->create(['avatar_url' => 'https://example.com/google.png'])->all();
    $this->crew = crewOf($this->user, $this->mate);
    $this->meal = mealOf($this->crew, [$this->user, $this->mate]);
    Sanctum::actingAs($this->user);
});

/** @return array<string, int|string> la preuve d'un envoi autorisé pour la personne connectée */
function portraitProof(): array
{
    return portraitProofOf(test()->postJson(PROFILE_PHOTO.'/signature')->assertOk()->json('data.fields.public_id'));
}

/** @return array<string, int|string> */
function portraitProofOf(string $publicId): array
{
    return ['publicId' => $publicId, 'version' => 17, 'format' => 'jpg', 'signature' => sha1("public_id=$publicId&version=17secret")];
}

function answerCloudinary(string $result = 'ok', int $status = 200): void
{
    Http::fake(['api.cloudinary.com/*' => Http::response(['result' => $result], $status)]);
}

/** @return list<string|null> la photo de cette personne dans la bande, puis dans le repas */
function photosSeenOf(User $user): array
{
    $members = collect(test()->getJson('/api/v1/crews/current')->assertOk()->json('data.members'));
    $meal = test()->getJson('/api/v1/meals/'.test()->meal->id)->assertOk();

    return [$members->firstWhere('id', $user->id)['avatarUrl'] ?? null, shareIn($meal, $user)['avatarUrl']];
}

it('signs a private square upload bound to the person', function (): void {
    $this->freezeSecond();

    $response = $this->postJson(PROFILE_PHOTO.'/signature')->assertOk();

    assertMatchesContract($response, 'post', '/profile/photo/signature');
    $fields = $response->json('data.fields');
    $toSign = "allowed_formats=jpg,webp&overwrite=false&public_id={$fields['public_id']}&timestamp=".now()->timestamp
        .'&transformation=c_fill,g_center,h_512,q_95,w_512&type=authenticated';
    expect($fields['public_id'])->toStartWith("beef/profiles/{$this->user->id}/")
        ->and($fields['signature'])->toBe(sha1($toSign.'secret'))
        ->and($fields['type'])->toBe('authenticated');
});

it('keeps the Google photo to itself until a photo is chosen', function (): void {
    expect(photosSeenOf($this->user))->toBe([null, null]);
    $this->getJson('/api/v1/profile')->assertJsonPath('data.avatarUrl', null);
});

it('shows the chosen photo to me and my crew, replayable', function (): void {
    $proof = portraitProof();

    $response = $this->putJson(PROFILE_PHOTO, $proof)->assertOk();
    $this->putJson(PROFILE_PHOTO, $proof)->assertOk()->assertJsonPath('data.avatarUrl', $response->json('data.avatarUrl'));

    assertMatchesContract($response, 'put', '/profile/photo');
    $url = $response->json('data.avatarUrl');
    expect($url)->toContain('/image/authenticated/s--')->toContain($proof['publicId']);
    Sanctum::actingAs($this->mate);
    expect(photosSeenOf($this->user))->toBe([$url, $url]);
});

it('erases the previous file and changes the address', function (): void {
    answerCloudinary();
    $first = portraitProof();
    $firstUrl = $this->putJson(PROFILE_PHOTO, $first)->json('data.avatarUrl');

    $secondUrl = $this->putJson(PROFILE_PHOTO, portraitProof())->assertOk()->json('data.avatarUrl');

    expect($secondUrl)->not->toBe($firstUrl);
    Http::assertSentCount(1);
    Http::assertSent(fn (Request $request): bool => $request['public_id'] === $first['publicId'] && $request['type'] === 'authenticated');
});

it('removes the photo, replayable, and never brings it back', function (): void {
    answerCloudinary();
    $proof = portraitProof();
    $this->putJson(PROFILE_PHOTO, $proof)->assertOk();

    $response = $this->deleteJson(PROFILE_PHOTO)->assertOk()->assertJsonPath('data.avatarUrl', null);
    $this->deleteJson(PROFILE_PHOTO)->assertOk();

    assertMatchesContract($response, 'delete', '/profile/photo');
    Http::assertSentCount(1);
    $replayed = $this->putJson(PROFILE_PHOTO, $proof)->assertNotFound()->assertJsonPath('code', 'photo_not_found');
    assertMatchesContract($replayed, 'put', '/profile/photo');
    expect($this->user->fresh()->photo_public_id)->toBeNull();
});

it('keeps the current photo when the storage fails, then finishes', function (string $method): void {
    Http::fake(['api.cloudinary.com/*' => Http::sequence()->push(status: 500)->push(['result' => 'ok'])]);
    $current = portraitProof();
    $this->putJson(PROFILE_PHOTO, $current)->assertOk();
    $body = $method === 'put' ? portraitProof() : [];

    $response = $this->json($method, PROFILE_PHOTO, $body)->assertServiceUnavailable()->assertJsonPath('code', 'photos_unavailable');

    assertMatchesContract($response, $method, '/profile/photo');
    expect($this->user->fresh()->photo_public_id)->toBe($current['publicId']);
    $this->json($method, PROFILE_PHOTO, $body)->assertOk();
    expect($this->user->fresh()->photo_public_id)->toBe($body['publicId'] ?? null);
})->with(['put', 'delete']);

it('does not believe the phone', function (Closure $change): void {
    $response = $this->putJson(PROFILE_PHOTO, $change(portraitProof(), $this->mate))
        ->assertUnprocessable()->assertJsonPath('code', 'invalid_photo_proof');

    assertMatchesContract($response, 'put', '/profile/photo');
    expect($this->user->fresh()->photo_public_id)->toBeNull();
})->with([
    'forged signature' => [fn (array $proof): array => [...$proof, 'signature' => str_repeat('a', 40)]],
    'photo of somebody else' => [fn (array $proof, User $mate): array => portraitProofOf("beef/profiles/{$mate->id}/photo")],
    'photo of a meal' => [fn (): array => portraitProofOf('beef/meals/meal/photo')],
]);

it('refuses an incomplete declaration', function (): void {
    assertMatchesContract($this->putJson(PROFILE_PHOTO, ['format' => 'gif'])->assertUnprocessable(), 'put', '/profile/photo');
});

it('only ever changes my own photo', function (): void {
    answerCloudinary();
    $this->putJson(PROFILE_PHOTO, portraitProof())->assertOk();
    Sanctum::actingAs($this->mate);

    $this->deleteJson(PROFILE_PHOTO)->assertOk();

    Http::assertNothingSent();
    expect($this->user->fresh()->photo_public_id)->not->toBeNull();
});

it('survives a new Google sign in', function (): void {
    $url = $this->putJson(PROFILE_PHOTO, portraitProof())->json('data.avatarUrl');
    $this->mock(GoogleTokenVerifier::class)->shouldReceive('verify')
        ->andReturn(new GoogleIdentity($this->user->google_id, $this->user->email, 'Soa', 'https://example.com/new.png'));

    $this->postJson('/api/v1/auth/google', ['idToken' => 'x'])->assertOk()->assertJsonPath('user.avatarUrl', $url);
});

it('hides the photo from the crew once the person has left', function (): void {
    $this->putJson(PROFILE_PHOTO, portraitProof())->assertOk();
    $this->deleteJson('/api/v1/crews/current/membership')->assertNoContent();
    $this->getJson('/api/v1/profile')->assertJsonPath('data.avatarUrl', fn (?string $url): bool => $url !== null);

    Sanctum::actingAs($this->mate);
    expect(photosSeenOf($this->user))->toBe([null, null]);

    // Dans une autre bande, l'ancienne ne la revoit pas non plus.
    CrewMember::factory()->for(crewOf($this->stranger))->for($this->user)->create();
    expect(photosSeenOf($this->user))->toBe([null, null]);
});

it('erases the file with the account', function (): void {
    answerCloudinary();
    $proof = portraitProof();
    $this->putJson(PROFILE_PHOTO, $proof)->assertOk();

    $this->deleteJson('/api/v1/profile')->assertNoContent();

    Http::assertSent(fn (Request $request): bool => $request['public_id'] === $proof['publicId']);
    Sanctum::actingAs($this->mate);
    expect($this->user->fresh()->photo_public_id)->toBeNull()->and(photosSeenOf($this->user))->toBe([null, null]);
});

it('keeps the account when its photo cannot be erased', function (): void {
    answerCloudinary(status: 500);
    $this->putJson(PROFILE_PHOTO, portraitProof())->assertOk();

    $this->deleteJson('/api/v1/profile')->assertServiceUnavailable();

    expect($this->user->fresh())->deleted_at->toBeNull()->photo_public_id->not->toBeNull();
});

it('refuses in the database a photo on a deleted account', function (): void {
    $this->user->update(['deleted_at' => now()]);

    expect(fn () => DB::table('users')->where('id', $this->user->id)->update(['photo_public_id' => 'x']))
        ->toThrow(QueryException::class, 'users_photo_check');
});

it('limits the attempts', function (): void {
    foreach (range(1, 30) as $attempt) {
        $this->postJson(PROFILE_PHOTO.'/signature')->assertOk();
    }

    $this->postJson(PROFILE_PHOTO.'/signature')->assertTooManyRequests();
});
