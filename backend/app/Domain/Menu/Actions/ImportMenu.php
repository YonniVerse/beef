<?php

declare(strict_types=1);

namespace App\Domain\Menu\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Community\Actions\RecordContribution;
use App\Domain\Menu\Data\MenuCard;
use App\Domain\Menu\Data\MenuChanges;
use App\Domain\Places\Actions\FindPlace;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;

/** Remplace la carte d'un lieu, tout ou rien. Un plat absent est retiré, jamais effacé : des repas le citent. */
final class ImportMenu
{
    public function __construct(
        private readonly FindPlace $findPlace,
        private readonly PlanMenuImport $planMenuImport,
        private readonly RecordContribution $recordContribution,
    ) {}

    public function handle(string $placeId, MenuCard $card, ?User $actor = null): MenuChanges
    {
        $place = $this->findPlace->handle($placeId);

        return DB::transaction(function () use ($place, $card, $actor): MenuChanges {
            // Le même verrou que l'ajout d'un plat : la comparaison reste vraie jusqu'à l'écriture.
            Place::whereKey($place->id)->lockForUpdate()->sole()->checkServesFood();
            $changes = $this->planMenuImport->handle($place->id, $card);

            foreach ($changes->retired as $item) {
                $item->update(['is_retired' => true]);
            }

            foreach ([...$changes->added, ...array_column($changes->changed, 'item')] as $item) {
                $item->save();
            }
            $this->recordContribution->recordImport($place->id, $actor?->id, $changes);

            return $changes;
        });
    }
}
