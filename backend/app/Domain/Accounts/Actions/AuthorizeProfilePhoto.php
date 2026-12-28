<?php

declare(strict_types=1);

namespace App\Domain\Accounts\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Photos\Contracts\PhotoStorage;
use Illuminate\Support\Str;

final class AuthorizeProfilePhoto
{
    public function __construct(private readonly PhotoStorage $storage) {}

    /** @return array{uploadUrl: string, fields: array<string, string>, expiresAt: string} */
    public function handle(User $user): array
    {
        return $this->storage->authorizeSquareUpload($user->photoPublicIdPrefix().Str::random(32));
    }
}
