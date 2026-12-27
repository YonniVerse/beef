<?php

declare(strict_types=1);

namespace App\Domain\Goals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\BuildCrewProgress;
use App\Domain\Goals\Data\GoalProgress;
use App\Domain\Goals\Enums\GoalPeriod;
use App\Domain\Goals\Enums\GoalType;
use App\Domain\Goals\Models\Goal;
use App\Domain\Meals\Enums\MealMode;
use App\Domain\Meals\Models\Meal;
use Illuminate\Database\Eloquent\Collection;

/** Avancée calculée à chaque lecture à partir des repas : rien n'est stocké. */
final class MeasureGoals
{
    public function __construct(private readonly BuildCrewProgress $buildCrewProgress) {}

    /**
     * @param  Collection<int, Goal>  $goals  objectifs de la bande du lecteur
     * @return list<GoalProgress>
     */
    public function handle(User $reader, Collection $goals): array
    {
        $crewId = $goals->first()?->crew_id;
        $meals = $goals->contains('type', GoalType::OutingCount) ? $this->mealsOfYear((string) $crewId) : new Collection;
        $places = $goals->contains('type', GoalType::PlaceCard)
            ? array_column($this->buildCrewProgress->handle($reader), null, 'placeId')
            : [];

        return array_values($goals->map(function (Goal $goal) use ($meals, $places): GoalProgress {
            if ($goal->period !== null) {
                return new GoalProgress($goal, $this->countMeals($goal, $goal->period, $meals), (int) $goal->target);
            }

            $place = $places[(string) $goal->place_id] ?? ['tastedCount' => 0, 'totalCount' => 0];

            return new GoalProgress($goal, $place['tastedCount'], $place['totalCount']);
        })->all());
    }

    /** @return Collection<int, Meal> l'année contient aussi le mois en cours : une seule requête suffit */
    private function mealsOfYear(string $crewId): Collection
    {
        // Une livraison compte dans la carte d'un lieu, mais ce n'est pas une sortie.
        return Meal::where('crew_id', $crewId)->where('mode', MealMode::OnSite)->where('eaten_at', '>=', GoalPeriod::Year->startsAt()->utc())
            ->get(['id', 'eaten_at', 'is_whole_crew']);
    }

    /** @param Collection<int, Meal> $meals */
    private function countMeals(Goal $goal, GoalPeriod $period, Collection $meals): int
    {
        [$start, $end] = [$period->startsAt(), $period->endsAt()];

        return $meals->filter(fn (Meal $meal): bool => $meal->eaten_at->gte($start) && $meal->eaten_at->lt($end)
            && ($meal->is_whole_crew || ! $goal->is_whole_crew_required))->count();
    }
}
