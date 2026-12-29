<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Menu\Models\MenuItem;
use Illuminate\Testing\TestResponse;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate, $this->third] = User::factory()->count(3)->create()->all();
    $this->crew = crewOf($this->user, $this->mate, $this->third);
    $this->meal = mealOf($this->crew, [$this->user, $this->mate, $this->third]);
    [$this->pizza, $this->cake] = MenuItem::factory()->count(2)->create(['place_id' => $this->meal->place_id])->all();
    $this->url = "/api/v1/meals/{$this->meal->id}";
    Sanctum::actingAs($this->user);
});

/** @param list<User>|null $companions nul : une ancienne application, qui ne connaît pas le partage */
function shareDish(User $sender, MenuItem $item, ?array $companions, array $changes = []): TestResponse
{
    Sanctum::actingAs($sender);
    $shared = $companions === null ? [] : ['sharedWith' => array_map(fn (User $user): string => $user->id, $companions)];

    return test()->putJson(test()->url.'/dishes', ['dishes' => [['menuItemId' => $item->id, ...$shared, ...$changes]]]);
}

/** @return array<string, list<string>|null> avec qui chaque personne partage ce plat, nul si elle ne l'a pas mangé */
function companionsIn(TestResponse $response, MenuItem $item): array
{
    return collect($response->assertOk()->json('data.participants'))->mapWithKeys(fn (array $person): array => [
        $person['id'] => collect($person['dishes'])->firstWhere('menuItemId', $item->id)['sharedWith'] ?? null,
    ])->all();
}

/** @return list<string> */
function idsOf(User ...$users): array
{
    return collect($users)->map(fn (User $user): string => $user->id)->sort()->values()->all();
}

it('puts one dish in front of everyone who shared it', function (): void {
    $response = shareDish($this->user, $this->pizza, [$this->mate]);

    assertMatchesContract($response, 'put', '/meals/{meal}/dishes');
    expect(companionsIn($response, $this->pizza))->toEqual([
        $this->user->id => idsOf($this->mate), $this->mate->id => idsOf($this->user), $this->third->id => null,
    ])->and(shareIn($response, $this->mate)['filledById'])->toBe($this->user->id)
        ->and(shareIn($response, $this->mate)['dishes'][0]['price'])->toBe(shareIn($response, $this->user)['dishes'][0]['price']);
});

it('gives the same answer to the same request, and to the one of the other person', function (): void {
    $first = shareDish($this->user, $this->pizza, [$this->mate]);
    $replayed = shareDish($this->user, $this->pizza, [$this->mate]);
    $mutual = shareDish($this->mate, $this->pizza, [$this->user]);

    expect($replayed->json())->toBe($first->json())
        ->and(companionsIn($mutual, $this->pizza))->toEqual(companionsIn($first, $this->pizza));
});

it('joins the dish of everyone already sharing it', function (): void {
    shareDish($this->user, $this->pizza, [$this->mate]);

    expect(companionsIn(shareDish($this->third, $this->pizza, [$this->user]), $this->pizza))->toEqual([
        $this->user->id => idsOf($this->mate, $this->third), $this->mate->id => idsOf($this->user, $this->third),
        $this->third->id => idsOf($this->user, $this->mate),
    ]);
});

it('never adds a dish to a share already confirmed', function (): void {
    shareDish($this->mate, $this->cake, []);

    expect(companionsIn(shareDish($this->user, $this->pizza, [$this->mate]), $this->pizza))->toEqual([
        $this->user->id => [], $this->mate->id => null, $this->third->id => null,
    ]);
});

it('takes back the dish added for another, unless that person confirmed it', function (bool $isConfirmed): void {
    shareDish($this->user, $this->pizza, [$this->mate, $this->third]);
    if ($isConfirmed) {
        shareDish($this->mate, $this->pizza, null);
    }

    $companions = companionsIn(shareDish($this->user, $this->pizza, [$this->third]), $this->pizza);
    expect($companions[$this->user->id])->toBe(idsOf($this->third))
        ->and($companions[$this->mate->id])->toBe($isConfirmed ? [] : null);
})->with([true, false]);

it('becomes a simple dish when one person is left', function (): void {
    shareDish($this->user, $this->pizza, [$this->mate]);

    expect(companionsIn(shareDish($this->mate, $this->cake, []), $this->pizza)[$this->user->id])->toBe([]);
});

it('keeps the sharing when an older app sends the dish again, but not with another size', function (): void {
    $this->pizza->update(['sizes' => [['label' => 'PM', 'price' => 5000], ['label' => 'GM', 'price' => 8000]]]);
    shareDish($this->user, $this->pizza, [$this->mate], ['sizeLabel' => 'GM']);

    expect(companionsIn(shareDish($this->mate, $this->pizza, null, ['sizeLabel' => 'GM']), $this->pizza)[$this->mate->id])->toBe(idsOf($this->user))
        ->and(companionsIn(shareDish($this->mate, $this->pizza, null, ['sizeLabel' => 'PM']), $this->pizza)[$this->mate->id])->toBe([]);
});

it('lets each person give their own taste', function (): void {
    shareDish($this->user, $this->pizza, [$this->mate]);
    $this->putJson("$this->url/rating", onSiteScores(5, $this->pizza))->assertOk();
    Sanctum::actingAs($this->mate);
    $response = $this->putJson("$this->url/rating", onSiteScores(2, $this->pizza))->assertOk();

    expect($response->json('data.ratings.0.tastes.0.score'))->toBe(2)
        ->and(companionsIn($response, $this->pizza)[$this->user->id])->toBe(idsOf($this->mate));
});

it('changes nothing after the reveal', function (): void {
    shareDish($this->user, $this->pizza, [$this->mate]);
    $this->travel(48)->hours();

    shareDish($this->user, $this->pizza, [$this->mate])->assertOk();
    shareDish($this->user, $this->pizza, [$this->third])->assertConflict()->assertJsonPath('code', 'meal_revealed');
});

it('opens a meal around a shared dish, and forgets a person who is not there', function (): void {
    $opening = openingOf($this->pizza, [$this->user, $this->mate], ['mode' => 'takeaway', 'participants' => [
        ['id' => $this->user->id, 'dishes' => [['menuItemId' => $this->pizza->id, 'sharedWith' => idsOf($this->mate, $this->third)]]],
        ['id' => $this->mate->id, 'dishes' => dishesSent($this->cake)],
    ]]);

    $response = $this->postJson('/api/v1/meals', $opening)->assertCreated();
    $replayed = $this->postJson('/api/v1/meals', $opening);

    assertMatchesContract($response, 'post', '/meals');
    expect(companionsIn($replayed, $this->pizza))->toEqual([
        $this->user->id => idsOf($this->mate), $this->mate->id => idsOf($this->user),
    ])->and(shareIn($replayed, $this->mate)['dishes'])->toHaveCount(2);
});
