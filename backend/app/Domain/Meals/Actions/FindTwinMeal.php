<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Meals\Data\NewMeal;
use App\Domain\Meals\Models\Meal;

/** Le même repas, ouvert depuis un autre téléphone. */
final class FindTwinMeal
{
    private const HOURS_APART = 2;

    public function handle(string $crewId, NewMeal $input): ?Meal
    {
        $eatenAt = $input->eatenAt->utc();

        return Meal::where('crew_id', $crewId)->where('place_id', $input->placeId)->where('mode', $input->mode)
            ->where('eaten_at', '>', $eatenAt->subHours(self::HOURS_APART))
            ->where('eaten_at', '<', $eatenAt->addHours(self::HOURS_APART))
            ->orderBy('id')->get()
            ->sortBy(fn (Meal $meal): int => abs($meal->eaten_at->getTimestamp() - $eatenAt->getTimestamp()))->first();
    }
}
