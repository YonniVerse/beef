<?php

declare(strict_types=1);

namespace App\Domain\Orders\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Orders\Exceptions\OrderClosed;
use App\Domain\Orders\Models\Order;
use Carbon\CarbonImmutable;
use Illuminate\Support\Facades\DB;

final class CorrectOrder
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindCrewOrder $findCrewOrder,
    ) {}

    /** @param array{startedAt?: CarbonImmutable, stoppedAt?: CarbonImmutable|null} $changes */
    public function handle(User $user, string $orderId, array $changes): Order
    {
        return DB::transaction(function () use ($user, $orderId, $changes): Order {
            $crew = $this->lockCurrentCrew->handle($user);
            $order = $this->findCrewOrder->handle($crew->id, $orderId);
            if (! $order->isOpen()) {
                throw new OrderClosed;
            }
            $startedAt = $changes['startedAt'] ?? $order->started_at;
            $stoppedAt = array_key_exists('stoppedAt', $changes) ? $changes['stoppedAt'] : $order->stopped_at;
            Order::checkTime($startedAt);
            if ($stoppedAt !== null) {
                Order::checkTime($stoppedAt);
            }
            Order::checkInterval($startedAt, $stoppedAt);
            $attributes = [];
            if (array_key_exists('startedAt', $changes)) {
                $attributes['started_at'] = $startedAt->utc();
            }
            if (array_key_exists('stoppedAt', $changes)) {
                $attributes['is_stopped'] = true;
                $attributes['stopped_at'] = $stoppedAt?->utc();
            }
            $order->update($attributes);

            return $order;
        });
    }
}
