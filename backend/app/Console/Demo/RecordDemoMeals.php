<?php

declare(strict_types=1);

namespace App\Console\Demo;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use App\Domain\Meals\Actions\RecordMeal;
use App\Domain\Meals\Data\DishChoice;
use App\Domain\Meals\Data\NewMeal;
use App\Domain\Meals\Enums\MealMode;
use App\Domain\Meals\Enums\ProofType;
use App\Domain\Meals\Models\Meal;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use App\Domain\Ratings\Actions\RateMeal;
use Carbon\CarbonImmutable;
use Illuminate\Database\Eloquent\Builder;
use Illuminate\Support\Str;

final class RecordDemoMeals
{
    /** Taste scores by position of the dish. Everyone eats the first one, and Dina disagrees. */
    private const SCORES = ['ana' => [0 => 5, 1 => 4], 'ben' => [0 => 4, 2 => 3], 'chloe' => [0 => 4, 1 => 2], 'dina' => [0 => 2]];

    private const CRITERIA = ['quantity' => 4, 'price' => 3, 'ambiance' => 4, 'welcome' => 5];

    public function __construct(private readonly RecordMeal $recordMeal, private readonly RateMeal $rateMeal) {}

    /** @param array<string, User> $friends */
    public function handle(Crew $crew, array $friends): void
    {
        if (Meal::where('crew_id', $crew->id)->doesntExist()) {
            $this->record($friends, 'Su e Giù', CarbonImmutable::now()->subDays(6), array_keys($friends));
        }

        if (! $this->isWaitingFor($friends['ana'], $crew)) {
            // Ana is the last one to rate: her rating plays the reveal.
            $this->record($friends, 'K-Bar Grill', $this->freeTime($crew, 'K-Bar Grill'), ['ben', 'chloe', 'dina']);
        }
    }

    private function isWaitingFor(User $user, Crew $crew): bool
    {
        return Meal::where('crew_id', $crew->id)
            ->whereHas('participants', fn (Builder $query) => $query->whereKey($user->id))
            ->whereDoesntHave('ratings', fn (Builder $query) => $query->where('user_id', $user->id))->exists();
    }

    /** Two meals close in time at the same place would be merged, so a new one goes before the oldest. */
    private function freeTime(Crew $crew, string $placeName): CarbonImmutable
    {
        $oldest = Meal::where('crew_id', $crew->id)->where('place_id', $this->findPlace($placeName)->id)->min('eaten_at');

        return is_string($oldest) ? CarbonImmutable::parse($oldest)->subDay() : CarbonImmutable::now()->subHours(3);
    }

    /**
     * @param  array<string, User>  $friends
     * @param  list<string>  $raters
     */
    private function record(array $friends, string $placeName, CarbonImmutable $eatenAt, array $raters): void
    {
        $place = $this->findPlace($placeName);
        $dishIds = MenuItem::where('place_id', $place->id)->where('is_retired', false)->whereIn('category', ['main', 'pizza'])
            ->orderBy('position')->orderBy('id')->limit(3)->pluck('id')->all();
        $tastes = [];
        $shares = [];
        foreach ($friends as $key => $friend) {
            foreach (self::SCORES[$key] as $position => $score) {
                $tastes[$key][$dishIds[$position]] = $score;
                $shares[$friend->id][] = new DishChoice($dishIds[$position]);
            }
        }

        $meal = $this->recordMeal->handle($friends['ben'], new NewMeal(
            (string) Str::uuid7(), $place->id, $eatenAt, MealMode::OnSite, ProofType::Position, $shares, [],
        ));
        foreach ($raters as $key) {
            $this->rateMeal->handle($friends[$key], $meal->id, self::CRITERIA, $tastes[$key]);
        }
    }

    private function findPlace(string $name): Place
    {
        return Place::where('name', $name)->firstOrFail();
    }
}
