<?php

declare(strict_types=1);

namespace App\Domain\Community\Actions;

use App\Domain\Accounts\Models\User;

final class SetAddingBlocked
{
    public function handle(User $account, bool $isBlocked): void
    {
        $account->update(['is_adding_blocked' => $isBlocked]);
    }
}
