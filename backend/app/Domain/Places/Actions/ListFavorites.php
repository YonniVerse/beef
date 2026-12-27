<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use Illuminate\Database\Query\Builder;
use Illuminate\Support\Collection;
use Illuminate\Support\Facades\DB;

/** Lu depuis les membres du moment : une arrivée ou un départ change la liste sans rien écrire. */
final class ListFavorites
{
    /** @return list<array{userId: string, placeIds: list<string>}> ceux du lecteur et de sa bande, s'il en a une */
    public function handle(string $readerId, ?string $crewId): array
    {
        $favorites = DB::table('favorites')->where('user_id', $readerId)
            ->orWhereIn('user_id', fn (Builder $members) => $members->select('user_id')
                ->from('crew_members')->where('crew_id', $crewId))
            ->orderBy('user_id')->orderBy('place_id')->get(['user_id', 'place_id']);

        return array_values($favorites->groupBy('user_id')->map(fn (Collection $places, string $userId): array => [
            'userId' => $userId,
            'placeIds' => array_values($places->map(fn (object $favorite): string => $favorite->place_id)->all()),
        ])->all());
    }
}
