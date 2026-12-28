<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Domain\Accounts\Models\User;
use App\Domain\Photos\Contracts\PhotoStorage;

/** La photo choisie dans l'application. Celle de Google n'est jamais montrée : la personne ne l'a pas décidé. */
final class ProfilePhotoUrl
{
    public static function of(User $user): ?string
    {
        return $user->photo_public_id === null ? null : app(PhotoStorage::class)->thumbnailUrl($user->photo_public_id);
    }
}
