<?php

declare(strict_types=1);

namespace App\Domain\Orders\Actions;

use App\Domain\Orders\Exceptions\OrderNotFound;
use App\Domain\Orders\Models\Order;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

final class FindCrewOrder
{
    public function handle(string $crewId, string $orderId): Order
    {
        if (! Str::isUuid($orderId)) {
            throw new OrderNotFound;
        }

        $order = Order::where('crew_id', $crewId)->where(fn ($query) => $query->whereKey($orderId)
            ->orWhereIn('id', DB::table('order_aliases')->where('id', $orderId)->select('order_id')))
            ->first();

        return $order ?? throw new OrderNotFound;
    }
}
