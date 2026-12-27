<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Goals\Models\Goal;
use App\Domain\Meals\Models\Meal;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate] = User::factory()->count(2)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    $this->spot = Place::where('name', 'Place Joffre')->sole();
    $this->restaurant = Place::factory()->create();
    Sanctum::actingAs($this->user);
});

it('adds a spot with its other names, then corrects them', function (): void {
    $input = [
        'id' => (string) Str::uuid7(), 'name' => 'Le muret', 'type' => 'spot', 'aliases' => ['  Chez   nous '],
        'latitude' => -12.5, 'longitude' => 49.5,
    ];
    $created = $this->postJson('/api/v1/places', $input)->assertCreated()
        ->assertJsonPath('data.type', 'spot')->assertJsonPath('data.aliases', ['Chez nous']);
    assertMatchesContract($created, 'post', '/places');

    $url = "/api/v1/places/{$input['id']}";
    $this->patchJson($url, ['name' => 'Muret'])->assertOk()->assertJsonPath('data.aliases', ['Chez nous']);
    assertMatchesContract($this->patchJson($url, ['aliases' => []])->assertOk()->assertJsonPath('data.aliases', []), 'patch', '/places/{place}');
});

it('refuses a bad list of names', function (mixed $aliases): void {
    $response = $this->patchJson("/api/v1/places/{$this->spot->id}", ['aliases' => $aliases])
        ->assertUnprocessable()->assertJsonStructure(['errors']);

    assertMatchesContract($response, 'patch', '/places/{place}');
})->with([[null], ['Joffre'], [['a', 'b', 'c', 'd', 'e', 'f']], [[' ']], [['Joffre', 'joffre']], [[12]], [[str_repeat('a', 81)]], [['x' => 'a']]]);

it('recognises a place nearby by its other name', function (): void {
    $this->postJson('/api/v1/places', [
        'id' => (string) Str::uuid7(), 'name' => 'general r. joffre', 'type' => 'spot',
        'latitude' => $this->spot->latitude, 'longitude' => $this->spot->longitude,
    ])->assertConflict()->assertJsonPath('placeId', $this->spot->id);
});

it('refuses a card, a favorite and a card goal for a spot', function (): void {
    $url = "/api/v1/places/{$this->spot->id}";
    $goal = Goal::factory()->placeCard($this->restaurant->id)->create(['crew_id' => $this->crew->id]);
    $item = ['id' => (string) Str::uuid7(), 'name' => 'Margherita', 'category' => 'pizza'];
    $newGoal = ['id' => (string) Str::uuid7(), 'type' => 'place_card', 'placeId' => $this->spot->id];

    foreach ([
        ['post', "$url/menu-items", '/places/{place}/menu-items', ['items' => [$item]]],
        ['put', "$url/favorite", '/places/{place}/favorite', []],
        ['post', '/api/v1/goals', '/goals', $newGoal],
        ['patch', "/api/v1/goals/{$goal->id}", '/goals/{goal}', ['placeId' => $this->spot->id]],
    ] as [$method, $address, $path, $body]) {
        $response = $this->json($method, $address, $body)->assertUnprocessable()->assertJsonPath('code', 'place_is_spot');
        assertMatchesContract($response, $method, $path);
    }

    expect(MenuItem::count())->toBe(0)->and(DB::table('favorites')->count())->toBe(0)
        ->and(Goal::sole()->place_id)->toBe($this->restaurant->id);
});

it('refuses a meal ordered from a spot', function (string $mode): void {
    $ids = [$this->user->id, $this->mate->id];
    $response = $this->postJson('/api/v1/meals', [
        'id' => (string) Str::uuid7(), 'placeId' => $this->spot->id, 'eatenAt' => now()->subHour()->toIso8601String(),
        'mode' => $mode, 'proofType' => 'photo', 'participantIds' => $ids,
        'dishes' => [['menuItemId' => MenuItem::factory()->create()->id, 'eaterIds' => $ids]],
    ])->assertUnprocessable()->assertJsonPath('code', 'place_is_spot');

    assertMatchesContract($response, 'post', '/meals');
    expect(Meal::count())->toBe(0);
})->with(['on_site', 'takeaway', 'delivery']);

it('leaves the spot of a meal out of the progress', function (): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate], ['mode' => 'takeaway', 'eaten_at_place_id' => $this->spot->id]);

    $places = $this->getJson('/api/v1/crews/current/progress')->assertOk()->json('data.places.*.placeId');

    expect($places)->toBe([$meal->place_id]);
});

it('does not turn a place already used into a spot', function (Closure $use): void {
    $use($this->restaurant->id);

    $response = $this->patchJson("/api/v1/places/{$this->restaurant->id}", ['type' => 'spot'])
        ->assertConflict()->assertJsonPath('code', 'place_in_use');

    assertMatchesContract($response, 'patch', '/places/{place}');
    $this->patchJson("/api/v1/places/{$this->restaurant->id}", ['type' => 'cafe'])->assertOk();
})->with([
    'card' => [fn (string $placeId) => MenuItem::factory()->create(['place_id' => $placeId])],
    'favorite' => [fn (string $placeId) => DB::table('favorites')->insert(['user_id' => test()->user->id, 'place_id' => $placeId])],
    'meal' => [fn (string $placeId) => mealOf(test()->crew, [test()->user, test()->mate], ['place_id' => $placeId])],
    'goal' => [fn (string $placeId) => Goal::factory()->placeCard($placeId)->create(['crew_id' => test()->crew->id])],
]);

it('changes the type of an unused place both ways', function (): void {
    Goal::factory()->placeCard($this->restaurant->id)->create(['crew_id' => $this->crew->id, 'removed_at' => now()]);

    foreach (['spot', 'restaurant'] as $type) {
        $this->patchJson("/api/v1/places/{$this->restaurant->id}", ['type' => $type])->assertOk()->assertJsonPath('data.type', $type);
    }
});

it('asks for a session', function (): void {
    app('auth')->forgetGuards();

    $this->patchJson("/api/v1/places/{$this->spot->id}", ['aliases' => ['Joffre']])->assertUnauthorized();
    expect($this->spot->fresh()->aliases)->toBe(['Général R. Joffre']);
});
