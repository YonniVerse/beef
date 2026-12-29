<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

it('returns the creator and creation date', function (): void {
    $user = User::factory()->create();
    Sanctum::actingAs($user);

    $response = $this->postJson('/api/v1/crews', ['id' => (string) Str::uuid7(), 'name' => 'Les Fourchettes'])
        ->assertCreated()->assertJsonPath('data.creatorId', $user->id);

    expect($response->json('data.createdAt'))->toBeString();
    assertMatchesContract($response, 'post', '/crews');
});

it('passes the creator role to the oldest remaining member', function (): void {
    [$owner, $mate, $newest] = User::factory()->count(3)->create()->all();
    $crew = crewOf($owner, $mate, $newest);
    $oldCode = $crew->invite_code;
    Sanctum::actingAs($owner);

    $this->deleteJson('/api/v1/crews/current/membership')->assertNoContent();

    expect($crew->fresh()->creator_id)->toBe($mate->id)
        ->and($crew->fresh()->invite_code)->not->toBe($oldCode);
});

it('makes the first returning member the creator of an empty crew', function (): void {
    $owner = User::factory()->create();
    $crew = crewOf($owner);
    Sanctum::actingAs($owner);
    $this->deleteJson('/api/v1/crews/current/membership')->assertNoContent();

    $newcomer = User::factory()->create();
    Sanctum::actingAs($newcomer);
    $this->postJson('/api/v1/crews/join', ['code' => $crew->fresh()->invite_code])->assertOk();

    expect($crew->fresh()->creator_id)->toBe($newcomer->id);
});

it('lets any member rename the crew without touching an unchanged name', function (): void {
    [$owner, $mate] = User::factory()->count(2)->create()->all();
    $crew = crewOf($owner, $mate);
    Sanctum::actingAs($mate);

    $this->patchJson('/api/v1/crews/current', ['name' => '  Nouvelle bande  '])->assertOk()
        ->assertJsonPath('data.name', 'Nouvelle bande');
    $renamedAt = $crew->fresh()->updated_at;
    $this->travel(1)->second();
    $this->patchJson('/api/v1/crews/current', ['name' => 'Nouvelle bande'])->assertOk();

    expect($crew->fresh()->updated_at->toIso8601String())->toBe($renamedAt->toIso8601String());
});

it('lets only the creator remove another member and reuses departure effects', function (): void {
    [$owner, $mate, $other] = User::factory()->count(3)->create()->all();
    $crew = crewOf($owner, $mate, $other);
    Sanctum::actingAs($owner);

    $this->deleteJson("/api/v1/crews/current/members/$mate->id")->assertNoContent();
    $this->deleteJson("/api/v1/crews/current/members/$mate->id")->assertNoContent();

    expect(CrewMember::where('crew_id', $crew->id)->pluck('user_id')->all())->toEqual([$owner->id, $other->id]);
});

it('does not let a member remove the creator or a member from another crew', function (): void {
    [$owner, $mate, $stranger] = User::factory()->count(3)->create()->all();
    crewOf($owner, $mate);
    $otherCrew = crewOf($stranger);
    Sanctum::actingAs($mate);

    $this->deleteJson("/api/v1/crews/current/members/$owner->id")->assertForbidden();
    Sanctum::actingAs($owner);
    $this->deleteJson("/api/v1/crews/current/members/$stranger->id")->assertNotFound();
    $this->deleteJson('/api/v1/crews/current/members/not-an-id')->assertNotFound();
    expect($otherCrew->fresh()->creator_id)->toBe($stranger->id);
});
