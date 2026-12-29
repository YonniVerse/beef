<?php

declare(strict_types=1);

namespace App\Domain\Accounts\Actions;

final class HashGoogleId
{
    public function handle(string $googleId): string
    {
        return hash_hmac('sha256', $googleId, (string) config('app.key'));
    }
}
