<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Meals\Models\Meal;
use App\Domain\Outings\Models\Outing;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate, $this->stranger] = User::factory()->count(3)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    $this->outing = Outing::factory()->create(['crew_id' => $this->crew->id, 'author_id' => $this->user->id]);
    $this->url = "/api/v1/outings/{$this->outing->id}";
    $this->input = ['id' => (string) Str::uuid7(), 'plannedAt' => now()->addDay()->toIso8601String()];
    Sanctum::actingAs($this->user);
});

it('plans an outing once, with or without a place', function (bool $hasPlace): void {
    $placeId = $hasPlace ? Place::firstOrFail()->id : null;
    $input = [...$this->input, 'placeId' => $placeId];

    $created = $this->postJson('/api/v1/outings', $input)->assertCreated()->assertJsonPath('data.placeId', $placeId)
        ->assertJsonPath('data.authorId', $this->user->id)->assertJsonPath('data.answers', [['userId' => $this->user->id, 'answer' => 'present']])
        ->assertJsonPath('data.mealId', null);
    $replayed = $this->postJson('/api/v1/outings', $input)->assertOk();

    assertMatchesContract($created, 'post', '/outings');
    expect($replayed->json())->toBe($created->json())->and(Outing::count())->toBe(2);
})->with([true, false]);

it('keeps the answer of its author when the creation is sent again', function (): void {
    $this->postJson('/api/v1/outings', $this->input)->assertCreated();
    $this->putJson("/api/v1/outings/{$this->input['id']}/answer", ['answer' => 'absent'])->assertOk();

    $this->postJson('/api/v1/outings', $this->input)->assertOk()->assertJsonPath('data.answers.0.answer', 'absent');
});

it('allows lunch and dinner on the same day', function (): void {
    foreach (['2030-06-01T12:00:00+03:00', '2030-06-01T19:30:00+03:00'] as $plannedAt) {
        $this->postJson('/api/v1/outings', ['id' => (string) Str::uuid7(), 'plannedAt' => $plannedAt])->assertCreated();
    }

    expect(Outing::orderBy('planned_at')->pluck('planned_at')->last()->toIso8601String())->toBe('2030-06-01T16:30:00+00:00');
});

it('refuses invalid input', function (array $input, string $field): void {
    $response = $this->postJson('/api/v1/outings', [...$this->input, ...$input])->assertJsonValidationErrors($field);

    assertMatchesContract($response, 'post', '/outings');
})->with([
    [['id' => 'abc'], 'id'],
    [['plannedAt' => '2030-06-01'], 'plannedAt'],
    [['plannedAt' => '9999-06-01T12:00:00Z'], 'plannedAt'],
    [['placeId' => '01940000-0000-7000-8000-00000000ffff'], 'placeId'],
]);

it('waits for a second member', function (): void {
    CrewMember::where('user_id', $this->mate->id)->delete();

    assertMatchesContract(
        $this->postJson('/api/v1/outings', $this->input)->assertConflict()->assertJsonPath('code', 'crew_not_ready'), 'post', '/outings',
    );
});

it('stops at 50 upcoming outings, past, closed and cancelled ones aside', function (): void {
    $crew = ['crew_id' => $this->crew->id, 'author_id' => $this->user->id];
    Outing::factory()->count(48)->create($crew);
    $past = Outing::factory()->create([...$crew, 'planned_at' => now()->subDay()]);
    Outing::factory()->create([...$crew, 'cancelled_at' => now()]);
    Outing::factory()->create([...$crew, 'meal_id' => mealOf($this->crew, [$this->user, $this->mate])->id]);

    $this->postJson('/api/v1/outings', $this->input)->assertCreated();
    $this->postJson('/api/v1/outings', $this->input)->assertOk();
    $response = $this->postJson('/api/v1/outings', [...$this->input, 'id' => (string) Str::uuid7()])
        ->assertConflict()->assertJsonPath('code', 'outing_limit_reached');
    assertMatchesContract($response, 'post', '/outings');

    // Repousser une sortie passée en ajoute une à venir ; déplacer une sortie à venir, non.
    $later = ['plannedAt' => now()->addWeek()->toIso8601String()];
    $this->patchJson("/api/v1/outings/{$past->id}", $later)->assertConflict();
    $this->patchJson($this->url, $later)->assertOk();
});

it('lets its author change it', function (): void {
    $placeId = Place::firstOrFail()->id;

    $response = $this->patchJson($this->url, ['plannedAt' => '2030-06-01T12:00:00Z', 'placeId' => $placeId])->assertOk()
        ->assertJsonPath('data.plannedAt', '2030-06-01T12:00:00+00:00')->assertJsonPath('data.placeId', $placeId);
    $this->patchJson($this->url, ['placeId' => null])->assertJsonPath('data.placeId', null)
        ->assertJsonPath('data.plannedAt', '2030-06-01T12:00:00+00:00');

    assertMatchesContract($response, 'patch', '/outings/{outing}');
});

it('lets any member change it, and tells the author', function (): void {
    Sanctum::actingAs($this->mate);
    $response = $this->patchJson($this->url, ['plannedAt' => '2030-06-01T12:00:00Z'])->assertOk()
        ->assertJsonPath('data.plannedAt', '2030-06-01T12:00:00+00:00')->assertJsonPath('data.authorId', $this->user->id);

    assertMatchesContract($response, 'patch', '/outings/{outing}');
    expect(notified())->toBe(['outing_changed' => [$this->user->id]]);
});

it('leaves the cancellation to the author until they leave the crew', function (): void {
    Sanctum::actingAs($this->mate);
    $response = $this->deleteJson($this->url)->assertForbidden()->assertJsonPath('code', 'not_outing_author');
    assertMatchesContract($response, 'delete', '/outings/{outing}');

    CrewMember::where('user_id', $this->user->id)->delete();
    $this->deleteJson($this->url)->assertNoContent();
});

it('cancels for good, and accepts the same request again', function (): void {
    $this->deleteJson($this->url)->assertNoContent();
    $this->deleteJson($this->url)->assertNoContent();

    $this->patchJson($this->url, [])->assertNotFound()->assertJsonPath('code', 'outing_not_found');
    $this->putJson("$this->url/answer", ['answer' => 'present'])->assertNotFound();
    $this->postJson('/api/v1/outings', [...$this->input, 'id' => $this->outing->id])->assertNotFound();
});

it('cancels a future outing without turning it into a meal or deleting one', function (): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate]);

    $this->deleteJson($this->url)->assertNoContent();

    $outing = $this->outing->fresh();
    expect($outing->cancelled_at)->not->toBeNull()
        ->and($outing->meal_id)->toBeNull()
        ->and(Meal::count())->toBe(1)
        ->and($meal->fresh())->not->toBeNull();
});

it('keeps one answer per member, the last one', function (): void {
    $this->putJson("$this->url/answer", ['answer' => 'maybe'])->assertOk();
    $this->putJson("$this->url/answer", ['answer' => 'present'])->assertOk();
    Sanctum::actingAs($this->mate);
    $response = $this->putJson("$this->url/answer", ['answer' => 'absent'])->assertOk();

    assertMatchesContract($response, 'put', '/outings/{outing}/answer');
    expect(collect($response->json('data.answers'))->pluck('answer', 'userId')->all())
        ->toEqual([$this->user->id => 'present', $this->mate->id => 'absent']);
    $this->putJson("$this->url/answer", ['answer' => 'yes'])->assertJsonValidationErrors('answer');
});

it('forgets the answers of a member who leaves, except on closed outings', function (): void {
    $closed = Outing::factory()->create(['crew_id' => $this->crew->id, 'author_id' => $this->user->id]);
    foreach ([$this->outing, $closed] as $outing) {
        $outing->answers()->create(['user_id' => $this->mate->id, 'answer' => 'present']);
    }
    $closed->update(['meal_id' => mealOf($this->crew, [$this->user, $this->mate])->id]);

    Sanctum::actingAs($this->mate);
    $this->deleteJson('/api/v1/crews/current/membership')->assertNoContent();

    expect($this->outing->answers()->count())->toBe(0)->and($closed->answers()->count())->toBe(1);
});

it('closes once its meal is recorded', function (): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate]);
    Sanctum::actingAs($this->mate);

    $response = $this->putJson("$this->url/meal", ['mealId' => $meal->id])->assertOk()->assertJsonPath('data.mealId', $meal->id);
    $this->putJson("$this->url/meal", ['mealId' => $meal->id])->assertOk();
    assertMatchesContract($response, 'put', '/outings/{outing}/meal');

    Sanctum::actingAs($this->user);
    $other = mealOf($this->crew, [$this->user, $this->mate]);
    $refusal = $this->putJson("$this->url/meal", ['mealId' => $other->id])->assertConflict()->assertJsonPath('code', 'outing_closed');
    assertMatchesContract($refusal, 'put', '/outings/{outing}/meal');
    $this->patchJson($this->url, ['placeId' => null])->assertConflict();
    $this->putJson("$this->url/answer", ['answer' => 'absent'])->assertConflict();
    $this->deleteJson($this->url)->assertConflict();
});

it('links a meal to a single outing of the same crew', function (): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate]);
    Outing::factory()->create(['crew_id' => $this->crew->id, 'author_id' => $this->user->id, 'meal_id' => $meal->id]);
    $theirs = mealOf(crewOf($this->stranger), [$this->stranger]);

    $this->putJson("$this->url/meal", ['mealId' => $meal->id])->assertConflict()->assertJsonPath('code', 'meal_already_linked');
    $this->putJson("$this->url/meal", ['mealId' => $theirs->id])->assertNotFound()->assertJsonPath('code', 'meal_not_found');
});

it('is out of reach for others', function (Closure $reader, string $code): void {
    Sanctum::actingAs($reader->call($this));
    $calls = [
        ['patch', '', []],
        ['delete', '', []],
        ['put', '/answer', ['answer' => 'present']],
        ['put', '/meal', ['mealId' => (string) Str::uuid7()]],
    ];

    foreach ($calls as [$method, $suffix, $input]) {
        $response = $this->json($method, $this->url.$suffix, $input)->assertNotFound()->assertJsonPath('code', $code);
        assertMatchesContract($response, $method, "/outings/{outing}$suffix");
    }
    $this->postJson('/api/v1/outings', [...$this->input, 'id' => $this->outing->id])->assertNotFound()->assertJsonPath('code', $code);
    expect($this->outing->fresh()->only('cancelled_at', 'meal_id'))->toBe(['cancelled_at' => null, 'meal_id' => null]);
})->with([
    'another crew' => [function (): User {
        crewOf($this->stranger, User::factory()->create());

        return $this->stranger;
    }, 'outing_not_found'],
    'no crew' => [fn (): User => $this->stranger, 'no_crew'],
    'former member' => [function (): User {
        CrewMember::where('user_id', $this->mate->id)->delete();

        return $this->mate;
    }, 'no_crew'],
]);

it('needs a token', function (): void {
    app('auth')->forgetGuards();

    $this->postJson('/api/v1/outings', $this->input)->assertUnauthorized();
    $this->putJson("$this->url/answer", ['answer' => 'present'])->assertUnauthorized();
});
