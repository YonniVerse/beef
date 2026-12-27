<?php

declare(strict_types=1);

namespace App\Domain\Menu\Actions;

use App\Domain\Menu\Data\DishChange;
use App\Domain\Menu\Data\MenuCard;
use App\Domain\Menu\Data\MenuChanges;
use App\Domain\Menu\Models\MenuItem;
use Illuminate\Database\Eloquent\Collection;

/** Compare une carte entière à celle d'un lieu, sans rien écrire. */
final class PlanMenuImport
{
    public function handle(string $placeId, MenuCard $card): MenuChanges
    {
        $known = $this->knownItems($placeId);
        [$added, $changed] = [[], []];

        foreach ($card->dishes as $key => $dish) {
            $item = $known->get($key) ?? new MenuItem(['place_id' => $placeId]);
            $item->fill($dish);

            if (! $item->exists) {
                $added[] = $item;
            } elseif ($item->isDirty()) {
                $changed[] = new DishChange($item, array_intersect_key($item->getOriginal(), $item->getDirty()));
            }
        }

        $retired = $known->diffKeys($card->dishes)->where('is_retired', false);

        return new MenuChanges($added, $changed, array_values($retired->all()));
    }

    /**
     * Le plat à la carte passe avant un ancien plat retiré du même nom : `keyBy` garde le dernier.
     *
     * @return Collection<string, MenuItem>
     */
    private function knownItems(string $placeId): Collection
    {
        return MenuItem::where('place_id', $placeId)->orderByDesc('is_retired')->orderBy('id')->get()->keyBy('name_key');
    }
}
