<?php

declare(strict_types=1);

namespace App\Domain\Orders\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Orders\Exceptions\OrderClosed;
use App\Domain\Orders\Models\Order;
use Carbon\CarbonImmutable;
use Illuminate\Support\Facades\DB;

final class StopOrder
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindCrewOrder $findCrewOrder,
    ) {}

    public function handle(User $user, string $orderId, ?CarbonImmutable $stoppedAt): Order
    {
        return DB::transaction(function () use ($user, $orderId, $stoppedAt): Order {
            $crew = $this->lockCurrentCrew->handle($user);
            $order = $this->findCrewOrder->handle($crew->id, $orderId);
            if (! $order->isOpen()) {
                throw new OrderClosed;
            }
            if ($order->is_stopped) {
                return $order;
            }
            if ($stoppedAt !== null) {
                Order::checkTime($stoppedAt);
            }
            Order::checkInterval($order->started_at, $stoppedAt);
            $order->update(['is_stopped' => true, 'stopped_at' => $stoppedAt?->utc()]);

            return $order;
        });
    }
}
