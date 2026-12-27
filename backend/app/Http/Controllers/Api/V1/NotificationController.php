<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Domain\Accounts\Models\User;
use App\Domain\Notifications\Actions\MarkAllNotificationsRead;
use App\Domain\Notifications\Actions\MarkNotificationRead;
use App\Domain\Notifications\Actions\RegisterDevice;
use App\Http\Controllers\Controller;
use App\Http\Requests\MarkAllNotificationsReadRequest;
use App\Http\Requests\RegisterDeviceRequest;
use Illuminate\Container\Attributes\CurrentUser;
use Illuminate\Http\Response;
use Laravel\Sanctum\PersonalAccessToken;

// La lecture passe par la synchronisation.
final class NotificationController extends Controller
{
    public function read(string $notification, MarkNotificationRead $markRead, #[CurrentUser] User $user): Response
    {
        $markRead->handle($user, $notification);

        return response()->noContent();
    }

    public function readAll(MarkAllNotificationsReadRequest $request, MarkAllNotificationsRead $markAll, #[CurrentUser] User $user): Response
    {
        $markAll->handle($user, $request->string('lastId')->lower()->toString());

        return response()->noContent();
    }

    public function registerDevice(RegisterDeviceRequest $request, RegisterDevice $register, #[CurrentUser] User $user): Response
    {
        /** @var PersonalAccessToken $session */
        $session = $user->currentAccessToken();
        $register->handle($user, $session->id, $request->string('installationId')->toString());

        return response()->noContent();
    }
}
