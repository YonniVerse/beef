<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Places\Exceptions\FavoriteLimitReached;
use App\Domain\Places\Models\Place;
use Illuminate\Auth\AuthenticationException;
use Illuminate\Support\Facades\DB;

final class AddFavorite
{
    private const MAXIMUM = 200;

    public function __construct(private readonly FindPlace $findPlace) {}

    public function handle(User $user, string $placeId): void
    {
        $favorite = ['user_id' => $user->id, 'place_id' => $this->findPlace->handle($placeId)->id];

        DB::transaction(function () use ($user, $favorite): void {
            // Le verrou tient le plafond, et le compte a pu être supprimé depuis l'authentification.
            User::whereNull('deleted_at')->lockForUpdate()->find($user->id) ?? throw new AuthenticationException;
            Place::lockEatery($favorite['place_id']);

            if (DB::table('favorites')->where($favorite)->exists()) {
                return;
            }
            if (DB::table('favorites')->where('user_id', $user->id)->count() >= self::MAXIMUM) {
                throw new FavoriteLimitReached;
            }

            DB::table('favorites')->insert($favorite);
        });
    }
}
