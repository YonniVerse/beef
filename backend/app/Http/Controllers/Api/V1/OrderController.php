<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Domain\Accounts\Models\User;
use App\Domain\Orders\Actions\AbandonOrder;
use App\Domain\Orders\Actions\CorrectOrder;
use App\Domain\Orders\Actions\StartOrder;
use App\Domain\Orders\Actions\StopOrder;
use App\Http\Controllers\Controller;
use App\Http\Requests\CorrectOrderRequest;
use App\Http\Requests\StartOrderRequest;
use App\Http\Requests\StopOrderRequest;
use App\Http\Resources\OrderResource;
use Illuminate\Container\Attributes\CurrentUser;
use Illuminate\Http\Response;

final class OrderController extends Controller
{
    public function store(StartOrderRequest $request, StartOrder $start, #[CurrentUser] User $user): OrderResource
    {
        $details = $request->details();

        return OrderResource::make($start->handle($user, $details['id'], $details['placeId'], $details['mode'], $details['startedAt']));
    }

    public function stop(StopOrderRequest $request, string $order, StopOrder $stop, #[CurrentUser] User $user): OrderResource
    {
        return OrderResource::make($stop->handle($user, $order, $request->stoppedAt()));
    }

    public function update(CorrectOrderRequest $request, string $order, CorrectOrder $correct, #[CurrentUser] User $user): OrderResource
    {
        return OrderResource::make($correct->handle($user, $order, $request->changes()));
    }

    public function destroy(string $order, AbandonOrder $abandon, #[CurrentUser] User $user): Response
    {
        $abandon->handle($user, $order);

        return response()->noContent();
    }
}
