<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate, $this->stranger] = User::factory()->count(3)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    $this->place = Place::orderBy('id')->firstOrFail();
    $this->url = "/api/v1/places/{$this->place->id}/favorite";
    Sanctum::actingAs($this->user);
});

/** @return array<string, list<string>> favoris reçus par ce lecteur, par personne */
function favoritesSeenBy(User $reader): array
{
    Sanctum::actingAs($reader);
    $response = test()->getJson('/api/v1/sync')->assertOk();
    assertMatchesContract($response, 'get', '/sync');

    return array_column($response->json('favorites'), 'placeIds', 'userId');
}

it('adds and removes a favorite, replays included', function (): void {
    foreach (['putJson', 'putJson'] as $method) {
        assertMatchesContract($this->{$method}($this->url)->assertNoContent(), 'put', '/places/{place}/favorite');
    }
    expect(favoritesSeenBy($this->user))->toBe([$this->user->id => [$this->place->id]]);

    foreach (['deleteJson', 'deleteJson'] as $method) {
        assertMatchesContract($this->{$method}($this->url)->assertNoContent(), 'delete', '/places/{place}/favorite');
    }
    expect(favoritesSeenBy($this->user))->toBe([]);
});

it('shows a favorite to the current crew only', function (): void {
    crewOf($this->stranger);
    $this->putJson($this->url)->assertNoContent();

    expect(favoritesSeenBy($this->mate))->toBe([$this->user->id => [$this->place->id]])
        ->and(favoritesSeenBy($this->stranger))->toBe([]);
});

it('never removes the favorite of someone else', function (): void {
    $this->putJson($this->url)->assertNoContent();
    Sanctum::actingAs($this->mate);
    $this->deleteJson($this->url)->assertNoContent();

    expect(favoritesSeenBy($this->mate))->toBe([$this->user->id => [$this->place->id]]);
});

it('follows the person from one crew to the next', function (): void {
    $this->putJson($this->url)->assertNoContent();
    $this->deleteJson('/api/v1/crews/current/membership')->assertNoContent();

    expect(favoritesSeenBy($this->mate))->toBe([])
        ->and(favoritesSeenBy($this->user))->toBe([$this->user->id => [$this->place->id]]);

    CrewMember::factory()->for(crewOf($this->stranger))->for($this->user)->create();
    expect(favoritesSeenBy($this->stranger))->toBe([$this->user->id => [$this->place->id]]);
});

it('stops at 200 favorites for one person, but accepts a replay', function (): void {
    $places = Place::factory()->count(200)->create();
    DB::table('favorites')->insert($places->map(
        fn (Place $place): array => ['user_id' => $this->user->id, 'place_id' => $place->id],
    )->all());

    $response = $this->putJson($this->url)->assertConflict()->assertJsonPath('code', 'favorite_limit_reached');
    assertMatchesContract($response, 'put', '/places/{place}/favorite');
    $this->putJson("/api/v1/places/{$places[0]->id}/favorite")->assertNoContent();

    Sanctum::actingAs($this->mate);
    $this->putJson($this->url)->assertNoContent();
});

it('does not know this place', function (string $method): void {
    foreach (['abc', (string) Str::uuid7()] as $id) {
        $response = $this->json($method, "/api/v1/places/$id/favorite")->assertNotFound()->assertJsonPath('code', 'place_not_found');
        assertMatchesContract($response, strtolower($method), '/places/{place}/favorite');
    }
})->with(['PUT', 'DELETE']);

it('refuses a favorite sent while the account is being deleted', function (): void {
    // La requête a passé l'authentification juste avant la suppression.
    User::whereKey($this->user->id)->update(['deleted_at' => now()]);

    $this->putJson($this->url)->assertUnauthorized();
    expect(DB::table('favorites')->count())->toBe(0);
});

it('needs a token', function (string $method): void {
    app('auth')->forgetGuards();
    $response = $this->json($method, $this->url)->assertUnauthorized();
    assertMatchesContract($response, strtolower($method), '/places/{place}/favorite');
})->with(['PUT', 'DELETE']);

it('limits both writes', function (string $method): void {
    for ($attempt = 1; $attempt <= 30; $attempt++) {
        $this->json($method, $this->url)->assertNoContent();
    }
    $this->json($method, $this->url)->assertTooManyRequests();
})->with(['PUT', 'DELETE']);
