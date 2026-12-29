<?php

declare(strict_types=1);

namespace App\Domain\Accounts\Actions;

use App\Domain\Accounts\Models\AccountDeletion;
use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LeaveCrew;
use App\Domain\Photos\Actions\ErasePhotos;
use App\Domain\Photos\Models\Photo;
use Illuminate\Database\Eloquent\Collection;
use Illuminate\Support\Facades\DB;

/** La ligne reste, sans rien qui désigne la personne : les notes et les moyennes de la bande en dépendent. */
final class DeleteAccount
{
    private const FINGERPRINT_DAYS = 30;

    private const PHOTOS_PER_BATCH = 50;

    private const DEADLOCK_ATTEMPTS = 3;

    public function __construct(
        private readonly ErasePhotos $erasePhotos,
        private readonly SaveProfilePhoto $savePhoto,
        private readonly LeaveCrew $leaveCrew,
        private readonly HashGoogleId $hashGoogleId,
    ) {}

    public function handle(User $user): void
    {
        $fingerprint = is_string($user->google_id) ? $this->hashGoogleId->handle($user->google_id) : null;
        // Avant le reste : si le service de photos échoue, le compte existe encore et la demande peut être refaite.
        while (($photos = $this->nextPhotos($user))->isNotEmpty()) {
            $this->erasePhotos->handle($photos);
        }

        $this->savePhoto->handle($user, null);

        DB::transaction(function () use ($user, $fingerprint): void {
            if ($fingerprint !== null) {
                $this->forgetOldFingerprints();
                AccountDeletion::updateOrCreate(['google_id_hash' => $fingerprint], [
                    'deleted_at' => now(), 'is_adding_blocked' => $user->getAttribute('is_adding_blocked') === true,
                ]);
            }
            $this->leaveCrew->handle($user);
            DB::table('notification_mutes')->where('user_id', $user->id)->delete();
            $user->tokens()->delete();
            $user->update([
                'name' => __('accounts.former_member'), 'google_id' => null, 'email' => null, 'avatar_url' => null,
                'deleted_at' => now(),
            ]);
            // Après la mise à jour, dont le verrou arrête un ajout de favori ou de goût en cours.
            DB::table('favorites')->where('user_id', $user->id)->delete();
            DB::table('taste_answers')->where('user_id', $user->id)->delete();
            DB::table('contributions')->where('author_id', $user->id)->update(['author_id' => null]);
        }, self::DEADLOCK_ATTEMPTS);
    }

    /** Sans tâche planifiée, le ménage se fait au passage d'une autre suppression. */
    private function forgetOldFingerprints(): void
    {
        AccountDeletion::where('is_adding_blocked', false)
            ->where('deleted_at', '<', now()->subDays(self::FINGERPRINT_DAYS))->delete();
        // Les limites d'ajout ne regardent que les dernières 24 heures.
        foreach (['places', 'menu_items'] as $table) {
            DB::table($table)->whereNotNull('author_key')->where('created_at', '<', now()->subDay())
                ->update(['author_key' => null]);
        }
    }

    /** @return Collection<int, Photo> dans toutes ses bandes, anciennes comprises */
    private function nextPhotos(User $user): Collection
    {
        return Photo::where('author_id', $user->id)->orderBy('id')->limit(self::PHOTOS_PER_BATCH)->get();
    }
}
