<?php

declare(strict_types=1);

namespace App\Domain\Notifications\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Notifications\Models\Notification;

final class MarkAllNotificationsRead
{
    /** Les UUIDv7 suivent l'ordre d'arrivée : ce qui est arrivé après la dernière notification vue reste à lire. */
    public function handle(User $user, string $lastId): void
    {
        Notification::where('user_id', $user->id)->where('id', '<=', $lastId)->whereNull('read_at')
            ->update(['read_at' => now()]);
    }
}
