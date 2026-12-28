<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Ratings\Models\Rating;
use Illuminate\Support\Facades\DB;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate, $this->stranger] = User::factory()->count(3)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    $this->meal = mealOf($this->crew, [$this->user, $this->mate]);
    Rating::factory()->create(['meal_id' => $this->meal->id, 'user_id' => $this->mate->id, 'quantity' => 1, 'comment' => 'secret']);
    crewOf($this->stranger);
    Sanctum::actingAs($this->user);
});

it('shows who rated but no value before the reveal', function (string $path, string $prefix): void {
    $response = $this->getJson('/api/v1'.str_replace('{meal}', $this->meal->id, $path))->assertOk()
        ->assertJsonPath($prefix.'.ratedUserIds', [$this->mate->id])
        ->assertJsonPath($prefix.'.ratings', []);

    assertMatchesContract($response, 'get', $path);
    expect($response->getContent())->not->toContain('secret', 'taste', 'quantity');
})->with([['/meals/{meal}', 'data'], ['/meals', 'data.0']]);

it('never shows the others ratings to a participant who has not rated', function (): void {
    $this->travel(48)->hours();

    $response = $this->getJson("/api/v1/meals/{$this->meal->id}")->assertJsonPath('data.isRevealed', true)
        ->assertJsonPath('data.ratedUserIds', [$this->mate->id])->assertJsonPath('data.ratings', []);

    expect($response->getContent())->not->toContain('secret');
});

it('shows every rating once I have rated a revealed meal', function (): void {
    $item = eat($this->meal, [$this->user]);
    $this->travel(48)->hours();

    $response = $this->putJson("/api/v1/meals/{$this->meal->id}/rating", onSiteScores(4, $item))
        ->assertOk()->assertJsonCount(2, 'data.ratings');

    assertMatchesContract($response, 'put', '/meals/{meal}/rating');
});

it('shows revealed ratings to a member who was not at the meal', function (): void {
    $watcher = User::factory()->create();
    CrewMember::factory()->create(['crew_id' => $this->crew->id, 'user_id' => $watcher->id]);
    Sanctum::actingAs($watcher);
    $this->getJson("/api/v1/meals/{$this->meal->id}")->assertJsonPath('data.ratings', []);
    $this->travel(48)->hours();

    $this->getJson("/api/v1/meals/{$this->meal->id}")->assertJsonPath('data.ratings.0.comment', 'secret');
});

it('hides the meals of other crews', function (): void {
    Sanctum::actingAs($this->stranger);

    $this->getJson('/api/v1/meals')->assertOk()->assertJsonPath('data', []);
    $response = $this->getJson("/api/v1/meals/{$this->meal->id}")->assertNotFound()->assertJsonPath('code', 'meal_not_found');

    assertMatchesContract($response, 'get', '/meals/{meal}');
    $this->getJson('/api/v1/meals/abc')->assertNotFound();
});

it('shows nothing to someone who left, and keeps their meals for the crew', function (): void {
    $this->deleteJson('/api/v1/crews/current/membership');

    $response = $this->getJson("/api/v1/meals/{$this->meal->id}")->assertNotFound()->assertJsonPath('code', 'no_crew');
    assertMatchesContract($response, 'get', '/meals/{meal}');
    $this->getJson('/api/v1/meals')->assertNotFound();

    Sanctum::actingAs($this->mate);
    $this->getJson("/api/v1/meals/{$this->meal->id}")->assertJsonCount(2, 'data.participants');
});

it('pages the newest meals first with a constant number of queries', function (): void {
    DB::enableQueryLog();
    $this->getJson('/api/v1/meals')->assertOk();
    $queriesForOne = count(DB::getQueryLog());

    foreach (range(1, 22) as $i) {
        $meal = mealOf($this->crew, [$this->user, $this->mate], ['eaten_at' => now()->subDay()]);
        eat($meal, [$this->user, $this->mate]);
    }
    DB::flushQueryLog();
    $first = $this->getJson('/api/v1/meals')->assertJsonCount(20, 'data')->assertJsonPath('data.0.id', $this->meal->id);
    $queriesForMany = count(DB::getQueryLog());
    $second = $this->getJson('/api/v1/meals?cursor='.$first->json('nextCursor'))->assertJsonCount(3, 'data');

    assertMatchesContract($first, 'get', '/meals');
    expect($queriesForMany)->toBe($queriesForOne)
        ->and(array_intersect($first->json('data.*.id'), $second->json('data.*.id')))->toBe([]);
});

it('refuses every new route without a token', function (string $method, string $path): void {
    app('auth')->forgetGuards();

    $response = $this->json($method, '/api/v1'.str_replace('{meal}', $this->meal->id, $path))->assertUnauthorized();

    assertMatchesContract($response, strtolower($method), $path);
})->with([
    ['GET', '/places'], ['POST', '/places'], ['GET', '/meals'], ['POST', '/meals'],
    ['GET', '/meals/{meal}'], ['DELETE', '/meals/{meal}'], ['PUT', '/meals/{meal}/dishes'],
    ['PUT', '/meals/{meal}/participation'], ['DELETE', '/meals/{meal}/participation'], ['PUT', '/meals/{meal}/rating'], ['GET', '/crews/current/progress'], ['POST', '/places/{place}/menu-items'],
    ['PATCH', '/places/{place}'], ['PATCH', '/menu-items/{menuItem}'],
]);
