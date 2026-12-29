<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Notifications\Models\Device;
use App\Domain\Notifications\Models\Notification;
use App\Domain\Photos\Models\Photo;
use App\Domain\Ratings\Models\Rating;
use Illuminate\Http\Client\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Http;

beforeEach(function (): void {
    config(['services.cloudinary' => ['cloud_name' => 'demo', 'api_key' => 'key', 'api_secret' => 'secret']]);
    Http::preventStrayRequests();
    $this->user = User::factory()->create(['avatar_url' => 'https://example.com/a.png']);
    $this->mate = User::factory()->create();
    $this->crew = crewOf($this->user, $this->mate);
    $this->meal = mealOf($this->crew, [$this->user, $this->mate]);
    $this->photos = Photo::factory()->count(2)->create(['meal_id' => $this->meal->id, 'author_id' => $this->user->id]);
    $this->theirs = Photo::factory()->create(['meal_id' => $this->meal->id, 'author_id' => $this->mate->id]);
    $session = $this->user->createToken('android');
    Device::create(['user_id' => $this->user->id, 'session_id' => $session->accessToken->id, 'installation_id' => 'phone']);
    $this->withToken($session->plainTextToken);
});

it('erases the person but keeps the ratings', function (): void {
    Http::fake(['api.cloudinary.com/*' => Http::response(['result' => 'ok'])]);
    Rating::factory()->create(['meal_id' => $this->meal->id, 'user_id' => $this->user->id]);
    Notification::factory()->create(['user_id' => $this->user->id, 'crew_id' => $this->crew->id]);
    DB::table('favorites')->insert(['user_id' => $this->user->id, 'place_id' => $this->meal->place_id]);
    DB::table('taste_answers')->insert(['user_id' => $this->user->id, 'family' => 'pork', 'answer' => 'never']);
    DB::table('notification_mutes')->insert(['user_id' => $this->user->id, 'topic' => 'photos']);

    assertMatchesContract($this->deleteJson('/api/v1/profile')->assertNoContent(), 'delete', '/profile');

    expect($this->user->fresh()->only('name', 'email', 'google_id', 'avatar_url'))
        ->toBe(['name' => 'Ancien membre', 'email' => null, 'google_id' => null, 'avatar_url' => null])
        ->and(Photo::pluck('id')->all())->toBe([$this->theirs->id])
        ->and(DB::table('photo_deletions')->count())->toBe(2)
        ->and(Rating::where('user_id', $this->user->id)->count())->toBe(1)
        ->and(CrewMember::pluck('user_id')->all())->toBe([$this->mate->id])
        ->and($this->user->tokens()->count() + Device::count() + Notification::count())->toBe(0)
        ->and(DB::table('notification_mutes')->count() + DB::table('favorites')->count() + DB::table('taste_answers')->count())->toBe(0);
    foreach ($this->photos as $photo) {
        Http::assertSent(fn (Request $request): bool => $request['public_id'] === $photo->public_id && $request['invalidate'] === 'true');
    }

    app('auth')->forgetGuards();
    $this->getJson('/api/v1/profile')->assertUnauthorized();
});

it('keeps the account when the photos cannot be erased, then finishes', function (): void {
    Http::fake(['api.cloudinary.com/*' => Http::sequence()->push(['result' => 'ok'])->push(status: 500)
        ->whenEmpty(Http::response(['result' => 'not found']))]);

    $response = $this->deleteJson('/api/v1/profile')->assertServiceUnavailable()->assertJsonPath('code', 'photos_unavailable');
    assertMatchesContract($response, 'delete', '/profile');
    expect($this->user->fresh()->name)->toBe($this->user->name)->and(CrewMember::count())->toBe(2);

    $this->deleteJson('/api/v1/profile')->assertNoContent();
    expect(Photo::pluck('id')->all())->toBe([$this->theirs->id]);
});

it('shows the former member in the meals of the crew', function (): void {
    Http::fake(['api.cloudinary.com/*' => Http::response(['result' => 'ok'])]);
    $this->deleteJson('/api/v1/profile')->assertNoContent();

    app('auth')->forgetGuards();
    $names = $this->withToken($this->mate->createToken('android')->plainTextToken)
        ->getJson("/api/v1/meals/{$this->meal->id}")->json('data.participants.*.name');

    expect($names)->toContain('Ancien membre')->not->toContain($this->user->name);
});

it('deletes an account without crew nor photo, even without photo storage', function (): void {
    config(['services.cloudinary' => []]);
    $loner = User::factory()->create();
    app('auth')->forgetGuards();

    $this->withToken($loner->createToken('android')->plainTextToken)->deleteJson('/api/v1/profile')->assertNoContent();

    expect($loner->fresh()->google_id)->toBeNull();
});

it('keeps the dishes this person chose, for them and for others', function (): void {
    Http::fake(['api.cloudinary.com/*' => Http::response(['result' => 'ok'])]);
    $item = eat($this->meal, [$this->user]);
    $this->putJson("/api/v1/meals/{$this->meal->id}/dishes", ['userId' => $this->mate->id, 'dishes' => dishesSent($item)])->assertOk();
    $this->deleteJson('/api/v1/profile')->assertNoContent();

    app('auth')->forgetGuards();
    $response = $this->withToken($this->mate->createToken('android')->plainTextToken)->getJson("/api/v1/meals/{$this->meal->id}")->assertOk();
    expect(shareIn($response, $this->user)['dishes'])->toHaveCount(1)
        ->and(shareIn($response, $this->mate))->toMatchArray(['filledById' => $this->user->id])
        ->and(shareIn($response, $this->mate)['dishes'])->toHaveCount(1);
});
