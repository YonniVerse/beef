<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use Laravel\Sanctum\Sanctum;
use Symfony\Component\Yaml\Yaml;

beforeEach(function (): void {
    $this->crew = crewOf(User::factory()->create());
    $this->user = User::factory()->create();
    Sanctum::actingAs($this->user);
});

it('joins by code and makes the crew ready', function (): void {
    $typed = ' '.strtolower($this->crew->invite_code).' ';

    $response = $this->postJson('/api/v1/crews/join', ['code' => $typed])->assertOk()
        ->assertJsonPath('data.id', $this->crew->id)
        ->assertJsonPath('data.isReady', true);

    assertMatchesContract($response, 'post', '/crews/join');
});

it('answers a repeated join without a duplicate', function (): void {
    $this->postJson('/api/v1/crews/join', ['code' => $this->crew->invite_code]);

    $this->postJson('/api/v1/crews/join', ['code' => $this->crew->invite_code])->assertOk();

    expect(CrewMember::where('user_id', $this->user->id)->count())->toBe(1);
});

it('refuses to join a second crew', function (): void {
    crewOf($this->user);

    $response = $this->postJson('/api/v1/crews/join', ['code' => $this->crew->invite_code])
        ->assertConflict()->assertJsonPath('code', 'already_in_crew');

    assertMatchesContract($response, 'post', '/crews/join');
});

it('answers a wrong code and a renewed code alike', function (): void {
    $old = $this->crew->invite_code;
    $this->crew->update(['invite_code' => 'NEWCODE2']);

    $stale = $this->postJson('/api/v1/crews/join', ['code' => $old])->assertNotFound();
    $wrong = $this->postJson('/api/v1/crews/join', ['code' => 'WRONG234'])->assertNotFound();

    assertMatchesContract($stale, 'post', '/crews/join');
    expect($stale->json())->toBe($wrong->json())->and($stale->json('code'))->toBe('invalid_invite_code');
});

it('limits code guessing', function (): void {
    foreach (range(1, 5) as $attempt) {
        $this->postJson('/api/v1/crews/join', ['code' => 'WRONG234']);
    }

    $response = $this->postJson('/api/v1/crews/join', ['code' => $this->crew->invite_code])
        ->assertTooManyRequests()->assertJsonPath('code', 'too_many_attempts');

    assertMatchesContract($response, 'post', '/crews/join');
});

it('promises in the contract the code length it enforces', function (): void {
    $maxLength = Yaml::parseFile(base_path('openapi.yaml'))['paths']['/crews/join']['post']['requestBody']['content']['application/json']['schema']['properties']['code']['maxLength'] ?? null;

    expect($maxLength)->toBe(32);
    $this->postJson('/api/v1/crews/join', ['code' => str_repeat('A', $maxLength)])->assertNotFound();
    $this->postJson('/api/v1/crews/join', ['code' => str_repeat('A', $maxLength + 1)])->assertUnprocessable();
});
