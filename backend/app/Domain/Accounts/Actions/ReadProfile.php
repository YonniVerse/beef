<?php

declare(strict_types=1);

namespace App\Domain\Accounts\Actions;

use App\Domain\Accounts\Data\Profile;
use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Meals\Models\Meal;
use App\Domain\Meals\Models\MealDishEater;
use App\Domain\Photos\Models\Photo;
use Illuminate\Support\Facades\DB;

/** Chiffres calculés à chaque lecture à partir des repas : rien n'est stocké. */
final class ReadProfile
{
    public function handle(User $user): Profile
    {
        // Sans bande, l'identifiant nul ne trouve aucun repas.
        $mealIds = Meal::where('crew_id', CrewMember::where('user_id', $user->id)->value('crew_id'))->select('id');

        /** @var list<string> $mutedTopics */
        $mutedTopics = DB::table('notification_mutes')->where('user_id', $user->id)->orderBy('topic')->pluck('topic')->all();

        return new Profile(
            $user,
            mealCount: DB::table('meal_participants')->where('user_id', $user->id)->whereIn('meal_id', $mealIds)->count(),
            dishCount: MealDishEater::where('user_id', $user->id)->whereIn('meal_id', $mealIds)->distinct()->count('menu_item_id'),
            photoCount: Photo::where('author_id', $user->id)->whereIn('meal_id', $mealIds)->count(),
            mutedTopics: $mutedTopics,
        );
    }
}
