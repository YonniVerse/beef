<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Models\Meal;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Orders\Models\Order;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Facades\Schema;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    $this->freezeSecond();
    [$this->user, $this->mate, $this->stranger] = User::factory()->count(3)->create();
    $this->crew = crewOf($this->user, $this->mate);
    $this->otherCrew = crewOf($this->stranger, User::factory()->create());
    $this->place = Place::factory()->create();
    Sanctum::actingAs($this->user);
});

function orderInput(string $placeId, array $changes = []): array
{
    return [
        'id' => (string) Str::uuid7(), 'placeId' => $placeId, 'mode' => 'takeaway',
        'startedAt' => now()->subMinutes(10)->toIso8601String(), ...$changes,
    ];
}

it('starts an order for a crew member with the phone id and time', function (): void {
    Sanctum::actingAs($this->mate);
    $response = $this->postJson('/api/v1/orders', orderInput($this->place->id))->assertCreated();

    $response->assertJsonPath('data.placeId', $this->place->id)
        ->assertJsonPath('data.mode', 'takeaway')->assertJsonPath('data.isStopped', false);
    expect(Order::sole()->author_id)->toBe($this->mate->id);
    assertMatchesContract($response, 'post', '/orders');
});

it('refuses a start in the future with the meal tolerance', function (): void {
    $input = orderInput($this->place->id, ['startedAt' => now()->addMinutes(6)->toIso8601String()]);

    $this->postJson('/api/v1/orders', $input)->assertUnprocessable()->assertJsonPath('code', 'order_in_future');
});

it('does not let another crew use an order id', function (): void {
    $input = orderInput($this->place->id);
    $this->postJson('/api/v1/orders', $input)->assertCreated();

    Sanctum::actingAs($this->stranger);
    $this->putJson("/api/v1/orders/{$input['id']}/stop", ['stoppedAt' => now()->toIso8601String()])
        ->assertNotFound()->assertJsonPath('code', 'order_not_found');
});

it('merges two starts and keeps both identifiers accepted', function (): void {
    $first = orderInput($this->place->id);
    $second = orderInput($this->place->id, ['mode' => 'takeaway', 'startedAt' => now()->subMinutes(5)->toIso8601String()]);

    $created = $this->postJson('/api/v1/orders', $first)->assertCreated();
    $merged = $this->postJson('/api/v1/orders', $second)->assertOk()->assertJsonPath('data.id', $first['id']);

    expect(Order::count())->toBe(1)->and($merged->json('data.startedAt'))->toBe($created->json('data.startedAt'));
    $this->putJson("/api/v1/orders/{$second['id']}/stop", ['stoppedAt' => now()->toIso8601String()])
        ->assertOk()->assertJsonPath('data.id', $first['id']);
});

it('keeps the oldest start when the newer one arrived first', function (): void {
    $newer = orderInput($this->place->id, ['startedAt' => now()->subMinutes(5)->toIso8601String()]);
    $older = orderInput($this->place->id, ['startedAt' => now()->subMinutes(10)->toIso8601String()]);

    $this->postJson('/api/v1/orders', $newer)->assertCreated();
    $this->postJson('/api/v1/orders', $older)->assertOk()->assertJsonPath('data.id', $newer['id']);

    expect(Order::sole()->started_at->toIso8601String())->toBe($older['startedAt']);
});

it('keeps the oldest start when the existing order is already stopped', function (): void {
    $newer = orderInput($this->place->id, ['startedAt' => now()->subMinutes(5)->toIso8601String()]);
    $older = orderInput($this->place->id, ['startedAt' => now()->subMinutes(10)->toIso8601String()]);

    $this->postJson('/api/v1/orders', $newer)->assertCreated();
    $this->putJson("/api/v1/orders/{$newer['id']}/stop", ['stoppedAt' => now()->toIso8601String()])->assertOk();
    $this->postJson('/api/v1/orders', $older)->assertOk()->assertJsonPath('data.id', $newer['id']);

    expect(Order::sole()->started_at->toIso8601String())->toBe($older['startedAt'])
        ->and(Order::sole()->is_stopped)->toBeTrue();
});

it('starts a new order after three hours', function (): void {
    $old = orderInput($this->place->id, ['startedAt' => now()->subHours(4)->toIso8601String()]);
    $new = orderInput($this->place->id);

    $this->postJson('/api/v1/orders', $old)->assertCreated();
    $this->postJson('/api/v1/orders', $new)->assertCreated();

    expect(Order::count())->toBe(2);
});

it('keeps apart an old start received after the one of today', function (): void {
    $today = orderInput($this->place->id);
    $old = orderInput($this->place->id, ['startedAt' => now()->subDay()->toIso8601String()]);

    $this->postJson('/api/v1/orders', $today)->assertCreated();
    $this->postJson('/api/v1/orders', $old)->assertCreated();

    expect(Order::count())->toBe(2)
        ->and(Order::findOrFail($today['id'])->started_at->equalTo($today['startedAt']))->toBeTrue();
});

it('starts a new order after a known stop', function (): void {
    $old = orderInput($this->place->id, ['startedAt' => now()->subHours(2)->toIso8601String()]);
    $new = orderInput($this->place->id);

    $this->postJson('/api/v1/orders', $old)->assertCreated();
    $this->putJson("/api/v1/orders/{$old['id']}/stop", ['stoppedAt' => now()->subHour()->toIso8601String()])->assertOk();
    $this->postJson('/api/v1/orders', $new)->assertCreated();

    expect(Order::count())->toBe(2);
});

it('replays a start without creating a second order', function (): void {
    $input = orderInput($this->place->id);
    $first = $this->postJson('/api/v1/orders', $input)->assertCreated();

    $replayed = $this->postJson('/api/v1/orders', $input)->assertOk();

    expect($replayed->json())->toBe($first->json())->and(Order::count())->toBe(1);
});

it('keeps orders with different modes apart', function (): void {
    $this->postJson('/api/v1/orders', orderInput($this->place->id))->assertCreated();
    $this->postJson('/api/v1/orders', orderInput($this->place->id, ['mode' => 'delivery']))->assertCreated();

    expect(Order::count())->toBe(2);
});

it('keeps the meal link only on orders', function (): void {
    expect(Schema::hasColumn('meals', 'order_id'))->toBeFalse()
        ->and(Schema::hasColumn('orders', 'abandoned_at'))->toBeFalse();
});

it('returns not found for a malformed order id on delete', function (): void {
    $this->deleteJson('/api/v1/orders/not-an-uuid')
        ->assertNotFound()->assertJsonPath('code', 'order_not_found');
});

it('refuses an end before the start and keeps the first end', function (): void {
    $input = orderInput($this->place->id);
    $this->postJson('/api/v1/orders', $input)->assertCreated();

    $before = now()->subMinutes(11)->toIso8601String();
    $this->putJson("/api/v1/orders/{$input['id']}/stop", ['stoppedAt' => $before])
        ->assertUnprocessable()->assertJsonPath('code', 'stop_before_start');
    $firstStop = now()->subMinute()->toIso8601String();
    $this->putJson("/api/v1/orders/{$input['id']}/stop", ['stoppedAt' => $firstStop])->assertOk();
    $this->putJson("/api/v1/orders/{$input['id']}/stop", ['stoppedAt' => now()->toIso8601String()])
        ->assertOk()->assertJsonPath('data.stoppedAt', $firstStop);
});

it('lets every member correct both times while the order is unlinked', function (): void {
    $input = orderInput($this->place->id);
    $this->postJson('/api/v1/orders', $input)->assertCreated();
    Sanctum::actingAs($this->mate);

    $startedAt = now()->subHours(2)->toIso8601String();
    $stoppedAt = now()->subHour()->toIso8601String();
    $this->patchJson("/api/v1/orders/{$input['id']}", compact('startedAt', 'stoppedAt'))
        ->assertOk()->assertJsonPath('data.startedAt', $startedAt)->assertJsonPath('data.stoppedAt', $stoppedAt);
});

it('stops an old order without inventing an unknown duration', function (): void {
    $input = orderInput($this->place->id, ['startedAt' => now()->subHours(4)->toIso8601String()]);
    $this->postJson('/api/v1/orders', $input)->assertCreated();

    $this->putJson("/api/v1/orders/{$input['id']}/stop", ['stoppedAt' => null])
        ->assertOk()->assertJsonPath('data.isStopped', true)->assertJsonPath('data.stoppedAt', null);
});

it('abandons an order and replays the abandonment', function (): void {
    $input = orderInput($this->place->id);
    $this->postJson('/api/v1/orders', $input)->assertCreated();

    $this->deleteJson("/api/v1/orders/{$input['id']}")->assertNoContent();
    $this->deleteJson("/api/v1/orders/{$input['id']}")->assertNoContent();
    expect(Order::count())->toBe(0);
});

it('links an order to a meal and frees it when the meal is deleted', function (): void {
    $input = orderInput($this->place->id, ['mode' => 'delivery']);
    $this->postJson('/api/v1/orders', $input)->assertCreated();
    $meal = [
        'id' => (string) Str::uuid7(), 'placeId' => $this->place->id, 'eatenAt' => now()->toIso8601String(),
        'mode' => 'delivery', 'proofType' => 'photo', 'orderId' => $input['id'], 'waitMinutes' => 18,
        'participants' => [['id' => $this->user->id], ['id' => $this->mate->id]],
    ];

    $this->postJson('/api/v1/meals', $meal)->assertCreated()->assertJsonPath('data.waitMinutes', 18);
    expect(Order::sole()->meal_id)->toBe($meal['id']);
    $this->deleteJson("/api/v1/meals/{$meal['id']}")->assertNoContent();
    expect(Order::sole()->meal_id)->toBeNull();
});

it('merges a meal sent for an already linked order without losing its data', function (): void {
    $item = MenuItem::factory()->create(['place_id' => $this->place->id]);
    $order = orderInput($this->place->id, ['startedAt' => now()->subHours(4)->toIso8601String(), 'mode' => 'delivery']);
    $this->postJson('/api/v1/orders', $order)->assertCreated();
    $first = [
        'id' => (string) Str::uuid7(), 'placeId' => $this->place->id, 'eatenAt' => now()->toIso8601String(),
        'mode' => 'delivery', 'proofType' => 'photo', 'orderId' => $order['id'], 'waitMinutes' => null,
        'participants' => [['id' => $this->user->id], ['id' => $this->mate->id]],
    ];
    $second = [
        ...$first, 'id' => (string) Str::uuid7(), 'waitMinutes' => 25,
        'participants' => [
            ['id' => $this->user->id, 'dishes' => [['menuItemId' => $item->id]]],
            ['id' => $this->mate->id],
        ],
    ];

    $this->postJson('/api/v1/meals', $first)->assertCreated();
    $this->postJson('/api/v1/meals', $second)->assertOk()->assertJsonPath('data.id', $first['id']);

    expect(Meal::sole()->wait_minutes)->toBe(25)
        ->and(DB::table('meal_aliases')->where('id', $second['id'])->exists())->toBeTrue()
        ->and(DB::table('meal_dish_eaters')->where('meal_id', $first['id'])->where('menu_item_id', $item->id)->exists())->toBeTrue();
});

it('records a meal without a link when its order was abandoned', function (): void {
    $order = orderInput($this->place->id);
    $this->postJson('/api/v1/orders', $order)->assertCreated();
    $this->deleteJson("/api/v1/orders/{$order['id']}")->assertNoContent();
    $meal = [
        'id' => (string) Str::uuid7(), 'placeId' => $this->place->id, 'eatenAt' => now()->toIso8601String(),
        'mode' => 'takeaway', 'proofType' => 'photo', 'orderId' => $order['id'],
        'participants' => [['id' => $this->user->id], ['id' => $this->mate->id]],
    ];

    $this->postJson('/api/v1/meals', $meal)->assertCreated();

    expect(Meal::sole()->id)->toBe($meal['id']);
});

it('links the order when the meal corrects its mode, without merging a different meal', function (): void {
    $order = orderInput($this->place->id);
    $this->postJson('/api/v1/orders', $order)->assertCreated();
    $meal = [
        'id' => (string) Str::uuid7(), 'placeId' => $this->place->id, 'eatenAt' => now()->toIso8601String(),
        'mode' => 'delivery', 'proofType' => 'photo', 'orderId' => $order['id'],
        'participants' => [['id' => $this->user->id], ['id' => $this->mate->id]],
    ];

    $this->postJson('/api/v1/meals', $meal)->assertCreated();

    expect(Meal::sole()->id)->toBe($meal['id'])->and(Order::sole()->meal_id)->toBe($meal['id']);

    $other = [...$meal, 'id' => (string) Str::uuid7(), 'placeId' => Place::factory()->create()->id];
    $this->postJson('/api/v1/meals', $other)->assertCreated();

    expect(Meal::count())->toBe(2)->and(Order::sole()->meal_id)->toBe($meal['id']);
});

it('keeps the first order when two linked meals are merged', function (): void {
    $firstOrder = orderInput($this->place->id, ['mode' => 'delivery']);
    $this->postJson('/api/v1/orders', $firstOrder)->assertCreated();
    $secondOrderId = (string) Str::uuid7();
    Order::factory()->create([
        'id' => $secondOrderId, 'crew_id' => $this->crew->id, 'place_id' => $this->place->id,
        'author_id' => $this->user->id, 'mode' => 'delivery', 'started_at' => now()->subHours(4),
    ]);
    $first = [
        'id' => (string) Str::uuid7(), 'placeId' => $this->place->id, 'eatenAt' => now()->toIso8601String(),
        'mode' => 'delivery', 'proofType' => 'photo', 'orderId' => $firstOrder['id'],
        'participants' => [['id' => $this->user->id], ['id' => $this->mate->id]],
    ];
    $second = [...$first, 'id' => (string) Str::uuid7(), 'orderId' => $secondOrderId];

    $this->postJson('/api/v1/meals', $first)->assertCreated();
    $this->postJson('/api/v1/meals', $second)->assertOk()->assertJsonPath('data.id', $first['id']);

    expect(Order::whereKey($firstOrder['id'])->value('meal_id'))->toBe($first['id'])
        ->and(Order::whereKey($secondOrderId)->value('meal_id'))->toBe($first['id']);
});

it('does not expose a position or write order details to the log', function (): void {
    Log::spy();
    $response = $this->postJson('/api/v1/orders', orderInput($this->place->id))->assertCreated();

    expect($response->json('data'))->not->toHaveKey('latitude')->not->toHaveKey('longitude');
    Log::shouldNotHaveReceived('info');
    Log::shouldNotHaveReceived('debug');
});
