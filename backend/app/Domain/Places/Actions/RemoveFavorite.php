<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use Illuminate\Support\Facades\DB;

final class RemoveFavorite
{
    public function __construct(private readonly FindPlaceForCrew $findPlaceForCrew) {}

    public function handle(User $user, string $placeId): void
    {
        $crewId = CrewMember::where('user_id', $user->id)->value('crew_id');
        $place = $this->findPlaceForCrew->handle($placeId, is_string($crewId) ? $crewId : null);

        DB::table('favorites')->where('user_id', $user->id)->where('place_id', $place->id)->delete();
    }
}
