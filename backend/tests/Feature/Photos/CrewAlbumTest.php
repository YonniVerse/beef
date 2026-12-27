<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Meals\Models\Meal;
use App\Domain\Photos\Models\Photo;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Http;
use Illuminate\Testing\TestResponse;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    config(['services.cloudinary' => ['cloud_name' => 'demo', 'api_key' => 'key', 'api_secret' => 'secret']]);
    Http::preventStrayRequests();
    [$this->user, $this->mate, $this->stranger] = User::factory()->count(3)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    $this->meal = mealOf($this->crew, [$this->user, $this->mate]);
    Sanctum::actingAs($this->user);
});

function album(?string $cursor = null): TestResponse
{
    return test()->getJson('/api/v1/crews/current/photos'.($cursor === null ? '' : '?cursor='.urlencode($cursor)));
}

/** @param array<string, mixed> $parameters */
function forgedCursor(array $parameters): string
{
    return base64_encode((string) json_encode($parameters));
}

function photoOf(Meal $meal, User $author): Photo
{
    return Photo::factory()->create(['meal_id' => $meal->id, 'author_id' => $author->id]);
}

it('describes each photo with its meal, its place and two addresses', function (): void {
    $this->freezeSecond();
    $photo = photoOf($this->meal, $this->mate);

    $response = album()->assertOk()->assertJsonCount(1, 'data')->assertJsonPath('nextCursor', null);

    assertMatchesContract($response, 'get', '/crews/current/photos');
    expect($response->json('data.0'))->toMatchArray([
        'id' => $photo->id,
        'mealId' => $this->meal->id,
        'placeId' => $this->meal->place_id,
        'authorId' => $this->mate->id,
        'eatenAt' => $this->meal->eaten_at->toIso8601String(),
        'expiresAt' => now()->addHour()->toIso8601String(),
    ]);
    parse_str((string) parse_url($response->json('data.0.url'), PHP_URL_QUERY), $query);
    expect((int) $query['expires_at'])->toBe(now()->addHour()->timestamp)
        ->and($response->json('data.0.thumbnailUrl'))->toContain('/image/authenticated/s--');
});

it('puts the latest meal first, then the latest photo', function (): void {
    $older = mealOf($this->crew, [$this->user, $this->mate], ['eaten_at' => now()->subDays(3)]);
    $first = photoOf($this->meal, $this->user);
    $second = photoOf($this->meal, $this->user);
    $addedLate = photoOf($older, $this->user);
    $recent = collect([$first->id, $second->id])->sortDesc()->values()->all();

    expect(album()->json('data.*.id'))->toBe([...$recent, $addedLate->id]);
});

it('gives 60 photos at most, then the rest once each', function (): void {
    $meals = collect(range(1, 4))->map(fn (int $day): Meal => mealOf(
        $this->crew, [$this->user, $this->mate], ['eaten_at' => now()->subDays($day)],
    ));
    $meals->each(fn (Meal $meal) => Photo::factory()->count(16)->create(['meal_id' => $meal->id, 'author_id' => $this->user->id]));

    $first = album()->assertOk()->assertJsonCount(60, 'data');
    $last = album($first->json('nextCursor'))->assertOk()->assertJsonCount(4, 'data')->assertJsonPath('nextCursor', null);

    expect([...$first->json('data.*.id'), ...$last->json('data.*.id')])->toHaveCount(64)
        ->and(array_unique([...$first->json('data.*.id'), ...$last->json('data.*.id')]))->toHaveCount(64);
});

it('announces no other page when the last one is full', function (): void {
    Photo::factory()->count(60)->create(['meal_id' => $this->meal->id, 'author_id' => $this->user->id]);

    album()->assertJsonCount(60, 'data')->assertJsonPath('nextCursor', null);
});

it('refuses an invalid cursor', function (string $query): void {
    photoOf($this->meal, $this->user);

    $response = $this->getJson("/api/v1/crews/current/photos?$query")
        ->assertUnprocessable()->assertJsonPath('code', 'invalid_cursor');

    assertMatchesContract($response, 'get', '/crews/current/photos');
})->with([
    'unreadable' => ['cursor=nonsense'],
    'list' => ['cursor[]=a'],
    'other list' => [fn (): string => 'cursor='.forgedCursor(['id' => 'a', '_pointsToNextItems' => true])],
    'bad date' => [fn (): string => 'cursor='.forgedCursor([
        'meals.eaten_at' => 'yesterday-ish', 'photos.id' => fake()->uuid(), '_pointsToNextItems' => true,
    ])],
    'impossible year' => [fn (): string => 'cursor='.forgedCursor([
        'meals.eaten_at' => '0000-12-01 12:00:00', 'photos.id' => fake()->uuid(), '_pointsToNextItems' => true,
    ])],
    'bad identifier' => [fn (): string => 'cursor='.forgedCursor([
        'meals.eaten_at' => '2026-12-01 12:00:00', 'photos.id' => ['a'], '_pointsToNextItems' => true,
    ])],
]);

it('never shows the photos of another crew, even with its cursor', function (): void {
    $theirs = mealOf(crewOf($this->stranger), [$this->stranger]);
    Photo::factory()->count(61)->create(['meal_id' => $theirs->id, 'author_id' => $this->stranger->id]);
    album()->assertOk()->assertJsonCount(0, 'data');

    Sanctum::actingAs($this->stranger);
    $cursor = album()->json('nextCursor');
    Sanctum::actingAs($this->user);

    album($cursor)->assertOk()->assertJsonCount(0, 'data');
});

it('refuses someone without a crew', function (): void {
    Sanctum::actingAs(User::factory()->create());

    $response = album()->assertNotFound()->assertJsonPath('code', 'no_crew');

    assertMatchesContract($response, 'get', '/crews/current/photos');
});

it('closes the album to a member who left, but keeps their photos in it', function (): void {
    $photo = photoOf($this->meal, $this->mate);
    CrewMember::where('user_id', $this->mate->id)->delete();

    album()->assertOk()->assertJsonPath('data.0.id', $photo->id);
    Sanctum::actingAs($this->mate);
    album()->assertNotFound();
});

it('forgets a deleted photo', function (): void {
    Http::fake(['api.cloudinary.com/*' => Http::response(['result' => 'ok'])]);
    $photo = photoOf($this->meal, $this->user);

    $this->deleteJson("/api/v1/photos/{$photo->id}")->assertNoContent();

    album()->assertOk()->assertJsonCount(0, 'data');
});

it('reads one photo or many with the same number of queries', function (): void {
    $countQueries = function (): int {
        DB::flushQueryLog();
        DB::enableQueryLog();
        album()->assertOk();

        return count(DB::getQueryLog());
    };
    photoOf($this->meal, $this->user);
    $forOne = $countQueries();
    foreach (range(1, 5) as $day) {
        photoOf(mealOf($this->crew, [$this->user, $this->mate], ['eaten_at' => now()->subDays($day)]), $this->mate);
    }

    expect($countQueries())->toBe($forOne)->toBeLessThanOrEqual(2);
});
