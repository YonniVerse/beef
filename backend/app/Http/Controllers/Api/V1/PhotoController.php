<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Domain\Accounts\Models\User;
use App\Domain\Photos\Actions\AuthorizePhotoUpload;
use App\Domain\Photos\Actions\DeclarePhoto;
use App\Domain\Photos\Actions\DeletePhoto;
use App\Http\Controllers\Controller;
use App\Http\Requests\DeclarePhotoRequest;
use App\Http\Resources\PhotoResource;
use Illuminate\Container\Attributes\CurrentUser;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Response;

final class PhotoController extends Controller
{
    public function sign(string $meal, AuthorizePhotoUpload $authorize, #[CurrentUser] User $user): JsonResponse
    {
        return response()->json(['data' => $authorize->handle($user, $meal)]);
    }

    public function store(DeclarePhotoRequest $request, string $meal, DeclarePhoto $declare): PhotoResource
    {
        /** @var User $user */
        $user = $request->user();

        return PhotoResource::make($declare->handle($user, $meal, $request->upload()));
    }

    public function destroy(string $photo, DeletePhoto $delete, #[CurrentUser] User $user): Response
    {
        $delete->handle($user, $photo);

        return response()->noContent();
    }
}
