<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Meals\Exceptions\MealShared;
use App\Domain\Meals\Exceptions\NotMealAuthor;
use App\Domain\Meals\Models\Meal;
use App\Domain\Notifications\Models\Notification;
use App\Domain\Orders\Models\Order;
use App\Domain\Outings\Models\Outing;
use App\Domain\Photos\Actions\ErasePhotos;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

final class DeleteMeal
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindCrewMeal $findCrewMeal,
        private readonly ErasePhotos $erasePhotos,
    ) {}

    public function handle(User $user, string $mealId): void
    {
        DB::transaction(function () use ($user, $mealId): void {
            $crewId = $this->lockCurrentCrew->handle($user)->id;
            if ($this->isAlreadyDeleted($crewId, $mealId)) {
                return;
            }

            $meal = $this->findCrewMeal->handle($crewId, $mealId);
            $this->checkDeletable($meal, $user);
            // Sous le verrou malgré l'appel au service de photos : personne ne remplit sa part entre la vérification et l'effacement.
            if ($meal->photos->isNotEmpty()) {
                $this->erasePhotos->handle($meal->photos);
            }
            $this->erase($meal);
        });
    }

    private function isAlreadyDeleted(string $crewId, string $mealId): bool
    {
        return Str::isUuid($mealId)
            && DB::table('meal_deletions')->where('crew_id', $crewId)->where('meal_id', $mealId)->exists();
    }

    private function checkDeletable(Meal $meal, User $user): void
    {
        if ($meal->author_id !== $user->id) {
            throw new NotMealAuthor;
        }
        if (array_diff($meal->contributorIds(), [$user->id]) !== []) {
            throw new MealShared;
        }
    }

    private function erase(Meal $meal): void
    {
        // Les identifiants réunis aussi : leur ouverture rejouée ne doit pas recréer le repas.
        $ids = [$meal->id, ...DB::table('meal_aliases')->where('meal_id', $meal->id)->pluck('id')->all()];
        DB::table('meal_deletions')->insert(array_map(
            fn (mixed $id): array => ['meal_id' => $id, 'crew_id' => $meal->crew_id], $ids,
        ));
        // La sortie redevient prévue.
        Outing::where('meal_id', $meal->id)->update(['meal_id' => null]);
        Notification::where('subject_id', $meal->id)->delete();
        Order::where('meal_id', $meal->id)->update(['meal_id' => null]);
        $meal->delete();
    }
}
