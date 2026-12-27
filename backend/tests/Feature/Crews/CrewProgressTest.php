<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use App\Domain\Ratings\Models\Rating;
use Illuminate\Support\Facades\DB;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate, $this->stranger] = User::factory()->count(3)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    $this->meal = mealOf($this->crew, [$this->user, $this->mate], ['mode' => 'delivery', 'proof_type' => 'photo']);
    $this->item = eat($this->meal, [$this->mate], taste: 2);
    Rating::factory()->create(['meal_id' => $this->meal->id, 'user_id' => $this->mate->id]);
    Sanctum::actingAs($this->user);
});

function progress(): array
{
    $response = test()->getJson('/api/v1/crews/current/progress')->assertOk();
    assertMatchesContract($response, 'get', '/crews/current/progress');

    return $response->json('data.places');
}

it('counts tasted dishes over the card of each place', function (): void {
    $other = MenuItem::factory()->create(['place_id' => $this->meal->place_id]);
    MenuItem::factory()->create(['place_id' => $this->meal->place_id, 'is_retired' => true]);

    [$place] = progress();

    expect($place)->toMatchArray(['placeId' => $this->meal->place_id, 'tastedCount' => 1, 'totalCount' => 2, 'visit' => 'off_site'])
        ->and(collect($place['dishes'])->firstWhere('menuItemId', $this->item->id))
        ->toMatchArray(['isTasted' => true, 'tasterIds' => [$this->mate->id]])
        ->and(collect($place['dishes'])->firstWhere('menuItemId', $other->id))
        ->toMatchArray(['isTasted' => false, 'tasterIds' => [], 'average' => null]);
});

it('leaves uncounted dishes out of the totals but still shows their taste', function (): void {
    $drink = MenuItem::factory()->create(['place_id' => $this->meal->place_id, 'category' => 'drink', 'is_counted' => false]);
    eat($this->meal, [$this->mate], $drink, 3);
    Sanctum::actingAs($this->mate);

    [$place] = progress();

    expect($place)->toMatchArray(['tastedCount' => 1, 'totalCount' => 1])
        ->and(collect($place['dishes'])->firstWhere('menuItemId', $drink->id))->toMatchArray(['isCounted' => false, 'isTasted' => true]);
});

it('keeps a retired dish that was tasted', function (): void {
    $this->item->update(['is_retired' => true]);

    expect(progress()[0])->toMatchArray(['tastedCount' => 1, 'totalCount' => 1]);
});

it('marks a place visited once the crew ate there', function (): void {
    mealOf($this->crew, [$this->user, $this->mate]);

    expect(progress()[0]['visit'])->toBe('on_site');
});

it('averages only the tastes this reader may see', function (): void {
    expect(progress()[0]['dishes'][0]['average'])->toBeNull();

    $this->travel(48)->hours();
    expect(progress()[0]['dishes'][0]['average'])->toBeNull();

    Sanctum::actingAs($this->mate);
    expect(progress()[0]['dishes'][0]['average'])->toEqual(2);
});

it('leaves a sealed taste out of the average', function (): void {
    $mine = mealOf($this->crew, [$this->user, $this->mate]);
    eat($mine, [$this->user], $this->item, 5);
    Rating::factory()->create(['meal_id' => $mine->id, 'user_id' => $this->user->id]);

    expect(progress()[0]['dishes'][0]['average'])->toEqual(5);
});

it('shows another crew the card but none of our meals', function (): void {
    crewOf($this->stranger);
    Sanctum::actingAs($this->stranger);

    [$place] = progress();

    expect($place)->toMatchArray(['tastedCount' => 0, 'visit' => null])
        ->and($place['dishes'][0])->toMatchArray(['tasterIds' => [], 'average' => null]);
});

it('runs the same queries for any number of places', function (): void {
    DB::enableQueryLog();
    progress();
    $queriesForOne = count(DB::getQueryLog());

    foreach (Place::orderByDesc('id')->limit(5)->get() as $place) {
        $meal = mealOf($this->crew, [$this->user, $this->mate], ['place_id' => $place->id]);
        eat($meal, [$this->user]);
    }
    DB::flushQueryLog();

    expect(progress())->toHaveCount(6)->and(count(DB::getQueryLog()))->toBe($queriesForOne);
});

it('needs a crew', function (): void {
    Sanctum::actingAs($this->stranger);

    $response = $this->getJson('/api/v1/crews/current/progress')->assertNotFound()->assertJsonPath('code', 'no_crew');

    assertMatchesContract($response, 'get', '/crews/current/progress');
});
