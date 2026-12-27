<?php

declare(strict_types=1);

namespace App\Domain\Notifications\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Notifications\Enums\NotificationTopic;
use Illuminate\Support\Facades\DB;

final class SwitchTopic
{
    public function handle(User $user, NotificationTopic $topic, bool $isEnabled): void
    {
        $mute = ['user_id' => $user->id, 'topic' => $topic->value];

        $isEnabled
            ? DB::table('notification_mutes')->where($mute)->delete()
            : DB::table('notification_mutes')->insertOrIgnore($mute);
    }
}
