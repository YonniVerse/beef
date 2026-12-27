<?php

declare(strict_types=1);

namespace App\Domain\Ratings\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\FindCurrentCrew;
use App\Domain\Meals\Actions\FindCrewMeal;
use App\Domain\Meals\Models\Meal;
use App\Domain\Ratings\Exceptions\InvalidCriteria;
use App\Domain\Ratings\Exceptions\NotParticipant;
use App\Domain\Ratings\Exceptions\RatingLocked;
use App\Domain\Ratings\Models\Rating;
use Illuminate\Support\Facades\DB;

final class RateMeal
{
    public function __construct(
        private readonly FindCurrentCrew $findCurrentCrew,
        private readonly FindCrewMeal $findCrewMeal,
    ) {}

    /** @param array<string, int|string|null> $input critères et avis */
    public function handle(User $user, string $mealId, array $input): Meal
    {
        $meal = $this->findCrewMeal->handle($this->findCurrentCrew->handle($user)->id, $mealId);

        return DB::transaction(function () use ($user, $meal, $input): Meal {
            // Les notes d'un même repas s'écrivent une à une : aucune ne change pendant la révélation.
            $meal = Meal::lockForUpdate()->findOrFail($meal->id)->load('participants', 'ratings');

            if (! $meal->participants->contains($user->id)) {
                throw new NotParticipant;
            }

            $this->write($meal, $user, $this->scores($meal, $input));

            return $meal->load('ratings');
        });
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

    /** @param array<string, int|string|null> $scores */
    private function write(Meal $meal, User $user, array $scores): void
    {
        $rating = $meal->ratings->firstWhere('user_id', $user->id)
            ?? new Rating(['meal_id' => $meal->id, 'user_id' => $user->id]);
        $rating->fill($scores);

        // Après la révélation, seul le rejeu à l'identique passe.
        if ($rating->exists && $rating->isDirty() && $meal->isRevealed()) {
            throw new RatingLocked;
        }

        $rating->save();
    }
}
