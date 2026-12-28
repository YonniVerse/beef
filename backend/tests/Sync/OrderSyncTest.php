<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Orders\Models\Order;
use App\Domain\Places\Models\Place;
use Illuminate\Database\QueryException;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;
use Illuminate\Testing\TestResponse;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate, $this->stranger] = User::factory()->count(3)->create();
    $this->crew = crewOf($this->user, $this->mate);
    $this->otherCrew = crewOf($this->stranger, User::factory()->create());
    $this->place = Place::factory()->create();
    Sanctum::actingAs($this->user);
});

function syncOrderInput(string $placeId): array
{
    return [
        'id' => (string) Str::uuid7(), 'placeId' => $placeId, 'mode' => 'takeaway',
        'startedAt' => now()->subMinutes(10)->toIso8601String(),
    ];
}

function syncPull(?string $cursor = null): TestResponse
{
    return test()->getJson('/api/v1/sync'.($cursor === null ? '' : '?cursor='.urlencode($cursor)))->assertOk();
}

/** @return list<TestResponse> */
function syncPullAll(): array
{
    $pages = [];
    $cursor = null;
    do {
        $pages[] = $page = syncPull($cursor);
        $cursor = $page->json('nextCursor');
    } while ($page->json('hasMore'));

    return $pages;
}

it('synchronizes only the crew orders and their removals', function (): void {
    $mine = syncOrderInput($this->place->id);
    $other = Order::factory()->create([
        'crew_id' => $this->otherCrew->id, 'place_id' => $this->place->id, 'author_id' => $this->stranger->id,
    ]);
    $this->postJson('/api/v1/orders', $mine)->assertCreated();
    $cursor = collect(syncPullAll())->last()->json('nextCursor');

    $this->deleteJson("/api/v1/orders/{$mine['id']}")->assertNoContent();
    $response = syncPull($cursor)->assertJsonPath('orders', [])
        ->assertJsonPath('deletions.orderIds', [$mine['id']]);

    expect($response->getContent())->not->toContain($other->id);
    assertMatchesContract($response, 'get', '/sync');
});

it('synchronizes a stopped and then corrected order', function (): void {
    $input = syncOrderInput($this->place->id);
    $this->postJson('/api/v1/orders', $input)->assertCreated();
    $cursor = collect(syncPullAll())->last()->json('nextCursor');
    $this->putJson("/api/v1/orders/{$input['id']}/stop", ['stoppedAt' => now()->toIso8601String()])->assertOk();

    $response = syncPull($cursor)->assertJsonPath('orders.0.id', $input['id'])
        ->assertJsonPath('orders.0.isStopped', true);
    expect($response->json('orders.0'))->not->toHaveKey('latitude')->not->toHaveKey('longitude');
});

it('hides linked orders on the first sync but announces a new link', function (): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate], ['place_id' => $this->place->id]);
    $linked = Order::factory()->create([
        'crew_id' => $this->crew->id, 'place_id' => $this->place->id, 'author_id' => $this->user->id,
        'meal_id' => $meal->id,
    ]);
    $open = Order::factory()->create([
        'crew_id' => $this->crew->id, 'place_id' => $this->place->id, 'author_id' => $this->user->id,
    ]);

    $cursor = null;
    $initialOrderIds = [];
    do {
        $initial = $this->getJson($cursor === null ? '/api/v1/sync' : '/api/v1/sync?cursor='.urlencode($cursor))->assertOk();
        $initialOrderIds = [...$initialOrderIds, ...$initial->json('orders.*.id')];
        $cursor = $initial->json('nextCursor');
    } while ($initial->json('hasMore'));
    expect($initialOrderIds)->toContain($open->id)->not->toContain($linked->id);

    $open->update(['meal_id' => $meal->id]);

    $this->getJson('/api/v1/sync?cursor='.urlencode($cursor))
        ->assertOk()->assertJsonPath('orders.0.id', $open->id);
});

it('serializes simultaneous starts with the crew lock', function (): void {
    config(['database.connections.writer' => config('database.connections.pgsql')]);
    $other = DB::connection('writer');
    $other->beginTransaction();
    $other->table('crews')->where('id', $this->crew->id)->lockForUpdate()->get();
    DB::statement("set lock_timeout = '100ms'");
    $input = syncOrderInput($this->place->id);
    $send = fn () => $this->postJson('/api/v1/orders', $input);

    $this->withoutExceptionHandling();
    expect($send)->toThrow(QueryException::class, 'lock timeout');
    $other->rollBack();
    expect($send()->isSuccessful())->toBeTrue();
    $other->disconnect();
});
