<?php

declare(strict_types=1);

namespace App\Domain\Accounts\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Photos\Contracts\PhotoStorage;
use App\Domain\Photos\Exceptions\PhotoNotFound;
use Illuminate\Support\Facades\DB;

/** Remplace la photo choisie, ou la retire si la nouvelle est nulle. */
final class SaveProfilePhoto
{
    public function __construct(private readonly PhotoStorage $storage) {}

    public function handle(User $user, ?string $publicId): void
    {
        DB::transaction(function () use ($user, $publicId): void {
            // Deux changements simultanés se suivent, sans bloquer les écritures qui citent seulement ce compte.
            $account = User::whereNull('deleted_at')->lock('for no key update')->findOrFail($user->id);

            if ($account->photo_public_id === $publicId) {
                return;
            }
            if (DB::table('profile_photo_deletions')->where('public_id', $publicId)->exists()) {
                throw new PhotoNotFound;
            }

            $this->erase($account->photo_public_id);
            $account->update(['photo_public_id' => $publicId]);
        });

        $user->refresh();
    }

    // Le fichier d'abord : en cas d'échec la photo reste en place, et la personne peut réessayer.
    private function erase(?string $publicId): void
    {
        if ($publicId === null) {
            return;
        }

        $this->storage->delete([$publicId]);
        DB::table('profile_photo_deletions')->insert(['public_id' => $publicId]);
    }
}
