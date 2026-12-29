<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Goals\Models\Goal;
use App\Domain\Meals\Models\MealDishEater;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use App\Domain\Ratings\Models\Rating;
use Illuminate\Testing\TestResponse;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate, $this->watcher, $this->stranger] = User::factory()->count(4)->create()->all();
    $this->crew = crewOf($this->user, $this->mate, $this->watcher);
    $this->meal = mealOf($this->crew, [$this->user, $this->mate]);
    [$this->pizza, $this->cake] = MenuItem::factory()->count(2)->sequence(['name' => 'Reine'], ['name' => 'Tiramisu'])
        ->create(['place_id' => $this->meal->place_id])->all();
    $this->url = "/api/v1/meals/{$this->meal->id}";
    Sanctum::actingAs($this->user);
});

function fill(MenuItem ...$items): TestResponse
{
    return test()->putJson(test()->url.'/dishes', ['dishes' => dishesSent(...$items)]);
}

function fillFor(User $user, MenuItem ...$items): TestResponse
{
    return test()->putJson(test()->url.'/dishes', ['userId' => $user->id, 'dishes' => dishesSent(...$items)]);
}

/** @return list<string> plats de cette personne, dans l'ordre de l'API */
function eatenBy(User $user): array
{
    return MealDishEater::where('user_id', $user->id)->orderBy('menu_item_id')->pluck('menu_item_id')->all();
}

it('replaces my dishes only, each with my size and my price', function (): void {
    $this->pizza->update(['sizes' => [['label' => 'PM', 'price' => 5000], ['label' => 'GM', 'price' => 8000]]]);
    eat($this->meal, [$this->mate], $this->pizza);
    fill($this->cake)->assertOk();

    $response = $this->putJson("$this->url/dishes", ['dishes' => [['menuItemId' => strtoupper($this->pizza->id), 'sizeLabel' => 'GM', 'price' => 7000]]])
        ->assertOk();

    assertMatchesContract($response, 'put', '/meals/{meal}/dishes');
    expect(shareIn($response, $this->user))->toMatchArray([
        'filledById' => $this->user->id, 'dishes' => [['menuItemId' => $this->pizza->id, 'sizeLabel' => 'GM', 'price' => 7000, 'sharedWith' => []]],
    ])->and(shareIn($response, $this->mate)['dishes'][0])->toMatchArray(['sizeLabel' => null, 'price' => 5000]);
});

it('keeps the taste and the price of a dish that stays', function (): void {
    fill($this->pizza)->assertOk();
    $this->putJson("$this->url/rating", onSiteScores(5, $this->pizza))->assertOk();
    $this->pizza->update(['sizes' => [['label' => null, 'price' => 99000]]]);

    $response = fill($this->pizza, $this->cake)->assertOk();

    expect(collect(shareIn($response, $this->user)['dishes'])->firstWhere('menuItemId', $this->pizza->id)['price'])->toBe(10000)
        ->and($response->json('data.ratings.0.tastes'))->toBe([['menuItemId' => $this->pizza->id, 'score' => 5]]);
});

it('counts a share as unrated until its new dish is rated', function (): void {
    fill($this->pizza);
    $this->putJson("$this->url/rating", onSiteScores(5, $this->pizza))->assertJsonPath('data.ratedUserIds', [$this->user->id]);
    fill($this->pizza, $this->cake)->assertJsonPath('data.ratedUserIds', []);

    Sanctum::actingAs($this->mate);
    fill($this->pizza);
    $this->putJson("$this->url/rating", [...onSiteScores(1, $this->pizza), 'comment' => 'secret'])->assertJsonPath('data.isRevealed', false);

    // Même après l'échéance, la note incomplète ne montre rien et ne se montre pas.
    $this->travel(48)->hours();
    $this->getJson($this->url)->assertJsonPath('data.ratings.*.userId', [$this->mate->id]);
    Sanctum::actingAs($this->user);
    $sealed = $this->getJson($this->url)->assertJsonPath('data.isRevealed', true)->assertJsonPath('data.ratings.*.userId', [$this->user->id]);
    expect($sealed->getContent())->not->toContain('secret');

    $this->putJson("$this->url/rating", onSiteScores(4, $this->pizza, $this->cake))->assertOk()->assertJsonCount(2, 'data.ratings');
    $this->putJson("$this->url/rating", onSiteScores(1, $this->pizza, $this->cake))->assertConflict();
});

it('reveals, and says so, when removing the unrated dish completes the last share', function (): void {
    fill($this->pizza);
    $this->putJson("$this->url/rating", onSiteScores(5, $this->pizza));
    fill($this->pizza, $this->cake);
    Sanctum::actingAs($this->mate);
    fill($this->pizza);
    $this->putJson("$this->url/rating", onSiteScores(3, $this->pizza))->assertJsonPath('data.isRevealed', false);

    Sanctum::actingAs($this->user);
    fill($this->pizza)->assertOk()->assertJsonPath('data.isRevealed', true)->assertJsonCount(2, 'data.ratings');
    expect(notified())->toBe(['ratings_revealed' => [$this->mate->id]]);
});

it('refuses a change after the reveal but accepts the same request again', function (): void {
    fill($this->pizza)->assertOk();
    $this->travel(48)->hours();

    fill($this->pizza)->assertOk();
    $response = fill($this->cake)->assertConflict()->assertJsonPath('code', 'meal_revealed');
    assertMatchesContract($response, 'put', '/meals/{meal}/dishes');
    fillFor($this->mate, $this->pizza)->assertConflict();
    expect(eatenBy($this->user))->toBe([$this->pizza->id]);
});

it('lets a participant fill the share of another, who then has the last word', function (): void {
    $response = fillFor($this->mate, $this->pizza)->assertOk();
    expect(shareIn($response, $this->mate)['filledById'])->toBe($this->user->id);
    fillFor($this->mate, $this->cake)->assertOk();

    Sanctum::actingAs($this->mate);
    fill($this->pizza)->assertOk();

    // Envoi hors ligne arrivé après : accepté sans effet, la file continue.
    Sanctum::actingAs($this->user);
    $late = fillFor($this->mate, $this->cake)->assertOk();
    expect(shareIn($late, $this->mate))->toMatchArray(['filledById' => $this->mate->id])->and(eatenBy($this->mate))->toBe([$this->pizza->id]);
});

it('takes the same dishes or a rating as a confirmation', function (bool $isRating): void {
    fillFor($this->mate, $this->pizza);
    Sanctum::actingAs($this->mate);
    $response = $isRating ? $this->putJson("$this->url/rating", onSiteScores(4, $this->pizza)) : fill($this->pizza);
    expect(shareIn($response->assertOk(), $this->mate)['filledById'])->toBe($this->mate->id);

    Sanctum::actingAs($this->user);
    fillFor($this->mate, $this->cake)->assertOk();
    expect(eatenBy($this->mate))->toBe([$this->pizza->id]);
})->with([true, false]);

it('never rates for another', function (): void {
    fillFor($this->mate, $this->pizza);
    $this->putJson("$this->url/rating", [...onSiteScores(4, $this->pizza), 'userId' => $this->mate->id])->assertUnprocessable();
    $this->putJson("$this->url/dishes", ['userId' => $this->mate->id, 'dishes' => [['menuItemId' => $this->pizza->id, 'taste' => 5]]])->assertOk();

    expect(Rating::count())->toBe(0)->and(MealDishEater::whereNotNull('taste')->count())->toBe(0);
});

it('hides the ratings of others when I fill a share', function (): void {
    eat($this->meal, [$this->mate], $this->pizza, 1);
    Rating::factory()->create(['meal_id' => $this->meal->id, 'user_id' => $this->mate->id, 'comment' => 'secret']);

    foreach ([fill($this->pizza), fillFor($this->mate, $this->cake)] as $response) {
        $response->assertOk()->assertJsonPath('data.ratings', []);
        expect($response->getContent())->not->toContain('secret', 'taste', 'score');
    }
});

it('refuses a missing, foreign or repeated choice', function (): void {
    $elsewhere = MenuItem::factory()->create(['place_id' => Place::orderByDesc('id')->firstOrFail()->id]);
    $missing = $this->putJson("$this->url/dishes")->assertJsonValidationErrors('dishes');
    assertMatchesContract($missing, 'put', '/meals/{meal}/dishes');
    foreach ([fill($elsewhere), fill($this->pizza, $this->pizza)] as $response) {
        $response->assertUnprocessable()->assertJsonPath('code', 'invalid_dishes');
        assertMatchesContract($response, 'put', '/meals/{meal}/dishes');
    }
});

it('is for the participants only, on both sides', function (): void {
    fillFor($this->watcher, $this->pizza)->assertForbidden()->assertJsonPath('code', 'not_a_participant');
    fillFor($this->stranger, $this->pizza)->assertForbidden();
    Sanctum::actingAs($this->watcher);
    assertMatchesContract(fill($this->pizza)->assertForbidden(), 'put', '/meals/{meal}/dishes');
    fillFor($this->mate, $this->pizza)->assertForbidden();

    crewOf($this->stranger);
    Sanctum::actingAs($this->stranger);
    assertMatchesContract(fill($this->pizza)->assertNotFound()->assertJsonPath('code', 'meal_not_found'), 'put', '/meals/{meal}/dishes');
    expect(MealDishEater::count())->toBe(0);
});

it('announces a goal reached by a share, and nothing for each dish', function (): void {
    fill($this->pizza)->assertOk();
    expect(notified())->toBe([]);

    Goal::factory()->placeCard($this->meal->place_id)->create(['crew_id' => $this->crew->id]);
    fill($this->pizza, $this->cake)->assertOk();
    expect(notified())->toHaveKeys(['goal_achieved'])->toHaveCount(1);
});

it('lets me fill my share once after the reveal, then rate before seeing', function (bool $isGuessed): void {
    if ($isGuessed) {
        fillFor($this->mate, $this->cake)->assertOk();
    }
    fill($this->pizza);
    $this->putJson("$this->url/rating", [...onSiteScores(1, $this->pizza), 'comment' => 'secret'])->assertOk();
    $this->travel(48)->hours();

    Sanctum::actingAs($this->mate);
    $filled = fill($this->pizza)->assertOk()->assertJsonPath('data.ratings', []);
    expect($filled->getContent())->not->toContain('secret')
        ->and(shareIn($filled, $this->mate))->toMatchArray(['filledById' => $this->mate->id])
        ->and(eatenBy($this->mate))->toBe([$this->pizza->id]);
    fill($this->pizza)->assertOk();
    fill($this->cake)->assertConflict()->assertJsonPath('code', 'meal_revealed');
    fill()->assertConflict()->assertJsonPath('code', 'meal_revealed');

    $this->putJson("$this->url/rating", onSiteScores(4, $this->pizza))->assertOk()->assertJsonCount(2, 'data.ratings');
})->with(['nothing before' => [false], 'filled by another before' => [true]]);

it('clears my own share, so that I can say I was not there', function (bool $isGuessed): void {
    $this->meal->participants()->attach($this->watcher);
    if ($isGuessed) {
        fillFor($this->watcher, $this->pizza)->assertOk();
    }
    Sanctum::actingAs($this->watcher);
    if (! $isGuessed) {
        fill($this->pizza, $this->cake)->assertOk();
    }

    $response = fill()->assertOk();
    fill()->assertOk();
    assertMatchesContract($response, 'put', '/meals/{meal}/dishes');
    expect(shareIn($response, $this->watcher))->toMatchArray(['filledById' => null, 'dishes' => []]);
    $this->deleteJson("$this->url/participation")->assertOk()->assertJsonCount(2, 'data.participants');
})->with(['filled by me' => [false], 'filled by another' => [true]]);

it('keeps a rated share, and never clears the share of another', function (): void {
    fill($this->pizza);
    $this->putJson("$this->url/rating", onSiteScores(4, $this->pizza))->assertOk();
    $response = fill()->assertConflict()->assertJsonPath('code', 'share_rated');
    assertMatchesContract($response, 'put', '/meals/{meal}/dishes');

    fillFor($this->mate, $this->pizza)->assertOk();
    fillFor($this->mate)->assertUnprocessable()->assertJsonPath('code', 'invalid_dishes');
    expect(eatenBy($this->user))->toHaveCount(1)->and(eatenBy($this->mate))->toHaveCount(1);
});
