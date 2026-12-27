<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Places\Models\District;
use App\Domain\Places\Models\Place;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate, $this->stranger] = User::factory()->count(3)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    $this->otherCrew = crewOf($this->stranger);
    Sanctum::actingAs($this->user);

    $this->districts = collect(['A', 'B', 'C'])->mapWithKeys(fn (string $name, int $i): array => [
        $name => District::factory()->square(-20, 10 * $i, 1)->create(['name' => $name]),
    ]);
    $this->places = $this->districts->map(fn (District $district): Place => Place::factory()->create(['district_id' => $district->id]));
});

it('computes district states and one stamp per member and place', function (): void {
    $everyone = [$this->user, $this->mate];
    mealOf($this->crew, $everyone, ['place_id' => $this->places['A']->id, 'mode' => 'delivery', 'proof_type' => 'photo']);
    mealOf($this->crew, $everyone, ['place_id' => $this->places['A']->id, 'eaten_at' => '2026-01-02T10:00:00Z']);
    mealOf($this->crew, [$this->user], ['place_id' => $this->places['A']->id, 'eaten_at' => '2026-01-01T10:00:00Z']);
    mealOf($this->crew, $everyone, ['place_id' => $this->places['B']->id, 'mode' => 'delivery', 'proof_type' => 'photo']);
    mealOf($this->otherCrew, [$this->stranger], ['place_id' => $this->places['C']->id]);

    $response = $this->getJson('/api/v1/crews/current/map')->assertOk();

    assertMatchesContract($response, 'get', '/crews/current/map');
    $districts = collect($response->json('data.districts'))->whereIn('id', $this->districts->pluck('id'));
    expect($districts->pluck('state')->all())->toBe(['on_site', 'delivered', 'empty'])
        ->and($districts->pluck('osmId')->all())->toBe($this->districts->pluck('osm_id')->values()->all())
        ->and($response->json('data.passports'))->toBe([
            ['userId' => $this->user->id, 'stamps' => [['placeId' => $this->places['A']->id, 'stampedAt' => '2026-01-01T10:00:00+00:00']]],
            ['userId' => $this->mate->id, 'stamps' => [['placeId' => $this->places['A']->id, 'stampedAt' => '2026-01-02T10:00:00+00:00']]],
        ]);
});

it('has no map without a crew', function (): void {
    Sanctum::actingAs(User::factory()->create());

    $response = $this->getJson('/api/v1/crews/current/map')->assertNotFound();

    assertMatchesContract($response, 'get', '/crews/current/map');
});
