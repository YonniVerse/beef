<?php

declare(strict_types=1);

namespace App\Domain\Accounts\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Photos\Contracts\PhotoStorage;
use App\Domain\Photos\Exceptions\InvalidPhotoProof;

final class DeclareProfilePhoto
{
    public function __construct(
        private readonly PhotoStorage $storage,
        private readonly SaveProfilePhoto $save,
    ) {}

    /** @param array{publicId: string, version: int, format: string, signature: string} $upload */
    public function handle(User $user, array $upload): void
    {
        $isProven = str_starts_with($upload['publicId'], $user->photoPublicIdPrefix())
            && $this->storage->isGenuine($upload['publicId'], $upload['version'], $upload['signature']);

        $isProven ? $this->save->handle($user, $upload['publicId']) : throw new InvalidPhotoProof;
    }
}
