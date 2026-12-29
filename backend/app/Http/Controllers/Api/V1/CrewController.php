<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\BuildCrewProgress;
use App\Domain\Crews\Actions\CreateCrew;
use App\Domain\Crews\Actions\FindCurrentCrew;
use App\Domain\Crews\Actions\JoinCrew;
use App\Domain\Crews\Actions\LeaveCrew;
use App\Domain\Crews\Actions\RemoveCrewMember;
use App\Domain\Crews\Actions\RenameCrew;
use App\Domain\Crews\Actions\RenewInviteCode;
use App\Http\Controllers\Controller;
use App\Http\Requests\CreateCrewRequest;
use App\Http\Requests\JoinCrewRequest;
use App\Http\Requests\UpdateCrewRequest;
use App\Http\Resources\CrewResource;
use Illuminate\Container\Attributes\CurrentUser;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Response;

// Aucune route ne prend l'identifiant d'une bande existante : l'appartenance fait office de droit.
final class CrewController extends Controller
{
    public function store(CreateCrewRequest $request, CreateCrew $create, #[CurrentUser] User $user): CrewResource
    {
        $id = $request->string('id')->lower()->toString();

        return CrewResource::make($create->handle($user, $id, $request->string('name')->toString()));
    }

    public function show(FindCurrentCrew $find, #[CurrentUser] User $user): CrewResource
    {
        return CrewResource::make($find->handle($user));
    }

    public function update(UpdateCrewRequest $request, RenameCrew $rename, #[CurrentUser] User $user): CrewResource
    {
        return CrewResource::make($rename->handle($user, $request->string('name')->toString()));
    }

    public function progress(BuildCrewProgress $progress, #[CurrentUser] User $user): JsonResponse
    {
        return response()->json(['data' => ['places' => $progress->handle($user)]]);
    }

    public function join(JoinCrewRequest $request, JoinCrew $join, #[CurrentUser] User $user): CrewResource
    {
        return CrewResource::make($join->handle($user, $request->string('code')->toString()));
    }

    public function renewInviteCode(RenewInviteCode $renew, #[CurrentUser] User $user): CrewResource
    {
        return CrewResource::make($renew->handle($user));
    }

    public function leave(LeaveCrew $leave, #[CurrentUser] User $user): Response
    {
        $leave->handle($user);

        return response()->noContent();
    }

    public function removeMember(string $member, RemoveCrewMember $remove, #[CurrentUser] User $user): Response
    {
        $remove->handle($user, $member);

        return response()->noContent();
    }
}
