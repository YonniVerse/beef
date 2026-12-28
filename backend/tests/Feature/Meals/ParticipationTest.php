<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Goals\Models\Goal;
use App\Domain\Meals\Models\Meal;
use App\Domain\Photos\Models\Photo;
use App\Domain\Ratings\Models\Rating;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate, $this->watcher, $this->stranger] = User::factory()->count(4)->create()->all();
    $this->crew = crewOf($this->user, $this->mate, $this->watcher);
    $this->meal = mealOf($this->crew, [$this->user, $this->mate]);
    $this->url = "/api/v1/meals/{$this->meal->id}/participation";
    Sanctum::actingAs($this->watcher);
});

it('adds me once, and makes the crew complete', function (): void {
    $goal = Goal::factory()->create(['crew_id' => $this->crew->id, 'target' => 1, 'is_whole_crew_required' => true]);
    $response = $this->putJson($this->url)->assertOk()->assertJsonCount(3, 'data.participants');
    $this->putJson($this->url)->assertOk()->assertJsonCount(3, 'data.participants');

    assertMatchesContract($response, 'put', '/meals/{meal}/participation');
    expect($this->meal->fresh()->is_whole_crew)->toBeTrue()
        ->and(notified()['goal_achieved'])->toHaveCount(3)
        ->and($this->getJson('/api/v1/sync')->json('goals.0'))->toMatchArray(['id' => $goal->id, 'count' => 1]);

    $this->deleteJson($this->url)->assertOk()->assertJsonCount(2, 'data.participants');
    expect($this->meal->fresh()->is_whole_crew)->toBeFalse();
});

it('remembers who was missing even after they left the crew', function (): void {
    $late = User::factory()->create();
    CrewMember::factory()->for($this->crew)->for($late)->create();
    CrewMember::where('user_id', $this->watcher->id)->delete();

    Sanctum::actingAs($late);
    $this->putJson($this->url)->assertOk();
    expect($this->meal->fresh()->is_whole_crew)->toBeFalse();
});

it('refuses to join after the reveal, but accepts the same request again', function (): void {
    Sanctum::actingAs($this->user);
    $this->travel(48)->hours();
    $this->putJson($this->url)->assertOk();

    Sanctum::actingAs($this->watcher);
    $response = $this->putJson($this->url)->assertConflict()->assertJsonPath('code', 'meal_revealed');
    assertMatchesContract($response, 'put', '/meals/{meal}/participation');
});

it('removes me while I filled nothing, even if someone chose my dishes', function (): void {
    $item = eat($this->meal, [$this->user]);
    $this->putJson($this->url)->assertOk();
    Sanctum::actingAs($this->user);
    $this->putJson("/api/v1/meals/{$this->meal->id}/dishes", ['userId' => $this->watcher->id, 'dishes' => dishesSent($item)])->assertOk();

    Sanctum::actingAs($this->watcher);
    $response = $this->deleteJson($this->url)->assertOk()->assertJsonCount(2, 'data.participants');
    $this->deleteJson($this->url)->assertOk();
    assertMatchesContract($response, 'delete', '/meals/{meal}/participation');
    expect($this->meal->eatings()->pluck('user_id')->all())->toBe([$this->user->id]);
});

it('keeps me once I filled something', function (Closure $fill): void {
    $this->putJson($this->url)->assertOk();
    $fill->call($this);
    $response = $this->deleteJson($this->url)->assertConflict()->assertJsonPath('code', 'share_filled');
    assertMatchesContract($response, 'delete', '/meals/{meal}/participation');
})->with([
    'dishes' => [fn () => eat($this->meal, [$this->watcher])],
    'photo' => [fn () => Photo::factory()->create(['meal_id' => $this->meal->id, 'author_id' => $this->watcher->id])],
]);

it('keeps two people at the table', function (): void {
    Sanctum::actingAs($this->mate);
    $response = $this->deleteJson($this->url)->assertConflict()->assertJsonPath('code', 'too_few_participants');
    assertMatchesContract($response, 'delete', '/meals/{meal}/participation');
});

it('reveals the ratings when the last unrated person was not there', function (): void {
    $this->putJson($this->url)->assertOk()->assertJsonPath('data.ratings', []);
    eat($this->meal, [$this->user, $this->mate], taste: 3);
    foreach ([$this->user, $this->mate] as $rater) {
        Rating::factory()->create(['meal_id' => $this->meal->id, 'user_id' => $rater->id]);
    }

    $this->deleteJson($this->url)->assertOk()->assertJsonPath('data.isRevealed', true);
    expect(notified()['ratings_revealed'])->toEqualCanonicalizing([$this->user->id, $this->mate->id]);
    // Revenir après avoir lu les notes n'est plus possible.
    $this->putJson($this->url)->assertConflict();
});

it('is out of reach for another crew', function (): void {
    crewOf($this->stranger);
    Sanctum::actingAs($this->stranger);
    foreach (['put', 'delete'] as $method) {
        $response = $this->json($method, $this->url)->assertNotFound()->assertJsonPath('code', 'meal_not_found');
        assertMatchesContract($response, $method, '/meals/{meal}/participation');
    }
    expect(Meal::sole()->participants()->count())->toBe(2);
});
