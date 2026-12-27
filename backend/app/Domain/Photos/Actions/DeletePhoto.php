<?php

declare(strict_types=1);

namespace App\Domain\Photos\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\FindCurrentCrew;
use App\Domain\Photos\Contracts\PhotoStorage;
use App\Domain\Photos\Exceptions\NotPhotoAuthor;
use App\Domain\Photos\Exceptions\PhotoNotFound;
use App\Domain\Photos\Models\Photo;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

final class DeletePhoto
{
    public function __construct(
        private readonly FindCurrentCrew $findCurrentCrew,
        private readonly PhotoStorage $storage,
    ) {}

    public function handle(User $user, string $photoId): void
    {
        $crewId = $this->findCurrentCrew->handle($user)->id;
        $photo = Str::isUuid($photoId)
            ? Photo::whereIn('meal_id', DB::table('meals')->where('crew_id', $crewId)->select('id'))->find($photoId)
            : null;

        if ($photo === null) {
            $this->acceptReplay($crewId, $photoId);

            return;
        }

        if ($photo->author_id !== $user->id) {
            throw new NotPhotoAuthor;
        }

        // Le fichier d'abord : en cas d'échec la photo reste, et la personne peut réessayer.
        $this->storage->delete($photo->public_id);
        DB::transaction(function () use ($photo, $crewId): void {
            DB::table('photo_deletions')->insertOrIgnore([
                'photo_id' => $photo->id, 'public_id' => $photo->public_id, 'crew_id' => $crewId,
            ]);
            $photo->delete();
        });
    }

    private function acceptReplay(string $crewId, string $photoId): void
    {
        $isAlreadyDeleted = Str::isUuid($photoId)
            && DB::table('photo_deletions')->where('crew_id', $crewId)->where('photo_id', $photoId)->exists();

        if (! $isAlreadyDeleted) {
            throw new PhotoNotFound;
        }
    }
}
