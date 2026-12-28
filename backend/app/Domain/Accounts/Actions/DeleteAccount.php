<?php

declare(strict_types=1);

namespace App\Domain\Accounts\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LeaveCrew;
use App\Domain\Photos\Actions\ErasePhotos;
use App\Domain\Photos\Models\Photo;
use Illuminate\Database\Eloquent\Collection;
use Illuminate\Support\Facades\DB;

/** La ligne reste, sans rien qui désigne la personne : les notes et les moyennes de la bande en dépendent. */
final class DeleteAccount
{
    private const PHOTOS_PER_BATCH = 50;

    private const DEADLOCK_ATTEMPTS = 3;

    public function __construct(
        private readonly ErasePhotos $erasePhotos,
        private readonly SaveProfilePhoto $savePhoto,
        private readonly LeaveCrew $leaveCrew,
    ) {}

    public function handle(User $user): void
    {
        // Avant le reste : si le service de photos échoue, le compte existe encore et la demande peut être refaite.
        while (($photos = $this->nextPhotos($user))->isNotEmpty()) {
            $this->erasePhotos->handle($photos);
        }

        $this->savePhoto->handle($user, null);

        DB::transaction(function () use ($user): void {
            $this->leaveCrew->handle($user);
            DB::table('notification_mutes')->where('user_id', $user->id)->delete();
            $user->tokens()->delete();
            $user->update([
                'name' => __('accounts.former_member'), 'google_id' => null, 'email' => null, 'avatar_url' => null,
                'deleted_at' => now(),
            ]);
            // Après la mise à jour, dont le verrou arrête un ajout de favori en cours.
            DB::table('favorites')->where('user_id', $user->id)->delete();
            DB::table('contributions')->where('author_id', $user->id)->update(['author_id' => null]);
        }, self::DEADLOCK_ATTEMPTS);
    }

    /** @return Collection<int, Photo> dans toutes ses bandes, anciennes comprises */
    private function nextPhotos(User $user): Collection
    {
        return Photo::where('author_id', $user->id)->orderBy('id')->limit(self::PHOTOS_PER_BATCH)->get();
    }
}
