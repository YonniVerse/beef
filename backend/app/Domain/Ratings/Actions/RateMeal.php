<?php

declare(strict_types=1);

namespace App\Domain\Ratings\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\FindCurrentCrew;
use App\Domain\Meals\Actions\FindCrewMeal;
use App\Domain\Meals\Exceptions\NotParticipant;
use App\Domain\Meals\Models\Meal;
use App\Domain\Meals\Models\MealDishEater;
use App\Domain\Notifications\Actions\NotifyMembers;
use App\Domain\Notifications\Data\CrewEvent;
use App\Domain\Notifications\Enums\NotificationType;
use App\Domain\Ratings\Exceptions\InvalidCriteria;
use App\Domain\Ratings\Exceptions\RatingLocked;
use App\Domain\Ratings\Models\Rating;
use Illuminate\Support\Facades\DB;

final class RateMeal
{
    public function __construct(
        private readonly FindCurrentCrew $findCurrentCrew,
        private readonly FindCrewMeal $findCrewMeal,
        private readonly NotifyMembers $notifyMembers,
    ) {}

    /**
     * @param  array<string, int|string|null>  $input  critères et avis
     * @param  array<string, int>  $tastes  note de goût par plat mangé
     */
    public function handle(User $user, string $mealId, array $input, array $tastes): Meal
    {
        $meal = $this->findCrewMeal->handle($this->findCurrentCrew->handle($user)->id, $mealId);

        return DB::transaction(function () use ($user, $meal, $input, $tastes): Meal {
            // Les notes d'un même repas s'écrivent une à une : aucune ne change pendant la révélation.
            $meal = Meal::lockForUpdate()->findOrFail($meal->id)->load('participants', 'ratings', 'eatings');

            if (! $meal->participants->contains($user->id)) {
                throw new NotParticipant;
            }

            $this->checkTastes($meal, $user, $tastes);
            $wasRevealed = $meal->isRevealed();
            $this->write($meal, $user, $this->scores($meal, $input), $tastes);

            if (! $wasRevealed && $meal->load('ratings')->isRevealed()) {
                $this->announceReveal($meal, $user);
            }

            return $meal->load('ratings', 'eatings');
        });
    }

    private function announceReveal(Meal $meal, User $lastRater): void
    {
        $this->notifyMembers->handle(
            new CrewEvent(NotificationType::RatingsRevealed, $meal->crew_id, $meal->id, $lastRater->id),
            array_values($meal->participants->map(fn (User $participant): string => $participant->id)->all()),
        );
    }

    /** @param array<string, int> $tastes */
    private function checkTastes(Meal $meal, User $user, array $tastes): void
    {
        $eaten = $meal->eatings->where('user_id', $user->id)->pluck('menu_item_id')->all();

        if (array_diff($eaten, array_keys($tastes)) !== [] || array_diff(array_keys($tastes), $eaten) !== []) {
            throw new InvalidCriteria;
        }
    }

    /**
     * @param  array<string, int|string|null>  $input
     * @return array<string, int|string|null>
     */
    private function scores(Meal $meal, array $input): array
    {
        $given = array_keys(array_filter(
            array_intersect_key($input, array_flip(Rating::CRITERIA)),
            fn (int|string|null $score): bool => $score !== null,
        ));
        $expected = $meal->mode->ratingCriteria();

        if (array_diff($given, $expected) !== [] || array_diff($expected, $given) !== []) {
            throw new InvalidCriteria;
        }

        return [...array_fill_keys(Rating::CRITERIA, null), 'comment' => null, ...$input];
    }

    /**
     * @param  array<string, int|string|null>  $scores
     * @param  array<string, int>  $tastes
     */
    private function write(Meal $meal, User $user, array $scores, array $tastes): void
    {
        $rating = $meal->ratings->firstWhere('user_id', $user->id)
            ?? new Rating(['meal_id' => $meal->id, 'user_id' => $user->id]);
        $rating->fill($scores);
        $changed = $meal->eatings->where('user_id', $user->id)
            ->filter(fn (MealDishEater $eating): bool => $eating->taste !== $tastes[$eating->menu_item_id]);

        // Après la révélation, seul le rejeu à l'identique passe.
        if ($rating->exists && ($rating->isDirty() || $changed->isNotEmpty()) && $meal->isRevealed()) {
            throw new RatingLocked;
        }

        $rating->save();

        foreach ($changed as $eating) {
            $meal->eatings()->where('user_id', $user->id)->where('menu_item_id', $eating->menu_item_id)
                ->update(['taste' => $tastes[$eating->menu_item_id]]);
        }
    }
}
