<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Goals\Models\Goal;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate, $this->stranger] = User::factory()->count(3)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    $this->goal = Goal::factory()->create(['crew_id' => $this->crew->id]);
    $this->url = "/api/v1/goals/{$this->goal->id}";
    $this->input = ['id' => (string) Str::uuid7(), 'type' => 'outing_count', 'target' => 2, 'period' => 'month'];
    Sanctum::actingAs($this->user);
});

it('creates each type of goal once', function (string $type): void {
    $placeId = Place::firstOrFail()->id;
    $input = $type === 'outing_count' ? [...$this->input, 'isWholeCrewRequired' => true]
        : ['id' => $this->input['id'], 'type' => $type, 'placeId' => $placeId];

    $created = $this->postJson('/api/v1/goals', $input)->assertCreated()->assertJsonPath('data.type', $type)
        ->assertJsonPath('data.count', 0)->assertJsonPath('data.isAchieved', false);
    $replayed = $this->postJson('/api/v1/goals', $input)->assertOk();

    assertMatchesContract($created, 'post', '/goals');
    expect($replayed->json())->toBe($created->json())->and(Goal::count())->toBe(2);
})->with(['outing_count', 'place_card']);

it('refuses fields of the other type', function (array $input): void {
    $response = $this->postJson('/api/v1/goals', ['id' => (string) Str::uuid7(), ...$input])
        ->assertUnprocessable()->assertJsonPath('code', 'invalid_goal');

    assertMatchesContract($response, 'post', '/goals');
})->with([
    'no target' => [['type' => 'outing_count', 'period' => 'month']],
    'no period' => [['type' => 'outing_count', 'target' => 2]],
    'no place' => [['type' => 'place_card']],
    'place with a whole crew' => [fn (): array => [
        'type' => 'place_card', 'placeId' => Place::firstOrFail()->id, 'isWholeCrewRequired' => true,
    ]],
]);

it('refuses invalid input', function (array $input, string $field): void {
    $response = $this->postJson('/api/v1/goals', [...$this->input, ...$input])->assertJsonValidationErrors($field);

    assertMatchesContract($response, 'post', '/goals');
})->with([
    [['id' => 'abc'], 'id'],
    [['type' => 'other'], 'type'],
    [['target' => 0], 'target'],
    [['target' => 367], 'target'],
    [['period' => 'week'], 'period'],
    [['placeId' => '01940000-0000-7000-8000-00000000ffff'], 'placeId'],
]);

it('waits for a second member', function (): void {
    CrewMember::where('user_id', $this->mate->id)->delete();

    $this->postJson('/api/v1/goals', $this->input)->assertConflict()->assertJsonPath('code', 'crew_not_ready');
});

it('stops at 20 active goals', function (): void {
    Goal::factory()->count(18)->create(['crew_id' => $this->crew->id]);
    Goal::factory()->create(['crew_id' => $this->crew->id, 'removed_at' => now()]);
    $this->postJson('/api/v1/goals', $this->input)->assertCreated();

    $extra = [...$this->input, 'id' => (string) Str::uuid7()];
    $response = $this->postJson('/api/v1/goals', $extra)->assertConflict()->assertJsonPath('code', 'goal_limit_reached');
    assertMatchesContract($response, 'post', '/goals');

    $this->deleteJson($this->url)->assertNoContent();
    $this->postJson('/api/v1/goals', $extra)->assertCreated();
});

it('lets any member change and remove a goal', function (): void {
    Sanctum::actingAs($this->mate);

    $response = $this->patchJson($this->url, ['target' => 12, 'period' => 'year', 'isWholeCrewRequired' => true])->assertOk()
        ->assertJsonPath('data.total', 12)->assertJsonPath('data.period', 'year')->assertJsonPath('data.isWholeCrewRequired', true);
    assertMatchesContract($response, 'patch', '/goals/{goal}');
    $refusal = $this->patchJson($this->url, ['placeId' => Place::firstOrFail()->id])->assertUnprocessable()
        ->assertJsonPath('code', 'invalid_goal');
    assertMatchesContract($refusal, 'patch', '/goals/{goal}');

    $this->deleteJson($this->url)->assertNoContent();
    $this->deleteJson($this->url)->assertNoContent();
    $this->patchJson($this->url, ['target' => 1])->assertNotFound()->assertJsonPath('code', 'goal_not_found');
    $this->postJson('/api/v1/goals', [...$this->input, 'id' => $this->goal->id])->assertNotFound();
});

it('is out of reach for others', function (Closure $reader, string $code): void {
    Sanctum::actingAs($reader->call($this));

    foreach (['patch', 'delete'] as $method) {
        $response = $this->json($method, $this->url, [])->assertNotFound()->assertJsonPath('code', $code);
        assertMatchesContract($response, $method, '/goals/{goal}');
    }
    $this->postJson('/api/v1/goals', [...$this->input, 'id' => $this->goal->id])->assertNotFound()->assertJsonPath('code', $code);
    expect($this->goal->fresh()->removed_at)->toBeNull();
})->with([
    'another crew' => [function (): User {
        crewOf($this->stranger, User::factory()->create());

        return $this->stranger;
    }, 'goal_not_found'],
    'no crew' => [fn (): User => $this->stranger, 'no_crew'],
    'former member' => [function (): User {
        CrewMember::where('user_id', $this->mate->id)->delete();

        return $this->mate;
    }, 'no_crew'],
]);

it('needs a token', function (): void {
    app('auth')->forgetGuards();

    $this->postJson('/api/v1/goals', $this->input)->assertUnauthorized();
});
