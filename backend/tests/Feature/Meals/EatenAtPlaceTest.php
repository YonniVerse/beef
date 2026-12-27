<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use Illuminate\Database\QueryException;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate, $this->watcher, $this->stranger] = User::factory()->count(4)->create()->all();
    $this->crew = crewOf($this->user, $this->mate, $this->watcher);
    $this->spot = Place::where('name', 'Jardin Tropical')->sole();
    $this->attributes = ['mode' => 'delivery', 'proof_type' => 'photo', 'wait_minutes' => 20, 'eaten_at_place_id' => $this->spot->id];
    Sanctum::actingAs($this->user);
});

function mealEatenAt(string $mode, string $eatenAtPlaceId): array
{
    $item = MenuItem::factory()->create();
    $ids = [test()->user->id, test()->mate->id];

    return [
        'id' => (string) Str::uuid7(), 'placeId' => $item->place_id, 'eatenAt' => now()->subHour()->toIso8601String(),
        'mode' => $mode, 'proofType' => 'photo', 'participantIds' => $ids, 'eatenAtPlaceId' => $eatenAtPlaceId,
        'dishes' => [['menuItemId' => $item->id, 'eaterIds' => $ids]],
    ];
}

it('keeps where the crew ate', function (string $mode, string $type): void {
    $place = Place::where('type', $type)->firstOrFail();

    $response = $this->postJson('/api/v1/meals', mealEatenAt($mode, strtoupper($place->id)))->assertCreated()
        ->assertJsonPath('data.eatenAtPlaceId', $place->id);

    assertMatchesContract($response, 'post', '/meals');
})->with(['takeaway', 'delivery'])->with(['spot', 'bar']);

it('refuses it for a meal eaten on site', function (): void {
    $response = $this->postJson('/api/v1/meals', mealEatenAt('on_site', $this->spot->id))
        ->assertUnprocessable()->assertJsonPath('code', 'invalid_extras');
    assertMatchesContract($response, 'post', '/meals');

    $meal = mealOf($this->crew, [$this->user, $this->mate]);
    $this->patchJson("/api/v1/meals/{$meal->id}", ['eatenAtPlaceId' => $this->spot->id])
        ->assertUnprocessable()->assertJsonPath('code', 'invalid_extras');
    $this->patchJson("/api/v1/meals/{$meal->id}", ['eatenAtPlaceId' => null])->assertOk();
    expect(fn () => $meal->update(['eaten_at_place_id' => $this->spot->id]))->toThrow(QueryException::class, 'meals_eaten_at_check');
});

it('refuses an unknown place', function (mixed $placeId): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate], $this->attributes);

    $response = $this->patchJson("/api/v1/meals/{$meal->id}", ['eatenAtPlaceId' => $placeId])->assertJsonValidationErrors('eatenAtPlaceId');

    assertMatchesContract($response, 'patch', '/meals/{meal}');
    expect($meal->fresh()->eaten_at_place_id)->toBe($this->spot->id);
})->with(['abc', 12, '01940000-0000-7000-8000-00000000ffff']);

it('lets a participant correct or erase it alone', function (): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate], $this->attributes);
    $other = Place::where('name', 'Alliance française')->sole();
    $url = "/api/v1/meals/{$meal->id}";
    Sanctum::actingAs($this->mate);

    $this->patchJson($url, ['waitMinutes' => 25])->assertOk()->assertJsonPath('data.eatenAtPlaceId', $this->spot->id);
    $response = $this->patchJson($url, ['eatenAtPlaceId' => $other->id])->assertOk()
        ->assertJsonPath('data.eatenAtPlaceId', $other->id)->assertJsonPath('data.waitMinutes', 25);
    assertMatchesContract($response, 'patch', '/meals/{meal}');
    $this->patchJson($url, ['eatenAtPlaceId' => null])->assertOk()->assertJsonPath('data.eatenAtPlaceId', null);
});

it('shows it to the crew only, and lets only participants change it', function (): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate], $this->attributes);
    $url = "/api/v1/meals/{$meal->id}";
    $change = ['eatenAtPlaceId' => null];

    Sanctum::actingAs($this->watcher);
    $sync = $this->getJson('/api/v1/sync')->assertOk()->assertJsonPath('meals.0.eatenAtPlaceId', $this->spot->id);
    assertMatchesContract($sync, 'get', '/sync');
    $this->patchJson($url, $change)->assertForbidden()->assertJsonPath('code', 'not_a_participant');

    crewOf($this->stranger);
    Sanctum::actingAs($this->stranger);
    $this->getJson($url)->assertNotFound();
    $this->patchJson($url, $change)->assertNotFound()->assertJsonPath('code', 'meal_not_found');
    $this->getJson('/api/v1/sync')->assertOk()->assertJsonPath('meals', []);

    app('auth')->forgetGuards();
    $this->patchJson($url, $change)->assertUnauthorized();
    expect($meal->fresh()->eaten_at_place_id)->toBe($this->spot->id);
});
