<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Domain\Accounts\Actions\DeleteAccount;
use App\Domain\Accounts\Actions\ReadProfile;
use App\Domain\Accounts\Models\User;
use App\Domain\Notifications\Actions\SwitchTopic;
use App\Domain\Tastes\Actions\ReplaceTastes;
use App\Http\Controllers\Controller;
use App\Http\Requests\ReplaceTastesRequest;
use App\Http\Requests\SwitchTopicRequest;
use App\Http\Requests\UpdateProfileRequest;
use App\Http\Resources\ProfileResource;
use Illuminate\Container\Attributes\CurrentUser;
use Illuminate\Http\Response;

// Aucune route ne prend l'identifiant d'un compte : chacun n'atteint que le sien.
final class ProfileController extends Controller
{
    public function __construct(private readonly ReadProfile $readProfile) {}

    public function show(#[CurrentUser] User $user): ProfileResource
    {
        return ProfileResource::make($this->readProfile->handle($user));
    }

    public function update(UpdateProfileRequest $request, #[CurrentUser] User $user): ProfileResource
    {
        $user->update(['name' => $request->string('name')->toString()]);

        return ProfileResource::make($this->readProfile->handle($user));
    }

    public function switchTopic(SwitchTopicRequest $request, SwitchTopic $switch, #[CurrentUser] User $user): ProfileResource
    {
        $switch->handle($user, $request->topic(), $request->boolean('isEnabled'));

        return ProfileResource::make($this->readProfile->handle($user));
    }

    public function replaceTastes(ReplaceTastesRequest $request, ReplaceTastes $replace, #[CurrentUser] User $user): Response
    {
        $replace->handle($user, $request->answers());

        return response()->noContent();
    }

    public function destroy(DeleteAccount $delete, #[CurrentUser] User $user): Response
    {
        $delete->handle($user);

        return response()->noContent();
    }
}
