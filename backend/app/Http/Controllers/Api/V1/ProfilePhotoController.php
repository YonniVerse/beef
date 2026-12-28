<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Domain\Accounts\Actions\AuthorizeProfilePhoto;
use App\Domain\Accounts\Actions\DeclareProfilePhoto;
use App\Domain\Accounts\Actions\ReadProfile;
use App\Domain\Accounts\Actions\SaveProfilePhoto;
use App\Domain\Accounts\Models\User;
use App\Http\Controllers\Controller;
use App\Http\Requests\DeclarePhotoRequest;
use App\Http\Resources\ProfileResource;
use Illuminate\Container\Attributes\CurrentUser;
use Illuminate\Http\JsonResponse;

// Comme pour le profil, aucune route ne prend l'identifiant d'un compte.
final class ProfilePhotoController extends Controller
{
    public function __construct(private readonly ReadProfile $readProfile) {}

    public function sign(AuthorizeProfilePhoto $authorize, #[CurrentUser] User $user): JsonResponse
    {
        return response()->json(['data' => $authorize->handle($user)]);
    }

    public function update(DeclarePhotoRequest $request, DeclareProfilePhoto $declare, #[CurrentUser] User $user): ProfileResource
    {
        $declare->handle($user, $request->upload());

        return ProfileResource::make($this->readProfile->handle($user));
    }

    public function destroy(SaveProfilePhoto $save, #[CurrentUser] User $user): ProfileResource
    {
        $save->handle($user, null);

        return ProfileResource::make($this->readProfile->handle($user));
    }
}
