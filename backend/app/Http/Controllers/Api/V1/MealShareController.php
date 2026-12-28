<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Actions\FillShare;
use App\Domain\Meals\Actions\JoinMeal;
use App\Domain\Meals\Actions\LeaveMeal;
use App\Http\Controllers\Controller;
use App\Http\Requests\FillShareRequest;
use App\Http\Resources\MealResource;
use Illuminate\Container\Attributes\CurrentUser;

// La part d'une personne dans un repas de sa bande : ses plats et sa présence.
final class MealShareController extends Controller
{
    public function update(FillShareRequest $request, string $meal, FillShare $fill, #[CurrentUser] User $user): MealResource
    {
        return MealResource::make($fill->handle($user, $meal, $request->eaterId($user->id), $request->dishes()));
    }

    public function join(string $meal, JoinMeal $join, #[CurrentUser] User $user): MealResource
    {
        return MealResource::make($join->handle($user, $meal));
    }

    public function leave(string $meal, LeaveMeal $leave, #[CurrentUser] User $user): MealResource
    {
        return MealResource::make($leave->handle($user, $meal));
    }
}
