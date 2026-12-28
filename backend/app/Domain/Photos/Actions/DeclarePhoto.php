<?php

declare(strict_types=1);

namespace App\Domain\Photos\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Meals\Models\Meal;
use App\Domain\Notifications\Actions\NotifyMembers;
use App\Domain\Notifications\Data\CrewEvent;
use App\Domain\Notifications\Enums\NotificationType;
use App\Domain\Photos\Contracts\PhotoStorage;
use App\Domain\Photos\Exceptions\InvalidPhotoProof;
use App\Domain\Photos\Exceptions\PhotoLimitReached;
use App\Domain\Photos\Exceptions\PhotoNotFound;
use App\Domain\Photos\Models\Photo;
use Illuminate\Support\Facades\DB;

final class DeclarePhoto
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindMealAsParticipant $findMeal,
        private readonly PhotoStorage $storage,
        private readonly NotifyMembers $notifyMembers,
    ) {}

    /** @param array{publicId: string, version: int, format: string, signature: string} $upload */
    public function handle(User $user, string $mealId, array $upload): Photo
    {
        return DB::transaction(function () use ($user, $mealId, $upload): Photo {
            // Le verrou rend le compte des photos exact, et le repas ne peut pas être supprimé entre-temps.
            $this->lockCurrentCrew->handle($user);
            $meal = $this->findMeal->handle($user, $mealId);
            $isProven = str_starts_with($upload['publicId'], Photo::publicIdPrefix($meal->id, $user->id))
                && $this->storage->isGenuine($upload['publicId'], $upload['version'], $upload['signature']);

            return $isProven ? $this->record($meal, $user, $upload) : throw new InvalidPhotoProof;
        });
    }

    /** @param array{publicId: string, version: int, format: string, signature: string} $upload */
    private function record(Meal $meal, User $user, array $upload): Photo
    {
        $existing = $meal->photos()->where('public_id', $upload['publicId'])->first();

        if ($existing !== null) {
            return $existing;
        }

        // La preuve reste valable après la suppression : un envoi rejoué ne doit pas la ressusciter.
        if (DB::table('photo_deletions')->where('public_id', $upload['publicId'])->exists()) {
            throw new PhotoNotFound;
        }

        if ($meal->photos()->count() >= Photo::MAXIMUM_PER_MEAL) {
            throw new PhotoLimitReached;
        }

        $photo = Photo::create([
            'meal_id' => $meal->id,
            'author_id' => $user->id,
            'public_id' => $upload['publicId'],
            'version' => $upload['version'],
            'format' => $upload['format'],
        ]);
        $this->notifyMembers->handle(new CrewEvent(NotificationType::PhotosAdded, $meal->crew_id, $meal->id, $user->id));

        return $photo;
    }
}
