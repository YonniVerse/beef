<?php

declare(strict_types=1);

namespace App\Domain\Crews\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Enums\MealMode;
use App\Domain\Meals\Models\Meal;
use App\Domain\Meals\Models\MealDishEater;
use App\Domain\Menu\Models\MenuItem;
use Illuminate\Database\Eloquent\Collection;
use Illuminate\Support\Collection as BaseCollection;

/** Calculée à chaque lecture à partir des repas : rien n'est stocké. */
final class BuildCrewProgress
{
    public function __construct(private readonly FindCurrentCrew $findCurrentCrew) {}

    /** @return list<array<string, mixed>> les lieux qui ont une carte ou un repas de la bande */
    public function handle(User $reader): array
    {
        $meals = Meal::where('crew_id', $this->findCurrentCrew->handle($reader)->id)
            ->with(['participants', 'ratings', 'eatings'])->get();
        $eaten = $meals->flatMap(fn (Meal $meal) => $meal->eatings);
        $tasters = $eaten->groupBy('menu_item_id');
        $tastes = $this->visibleTastes($meals, $reader->id)->groupBy('menu_item_id');
        $items = MenuItem::where('is_retired', false)->orWhereIn('id', $eaten->pluck('menu_item_id')->unique());
        $card = [];
        // Un plat à la fois : tous les modèles ensemble épuisaient la mémoire.
        foreach ($items->orderBy('position')->orderBy('id')->cursor() as $item) {
            $card[$item->place_id][] = $this->dish($item, $tasters->get($item->id), $tastes->get($item->id));
        }
        $mealsByPlace = $meals->groupBy('place_id');
        $placeIds = collect(array_keys($card))->merge($mealsByPlace->keys())->unique()->sort();

        return array_values($placeIds
            ->map(fn (string $placeId): array => $this->place(
                $placeId,
                $mealsByPlace->get($placeId),
                collect($card[$placeId] ?? []),
            ))->all());
    }

    /**
     * @param  Collection<int, Meal>  $meals
     * @return BaseCollection<int, MealDishEater> seulement les goûts des notes que ce lecteur peut voir
     */
    private function visibleTastes(Collection $meals, string $readerId): BaseCollection
    {
        return $meals->toBase()->flatMap(function (Meal $meal) use ($readerId): array {
            $raterIds = $meal->ratingsVisibleTo($readerId)->pluck('user_id');

            return $meal->eatings->whereIn('user_id', $raterIds)->whereNotNull('taste')->all();
        });
    }

    /**
     * @param  BaseCollection<int, MealDishEater>|null  $eatings
     * @param  BaseCollection<int, MealDishEater>|null  $tastes
     * @return array<string, mixed>
     */
    private function dish(MenuItem $item, ?BaseCollection $eatings, ?BaseCollection $tastes): array
    {
        $average = $tastes?->avg('taste');

        return [
            'menuItemId' => $item->id,
            'isCounted' => $item->is_counted,
            'isTasted' => $eatings !== null,
            'tasterIds' => $eatings?->pluck('user_id')->unique()->sort()->values()->all() ?? [],
            'average' => $average === null ? null : round((float) $average, 2),
        ];
    }

    /**
     * @param  Collection<int, Meal>|null  $meals
     * @param  BaseCollection<int, array<string, mixed>>  $dishes
     * @return array<string, mixed>
     */
    private function place(string $placeId, ?Collection $meals, BaseCollection $dishes): array
    {
        $counted = $dishes->where('isCounted', true);

        return [
            'placeId' => $placeId,
            'tastedCount' => $counted->where('isTasted', true)->count(),
            'totalCount' => $counted->count(),
            'visit' => match (true) {
                $meals === null => null,
                $meals->contains('mode', MealMode::OnSite) => 'on_site',
                default => 'off_site',
            },
            'dishes' => $dishes->all(),
        ];
    }
}
