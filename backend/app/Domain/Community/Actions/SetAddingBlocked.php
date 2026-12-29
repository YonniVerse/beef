<?php

declare(strict_types=1);

namespace App\Domain\Community\Actions;

use App\Domain\Accounts\Actions\HashGoogleId;
use App\Domain\Accounts\Models\AccountDeletion;
use App\Domain\Accounts\Models\User;

final class SetAddingBlocked
{
    public function __construct(private readonly HashGoogleId $hashGoogleId) {}

    public function handle(User $account, bool $isBlocked): void
    {
        $account->update(['is_adding_blocked' => $isBlocked]);
        if (is_string($account->google_id)) {
            AccountDeletion::whereKey($this->hashGoogleId->handle($account->google_id))
                ->update(['is_adding_blocked' => $isBlocked]);
        }
    }
}
