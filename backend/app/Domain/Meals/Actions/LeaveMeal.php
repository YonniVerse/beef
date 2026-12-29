<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Exceptions\MealRevealed;
use App\Domain\Meals\Exceptions\ShareFilled;
use App\Domain\Meals\Exceptions\TooFewParticipants;
use App\Domain\Meals\Models\Meal;

/** « Je n'y étais pas » : les plats saisis par un autre pour cette personne partent avec elle. */
final class LeaveMeal
{
    public function __construct(private readonly ChangeMeal $changeMeal) {}

    public function handle(User $user, string $mealId): Meal
    {
        return $this->changeMeal->handle($user, $mealId, function (Meal $meal) use ($user): void {
            if (! $meal->participants->contains($user->id)) {
                return;
            }
            if ($meal->isRevealed()) {
                throw new MealRevealed;
            }
            if (in_array($user->id, $meal->contributorIds(), true)) {
                throw new ShareFilled;
            }
            if ($meal->participants->count() <= Meal::MINIMUM_PARTICIPANTS) {
                throw new TooFewParticipants;
            }

            $meal->participants()->detach($user->id);
            $meal->refreshWholeCrew();
        });
    }
}
