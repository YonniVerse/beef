<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Models\Meal;
use App\Domain\Menu\Models\MenuItem;
use Illuminate\Database\QueryException;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate, $this->watcher, $this->stranger] = User::factory()->count(4)->create()->all();
    $this->crew = crewOf($this->user, $this->mate, $this->watcher);
    Sanctum::actingAs($this->user);
});

function offSiteMeal(string $mode, string $proofType, array $extras = []): array
{
    $item = MenuItem::first() ?? MenuItem::factory()->create();
    $ids = [test()->user->id, test()->mate->id];

    return [
        'id' => (string) Str::uuid7(), 'placeId' => $item->place_id, 'eatenAt' => now()->subHour()->toIso8601String(),
        'mode' => $mode, 'proofType' => $proofType, 'participantIds' => $ids,
        'dishes' => [['menuItemId' => $item->id, 'eaterIds' => $ids]], ...$extras,
    ];
}

it('accepts any proof for a takeaway meal', function (string $proofType): void {
    $response = $this->postJson('/api/v1/meals', offSiteMeal('takeaway', $proofType))->assertCreated()
        ->assertJsonPath('data.mode', 'takeaway')->assertJsonPath('data.waitMinutes', null);
    assertMatchesContract($response, 'post', '/meals');
})->with(['position', 'photo_position', 'photo']);

it('records the wait and the fees', function (string $mode, array $extras): void {
    $response = $this->postJson('/api/v1/meals', offSiteMeal($mode, 'photo', $extras))->assertCreated();
    assertMatchesContract($response, 'post', '/meals');

    expect($response->json('data'))->toMatchArray(['waitMinutes' => null, 'packagingFee' => null, 'deliveryFee' => null, 'eatenAtPlaceId' => null, ...$extras]);
})->with([
    'takeaway' => ['takeaway', ['waitMinutes' => 0, 'packagingFee' => 1000]],
    'delivery' => ['delivery', ['waitMinutes' => 600, 'packagingFee' => 1000, 'deliveryFee' => 3000]],
    'partial' => ['delivery', ['deliveryFee' => 0]],
]);

it('refuses a field that the mode does not have', function (string $mode, array $extras): void {
    $response = $this->postJson('/api/v1/meals', offSiteMeal($mode, 'photo', $extras))
        ->assertUnprocessable()->assertJsonPath('code', 'invalid_extras');
    assertMatchesContract($response, 'post', '/meals');

    $meal = mealOf($this->crew, [$this->user, $this->mate], ['mode' => $mode, 'proof_type' => 'photo']);
    $response = $this->patchJson("/api/v1/meals/{$meal->id}", $extras)
        ->assertUnprocessable()->assertJsonPath('code', 'invalid_extras');
    assertMatchesContract($response, 'patch', '/meals/{meal}');
    expect(Meal::count())->toBe(1);
})->with([
    'wait on site' => ['on_site', ['waitMinutes' => 0]],
    'packaging on site' => ['on_site', ['packagingFee' => 500]],
    'delivery fee on site' => ['on_site', ['deliveryFee' => 500]],
    'delivery fee for takeaway' => ['takeaway', ['deliveryFee' => 500]],
]);

it('refuses malformed extras', function (array $extras): void {
    $this->postJson('/api/v1/meals', offSiteMeal('delivery', 'photo', $extras))->assertUnprocessable()->assertJsonStructure(['errors']);

    $meal = mealOf($this->crew, [$this->user, $this->mate], ['mode' => 'delivery', 'proof_type' => 'photo']);
    $response = $this->patchJson("/api/v1/meals/{$meal->id}", $extras)->assertUnprocessable()->assertJsonStructure(['errors']);
    assertMatchesContract($response, 'patch', '/meals/{meal}');
})->with([
    [['waitMinutes' => -1]], [['waitMinutes' => 601]], [['waitMinutes' => '20']],
    [['packagingFee' => -1]], [['deliveryFee' => 1.5]], [['deliveryFee' => 100000001]],
]);

it('lets a participant correct only the fields sent', function (): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate], [
        'mode' => 'delivery', 'proof_type' => 'photo', 'wait_minutes' => 20, 'packaging_fee' => 500, 'delivery_fee' => 2000,
    ]);
    Sanctum::actingAs($this->mate);

    $response = $this->patchJson("/api/v1/meals/{$meal->id}", ['waitMinutes' => 35, 'deliveryFee' => null, 'mode' => 'on_site'])->assertOk();
    assertMatchesContract($response, 'patch', '/meals/{meal}');
    expect($response->json('data'))
        ->toMatchArray(['mode' => 'delivery', 'waitMinutes' => 35, 'packagingFee' => 500, 'deliveryFee' => null]);
});

it('lets only participants of my crew correct a meal', function (): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate], ['mode' => 'takeaway']);
    $url = "/api/v1/meals/{$meal->id}";

    Sanctum::actingAs($this->watcher);
    $response = $this->patchJson($url, ['waitMinutes' => 5])->assertForbidden()->assertJsonPath('code', 'not_a_participant');
    assertMatchesContract($response, 'patch', '/meals/{meal}');

    crewOf($this->stranger);
    Sanctum::actingAs($this->stranger);
    $response = $this->patchJson($url, ['waitMinutes' => 5])->assertNotFound()->assertJsonPath('code', 'meal_not_found');
    assertMatchesContract($response, 'patch', '/meals/{meal}');

    app('auth')->forgetGuards();
    assertMatchesContract($this->patchJson($url, ['waitMinutes' => 5])->assertUnauthorized(), 'patch', '/meals/{meal}');
    expect($meal->fresh()->wait_minutes)->toBeNull();
});

it('shows the wait and the fees before the reveal, but not the service', function (): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate], ['mode' => 'takeaway', 'wait_minutes' => 15, 'packaging_fee' => 700]);
    $this->putJson("/api/v1/meals/{$meal->id}/rating", ['tastes' => [], 'quantity' => 2, 'price' => 3, 'service' => 1])->assertOk()
        ->assertJsonPath('data.ratings.0.service', 1);

    Sanctum::actingAs($this->watcher);
    $sealed = $this->getJson("/api/v1/meals/{$meal->id}")->assertOk()->assertJsonPath('data.waitMinutes', 15)
        ->assertJsonPath('data.packagingFee', 700)->assertJsonPath('data.ratings', []);
    expect($sealed->getContent())->not->toContain('service');
});

it('keeps the rules in the database too', function (array $attributes): void {
    expect(fn () => mealOf($this->crew, [$this->user, $this->mate], $attributes))->toThrow(QueryException::class, 'meals_check');
})->with([
    'wait on site' => [['wait_minutes' => 5]],
    'delivery fee for takeaway' => [['mode' => 'takeaway', 'delivery_fee' => 5]],
    'position for a delivery' => [['mode' => 'delivery']],
    'wait too long' => [['mode' => 'takeaway', 'wait_minutes' => 601]],
]);
