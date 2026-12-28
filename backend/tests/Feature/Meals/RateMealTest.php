<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Ratings\Models\Rating;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate, $this->watcher, $this->stranger] = User::factory()->count(4)->create()->all();
    $this->crew = crewOf($this->user, $this->mate, $this->watcher);
    $this->meal = mealOf($this->crew, [$this->user, $this->mate]);
    $this->item = eat($this->meal, [$this->user, $this->mate]);
    $this->url = "/api/v1/meals/{$this->meal->id}/rating";
    Sanctum::actingAs($this->user);
});

it('records and updates my rating while sealed', function (): void {
    $this->putJson($this->url, onSiteScores(2, $this->item))->assertOk();

    $response = $this->putJson($this->url, [...onSiteScores(5, $this->item), 'comment' => 'Parfait'])->assertOk()
        ->assertJsonPath('data.ratings.0.quantity', 5)->assertJsonPath('data.isRevealed', false);

    assertMatchesContract($response, 'put', '/meals/{meal}/rating');
    expect(Rating::count())->toBe(1);
});

it('locks ratings once everyone has rated, but accepts a replay', function (): void {
    $this->putJson($this->url, onSiteScores(2, $this->item));
    Sanctum::actingAs($this->mate);
    $this->putJson($this->url, onSiteScores(3, $this->item))->assertJsonPath('data.isRevealed', true);

    $this->putJson($this->url, onSiteScores(3, $this->item))->assertOk();
    $response = $this->putJson($this->url, onSiteScores(5, $this->item))->assertConflict()->assertJsonPath('code', 'rating_locked');

    assertMatchesContract($response, 'put', '/meals/{meal}/rating');
});

it('lets a late participant rate once after 48 hours', function (): void {
    $this->putJson($this->url, onSiteScores(2, $this->item));
    $this->travel(48)->hours();
    $this->putJson($this->url, onSiteScores(5, $this->item))->assertConflict();
    Sanctum::actingAs($this->mate);

    $this->putJson($this->url, onSiteScores(3, $this->item))->assertOk();
    $this->putJson($this->url, onSiteScores(4, $this->item))->assertConflict();
});

it('counts the 48 hours from reception, not from the meal date', function (): void {
    $old = mealOf($this->crew, [$this->user, $this->mate], ['eaten_at' => now()->subMonth()]);

    $this->getJson("/api/v1/meals/{$old->id}")->assertJsonPath('data.isRevealed', false);
});

it('asks for the criteria of the meal mode', function (string $mode, array $scores, bool $isAccepted): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate], ['mode' => $mode, 'proof_type' => 'photo']);
    $item = eat($meal, [$this->user]);

    $response = $this->putJson("/api/v1/meals/{$meal->id}/rating", [...$scores, 'tastes' => [['menuItemId' => $item->id, 'score' => 3]]]);

    $response->assertStatus($isAccepted ? 200 : 422);
    assertMatchesContract($response, 'put', '/meals/{meal}/rating');
})->with([
    'delivery' => ['delivery', ['quantity' => 2, 'price' => 3, 'service' => 4], true],
    'takeaway' => ['takeaway', ['quantity' => 2, 'price' => 3, 'service' => 4], true],
    'takeaway with welcome' => ['takeaway', ['quantity' => 2, 'price' => 3, 'service' => 4, 'welcome' => 2], false],
    'delivery without service' => ['delivery', ['quantity' => 2, 'price' => 3], false],
    'delivery with ambiance' => ['delivery', ['quantity' => 2, 'price' => 3, 'service' => 4, 'ambiance' => 2], false],
    'on site with service' => ['on_site', ['quantity' => 1, 'price' => 1, 'ambiance' => 1, 'welcome' => 1, 'service' => 1], false],
    'on site without welcome' => ['on_site', ['quantity' => 1, 'price' => 1, 'ambiance' => 1], false],
    'out of range' => ['on_site', ['quantity' => 6, 'price' => 1, 'ambiance' => 1, 'welcome' => 1], false],
]);

it('lets only participants of my crew rate', function (): void {
    Sanctum::actingAs($this->watcher);
    $response = $this->putJson($this->url, onSiteScores(4, $this->item))->assertForbidden()->assertJsonPath('code', 'not_a_participant');
    assertMatchesContract($response, 'put', '/meals/{meal}/rating');

    crewOf($this->stranger);
    Sanctum::actingAs($this->stranger);
    $this->putJson($this->url, onSiteScores(4, $this->item))->assertNotFound()->assertJsonPath('code', 'meal_not_found');
    expect(Rating::count())->toBe(0);
});

it('asks for one taste for each dish I ate', function (Closure $tastes): void {
    $mine = eat($this->meal, [$this->user]);
    $other = eat($this->meal, [$this->mate]);

    $response = $this->putJson($this->url, [...onSiteScores(4, $this->item), 'tastes' => $tastes($mine->id, $other->id)])
        ->assertUnprocessable();

    assertMatchesContract($response, 'put', '/meals/{meal}/rating');
    expect(Rating::count())->toBe(0);
})->with([
    'missing' => [fn (string $mine, string $other): array => []],
    'not eaten by me' => [fn (string $mine, string $other): array => [['menuItemId' => $mine, 'score' => 3], ['menuItemId' => $other, 'score' => 3]]],
    'out of range' => [fn (string $mine, string $other): array => [['menuItemId' => $mine, 'score' => 6]]],
    'twice' => [fn (string $mine, string $other): array => [['menuItemId' => $mine, 'score' => 3], ['menuItemId' => $mine, 'score' => 4]]],
]);

it('keeps the taste of each dish secret until the reveal', function (): void {
    Sanctum::actingAs($this->mate);
    $this->putJson($this->url, onSiteScores(1, $this->item))->assertOk();
    Sanctum::actingAs($this->user);

    $sealed = $this->getJson("/api/v1/meals/{$this->meal->id}")->assertJsonPath('data.ratings', []);
    expect($sealed->getContent())->not->toContain('tastes', 'score');

    $revealed = $this->putJson($this->url, onSiteScores(5, $this->item))->assertOk()->assertJsonCount(2, 'data.ratings');
    assertMatchesContract($revealed, 'put', '/meals/{meal}/rating');
    expect($revealed->json('data.ratings.*.tastes.0.score'))->toEqualCanonicalizing([1, 5]);
});

it('locks a taste after the reveal', function (): void {
    $this->putJson($this->url, onSiteScores(2, $this->item));
    Sanctum::actingAs($this->mate);
    $this->putJson($this->url, onSiteScores(2, $this->item))->assertJsonPath('data.isRevealed', true);

    $this->putJson($this->url, onSiteScores(2, $this->item))->assertOk();
    $this->putJson($this->url, [...onSiteScores(2, $this->item), 'tastes' => [['menuItemId' => $this->item->id, 'score' => 5]]])
        ->assertConflict()->assertJsonPath('code', 'rating_locked');
});

it('asks for at least one dish before rating', function (): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate]);
    $response = $this->putJson("/api/v1/meals/{$meal->id}/rating", onSiteScores())
        ->assertUnprocessable()->assertJsonPath('code', 'no_dishes');

    assertMatchesContract($response, 'put', '/meals/{meal}/rating');
    expect(Rating::count())->toBe(0);
});
