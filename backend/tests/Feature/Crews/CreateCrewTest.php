<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use Illuminate\Database\QueryException;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    $this->user = User::factory()->create();
    Sanctum::actingAs($this->user);
    $this->id = (string) Str::uuid7();
});

it('creates a crew in Diego, not ready yet', function (): void {
    $response = $this->postJson('/api/v1/crews', ['id' => $this->id, 'name' => 'Les Fourchettes'])->assertCreated()
        ->assertJsonPath('data.id', $this->id)
        ->assertJsonPath('data.name', 'Les Fourchettes')
        ->assertJsonPath('data.city.name', 'Diego Suarez')
        ->assertJsonPath('data.isReady', false)
        ->assertJsonPath('data.members.0.id', $this->user->id);

    assertMatchesContract($response, 'post', '/crews');
});

it('returns the same crew when the creation is replayed', function (): void {
    $code = $this->postJson('/api/v1/crews', ['id' => $this->id, 'name' => 'Les Fourchettes'])->json('data.inviteCode');

    $response = $this->postJson('/api/v1/crews', ['id' => $this->id, 'name' => 'Autre nom'])->assertOk()
        ->assertJsonPath('data.name', 'Les Fourchettes')
        ->assertJsonPath('data.inviteCode', $code);

    assertMatchesContract($response, 'post', '/crews');
    expect(Crew::count())->toBe(1);
});

it('refuses a second crew for the same account', function (): void {
    crewOf($this->user);

    $response = $this->postJson('/api/v1/crews', ['id' => $this->id, 'name' => 'Les Fourchettes'])
        ->assertConflict()->assertJsonPath('code', 'already_in_crew');

    assertMatchesContract($response, 'post', '/crews');
    expect(Crew::count())->toBe(1);
});

it('reveals nothing about another crew whose id is reused', function (): void {
    $other = crewOf(User::factory()->create());

    $response = $this->postJson('/api/v1/crews', ['id' => $other->id, 'name' => 'Les Fourchettes'])
        ->assertConflict()->assertJsonPath('code', 'crew_id_taken')->assertJsonMissingPath('data');

    assertMatchesContract($response, 'post', '/crews');
});

it('requires a UUIDv7', function (): void {
    $this->postJson('/api/v1/crews', ['id' => (string) Str::uuid(), 'name' => 'Les Fourchettes'])->assertUnprocessable();
});

it('removes superfluous spaces from the name', function (): void {
    $this->postJson('/api/v1/crews', ['id' => $this->id, 'name' => "  Les   Fourchettes \t"])->assertCreated()
        ->assertJsonPath('data.name', 'Les Fourchettes');
});

it('accepts a name of 1 to 40 characters', function (string $name): void {
    $this->postJson('/api/v1/crews', ['id' => $this->id, 'name' => $name])->assertCreated();
})->with(['a', str_repeat('é', 40)]);

it('refuses a missing, blank or too long name', function (?string $name): void {
    $response = $this->postJson('/api/v1/crews', ['id' => $this->id, 'name' => $name])
        ->assertUnprocessable()->assertJsonValidationErrors('name');

    assertMatchesContract($response, 'post', '/crews');
    expect(Crew::count())->toBe(0);
})->with([null, '   ', str_repeat('a', 41)]);

it('keeps the database from storing a blank or padded name', function (string $name): void {
    Crew::factory()->create(['name' => $name]);
})->throws(QueryException::class)->with(['', ' padded ', str_repeat('a', 41)]);
