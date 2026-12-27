<?php

declare(strict_types=1);

namespace App\Domain\Notifications\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Notifications\Exceptions\NotificationNotFound;
use App\Domain\Notifications\Models\Notification;
use Illuminate\Support\Str;

final class MarkNotificationRead
{
    public function handle(User $user, string $notificationId): void
    {
        $notification = Str::isUuid($notificationId)
            ? Notification::where('user_id', $user->id)->find($notificationId)
            : null;

        if ($notification === null) {
            throw new NotificationNotFound;
        }

        $notification->update(['read_at' => $notification->read_at ?? now()]);
    }
}
