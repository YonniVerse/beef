<?php

declare(strict_types=1);

namespace App\Domain\Ratings\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Actions\ChangeMeal;
use App\Domain\Meals\Exceptions\NoDishes;
use App\Domain\Meals\Models\Meal;
use App\Domain\Meals\Models\MealDishEater;
use App\Domain\Ratings\Exceptions\InvalidCriteria;
use App\Domain\Ratings\Exceptions\RatingLocked;
use App\Domain\Ratings\Models\Rating;

final class RateMeal
{
    public function __construct(private readonly ChangeMeal $changeMeal) {}

    /**
     * @param  array<string, int|string|null>  $input  critères et avis
     * @param  array<string, int>  $tastes  note de goût par plat mangé
     */
    public function handle(User $user, string $mealId, array $input, array $tastes): Meal
    {
        return $this->changeMeal->handle($user, $mealId, function (Meal $meal) use ($user, $input, $tastes): void {
            $meal->checkParticipant($user->id);
            $this->checkTastes($meal, $user, $tastes);
            $this->write($meal, $user, $this->scores($meal, $input), $tastes);
            // Noter des plats saisis par un autre les confirme.
            $meal->markFilled($user->id, $user->id);
        });
    }

    /** @param array<string, int> $tastes */
    private function checkTastes(Meal $meal, User $user, array $tastes): void
    {
        $eaten = $meal->eatings->where('user_id', $user->id)->pluck('menu_item_id')->all();
        if ($eaten === []) {
            throw new NoDishes;
        }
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

        // Après la révélation, seul le rejeu à l'identique passe, sauf pour finir une note incomplète : elle n'a rien laissé voir.
        $isFinal = $meal->isRevealed() && $meal->completeRatings()->contains('user_id', $user->id);
        if ($isFinal && ($rating->isDirty() || $changed->isNotEmpty())) {
            throw new RatingLocked;
        }

        $rating->save();

        foreach ($changed as $eating) {
            $meal->eatings()->where('user_id', $user->id)->where('menu_item_id', $eating->menu_item_id)
                ->update(['taste' => $tastes[$eating->menu_item_id]]);
        }
    }
}
