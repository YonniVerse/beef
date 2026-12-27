<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Models\Meal;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\Schema;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate, $this->stranger] = User::factory()->count(3)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    Sanctum::actingAs($this->user);
    $this->item = MenuItem::factory()->create(['sizes' => [['label' => null, 'price' => 12000]]]);
    $this->meal = [
        'id' => (string) Str::uuid7(), 'placeId' => $this->item->place_id, 'eatenAt' => now()->subHour()->toIso8601String(),
        'mode' => 'on_site', 'proofType' => 'position', 'participantIds' => [$this->user->id, $this->mate->id],
        'dishes' => [['menuItemId' => $this->item->id, 'eaterIds' => [$this->user->id, $this->mate->id]]],
    ];
});

it('records a meal without any position', function (): void {
    $response = $this->postJson('/api/v1/meals', [...$this->meal, 'latitude' => -12.27, 'longitude' => 49.29])
        ->assertCreated()
        ->assertJsonPath('data.dishes.0.price', 12000)
        ->assertJsonPath('data.isRevealed', false)
        ->assertJsonCount(2, 'data.participants');

    assertMatchesContract($response, 'post', '/meals');
    expect(Schema::getColumnListing('meals'))->not->toContain('latitude', 'longitude')
        ->and($response->getContent())->not->toContain('latitude');
});

it('stores the date in UTC and accepts a late or slightly early one', function (string $eatenAt, string $stored): void {
    $this->travelTo('2026-06-01 12:00:00');

    $this->postJson('/api/v1/meals', [...$this->meal, 'eatenAt' => $eatenAt])->assertCreated();

    expect(Meal::sole()->eaten_at->toIso8601String())->toBe($stored);
})->with([
    ['2026-06-01T15:00:00+03:00', '2026-06-01T12:00:00+00:00'],
    ['2026-06-01T12:04:00Z', '2026-06-01T12:04:00+00:00'],
    ['2025-01-01T12:00:00.000Z', '2025-01-01T12:00:00+00:00'],
]);

it('returns the same meal when replayed, even after a participant left', function (): void {
    $this->postJson('/api/v1/meals', $this->meal);
    $this->crew->members()->where('user_id', $this->mate->id)->delete();

    $response = $this->postJson('/api/v1/meals', [...$this->meal, 'dishes' => [[...$this->meal['dishes'][0], 'price' => 1]]])->assertOk()
        ->assertJsonPath('data.dishes.0.price', 12000)
        ->assertJsonCount(1, 'data.dishes');

    assertMatchesContract($response, 'post', '/meals');
    expect(Meal::count())->toBe(1);
});

it('treats the id of another crew meal as unknown', function (): void {
    $theirs = mealOf(crewOf($this->stranger), [$this->stranger]);

    $response = $this->postJson('/api/v1/meals', [...$this->meal, 'id' => $theirs->id])
        ->assertNotFound()->assertJsonPath('code', 'meal_not_found');

    assertMatchesContract($response, 'post', '/meals');
});

it('refuses a meal that breaks a rule', function (Closure $change, string $code): void {
    $response = $this->postJson('/api/v1/meals', [...$this->meal, ...$change->call($this)])
        ->assertUnprocessable()->assertJsonPath('code', $code);

    assertMatchesContract($response, 'post', '/meals');
    expect(Meal::count())->toBe(0);
})->with([
    'one participant' => [fn (): array => ['participantIds' => [$this->user->id]], 'invalid_participants'],
    'without the author' => [fn (): array => ['participantIds' => [$this->mate->id, $this->stranger->id]], 'invalid_participants'],
    'with a stranger' => [fn (): array => ['participantIds' => [$this->user->id, $this->stranger->id]], 'invalid_participants'],
    'delivery with a position' => [fn (): array => ['mode' => 'delivery'], 'invalid_proof'],
    'delivery with a photo position' => [fn (): array => ['mode' => 'delivery', 'proofType' => 'photo_position'], 'invalid_proof'],
    'in the future' => [fn (): array => ['eatenAt' => now()->addMinutes(6)->toIso8601String()], 'meal_in_future'],
]);

it('refuses malformed input', function (array $change): void {
    $this->postJson('/api/v1/meals', [...$this->meal, ...$change])->assertUnprocessable()->assertJsonStructure(['errors']);
})->with([
    [['eatenAt' => 'tomorrow']], [['eatenAt' => '0000-12-01T12:00:00Z']], [['placeId' => 'abc']], [['placeId' => '01940000-0000-7000-8000-00000000ffff']],
    [['mode' => 'picnic']], [['dishes' => []]], [['dishes' => [['menuItemId' => 'abc', 'eaterIds' => []]]]],
]);

it('waits for a second crew member', function (): void {
    $this->crew->members()->where('user_id', $this->mate->id)->delete();

    $response = $this->postJson('/api/v1/meals', $this->meal)->assertConflict()->assertJsonPath('code', 'crew_not_ready');

    assertMatchesContract($response, 'post', '/meals');
});

it('copies the price so that the card can change later', function (): void {
    $this->postJson('/api/v1/meals', $this->meal)->assertCreated();
    $this->item->update(['sizes' => [['label' => null, 'price' => 15000]]]);

    $this->getJson("/api/v1/meals/{$this->meal['id']}")->assertJsonPath('data.dishes.0.price', 12000);
});

it('keeps the price actually paid when the phone gives it', function (): void {
    $this->meal['dishes'][0]['price'] = 9000;

    $this->postJson('/api/v1/meals', $this->meal)->assertCreated()->assertJsonPath('data.dishes.0.price', 9000);
});

it('refuses dishes that do not add up', function (Closure $dishes): void {
    $elsewhere = MenuItem::factory()->create(['place_id' => Place::orderByDesc('id')->firstOrFail()->id]);
    $change = ['dishes' => $dishes->call($this, $elsewhere->id)];

    $response = $this->postJson('/api/v1/meals', [...$this->meal, ...$change])
        ->assertUnprocessable()->assertJsonPath('code', 'invalid_dishes');

    assertMatchesContract($response, 'post', '/meals');
    expect(Meal::count())->toBe(0);
})->with([
    'a participant ate nothing' => [fn (): array => [['menuItemId' => $this->item->id, 'eaterIds' => [$this->user->id]]]],
    'eater not at the meal' => [fn (): array => [['menuItemId' => $this->item->id, 'eaterIds' => [$this->user->id, $this->mate->id, $this->stranger->id]]]],
    'card of another place' => [fn (string $id): array => [['menuItemId' => $id, 'eaterIds' => [$this->user->id, $this->mate->id]]]],
]);

it('keeps the chosen size and the price paid', function (array $sent, ?string $label, ?int $price): void {
    $this->item->update(['sizes' => [['label' => 'PM', 'price' => 5000], ['label' => 'GM', 'price' => 8000]]]);
    $this->meal['dishes'][0] = [...$this->meal['dishes'][0], ...$sent];

    $response = $this->postJson('/api/v1/meals', $this->meal)->assertCreated()
        ->assertJsonPath('data.dishes.0.sizeLabel', $label)->assertJsonPath('data.dishes.0.price', $price);
    assertMatchesContract($response, 'post', '/meals');
})->with([
    'price of the size' => [['sizeLabel' => 'GM'], 'GM', 8000],
    'price paid' => [['sizeLabel' => 'GM', 'price' => 7000], 'GM', 7000],
    'size not told' => [[], null, null],
    'size gone since' => [['sizeLabel' => '1 L'], '1 L', null],
]);
