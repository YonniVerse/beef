<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Domain\Accounts\Actions\SignInWithGoogle;
use App\Domain\Accounts\Models\User;
use App\Http\Controllers\Controller;
use App\Http\Requests\GoogleSignInRequest;
use App\Http\Resources\UserResource;
use Illuminate\Container\Attributes\CurrentUser;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Response;
use Laravel\Sanctum\PersonalAccessToken;

final class AuthController extends Controller
{
    public function google(GoogleSignInRequest $request, SignInWithGoogle $signIn): JsonResponse
    {
        $user = $signIn->handle($request->string('idToken')->toString());

        return response()->json([
            'token' => $user->createToken('android')->plainTextToken,
            'user' => UserResource::make($user),
        ], $user->wasRecentlyCreated ? 201 : 200);
    }

    public function destroy(#[CurrentUser] User $user): Response
    {
        /** @var PersonalAccessToken $token */
        $token = $user->currentAccessToken();
        $token->delete();

        return response()->noContent();
    }
}
