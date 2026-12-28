<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    $this->user = User::factory()->create();
    Sanctum::actingAs($this->user);
    $this->place = ['id' => (string) Str::uuid7(), 'name' => '  Chez   Nirina ', 'type' => 'street_food', 'latitude' => -12.5, 'longitude' => 49.5];
});

it('pages through every place without exposing authors', function (): void {
    $first = $this->getJson('/api/v1/places')->assertOk()->assertJsonCount(50, 'data');
    $second = $this->getJson('/api/v1/places?cursor='.$first->json('nextCursor'))
        ->assertJsonCount(50, 'data');
    $third = $this->getJson('/api/v1/places?cursor='.$second->json('nextCursor'))
        ->assertJsonCount(13, 'data')->assertJsonPath('nextCursor', null);

    assertMatchesContract($first, 'get', '/places');
    expect(array_unique([...$first->json('data.*.id'), ...$second->json('data.*.id'), ...$third->json('data.*.id')]))->toHaveCount(113)
        ->and($first->getContent())->not->toContain('author');
});

it('adds a place and keeps its author', function (): void {
    $response = $this->postJson('/api/v1/places', $this->place)->assertCreated()
        ->assertJsonPath('data.name', 'Chez Nirina')
        ->assertJsonPath('data.address', null);

    assertMatchesContract($response, 'post', '/places');
    expect(Place::findOrFail($this->place['id'])->author_id)->toBe($this->user->id)
        ->and($response->getContent())->not->toContain($this->user->id);
});

it('returns the first version when the creation is replayed', function (): void {
    $this->postJson('/api/v1/places', $this->place);
    Sanctum::actingAs(User::factory()->create());

    $response = $this->postJson('/api/v1/places', [...$this->place, 'name' => 'Autre'])->assertOk()
        ->assertJsonPath('data.name', 'Chez Nirina');

    assertMatchesContract($response, 'post', '/places');
});

it('refuses an invalid place', function (array $change): void {
    $response = $this->postJson('/api/v1/places', [...$this->place, ...$change])->assertUnprocessable();

    assertMatchesContract($response, 'post', '/places');
})->with([[['name' => '  ']], [['type' => 'casino']], [['latitude' => 91]], [['longitude' => 181]], [['id' => 'abc']]]);

it('refuses a place more than 40 km from the city centre', function (float $latitude, int $status): void {
    $response = $this->postJson('/api/v1/places', [...$this->place, 'latitude' => $latitude, 'longitude' => 49.2917])
        ->assertStatus($status);

    assertMatchesContract($response, 'post', '/places');
})->with([[-12.2787 - 0.35, 201], [-12.2787 - 0.37, 422]]);

it('counts requests separately for each account', function (): void {
    $this->getJson('/api/v1/places')->assertHeader('X-RateLimit-Limit', 120)->assertHeader('X-RateLimit-Remaining', 119);
    Sanctum::actingAs(User::factory()->create());

    $this->getJson('/api/v1/places')->assertHeader('X-RateLimit-Remaining', 119);
});

it('reports a place of the same name nearby', function (string $name, float $offset, int $status): void {
    $this->postJson('/api/v1/places', [...$this->place, 'name' => 'Chez Zoé']);
    $next = [...$this->place, 'id' => (string) Str::uuid7(), 'name' => $name, 'latitude' => -12.5 + $offset];

    $response = $this->postJson('/api/v1/places', $next)->assertStatus($status);

    assertMatchesContract($response, 'post', '/places');
    if ($status === 409) {
        $response->assertJsonPath('code', 'place_already_exists')->assertJsonPath('placeId', $this->place['id']);
    }
})->with([
    'same, 40 m away' => ['CHEZ  ZOE', 0.00036, 409],
    'same, 60 m away' => ['Chez Zoé', 0.00054, 201],
    'other name' => ['Chez Zo', 0.0, 201],
]);

it('corrects a place', function (): void {
    $this->postJson('/api/v1/places', $this->place);
    Sanctum::actingAs(User::factory()->create());
    $change = ['name' => ' Chez  Nirina Be ', 'address' => '85 rue Colbert', 'type' => 'cafe', 'latitude' => -12.28, 'longitude' => 49.29];

    $response = $this->patchJson("/api/v1/places/{$this->place['id']}", $change)->assertOk()
        ->assertJsonPath('data.name', 'Chez Nirina Be')->assertJsonPath('data.address', '85 rue Colbert');

    assertMatchesContract($response, 'patch', '/places/{place}');
});

it('refuses a bad correction', function (array $change, int $status): void {
    $this->postJson('/api/v1/places', $this->place);

    $response = $this->patchJson("/api/v1/places/{$this->place['id']}", $change)->assertStatus($status);

    assertMatchesContract($response, 'patch', '/places/{place}');
})->with([
    'too far' => [['latitude' => -13.0, 'longitude' => 49.29], 422],
    'half a position' => [['latitude' => -12.28], 422],
    'empty name' => [['name' => ' '], 422],
]);

it('refuses admin-only place information in the app API', function (string $field, mixed $value): void {
    $this->postJson('/api/v1/places', $this->place);

    $response = $this->patchJson("/api/v1/places/{$this->place['id']}", [$field => $value])->assertUnprocessable();

    expect($response->json("errors.$field"))->not->toBeEmpty();
    assertMatchesContract($response, 'patch', '/places/{place}');
})->with([
    ['phone', '+261 34 00 000 00'],
    ['openingHours', '08:00-18:00'],
    ['isClosed', true],
    ['photoCredit', 'Photographe'],
    ['removePhoto', true],
]);

it('does not find an unknown place', function (string $id): void {
    $response = $this->patchJson("/api/v1/places/$id", ['name' => 'x'])->assertNotFound()->assertJsonPath('code', 'place_not_found');

    assertMatchesContract($response, 'patch', '/places/{place}');
})->with(['abc', '01940000-0000-7000-8000-00000000ffff']);
