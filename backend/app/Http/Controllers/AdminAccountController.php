<?php

declare(strict_types=1);

namespace App\Http\Controllers;

use App\Domain\Accounts\Actions\RevokeUserSessions;
use App\Domain\Accounts\Models\User;
use Illuminate\Http\RedirectResponse;

final class AdminAccountController extends Controller
{
    public function disconnect(string $user, RevokeUserSessions $revoke): RedirectResponse
    {
        $account = User::query()->findOrFail($user);
        $revoke->handle($account);

        return back()->with('success', 'Téléphones déconnectés.');
    }
}
