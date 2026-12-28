<?php

declare(strict_types=1);

namespace App\Domain\Orders\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Orders\Enums\OrderMode;
use App\Domain\Orders\Exceptions\OrderNotFound;
use App\Domain\Orders\Models\Order;
use App\Domain\Places\Models\Place;
use Carbon\CarbonImmutable;
use Illuminate\Support\Facades\DB;

final class StartOrder
{
    private const MERGE_HOURS = 3;

    public function __construct(private readonly LockCurrentCrew $lockCurrentCrew) {}

    public function handle(User $author, string $orderId, string $placeId, OrderMode $mode, CarbonImmutable $startedAt): Order
    {
        return DB::transaction(function () use ($author, $orderId, $placeId, $mode, $startedAt): Order {
            $crew = $this->lockCurrentCrew->handle($author);
            $existing = Order::where('crew_id', $crew->id)->whereKey($orderId)->first();
            if ($existing !== null) {
                return $existing;
            }
            $alias = DB::table('order_aliases')->where('id', $orderId)->value('order_id');
            if (is_string($alias)) {
                return Order::where('crew_id', $crew->id)->whereKey($alias)->first() ?? throw new OrderNotFound;
            }
            if (Order::whereKey($orderId)->exists() || DB::table('order_deletions')->where('order_id', $orderId)->exists()) {
                throw new OrderNotFound;
            }

            Order::checkTime($startedAt);
            Place::lockEateryForCrew($placeId, $crew->id);
            $order = Order::where('crew_id', $crew->id)->where('place_id', $placeId)->where('mode', $mode->value)
                ->whereNull('meal_id')->orderBy('started_at')->orderBy('id')->get()
                ->first(fn (Order $candidate): bool => $candidate->started_at->diffInSeconds($startedAt, true) < self::MERGE_HOURS * 3600
                    && ($candidate->stopped_at === null || ! $startedAt->gt($candidate->stopped_at)));
            if ($order !== null) {
                if ($startedAt->lt($order->started_at)) {
                    $order->update(['started_at' => $startedAt->utc()]);
                }
                DB::table('order_aliases')->insert(['id' => $orderId, 'order_id' => $order->id]);

                return $order;
            }

            return Order::create([
                'id' => $orderId, 'crew_id' => $crew->id, 'place_id' => $placeId,
                'author_id' => $author->id, 'mode' => $mode, 'started_at' => $startedAt->utc(),
            ]);
        });
    }
}
