<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Places\Models\District;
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
        ->assertJsonCount(32, 'data')->assertJsonPath('nextCursor', null);

    assertMatchesContract($first, 'get', '/places');
    expect(array_intersect($first->json('data.*.id'), $second->json('data.*.id')))->toBe([])
        ->and($first->getContent())->not->toContain('author');
});

it('adds a place, keeps its author and finds its district', function (): void {
    $district = District::factory()->square(-13, 49, 1)->create();

    $response = $this->postJson('/api/v1/places', $this->place)->assertCreated()
        ->assertJsonPath('data.name', 'Chez Nirina')
        ->assertJsonPath('data.districtId', $district->id);

    assertMatchesContract($response, 'post', '/places');
    expect(Place::findOrFail($this->place['id'])->author_id)->toBe($this->user->id)
        ->and($response->getContent())->not->toContain($this->user->id);
});

it('returns the first version when the creation is replayed', function (): void {
    $this->postJson('/api/v1/places', $this->place);
    Sanctum::actingAs(User::factory()->create());

    $response = $this->postJson('/api/v1/places', [...$this->place, 'name' => 'Autre'])->assertOk()
        ->assertJsonPath('data.name', 'Chez Nirina')->assertJsonPath('data.districtId', null);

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

it('allows a long catch up but limits each account', function (): void {
    $this->getJson('/api/v1/places')->assertHeader('X-RateLimit-Limit', 600)->assertHeader('X-RateLimit-Remaining', 599);
    Sanctum::actingAs(User::factory()->create());

    $this->getJson('/api/v1/places')->assertHeader('X-RateLimit-Remaining', 599);
});
