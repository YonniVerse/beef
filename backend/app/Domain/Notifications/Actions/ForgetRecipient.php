<?php

declare(strict_types=1);

namespace App\Domain\Notifications\Actions;

use App\Domain\Notifications\Models\Device;
use App\Domain\Notifications\Models\Notification;

final class ForgetRecipient
{
    /** Hors de la bande, plus rien à recevoir. Le téléphone s'enregistre de nouveau en rejoignant une bande. */
    public function handle(string $userId): void
    {
        Device::where('user_id', $userId)->delete();
        Notification::where('user_id', $userId)->delete();
    }
}
