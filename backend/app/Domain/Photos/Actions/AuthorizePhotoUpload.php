<?php

declare(strict_types=1);

namespace App\Domain\Photos\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Photos\Contracts\PhotoStorage;
use App\Domain\Photos\Exceptions\PhotoLimitReached;
use App\Domain\Photos\Models\Photo;
use Illuminate\Support\Str;

final class AuthorizePhotoUpload
{
    public function __construct(
        private readonly FindMealAsParticipant $findMeal,
        private readonly PhotoStorage $storage,
    ) {}

    /** @return array{uploadUrl: string, fields: array<string, string>, expiresAt: string} */
    public function handle(User $user, string $mealId): array
    {
        $meal = $this->findMeal->handle($user, $mealId);

        if ($meal->photos()->count() >= Photo::MAXIMUM_PER_MEAL) {
            throw new PhotoLimitReached;
        }

        return $this->storage->authorizeUpload(Photo::publicIdPrefix($meal->id, $user->id).Str::random(32));
    }
}
