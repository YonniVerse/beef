<?php

declare(strict_types=1);

namespace App\Domain\Notifications\Actions;

use App\Domain\Notifications\Contracts\PushSender;
use App\Domain\Notifications\Data\PushMessage;
use App\Domain\Notifications\Models\Device;
use App\Domain\Notifications\Models\Notification;

/** Appelée après la réponse : sans tâche planifiée, c'est aussi le moment de retirer les anciennes. */
final class PushNotifications
{
    public function __construct(private readonly PushSender $sender) {}

    /** @param list<Notification> $notifications une par destinataire */
    public function handle(array $notifications): void
    {
        Notification::where('occurred_at', '<', Notification::oldestKept())->delete();

        $byUser = array_column($notifications, null, 'user_id');
        $messages = Device::whereIn('user_id', array_keys($byUser))->get()->map(fn (Device $device): PushMessage => new PushMessage(
            $device->installation_id, $byUser[$device->user_id]->type, $byUser[$device->user_id]->id,
        ));

        if ($messages->isNotEmpty()) {
            Device::whereIn('installation_id', $this->sender->send(array_values($messages->all())))->delete();
        }
    }
}
