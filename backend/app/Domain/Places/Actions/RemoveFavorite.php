<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use App\Domain\Accounts\Models\User;
use Illuminate\Support\Facades\DB;

final class RemoveFavorite
{
    public function __construct(private readonly FindPlace $findPlace) {}

    public function handle(User $user, string $placeId): void
    {
        DB::table('favorites')->where('user_id', $user->id)
            ->where('place_id', $this->findPlace->handle($placeId)->id)->delete();
    }
}
