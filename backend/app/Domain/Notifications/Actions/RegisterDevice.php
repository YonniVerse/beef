<?php

declare(strict_types=1);

namespace App\Domain\Notifications\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Notifications\Models\Device;
use Illuminate\Support\Facades\DB;

final class RegisterDevice
{
    public function handle(User $user, int $sessionId, string $installationId): void
    {
        DB::transaction(function () use ($user, $sessionId, $installationId): void {
            // Un autre compte sur le même téléphone : l'ancienne session ne doit plus rien y recevoir.
            Device::where('installation_id', $installationId)->where('session_id', '!=', $sessionId)->delete();
            Device::updateOrCreate(['session_id' => $sessionId], ['user_id' => $user->id, 'installation_id' => $installationId]);
        });
    }
}
