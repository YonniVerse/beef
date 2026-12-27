<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Domain\Accounts\Models\User;
use App\Domain\Outings\Actions\AnswerOuting;
use App\Domain\Outings\Actions\CancelOuting;
use App\Domain\Outings\Actions\CreateOuting;
use App\Domain\Outings\Actions\LinkOutingMeal;
use App\Domain\Outings\Actions\UpdateOuting;
use App\Http\Controllers\Controller;
use App\Http\Requests\AnswerOutingRequest;
use App\Http\Requests\CreateOutingRequest;
use App\Http\Requests\LinkOutingMealRequest;
use App\Http\Requests\UpdateOutingRequest;
use App\Http\Resources\OutingResource;
use Illuminate\Container\Attributes\CurrentUser;
use Illuminate\Http\Response;

// La lecture passe par la synchronisation. Chaque action part de la bande du compte.
final class OutingController extends Controller
{
    public function store(CreateOutingRequest $request, CreateOuting $create, #[CurrentUser] User $user): OutingResource
    {
        $id = $request->string('id')->lower()->toString();

        return OutingResource::make($create->handle($user, $id, $request->details()));
    }

    public function update(UpdateOutingRequest $request, string $outing, UpdateOuting $update, #[CurrentUser] User $user): OutingResource
    {
        return OutingResource::make($update->handle($user, $outing, $request->details()));
    }

    public function destroy(string $outing, CancelOuting $cancel, #[CurrentUser] User $user): Response
    {
        $cancel->handle($user, $outing);

        return response()->noContent();
    }

    public function answer(AnswerOutingRequest $request, string $outing, AnswerOuting $answer, #[CurrentUser] User $user): OutingResource
    {
        return OutingResource::make($answer->handle($user, $outing, $request->answer()));
    }

    public function linkMeal(LinkOutingMealRequest $request, string $outing, LinkOutingMeal $link, #[CurrentUser] User $user): OutingResource
    {
        return OutingResource::make($link->handle($user, $outing, $request->string('mealId')->lower()->toString()));
    }
}
