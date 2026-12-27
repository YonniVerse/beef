<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    $this->user = User::factory()->create();
    $this->mate = User::factory()->create();
    $this->stranger = User::factory()->create();
    $this->crew = crewOf($this->user, $this->mate);
    $this->otherCrew = crewOf($this->stranger);
    Sanctum::actingAs($this->user);
});

it('shows only my crew, without any email address', function (): void {
    $response = $this->getJson('/api/v1/crews/current')->assertOk()
        ->assertJsonPath('data.id', $this->crew->id)
        ->assertJsonCount(2, 'data.members');

    assertMatchesContract($response, 'get', '/crews/current');
    expect($response->getContent())->not->toContain('@', $this->stranger->id, $this->otherCrew->invite_code);
});

it('renews my invite code and leaves other crews alone', function (): void {
    $old = $this->crew->invite_code;

    $response = $this->postJson('/api/v1/crews/current/invite-code')->assertOk();

    assertMatchesContract($response, 'post', '/crews/current/invite-code');
    expect($response->json('data.inviteCode'))->not->toBe($old)
        ->and($this->otherCrew->fresh()->invite_code)->toBe($this->otherCrew->invite_code);
});

it('leaves my crew, even when replayed, without touching the others', function (): void {
    $this->deleteJson('/api/v1/crews/current/membership')->assertNoContent();
    $response = $this->deleteJson('/api/v1/crews/current/membership')->assertNoContent();

    assertMatchesContract($response, 'delete', '/crews/current/membership');
    expect(CrewMember::pluck('user_id')->all())->toEqualCanonicalizing([$this->mate->id, $this->stranger->id]);
});

it('says when the account has no crew', function (string $method, string $path): void {
    Sanctum::actingAs(User::factory()->create());

    $response = $this->json($method, '/api/v1'.$path)->assertNotFound()->assertJsonPath('code', 'no_crew');

    assertMatchesContract($response, strtolower($method), $path);
})->with([['GET', '/crews/current'], ['POST', '/crews/current/invite-code']]);

it('refuses every crew route without a token', function (string $method, string $path): void {
    app('auth')->forgetGuards();

    $response = $this->json($method, '/api/v1'.$path)->assertUnauthorized()->assertJsonPath('code', 'unauthenticated');

    assertMatchesContract($response, strtolower($method), $path);
})->with([
    ['POST', '/crews'], ['GET', '/crews/current'], ['POST', '/crews/join'],
    ['POST', '/crews/current/invite-code'], ['DELETE', '/crews/current/membership'], ['DELETE', '/auth/session'],
]);

it('refuses without a token even when the client asks for no format', function (): void {
    app('auth')->forgetGuards();

    $this->get('/api/v1/crews/current')->assertUnauthorized()->assertJsonPath('code', 'unauthenticated');
});
