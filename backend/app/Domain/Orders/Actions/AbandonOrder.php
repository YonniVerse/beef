<?php

declare(strict_types=1);

namespace App\Domain\Orders\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Orders\Exceptions\OrderClosed;
use App\Domain\Orders\Exceptions\OrderNotFound;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

final class AbandonOrder
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindCrewOrder $findCrewOrder,
    ) {}

    public function handle(User $user, string $orderId): void
    {
        DB::transaction(function () use ($user, $orderId): void {
            $crew = $this->lockCurrentCrew->handle($user);
            if (! Str::isUuid($orderId)) {
                throw new OrderNotFound;
            }
            if (DB::table('order_deletions')->where('crew_id', $crew->id)->where('order_id', $orderId)->exists()) {
                return;
            }
            $order = $this->findCrewOrder->handle($crew->id, $orderId);
            if (! $order->isOpen()) {
                throw new OrderClosed;
            }
            $ids = [$order->id, ...DB::table('order_aliases')->where('order_id', $order->id)->pluck('id')->all()];
            DB::table('order_deletions')->insertOrIgnore(array_map(
                fn (mixed $id): array => ['order_id' => $id, 'crew_id' => $order->crew_id], $ids,
            ));
            $order->delete();
        });
    }
}
